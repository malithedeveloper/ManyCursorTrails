/*!stonecutter-disabled
package com.malidev.manycursortrails.neoforge;

import com.malidev.manycursortrails.McHost;
import com.malidev.manycursortrails.SettingsScreen;
import com.malidev.manycursortrails.core.Core;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Core.MOD_ID)
public final class NeoForgeEntry {
    public NeoForgeEntry(IEventBus bus, ModContainer container, Dist dist) {
        if (!dist.isClient()) return;
        //? if >=26.4 {
        /^NeoForge.EVENT_BUS.addListener(ScreenEvent.Render.Post.class, event ->
            McHost.afterScreen(event.getScreen(), event.getGuiGraphics(), event.getGuiGraphics().mouseX(), event.getGuiGraphics().mouseY()));
        ^///?} else {
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Render.Post.class, event -> McHost.afterScreen(event.getScreen(), event.getGuiGraphics(), event.getMouseX(), event.getMouseY()));
        //?}
        //? if >=1.20.5 {
        container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class, (mod, parent) -> new SettingsScreen(parent));
        //?} else {
        /^net.neoforged.fml.ModLoadingContext.get().registerExtensionPoint(net.neoforged.neoforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
            () -> new net.neoforged.neoforge.client.ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new SettingsScreen(parent)));
        ^///?}
    }
}
*/