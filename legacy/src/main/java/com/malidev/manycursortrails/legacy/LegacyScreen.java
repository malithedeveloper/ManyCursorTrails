package com.malidev.manycursortrails.legacy;

import com.malidev.manycursortrails.core.Core;
import com.malidev.manycursortrails.core.SettingsUi;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

/** The settings screen as the game knows it. It only passes drawing and input on to the shared screen in the core package. */
public final class LegacyScreen extends GuiScreen {
    private final GuiScreen parent;

    public LegacyScreen(GuiScreen parent) {
        this.parent = parent;
        Core.UI.opened(parent == null ? null : parent.getClass().getName());
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partial) {
        drawDefaultBackground();
        Core.UI.frame(LegacyHost.INSTANCE, width, height, mouseX, mouseY);
    }

    void close() {
        Core.UI.closed();
        mc.displayGuiScreen(parent);
    }

    @Override public boolean doesGuiPauseGame() { return false; }

    //? if >=1.8 {
    @Override protected void mouseClicked(int x, int y, int button) throws java.io.IOException { Core.UI.mouseDown(x, y, button); }

    @Override public void handleMouseInput() throws java.io.IOException {
        super.handleMouseInput();
        wheel();
    }

    @Override protected void keyTyped(char typed, int key) throws java.io.IOException { key(key); }
    //?} else {
    /*@Override protected void mouseClicked(int x, int y, int button) { Core.UI.mouseDown(x, y, button); }

    @Override public void handleMouseInput() {
        super.handleMouseInput();
        wheel();
    }

    @Override protected void keyTyped(char typed, int key) { key(key); }
    *///?}

    @Override protected void mouseReleased(int x, int y, int button) {
        // Minecraft 1.7.10 also calls this with -1 for plain movement.
        if (button >= 0) Core.UI.mouseUp(button);
    }

    private static void wheel() {
        int turned = Mouse.getEventDWheel();
        if (turned != 0) Core.UI.scroll(turned > 0 ? 1 : -1);
    }

    /** Tab and the arrow keys move through the settings, Enter and Space press, left and right adjust, Escape leaves. */
    private void key(int key) {
        boolean shift = Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
        if (key == Keyboard.KEY_ESCAPE) close();
        else if (key == Keyboard.KEY_TAB) Core.UI.key(shift ? SettingsUi.Key.PREVIOUS : SettingsUi.Key.NEXT, shift);
        else if (key == Keyboard.KEY_DOWN) Core.UI.key(SettingsUi.Key.NEXT, shift);
        else if (key == Keyboard.KEY_UP) Core.UI.key(SettingsUi.Key.PREVIOUS, shift);
        else if (key == Keyboard.KEY_LEFT) Core.UI.key(SettingsUi.Key.LEFT, shift);
        else if (key == Keyboard.KEY_RIGHT) Core.UI.key(SettingsUi.Key.RIGHT, shift);
        else if (key == Keyboard.KEY_RETURN || key == Keyboard.KEY_SPACE) Core.UI.key(SettingsUi.Key.ACTIVATE, shift);
    }
}
