package com.malidev.manycursortrails.fabric;

import com.malidev.manycursortrails.McHost;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;

public final class FabricEntry implements ClientModInitializer {
    @Override public void onInitializeClient() {
        // Fabric keeps a screen's listeners per screen and drops them when it is rebuilt, so they are added on every init.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) ->
            //? if >=26.4 {
            /*ScreenEvents.afterExtract(screen).register((drawn, graphics) -> McHost.afterScreen(drawn, graphics, graphics.mouseX(), graphics.mouseY())));
            *///?} else if >=26.1 {
            /*ScreenEvents.afterExtract(screen).register((drawn, graphics, mouseX, mouseY, partial) -> McHost.afterScreen(drawn, graphics, mouseX, mouseY)));
            *///?} else {
            ScreenEvents.afterRender(screen).register((drawn, graphics, mouseX, mouseY, partial) -> McHost.afterScreen(drawn, graphics, mouseX, mouseY)));
            //?}
    }
}
