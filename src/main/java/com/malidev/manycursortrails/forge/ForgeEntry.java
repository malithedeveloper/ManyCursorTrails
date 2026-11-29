/*!stonecutter-disabled
package com.malidev.manycursortrails.forge;

import com.malidev.manycursortrails.McHost;
import com.malidev.manycursortrails.SettingsScreen;
import com.malidev.manycursortrails.core.Core;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(Core.MOD_ID)
public final class ForgeEntry {
    public ForgeEntry() {
        if (FMLEnvironment.dist.isClient()) Client.register();
    }

    /^* Kept apart so a dedicated server never loads a screen class. ^/
    private static final class Client {
        static void register() {
            //? if >=1.21.6 {
            /^net.minecraftforge.client.event.ScreenEvent.Render.Post.BUS.addListener(event ->
                McHost.afterScreen(event.getScreen(), event.getGuiGraphics(), event.getMouseX(), event.getMouseY()));
            ^///?} else if >=1.20 {
            MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.Render.Post event) ->
                McHost.afterScreen(event.getScreen(), event.getGuiGraphics(), event.getMouseX(), event.getMouseY()));
            //?} else if >=1.19 {
            /^MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.Render.Post event) ->
                McHost.afterScreen(event.getScreen(), event.getPoseStack(), event.getMouseX(), event.getMouseY()));
            ^///?} else if >=1.18 {
            /^MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.ScreenEvent.DrawScreenEvent.Post event) ->
                McHost.afterScreen(event.getScreen(), event.getPoseStack(), event.getMouseX(), event.getMouseY()));
            ^///?} else if >=1.17 {
            /^MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.GuiScreenEvent.DrawScreenEvent.Post event) ->
                McHost.afterScreen(event.getGui(), event.getMatrixStack(), event.getMouseX(), event.getMouseY()));
            ^///?} else if >=1.16 {
            /^MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.GuiScreenEvent.DrawScreenEvent.Post event) ->
                McHost.afterScreen(event.getGui(), event.getMatrixStack(), event.getMouseX(), event.getMouseY()));
            ^///?} else {
            /^MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.client.event.GuiScreenEvent.DrawScreenEvent.Post event) ->
                McHost.afterScreen(event.getGui(), event.getMouseX(), event.getMouseY()));
            ^///?}

            //? if >=1.19 {
            ModLoadingContext.get().registerExtensionPoint(net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> new SettingsScreen(parent)));
            //?} else if >=1.18 {
            /^ModLoadingContext.get().registerExtensionPoint(net.minecraftforge.client.ConfigGuiHandler.ConfigGuiFactory.class,
                () -> new net.minecraftforge.client.ConfigGuiHandler.ConfigGuiFactory((minecraft, parent) -> new SettingsScreen(parent)));
            ^///?} else if >=1.17 {
            /^ModLoadingContext.get().registerExtensionPoint(net.minecraftforge.fmlclient.ConfigGuiHandler.ConfigGuiFactory.class,
                () -> new net.minecraftforge.fmlclient.ConfigGuiHandler.ConfigGuiFactory((minecraft, parent) -> new SettingsScreen(parent)));
            ^///?} else {
            /^ModLoadingContext.get().registerExtensionPoint(net.minecraftforge.fml.ExtensionPoint.CONFIGGUIFACTORY, () -> (minecraft, parent) -> new SettingsScreen(parent));
            ^///?}
        }
    }
}
*/