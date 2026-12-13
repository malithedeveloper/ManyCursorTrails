<p align="center"><img src="docs/banner.png" alt="Many Cursor Trails"></p>

A trail behind your mouse cursor in every Minecraft menu: the title screen, inventories, chat, the pause menu and screens from other mods. Client side only.

![The Rainbow preset on the title screen](docs/title.png)

## Presets

14 ready-made looks, and 154 settings to make your own.

![The 14 presets](docs/presets.jpg)

## Versions

- **Fabric:** 1.16.4 to 26.4 (needs [Fabric API](https://modrinth.com/mod/fabric-api))
- **NeoForge:** 1.20.3 to 26.4
- **Forge:** 1.7.10, 1.8.9, 1.9.4, 1.10.2, 1.11.2, 1.12 to 1.12.2, and 1.14.4 to 26.4

Windows, Linux and macOS.

## Settings

Press **F9** in any menu, or use the Config button in the mod list ([Mod Menu](https://modrinth.com/mod/modmenu) on Fabric).

![The settings screen](docs/settings-basic.png)

**Basic** mode shows the settings most people change. **Advanced** has all of them on ten pages: trail shape, motion, color, waves, randomness, particles, click effects, performance and compatibility.

Rest the mouse on the **?** next to a setting to see what it does.

![The Particles page](docs/settings-advanced.png)

- **Save current look** writes your look to `config/manycursortrails/looks`. Pick a saved look in the row below it to apply or delete it.
- **Copy look** and **Paste look** share a look as one line of text.
- Put a PNG into `config/manycursortrails/particles` to use it as a particle.

## Recording and streaming

**In recordings** on the General page decides what recordings and streams show:

- **Visible:** the trail, the way you see it.
- **Off while recording:** no trail, for you too, while a recording or streaming program runs. It knows OBS, Streamlabs, XSplit, Twitch Studio, PRISM Live Studio, vMix, Bandicam, Fraps, Dxtory, Camtasia, Medal, SimpleScreenRecorder, gpu-screen-recorder, wf-recorder, Kooha, Peek, vokoscreenNG and Kazam. Add other programs by name to `recorder_programs` in `config/manycursortrails.json`. NVIDIA, AMD and Xbox Game Bar recording run all the time in the background, so they cannot be noticed.
- **Only you:** you see the trail, recordings and streams do not. Needs Windows 10 version 2004 or newer and Minecraft 1.12 or newer, and works best in a window or borderless window. On other systems this choice draws no trail.

## Other mods

Works next to custom cursor mods such as Minecraft Cursor. If a custom cursor's tip sits elsewhere, move the trail with Offset X and Offset Y on the Compatibility page.

![The trail behind the Minecraft Cursor mod's pointer](docs/cursor-mod.png)

## License

[MIT](LICENSE)
