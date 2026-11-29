stonecutter active "1.12.2-forge"

stonecutter parameters {
    properties { tags(current.version) }
    // Forge 1.7.10 still had its loader under the old cpw package.
    replacements.string(current.parsed < "1.8") { replace("net.minecraftforge.fml.", "cpw.mods.fml.") }
}

// One folder with every release jar, next to the main build's.
tasks.register<Copy>("collectJars") {
    for (node in subprojects) {
        dependsOn("${node.path}:build")
        // Unimined also leaves a "-dev" jar with readable names next to the release jar; that one is not for players.
        from(node.layout.buildDirectory.dir("libs")) {
            include("manycursortrails-forge-*.jar")
            exclude("*-dev.jar")
        }
    }
    into(layout.projectDirectory.dir("../build/release"))
}
