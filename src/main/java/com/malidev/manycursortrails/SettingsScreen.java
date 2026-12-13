package com.malidev.manycursortrails;

import com.malidev.manycursortrails.core.Core;
import com.malidev.manycursortrails.core.SettingsUi;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The settings screen as the game knows it. It only passes drawing and input on to the shared screen in the core package. */
public final class SettingsScreen extends Screen {
    private final Screen parent;

    public SettingsScreen(Screen parent) {
        super(title());
        this.parent = parent;
        Core.UI.opened(parent == null ? null : parent.getClass().getName());
    }

    private static Component title() {
        //? if >=1.19 {
        return Component.literal(Core.NAME);
        //?} else {
        /*return new net.minecraft.network.chat.TextComponent(Core.NAME);
        *///?}
    }

    //? if >=26.4 {
    /*@Override public void extractRenderState(net.minecraft.client.gui.GuiGraphics graphics) {
        super.extractRenderState(graphics);
        McHost.INSTANCE.graphics = graphics;
        Core.UI.frame(McHost.INSTANCE, width, height, graphics.mouseX(), graphics.mouseY());
    }
    *///?} else if >=26.1 {
    /*@Override public void extractRenderState(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.extractRenderState(graphics, mouseX, mouseY, partial);
        McHost.INSTANCE.graphics = graphics;
        Core.UI.frame(McHost.INSTANCE, width, height, mouseX, mouseY);
    }
    *///?} else if >=1.20.2 {
    @Override public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
        McHost.INSTANCE.graphics = graphics;
        Core.UI.frame(McHost.INSTANCE, width, height, mouseX, mouseY);
    }
    //?} else if >=1.20 {
    /*@Override public void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        McHost.INSTANCE.graphics = graphics;
        Core.UI.frame(McHost.INSTANCE, width, height, mouseX, mouseY);
    }
    *///?} else if >=1.16 {
    /*@Override public void render(com.mojang.blaze3d.vertex.PoseStack graphics, int mouseX, int mouseY, float partial) {
        renderBackground(graphics);
        McHost.INSTANCE.graphics = graphics;
        Core.UI.frame(McHost.INSTANCE, width, height, mouseX, mouseY);
    }
    *///?} else {
    /*@Override public void render(int mouseX, int mouseY, float partial) {
        renderBackground();
        Core.UI.frame(McHost.INSTANCE, width, height, mouseX, mouseY);
    }
    *///?}

    @Override public void onClose() {
        Core.UI.closed();
        McHost.show(parent);
    }

    @Override public boolean isPauseScreen() { return false; }

    //? if >=1.21.9 {
    /*@Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        Core.UI.mouseDown((int) event.x(), (int) event.y(), button(event.button()));
        return true;
    }

    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
        Core.UI.mouseUp(button(event.button()));
        return true;
    }

    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        return key(event.key(), event.hasShiftDown()) || super.keyPressed(event);
    }
    *///?} else {
    @Override public boolean mouseClicked(double x, double y, int button) {
        Core.UI.mouseDown((int) x, (int) y, button);
        return true;
    }

    @Override public boolean mouseReleased(double x, double y, int button) {
        Core.UI.mouseUp(button);
        return true;
    }

    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        return key(key, hasShiftDown()) || super.keyPressed(key, scanCode, modifiers);
    }
    //?}

    //? if >=1.20.2 {
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        Core.UI.scroll(vertical);
        return true;
    }
    //?} else {
    /*@Override public boolean mouseScrolled(double x, double y, double amount) {
        Core.UI.scroll(amount);
        return true;
    }
    *///?}

    /** The core counts mouse buttons from 0: left, right, middle. Minecraft 26.3 numbers them the SDL way, from 1: left, middle, right. */
    private static int button(int game) {
        //? if >=26.3 {
        /*return game == InputConstants.MOUSE_BUTTON_LEFT ? 0 : game == InputConstants.MOUSE_BUTTON_RIGHT ? 1 : game == InputConstants.MOUSE_BUTTON_MIDDLE ? 2 : -1;
        *///?} else {
        return game;
        //?}
    }

    /** Tab and the arrow keys move through the settings, Enter and Space press, left and right adjust. */
    private static boolean key(int key, boolean shift) {
        //? if >=1.17 {
        int tab = InputConstants.KEY_TAB, up = InputConstants.KEY_UP, down = InputConstants.KEY_DOWN, left = InputConstants.KEY_LEFT,
            right = InputConstants.KEY_RIGHT, enter = InputConstants.KEY_RETURN, space = InputConstants.KEY_SPACE;
        //?} else {
        /*int tab = 258, up = 265, down = 264, left = 263, right = 262, enter = 257, space = 32;
        *///?}
        SettingsUi.Key action = key == tab ? shift ? SettingsUi.Key.PREVIOUS : SettingsUi.Key.NEXT : key == down ? SettingsUi.Key.NEXT
            : key == up ? SettingsUi.Key.PREVIOUS : key == left ? SettingsUi.Key.LEFT : key == right ? SettingsUi.Key.RIGHT
            : key == enter || key == space ? SettingsUi.Key.ACTIVATE : null;
        if (action == null) return false;
        Core.UI.key(action, shift);
        return true;
    }
}
