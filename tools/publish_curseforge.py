#!/usr/bin/env python3
"""Upload the Many Cursor Trails jars to CurseForge.

First time:  python3 tools/publish_curseforge.py setup
Preview:     python3 tools/publish_curseforge.py --changelog changelog/1.0.0.md
Publish:     python3 tools/publish_curseforge.py --changelog changelog/1.0.0.md --upload

Build the jars first, from the repository root:
    ./gradlew collectJars && ./gradlew -p legacy collectJars
Without --upload nothing is sent. Use --skip fabric-1.21.4 for jars already on CurseForge.
"""
import argparse
import getpass
import json
import os
import re
import sys
import urllib.error
import urllib.request
import uuid
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
# Shared with the other mods' publishers: one token, one project ID per mod.
ENV_FILE = Path.home() / ".config/environment.d/91-curseforge.conf"
PROJECT_KEY = "MANYCURSORTRAILS_PROJECT_ID"
API = os.environ.get("CURSEFORGE_API", "https://minecraft.curseforge.com")
LOADERS = {"fabric": "Fabric", "forge": "Forge", "neoforge": "NeoForge"}
# Game versions a jar supports besides the one in its name, as its metadata declares.
ALSO_SUPPORTS = {
    "1.12.2": ["1.12", "1.12.1"], "1.16.5": ["1.16.4"], "1.17.1": ["1.17"], "1.18.2": ["1.18", "1.18.1"], "1.19.2": ["1.19", "1.19.1"],
    "1.20.1": ["1.20"], "1.20.4": ["1.20.3"], "1.20.6": ["1.20.5"], "1.21.1": ["1.21"], "1.21.3": ["1.21.2"], "1.21.8": ["1.21.6", "1.21.7"],
    "1.21.10": ["1.21.9"], "26.1.2": ["26.1", "26.1.1"],
}


def java_level(minecraft):
    version = tuple(int(part) for part in minecraft.split("."))
    return 25 if version >= (26,) else 21 if version >= (1, 20, 5) else 17 if version >= (1, 18) else 16 if version >= (1, 17) else 8


def find_targets(version):
    """Every jar the two collectJars runs wrote, oldest Minecraft first."""
    targets = []
    for jar in (REPO / "build/release").glob(f"manycursortrails-*-{version}.jar"):
        loader, minecraft = re.fullmatch(rf"manycursortrails-(\w+)-([\d.]+)-{re.escape(version)}\.jar", jar.name).groups()
        targets.append({"target": f"{loader}-{minecraft}", "minecraft": minecraft, "loader": loader, "java": java_level(minecraft), "jar": jar})
    return sorted(targets, key=lambda target: ([int(part) for part in target["minecraft"].split(".")], target["loader"]))


def read_env_file():
    values = {}
    if ENV_FILE.exists():
        for line in ENV_FILE.read_text().splitlines():
            key, separator, value = line.partition("=")
            if separator:
                values[key.strip()] = value.strip()
    return values


def setting(name):
    return os.environ.get(name) or read_env_file().get(name)


def setup():
    values = read_env_file()
    token = getpass.getpass("CurseForge API token (hidden, Enter keeps the current one): ").strip()
    if re.search(r"\s", token):
        sys.exit("That does not look like a token: it contains spaces.")
    project = input("Many Cursor Trails project ID or authors.curseforge.com link (Enter to add it later): ").strip()
    if project:
        match = re.search(r"\d{4,}", project)
        if not match:
            sys.exit("No project ID in that text. Open the project on authors.curseforge.com; the number is in the address.")
        values[PROJECT_KEY] = match.group()
    if token:
        values["CURSEFORGE_TOKEN"] = token
    if "CURSEFORGE_TOKEN" not in values:
        sys.exit("No token saved.")
    ENV_FILE.parent.mkdir(parents=True, exist_ok=True)
    descriptor = os.open(ENV_FILE, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
    os.fchmod(descriptor, 0o600)
    with os.fdopen(descriptor, "w") as file:
        file.writelines(f"{key}={value}\n" for key, value in values.items())
    print(f"Saved to {ENV_FILE}.")
    if PROJECT_KEY not in values:
        print("Project ID is still missing. Run setup again when you have it, or pass --project.")


def mod_version():
    return re.search(r"^mod_version=(\S+)", (REPO / "gradle.properties").read_text(), re.M).group(1)


def metadata(target, version, changelog, release_type):
    loader = LOADERS[target["loader"]]
    data = {
        "changelog": changelog,
        "changelogType": "markdown",
        "displayName": f"Many Cursor Trails {version} ({loader} {target['minecraft']})",
        "gameVersionNames": [target["minecraft"], *ALSO_SUPPORTS.get(target["minecraft"], []), loader, f"Java {target['java']}", "Client"],
        "releaseType": release_type,
    }
    if target["loader"] == "fabric":
        data["relations"] = {"projects": [{"slug": "fabric-api", "type": "requiredDependency"}]}
    return data


def multipart(data, filename, content):
    boundary = uuid.uuid4().hex
    head = (
        f'--{boundary}\r\nContent-Disposition: form-data; name="metadata"\r\nContent-Type: application/json\r\n\r\n'
        f"{json.dumps(data)}\r\n"
        f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="{filename}"\r\n'
        "Content-Type: application/java-archive\r\n\r\n"
    ).encode()
    return boundary, head + content + f"\r\n--{boundary}--\r\n".encode()


def call(path, token, body=None, content_type=None):
    headers = {"X-Api-Token": token, "User-Agent": "manycursortrails-publisher"}
    if content_type:
        headers["Content-Type"] = content_type
    request = urllib.request.Request(API + path, data=body, headers=headers)
    with urllib.request.urlopen(request, timeout=300) as response:
        return json.load(response)


def describe(error):
    detail = error.read().decode(errors="replace")[:500] if isinstance(error, urllib.error.HTTPError) else ""
    return f"{error} {detail}".strip()


def check_tags(items, token):
    """Finds unknown tags before anything is uploaded, so a typo cannot leave a half-finished release."""
    try:
        known = {entry["name"] for entry in call("/api/game/versions", token)}
    except (urllib.error.URLError, ValueError) as error:
        sys.exit(f"Could not read CurseForge game versions: {describe(error)}")
    for target, _, data in items:
        missing = [name for name in data["gameVersionNames"] if name not in known]
        for name in missing:
            if not name.startswith("Java "):
                sys.exit(f"CurseForge does not list '{name}' (needed for {target['target']}). Nothing was uploaded.")
            print(f"Note: CurseForge has no '{name}' tag, leaving it off {target['target']}.")
            data["gameVersionNames"].remove(name)


def publish(args):
    version = mod_version()
    skip = {name for entry in args.skip for name in entry.split(",") if name}
    targets = find_targets(version)
    if not targets:
        sys.exit(f"No jars for version {version} in {REPO / 'build/release'}. Run both collectJars commands first.")
    unknown = skip - {target["target"] for target in targets}
    if unknown:
        sys.exit(f"Unknown --skip target: {', '.join(sorted(unknown))}")
    changelog = Path(args.changelog).read_text().strip() if args.changelog else ""
    if args.upload and not changelog:
        sys.exit("--upload needs a --changelog file with text in it.")
    items = [(target, target["jar"], metadata(target, version, changelog, args.type)) for target in targets if target["target"] not in skip]
    token = setting("CURSEFORGE_TOKEN")
    project = args.project or setting(PROJECT_KEY)
    if token:
        check_tags(items, token)
    for target, jar, data in items:
        dependency = "  requires Fabric API" if "relations" in data else ""
        print(f"{jar.name}\n  {data['displayName']}\n  {', '.join(data['gameVersionNames'])}{dependency}")
    if not args.upload:
        print(f"\nPreview only: {len(items)} jars. Add --upload to send them.")
        return
    if not token:
        sys.exit("No token. Run: python3 tools/publish_curseforge.py setup")
    if not project:
        sys.exit("No project ID. Run setup again or pass --project.")
    done = []
    for target, jar, data in items:
        boundary, body = multipart(data, jar.name, jar.read_bytes())
        try:
            file_id = call(f"/api/projects/{project}/upload-file", token, body, f"multipart/form-data; boundary={boundary}")["id"]
        except (urllib.error.URLError, ValueError, KeyError) as error:
            print(f"\nFAILED on {target['target']}: {describe(error)}")
            if done:
                print(f"Already uploaded, add to the next run: --skip {','.join(done)}")
            sys.exit(1)
        print(f"Uploaded {target['target']}: file {file_id}")
        done.append(target["target"])
    print(f"\nDone: {len(done)} files uploaded.")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("command", nargs="?", choices=["setup"])
    parser.add_argument("--changelog", help="file with the changelog text (markdown)")
    parser.add_argument("--type", default="release", choices=["release", "beta", "alpha"])
    parser.add_argument("--skip", action="append", default=[], help="targets to leave out, comma separated")
    parser.add_argument("--project", help="CurseForge project ID, if not saved by setup")
    parser.add_argument("--upload", action="store_true", help="really send the files")
    args = parser.parse_args()
    if args.command == "setup":
        setup()
    else:
        publish(args)


if __name__ == "__main__":
    main()
