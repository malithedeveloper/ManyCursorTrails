package com.malidev.manycursortrails.core;

import java.io.File;

/** What the engine needs from the running game. Each Minecraft version implements this once. */
public interface Host {
    /** Button looks for {@link #button}. */
    int DISABLED = 0, NORMAL = 1, HOVERED = 2, SLIDER_TRACK = 3, SLIDER_HANDLE = 4, SLIDER_HANDLE_HOVERED = 5;

    /** Draws the three batches in this order: plain colored quads, quads of the mod's sprite sheet, quads of the custom image. */
    void draw(Batch plain, Batch sheet, Batch custom);

    void fill(int x0, int y0, int x1, int y1, int argb);

    void text(String text, int x, int y, int argb, boolean shadow);

    int textWidth(String text);

    /** A button in the look of the game, resource packs included. */
    void button(int x, int y, int width, int height, int look);

    /** Draws the picture of a Minecraft item, 16 pixels wide and high; {@code icon} is one of the {@link Icons} numbers. */
    void item(int icon, int x, int y);

    /** With true, what is drawn next lies above everything drawn so far, items included, until the call with false. */
    void layer(boolean top);

    /** Limits drawing to a rectangle until {@link #unclip}. */
    void clip(int x0, int y0, int x1, int y1);

    void unclip();

    void clickSound();

    String clipboard();

    void clipboard(String text);

    /** Whether function key F{@code number} is down right now. */
    boolean functionKey(int number);

    void openSettings();

    /** Leaves the settings screen for the screen it was opened from. */
    void closeSettings();

    /** The game's config folder. */
    File configDir();

    /** Loads a PNG as the custom particle image, or drops the current one for null. Returns whether an image is loaded now. */
    boolean customImage(File png);
}
