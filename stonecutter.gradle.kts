stonecutter active "1.21.4-fabric"

stonecutter parameters {
    val (version, loader) = current.project.split('-', limit = 2)
    properties { tags(version, loader) }
    constants { match(loader, "fabric", "forge", "neoforge") }
    // Each loader's entry points live in a package of their own and are left out of the other builds.
    for (other in listOf("fabric", "forge", "neoforge")) files.disable(loader != other, "com/malidev/manycursortrails/$other/")
    // Minecraft 1.14 had its render state calls on GlStateManager; RenderSystem took them over in 1.15.
    replacements.string(current.parsed < "1.15") { replace("com.mojang.blaze3d.systems.RenderSystem", "com.mojang.blaze3d.platform.GlStateManager") }
    replacements.string(current.parsed >= "1.21.11") { replace("ResourceLocation", "Identifier") }
    // Minecraft 26.1 renamed the object a screen draws with and moved the GUI's render states.
    replacements.string(current.parsed >= "26.1") {
        replace("net.minecraft.client.gui.GuiGraphics", "net.minecraft.client.gui.GuiGraphicsExtractor")
        replace("net.minecraft.client.gui.render.state.Gui", "net.minecraft.client.renderer.state.gui.Gui")
        replace(".submitGuiElement(", ".addGuiElement(")
    }
    // Minecraft 26.3 moved the graphics API out of blaze3d into its renderpearl library; 26.4 put the pipeline back.
    replacements.string(current.parsed >= "26.3" && current.parsed < "26.4") {
        replace("com.mojang.blaze3d.pipeline.RenderPipeline", "com.mojang.renderpearl.api.pipeline.RenderPipeline")
    }
    // Minecraft 26.4 replaced DynamicTexture with TextureResources, made through a texture provider (see McHost.load).
    replacements.string(current.parsed >= "26.4") { replace("DynamicTexture", "TextureResources") }
}

// One folder with every release jar, ready to upload.
tasks.register<Copy>("collectJars") {
    val version = providers.gradleProperty("mod_version").get()
    for (node in subprojects.filter { it.name != "core" }) {
        dependsOn("${node.path}:build")
        from(node.layout.buildDirectory.dir("libs")) { include("manycursortrails-*-$version.jar") }
    }
    into(layout.buildDirectory.dir("release"))
}
