package com.malidev.manycursortrails.core;

import static com.malidev.manycursortrails.core.Options.*;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The mod as the game sees it: one call per frame, and the settings screen. */
public final class Core {
    public static final String MOD_ID = "manycursortrails", NAME = "Many Cursor Trails";
    /** What kind of screen is open. The trail can be switched off for each kind. */
    public static final int SCREEN_OTHER = 0, SCREEN_TITLE = 1, SCREEN_CONTAINER = 2, SCREEN_CHAT = 3, SCREEN_PAUSE = 4, SCREEN_SETTINGS = 5;

    public static final SettingsUi UI = new SettingsUi();
    private static final Trails TRAILS = new Trails();
    private static final Batch PLAIN = new Batch(), SHEET = new Batch(), CUSTOM = new Batch();
    private static File configFile, imageFolder, lookFolder;
    private static double changedAt = -1, lastFrame, start = System.nanoTime() * 1e-9;
    private static int lastButtons;
    private static boolean settingsKeyDown, toggleKeyDown, shown;
    private static float frameMs = 16, strain;
    /** File name of the custom image the game has loaded. */
    private static String loadedImage;
    private static boolean imageReady;
    /** The window recordings leave out, and the trail drawn for it on the processor. */
    private static final Raster RASTER = new Raster();
    private static Overlay overlay;
    private static boolean overlayImpossible, sheetRasterized;

    private Core() {}

    private static void load(Host host) {
        if (configFile != null) return;
        configFile = new File(host.configDir(), MOD_ID + ".json");
        imageFolder = new File(new File(host.configDir(), MOD_ID), "particles");
        lookFolder = new File(new File(host.configDir(), MOD_ID), "looks");
        Options.load(configFile);
    }

    static double now() { return System.nanoTime() * 1e-9 - start; }

    /** The looks the player saved, by name. Each one is a text file in the looks folder. */
    static List<String> looks() {
        List<String> names = new ArrayList<String>();
        String[] found = lookFolder == null ? null : lookFolder.list();
        if (found != null) for (String name : found) if (name.toLowerCase(Locale.ROOT).endsWith(".txt")) names.add(name.substring(0, name.length() - 4));
        java.util.Collections.sort(names);
        return names;
    }

    private static File lookFile(String name) { return new File(lookFolder, new File(name).getName() + ".txt"); }

    /** Writes the current look into a new file, "Look 1", "Look 2" and so on. Returns its name, or null when writing failed. */
    static String saveLook() {
        if (lookFolder == null) return null;
        lookFolder.mkdirs();
        for (int number = 1; number < 1000; number++) {
            File file = lookFile("Look " + number);
            if (file.exists()) continue;
            try {
                java.nio.file.Files.write(file.toPath(), (Options.export() + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
                return "Look " + number;
            } catch (java.io.IOException failed) {
                return null;
            }
        }
        return null;
    }

    static boolean loadLook(String name) {
        try {
            return Options.importText(new String(java.nio.file.Files.readAllBytes(lookFile(name).toPath()), java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.io.IOException unreadable) {
            return false;
        }
    }

    static boolean deleteLook(String name) { return lookFile(name).delete(); }

    static String lookFolderHint() { return "config/" + MOD_ID + "/looks"; }

    /** A setting changed; it is written to disk once things have been quiet for a moment. */
    static void changed() { changedAt = now(); }

    public static void save() {
        if (configFile != null) Options.save(configFile);
        changedAt = -1;
    }

    /** The PNG files the player put into the particles folder. */
    static List<String> images() {
        List<String> names = new ArrayList<String>();
        if (imageFolder == null) return names;
        imageFolder.mkdirs();
        String[] found = imageFolder.list();
        if (found != null) for (String name : found) if (name.toLowerCase(Locale.ROOT).endsWith(".png")) names.add(name);
        java.util.Collections.sort(names);
        return names;
    }

    static boolean imageReady() { return imageReady; }

    /** Makes sure the loaded custom image is the one the settings name. */
    static void refreshImage(Host host) {
        if (Options.customImage.equals(loadedImage) || imageFolder == null) return;
        loadedImage = Options.customImage;
        // Only the bare file name is used, so a setting can never point outside the particles folder.
        File file = new File(imageFolder, new File(Options.customImage).getName());
        imageReady = !Options.customImage.isEmpty() && file.isFile() && host.customImage(file);
    }

    static String imageFolderHint() { return "config/" + MOD_ID + "/particles"; }

    /** Loads the custom image when something on screen needs it, picking the first file when none is chosen yet. */
    private static void syncImage(Host host) {
        boolean wanted = trail.on() && style.i() == STYLE_SPRITES && stampSprite.i() == CUSTOM_SPRITE
            || particles.on() && pSprite.i() == CUSTOM_SPRITE || clickFx.on() && burstSprite.i() == CUSTOM_SPRITE;
        if (!wanted) return;
        if (Options.customImage.isEmpty()) {
            List<String> names = images();
            if (!names.isEmpty()) Options.customImage = names.get(0);
        }
        refreshImage(host);
    }

    /**
     * Once per frame, after the open screen has drawn itself. Positions are in GUI pixels.
     *
     * @param systemX,systemY where the mouse handler says the cursor is
     * @param gameX,gameY     where the game told the screen the cursor is; a controller mod may move this one only
     * @param buttons         bit 0 left, bit 1 right, bit 2 middle
     */
    public static void frame(Host host, int width, int height, double guiScale, double systemX, double systemY, int gameX, int gameY, int buttons,
                             int screenKind, String screenClass, boolean focused) {
        load(host);
        double now = now();
        if (changedAt >= 0 && now - changedAt > 1.5) save();
        hotkeys(host, screenKind);

        frameMs += ((float) Math.min(250, (now - lastFrame) * 1000) - frameMs) * 0.1f;
        lastFrame = now;
        if (adaptive.on()) strain = Fx.clamp01(strain + (frameMs > 1000f / adaptiveFps.i() ? 0.04f : -0.01f));
        else strain = 0;

        boolean visible = enabled.on() && (focused || !pauseUnfocused.on())
            && !(recordings.i() == RECORDINGS_OFF && Recorders.running()) && (screenKind == SCREEN_SETTINGS
            || !SKIPPED_SCREENS.contains(screenClass) && (screenKind == SCREEN_TITLE ? showTitle : screenKind == SCREEN_CONTAINER ? showContainers
            : screenKind == SCREEN_CHAT ? showChat : screenKind == SCREEN_PAUSE ? showPause : showOther).on());
        if (!visible || recordings.i() != RECORDINGS_HIDDEN) hideOverlay();
        if (!visible) {
            if (shown) TRAILS.clear();
            shown = false;
            lastButtons = buttons;
            return;
        }
        shown = true;

        int source = cursorSource.i();
        boolean game = source == 2 || source == 0 && (Math.abs(systemX - gameX) > 2 || Math.abs(systemY - gameY) > 2);
        float x = (float) (game ? gameX : systemX), y = (float) (game ? gameY : systemY);
        TRAILS.unit = sizeUnit.i() == 1 ? (float) (1 / Math.max(1, guiScale)) : 1;
        TRAILS.scale = TRAILS.unit * scale.f();
        TRAILS.pixel = (float) (1 / Math.max(1, guiScale));
        TRAILS.master = opacity.pct();
        TRAILS.coarse = 1 + 2 * strain;
        x += offsetX.f() * TRAILS.scale;
        y += offsetY.f() * TRAILS.scale;

        syncImage(host);
        TRAILS.update(now, x, y, buttons != 0, width, height);
        for (int button = 0; button < 3; button++) {
            int bit = 1 << button;
            if ((buttons & bit) != (lastButtons & bit)) TRAILS.click(x, y, button, (buttons & bit) == 0);
        }
        lastButtons = buttons;

        PLAIN.clear();
        SHEET.clear();
        CUSTOM.clear();
        TRAILS.render(PLAIN, SHEET, CUSTOM);
        if (!imageReady) CUSTOM.clear();
        if (recordings.i() == RECORDINGS_HIDDEN) drawHidden(guiScale, width, height);
        else if (PLAIN.quads + SHEET.quads + CUSTOM.quads > 0) {
            // Asked to lie on top, because some loaders put parts of a screen, such as the title logo, on a later layer.
            host.layer(true);
            host.draw(PLAIN, SHEET, CUSTOM);
            host.layer(false);
        }
        if (stats.on()) {
            String line = String.format(Locale.ROOT, "%d points, %d curve, %d particles, %d quads, %.1f ms, detail %d%%", TRAILS.statPoints,
                TRAILS.statDense, TRAILS.particles.count, PLAIN.quads + SHEET.quads + CUSTOM.quads, frameMs, Math.round(100 / TRAILS.coarse));
            host.fill(2, 2, host.textWidth(line) + 6, 13, 0xA0000000);
            host.text(line, 4, 4, 0xFFFFFFFF, false);
        }
    }

    /** Draws the trail into the window that recordings leave out. Where that window cannot exist, nothing is drawn. */
    private static void drawHidden(double guiScale, int width, int height) {
        if (overlayImpossible) return;
        try {
            if (overlay != null && !overlay.valid()) {
                overlay.close();
                overlay = null;
            }
            if (overlay == null) overlay = Overlay.create();
            if (overlay == null) return;
            if (!sheetRasterized) {
                sheetRasterized = true;
                RASTER.sheet(Core.class.getResourceAsStream("/assets/manycursortrails/textures/sprites.png"));
            }
            RASTER.custom(imageReady ? new File(imageFolder, new File(Options.customImage).getName()) : null);
            if (RASTER.draw(PLAIN, SHEET, CUSTOM, (float) guiScale, (int) Math.round(width * guiScale), (int) Math.round(height * guiScale))) overlay.show(RASTER);
            else overlay.hide();
        } catch (Throwable unavailable) {
            // Not Windows, Windows before 10 version 2004, or a Minecraft without JNA (NoClassDefFoundError): the setting then draws nothing.
            overlayImpossible = true;
            overlay = null;
        }
    }

    private static void hideOverlay() {
        if (overlay != null) overlay.hide();
    }

    private static void hotkeys(Host host, int screenKind) {
        boolean settings = HOTKEY_NUMBERS[hotkeySettings.i()] != 0 && host.functionKey(HOTKEY_NUMBERS[hotkeySettings.i()]);
        boolean toggle = HOTKEY_NUMBERS[hotkeyToggle.i()] != 0 && host.functionKey(HOTKEY_NUMBERS[hotkeyToggle.i()]);
        if (settings && !settingsKeyDown && screenKind != SCREEN_SETTINGS) host.openSettings();
        if (toggle && !toggleKeyDown) {
            enabled.set(enabled.on() ? 0 : 1);
            changed();
        }
        settingsKeyDown = settings;
        toggleKeyDown = toggle;
    }
}
