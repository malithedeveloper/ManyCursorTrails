package com.malidev.manycursortrails.legacy;

import com.malidev.manycursortrails.core.Core;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Name and version come from mcmod.info, so they are written down once. */
@Mod(modid = Core.MOD_ID, useMetadata = true, acceptableRemoteVersions = "*", guiFactory = "com.malidev.manycursortrails.legacy.LegacyGuiFactory")
public final class LegacyEntry {
    @Mod.EventHandler public void init(FMLInitializationEvent event) {
        if (event.getSide().isClient()) MinecraftForge.EVENT_BUS.register(new Client());
    }

    /** Kept apart so a dedicated server never loads a screen class. */
    public static final class Client {
        @SubscribeEvent public void drawn(GuiScreenEvent.DrawScreenEvent.Post event) {
            //? if >=1.9 {
            LegacyHost.afterScreen(event.getGui(), event.getMouseX(), event.getMouseY());
            //?} else {
            /*LegacyHost.afterScreen(event.gui, event.mouseX, event.mouseY);
            *///?}
        }
    }
}
