package com.malidev.manycursortrails.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The settings screen, drawn with the host's few primitives so it is the same code on every Minecraft version. It is
 * rebuilt from the settings every frame: nothing here remembers a widget, only what is pressed, focused and scrolled.
 *
 * It borrows the game's own look: stone buttons, inventory slots with item pictures for pages and presets, and the
 * tooltip box. Color carries state only: green and red for on and off, yellow for a value that is not the default,
 * gold for headings.
 */
public final class SettingsUi {
    public enum Key { NEXT, PREVIOUS, LEFT, RIGHT, ACTIVATE }

    private static final int ROW = 22, CONTROL = 20, SLOT = 18, PITCH = 20, HEADING = 16, HELP = 14;
    private static final int WHITE = 0xFFFFFFFF, GRAY = 0xFFA0A0A0, GOLD = 0xFFFFAA00, YELLOW = 0xFFFFFF55, GREEN = 0xFF55FF55, RED = 0xFFFF5555,
        PANEL = 0xC0101010;
    /** The sixteen dye colors, as swatches in the color editor. */
    private static final int[] DYES = {0xFFF9FFFE, 0xFF9D9D97, 0xFF474F52, 0xFF1D1D21, 0xFF835432, 0xFFB02E26, 0xFFF9801D, 0xFFFED83D,
        0xFF80C71F, 0xFF5E7C16, 0xFF169C9C, 0xFF3AB3DA, 0xFF3C44AA, 0xFF8932B8, 0xFFC74EBD, 0xFFF38BAA};
    private static final Object SCROLLBAR = new Object();
    private static final String[] HSV_NAMES = {"Hue", "Saturation", "Brightness"};

    private Host host;
    private int width, height, mouseX, mouseY, page, focus = -1, controls, lastControls;
    private float scroll;
    private boolean pressed, rightPressed, held, shift;
    private double wheel;
    private Key key;
    /** The slider being dragged, and the color whose editor is open. */
    private Object dragging;
    private Opt editing;
    private final float[] hsv = new float[3];
    private String parentScreen, status = "";
    private double statusUntil;
    private int clipTop, clipBottom, focusTop = -1;
    private List<String> images = new ArrayList<String>(), looks = new ArrayList<String>();
    /** The saved look the looks row shows. */
    private int lookIndex;
    /** The saved look a first click on Delete marked, and until when a second click deletes it. */
    private String doomed;
    private double doomedUntil;
    /** Sprite pictures of this frame; they are drawn in one go while the list still clips. */
    private final Batch none = new Batch(), sheetIcons = new Batch(), customIcons = new Batch();

    // The tooltip: what the mouse rests on, since when, and what to say about it.
    private Object hovered, lastHovered;
    private double hoveredSince;
    private float tipDelay;
    private String tipTitle, tipBody, tipFoot;

    /** The settings screen opened on top of a screen with this class name, or null. */
    public void opened(String parentScreenClass) {
        parentScreen = parentScreenClass;
        images = Core.images();
        looks = Core.looks();
        editing = null;
        dragging = null;
        focus = -1;
        pressed = rightPressed = held = false;
    }

    public void closed() { Core.save(); }

    public void mouseDown(int x, int y, int button) {
        mouseX = x;
        mouseY = y;
        if (button == 0) pressed = held = true;
        else if (button == 1) rightPressed = true;
        focus = -1;
    }

    public void mouseUp(int button) {
        if (button == 0) {
            held = false;
            dragging = null;
        }
    }

    public void scroll(double amount) { wheel += amount; }

    public void key(Key pressedKey, boolean withShift) {
        key = pressedKey;
        shift = withShift;
    }

    public void frame(Host gameHost, int screenWidth, int screenHeight, int x, int y) {
        host = gameHost;
        width = screenWidth;
        height = screenHeight;
        mouseX = x;
        mouseY = y;
        hovered = null;
        controls = 0;
        if (key == Key.NEXT || key == Key.PREVIOUS) {
            focus = lastControls == 0 ? -1 : Math.floorMod(focus + (key == Key.NEXT ? 1 : focus < 0 ? 0 : -1), lastControls);
            key = null;
        }
        Core.refreshImage(host);

        boolean advanced = Options.advancedMode;
        int margin = 8, top = 28, bottom = height - 32;
        clipTop = 0;
        clipBottom = height;
        host.text(Core.NAME, margin, 10, WHITE, true);
        if (button(advanced ? "Mode: Advanced" : "Mode: Basic", WHITE, width - margin - 100, 4, 100, CONTROL, true, "mode", "Mode",
            "Basic lists the settings most people change. Advanced has every setting, sorted into pages.", null)) {
            Options.advancedMode = !advanced;
            scroll = 0;
            editing = null;
            Core.changed();
        }

        int listLeft, listRight;
        if (advanced) {
            boolean named = width >= 420;
            int tabWidth = named ? 108 : 22;
            tabs(margin, top, tabWidth, bottom - top, named);
            listLeft = margin + tabWidth + 4;
            listRight = width - margin;
        } else {
            int listWidth = Math.min(width - margin * 2, 400);
            listLeft = (width - listWidth) / 2;
            listRight = listLeft + listWidth;
        }
        list(advanced ? Options.PAGES.get(page) : null, listLeft, top, listRight, bottom);
        clipTop = 0;
        clipBottom = height;
        footer(margin, advanced);

        double now = Core.now();
        if (now < statusUntil) {
            int wide = host.textWidth(status) + 12, left = (width - wide) / 2;
            host.fill(left, bottom - 18, left + wide, bottom - 3, 0xF0000000);
            host.text(status, left + 6, bottom - 14, WHITE, false);
        }
        tooltip(now);

        lastControls = controls;
        pressed = rightPressed = false;
        wheel = 0;
        key = null;
    }

    private void tabs(int x, int y, int wide, int high, boolean named) {
        host.fill(x, y, x + wide, y + high, PANEL);
        int rows = Options.PAGES.size(), rowHeight = Math.max(16, Math.min(22, high / rows));
        for (int n = 0; n < rows; n++) {
            int ty = y + Math.max(0, high - rows * rowHeight) / 2 + n * rowHeight, slotY = ty + (rowHeight - SLOT) / 2;
            boolean inside = over(x, ty, wide, rowHeight), focused = controls++ == focus;
            if (rowHeight >= SLOT) slot(x + 2, slotY, n == page, inside, false);
            host.item(Icons.PAGES[n], x + 3, slotY + 1);
            String name = Options.PAGES.get(n);
            if (named) host.text(name, x + 26, ty + (rowHeight - 8) / 2, n == page ? YELLOW : inside ? WHITE : GRAY, false);
            if (focused) outline(x, ty, x + wide, ty + rowHeight, WHITE);
            if ((inside || focused) && !named) hover(name, 0.2f, name, null, null);
            if (inside && pressed || focused && key == Key.ACTIVATE) {
                page = n;
                scroll = 0;
                editing = null;
                host.clickSound();
            }
        }
    }

    private void list(String pageName, int left, int top, int right, int bottom) {
        host.fill(left, top, right, bottom, PANEL);
        clipTop = top;
        clipBottom = bottom;
        int controlWidth = Math.max(86, Math.min(150, (right - left) * 21 / 50)), controlX = right - controlWidth - HELP - 12, labelX = left + 6;
        int labelWidth = controlX - labelX - 4, columns = Math.max(1, (right - left - 16) / PITCH);

        int total = 0;
        String heading = "";
        for (Opt opt : Options.ALL) {
            if (!listed(opt, pageName)) continue;
            if (pageName != null && !opt.section.equals(heading)) {
                heading = opt.section;
                total += HEADING;
            }
            total += rowsHeight(opt, columns);
        }
        if ("Compatibility".equals(pageName) && parentScreen != null) total += ROW;
        int view = bottom - top - 4, overflow = Math.max(0, total - view);
        if (over(left, top, right - left, bottom - top)) scroll -= (float) wheel * ROW * 2;
        if (overflow > 0) {
            int track = bottom - top, thumb = Math.max(12, track * view / total);
            if (pressed && over(right - 6, top, 6, track)) dragging = SCROLLBAR;
            if (dragging == SCROLLBAR) scroll = (mouseY - top - thumb * 0.5f) / Math.max(1, track - thumb) * overflow;
        }
        scroll = Math.max(0, Math.min(overflow, scroll));

        host.clip(left, top, right, bottom);
        sheetIcons.clear();
        customIcons.clear();
        int y = top + 2 - Math.round(scroll);
        focusTop = -1;
        heading = "";
        for (Opt opt : Options.ALL) {
            if (!listed(opt, pageName)) continue;
            if (pageName != null && !opt.section.equals(heading)) {
                heading = opt.section;
                host.text(heading, labelX, y + 6, GOLD, false);
                host.fill(labelX + host.textWidth(heading) + 4, y + 10, right - 10, y + 11, 0x60FFAA00);
                y += HEADING;
            }
            row(opt, labelX, labelWidth, controlX, controlWidth, y);
            y += ROW;
            if (opt == Options.preset) y = savedLooks(labelX, labelWidth, controlX, controlWidth, presetGallery(labelX, y, columns));
            if (spritePicker(opt)) y = spriteGallery(opt, labelX, y, columns);
            if (opt == editing) y = colorEditor(opt, labelX, labelWidth, controlX, controlWidth, y);
            if (picksImage(opt)) {
                imageRow(labelX, labelWidth, controlX, controlWidth, y);
                y += ROW;
            }
        }
        if ("Compatibility".equals(pageName) && parentScreen != null) skipRow(labelX, labelWidth, controlX, controlWidth, y);
        if (sheetIcons.quads + customIcons.quads > 0) host.draw(none, sheetIcons, customIcons);
        host.unclip();

        if (overflow > 0) {
            int track = bottom - top, thumb = Math.max(12, track * view / total), thumbY = top + Math.round((track - thumb) * scroll / overflow);
            host.fill(right - 5, top, right - 1, bottom, 0xFF000000);
            host.fill(right - 5, thumbY, right - 1, thumbY + thumb, 0xFF808080);
            host.fill(right - 5, thumbY, right - 2, thumbY + thumb - 1, 0xFFC0C0C0);
        }
        // Keeps the row the keyboard is on inside the view.
        if (focusTop != -1) {
            if (focusTop < top + 2) scroll -= top + 2 - focusTop;
            else if (focusTop + ROW > bottom) scroll += focusTop + ROW - bottom;
        }
    }

    private static boolean listed(Opt opt, String pageName) {
        return (pageName == null ? opt.basic : opt.page.equals(pageName)) && opt.visible();
    }

    private static boolean spritePicker(Opt opt) {
        return opt == Options.pSprite || opt == Options.stampSprite || opt == Options.burstSprite;
    }

    /** A sprite choice that is set to Custom image; the row choosing the file follows it. */
    private static boolean picksImage(Opt opt) { return spritePicker(opt) && opt.i() == Options.CUSTOM_SPRITE; }

    private int rowsHeight(Opt opt, int columns) {
        int high = ROW;
        if (opt == Options.preset) high += galleryHeight(Icons.PRESETS.length, columns) + ROW + (looks.isEmpty() ? 0 : ROW);
        if (spritePicker(opt)) high += galleryHeight(Options.SPRITES.length, columns);
        if (opt == editing) high += ROW * 5;
        if (picksImage(opt)) high += ROW;
        return high;
    }

    private static int galleryHeight(int slots, int columns) { return (slots + columns - 1) / columns * PITCH + 2; }

    private void row(Opt opt, int labelX, int labelWidth, int x, int wide, int y) {
        host.text(fit(opt.label, labelWidth), labelX, y + 6, opt.isDefault() ? WHITE : YELLOW, false);
        String foot = "Default: " + opt.defaultText();
        switch (opt.kind) {
            case BOOL:
                if (button(opt.text(), opt.on() ? GREEN : RED, x, y, wide, CONTROL, true, opt, opt.label, opt.tip, foot)) change(opt, opt.on() ? 0 : 1);
                break;
            case ENUM: {
                boolean back = rightPressed && over(x, y, wide, CONTROL);
                if (button(opt.text(), WHITE, x, y, wide, CONTROL, true, opt, opt.label, opt.tip, foot + ". Right-click steps back.") || back) {
                    change(opt, Math.floorMod(opt.i() + (back ? -1 : 1), opt.choices.length));
                    if (back) host.clickSound();
                } else if (steered(-1)) change(opt, Math.floorMod(opt.i() - 1, opt.choices.length));
                else if (steered(1)) change(opt, Math.floorMod(opt.i() + 1, opt.choices.length));
                break;
            }
            case COLOR: {
                boolean open = button("", WHITE, x, y, wide, CONTROL, true, opt, opt.label, opt.tip, foot + ". Click to edit.");
                host.fill(x + 4, y + 4, x + 20, y + 16, 0xFF000000);
                host.fill(x + 5, y + 5, x + 19, y + 15, opt.i() | 0xFF000000);
                host.text(opt.text(), x + 26, y + 6, WHITE, true);
                if (open) {
                    editing = editing == opt ? null : opt;
                    if (editing != null) Fx.toHsv(opt.i(), hsv);
                }
                break;
            }
            default: {
                float span = (float) (opt.max - opt.min), at = (float) ((opt.get() - opt.min) / span);
                if (rightPressed && over(x, y, wide, CONTROL)) {
                    change(opt, opt.def);
                    host.clickSound();
                }
                float moved = slider(opt, opt.text(), x, y, wide, at, (float) (opt.step / span) * (shift ? 10 : 1), -1, opt.label, opt.tip, foot + ". Right-click resets.");
                if (moved != at) change(opt, opt.min + moved * span);
            }
        }
        help(opt, x + wide + 2, y, foot);
    }

    /** The small question mark at the end of a row. Resting the mouse on it explains the setting. */
    private void help(Opt opt, int x, int y, String foot) {
        boolean inside = over(x, y, HELP, CONTROL);
        host.button(x, y, HELP, CONTROL, inside ? Host.HOVERED : Host.NORMAL);
        host.text("?", x + (HELP - host.textWidth("?")) / 2 + 1, y + 6, inside ? YELLOW : GRAY, true);
        if (inside) hover(opt.key, 0.15f, opt.label, opt.tip, foot);
    }

    /** The presets as a row of inventory slots, each with the item it is named after. */
    private int presetGallery(int left, int y, int columns) {
        String[] names = Options.preset.choices;
        for (int n = 0; n < Icons.PRESETS.length; n++) {
            int sx = left + n % columns * PITCH, sy = y + n / columns * PITCH;
            boolean inside = over(sx, sy, SLOT, SLOT), focused = controls++ == focus;
            slot(sx, sy, Options.preset.i() == n + 1, inside, false);
            host.item(Icons.PRESETS[n], sx + 1, sy + 1);
            if (focused) {
                outline(sx, sy, sx + SLOT, sy + SLOT, WHITE);
                focusTop = sy;
            }
            if (inside || focused) hover(names[n + 1], 0.1f, names[n + 1], null, null);
            if (inside && pressed || focused && key == Key.ACTIVATE) {
                change(Options.preset, n + 1);
                host.clickSound();
            }
        }
        return y + galleryHeight(Icons.PRESETS.length, columns);
    }

    /** The looks the player saved to files: a button to save the current one, then one row to pick a file and apply or delete it. */
    private int savedLooks(int labelX, int labelWidth, int x, int wide, int y) {
        String folder = Core.lookFolderHint();
        int full = wide + HELP + 2;
        host.text(fit("My looks", labelWidth), labelX, y + 6, WHITE, false);
        if (button("Save current look", WHITE, x, y, full, CONTROL, true, "save look", "Save current look",
            "Writes the look as it is now into a new text file in " + folder + " inside the game folder. Rename the file to name the look. Send the file to share it.", null)) {
            String name = Core.saveLook();
            looks = Core.looks();
            if (name != null) lookIndex = Math.max(0, looks.indexOf(name));
            say(name == null ? "The look could not be written to " + folder + "." : "Saved as " + name + " in " + folder + ".");
        }
        if (looks.isEmpty()) return y + ROW;
        y += ROW;
        lookIndex = Math.floorMod(lookIndex, looks.size());
        String name = looks.get(lookIndex);
        int action = Math.max(44, full / 4), pick = full - action * 2 - 4;
        host.text(fit("Saved (" + looks.size() + ")", labelWidth), labelX, y + 6, WHITE, false);
        boolean back = rightPressed && over(x, y, pick, CONTROL);
        if (button(fit(name, pick - 8), WHITE, x, y, pick, CONTROL, true, "look pick", name,
            "The saved look the two buttons next to it act on. Click for the next one, right-click for the one before.",
            folder + "/" + name + ".txt") || back || steered(1) || steered(-1)) {
            lookIndex = Math.floorMod(lookIndex + (back || steered(-1) ? -1 : 1), looks.size());
            if (back) host.clickSound();
        }
        if (button("Apply", GREEN, x + pick + 2, y, action, CONTROL, true, "look apply", "Apply", "Makes " + name + " the current look.", null)) {
            say(Core.loadLook(name) ? name + " applied." : name + " could not be read as a look.");
            editing = null;
            Core.changed();
        }
        boolean sure = name.equals(doomed) && Core.now() < doomedUntil;
        if (button(sure ? "Sure?" : "Delete", RED, x + pick + action + 4, y, action, CONTROL, true, "look delete", "Delete",
            "Deletes the file " + folder + "/" + name + ".txt. Click twice: the first click asks, the second deletes.", null)) {
            if (sure) {
                say(Core.deleteLook(name) ? name + " deleted." : name + " could not be deleted.");
                looks = Core.looks();
                doomed = null;
            } else {
                doomed = name;
                doomedUntil = Core.now() + 3;
                say("Click Delete again to delete " + name + ".");
            }
        }
        return y + ROW;
    }

    /** The particle pictures as slots; the last one is the player's own image. */
    private int spriteGallery(Opt opt, int left, int y, int columns) {
        for (int n = 0; n < Options.SPRITES.length; n++) {
            int sx = left + n % columns * PITCH, sy = y + n / columns * PITCH;
            boolean inside = over(sx, sy, SLOT, SLOT), focused = controls++ == focus;
            slot(sx, sy, opt.i() == n, inside, true);
            if (sy + SLOT > clipTop && sy < clipBottom) {
                if (n != Options.CUSTOM_SPRITE || Core.imageReady()) Particles.stamp(n, sheetIcons, customIcons, sx + 9, sy + 9, 7, 0, WHITE);
                else host.text("+", sx + 6, sy + 5, GRAY, false);
            }
            if (focused) {
                outline(sx, sy, sx + SLOT, sy + SLOT, WHITE);
                focusTop = sy;
            }
            if (inside || focused) hover(Options.SPRITES[n], 0.1f, Options.SPRITES[n], null, null);
            if (inside && pressed || focused && key == Key.ACTIVATE) {
                change(opt, n);
                host.clickSound();
            }
        }
        return y + galleryHeight(Options.SPRITES.length, columns);
    }

    /** Hue, saturation and brightness sliders, the dye colors and hex copy and paste, right below the color's row. */
    private int colorEditor(Opt opt, int labelX, int labelWidth, int x, int wide, int y) {
        boolean moved = false;
        for (int n = 0; n < 3; n++) {
            String value = n == 0 ? Math.round(hsv[0] * 360) + " deg" : Math.round(hsv[n] * 100) + " %";
            host.text(fit("  " + HSV_NAMES[n] + ": " + value, labelWidth), labelX, y + 6, GRAY, false);
            float at = slider(HSV_NAMES[n], "", x, y, wide + HELP + 2, hsv[n], n == 0 ? 1 / 360f : 0.01f, n, HSV_NAMES[n], null, null);
            if (at != hsv[n]) {
                hsv[n] = at;
                moved = true;
            }
            y += ROW;
        }
        if (moved) change(opt, Fx.hsv(Math.min(hsv[0], 0.9999f), hsv[1], hsv[2]) & 0xFFFFFF | opt.i() & 0xFF000000);

        host.text("  Dye colors", labelX, y + 6, GRAY, false);
        int cell = (wide + HELP + 2) / 16;
        for (int n = 0; n < 16; n++) {
            int sx = x + n * cell;
            host.fill(sx, y + 3, sx + cell, y + 17, 0xFF000000);
            host.fill(sx + 1, y + 4, sx + cell - 1, y + 16, DYES[n]);
            boolean focused = controls++ == focus;
            if (focused) {
                outline(sx, y + 3, sx + cell, y + 17, WHITE);
                focusTop = y;
            }
            if (over(sx, y + 3, cell, 14) && pressed || focused && key == Key.ACTIVATE) {
                change(opt, DYES[n] & 0xFFFFFF | opt.i() & 0xFF000000);
                Fx.toHsv(opt.i(), hsv);
                host.clickSound();
            }
        }
        y += ROW;

        host.text("  Hex code", labelX, y + 6, GRAY, false);
        int half = (wide + HELP) / 2;
        if (button("Copy", WHITE, x, y, half, CONTROL, true, "copy hex", "Copy", "Copies this color to the clipboard as a hex code.", null)) {
            host.clipboard(opt.text());
            say("Color copied.");
        }
        if (button("Paste", WHITE, x + half + 2, y, wide + HELP - half, CONTROL, true, "paste hex", "Paste", "Takes a hex code such as #55FFFF from the clipboard.", null)) {
            String text = host.clipboard();
            try {
                String digits = text == null ? "" : text.trim().replace("#", "");
                if (digits.length() != 6) throw new NumberFormatException();
                change(opt, Integer.parseInt(digits, 16) | opt.i() & 0xFF000000);
                Fx.toHsv(opt.i(), hsv);
                say("Color pasted.");
            } catch (NumberFormatException noColor) {
                say("The clipboard holds no hex color such as #55FFFF.");
            }
        }
        return y + ROW;
    }

    private void imageRow(int labelX, int labelWidth, int x, int wide, int y) {
        String body = "PNG files in " + Core.imageFolderHint() + " inside the game folder. Click to use the next one.";
        host.text(fit("  Image file", labelWidth), labelX, y + 6, GRAY, false);
        if (images.isEmpty()) {
            button("No PNG found", GRAY, x, y, wide + HELP + 2, CONTROL, false, "image", "Image file", body, null);
            if (over(x, y, wide + HELP + 2, CONTROL) && pressed) images = Core.images();
            return;
        }
        if (button(fit(Options.customImage.isEmpty() ? images.get(0) : Options.customImage, wide + HELP - 6), WHITE, x, y, wide + HELP + 2, CONTROL, true, "image", "Image file", body, null)) {
            images = Core.images();
            if (!images.isEmpty()) Options.customImage = images.get((images.indexOf(Options.customImage) + 1) % images.size());
            Core.changed();
        }
    }

    private void skipRow(int labelX, int labelWidth, int x, int wide, int y) {
        boolean skipped = Options.SKIPPED_SCREENS.contains(parentScreen);
        host.text(fit("Hide on previous screen", labelWidth), labelX, y + 6, skipped ? YELLOW : WHITE, false);
        if (button(skipped ? "ON" : "OFF", skipped ? GREEN : RED, x, y, wide + HELP + 2, CONTROL, true, "skip", "Hide on previous screen",
            "Keeps the trail off the screen this one was opened from: " + parentScreen, "Default: OFF")) {
            if (skipped) Options.SKIPPED_SCREENS.remove(parentScreen);
            else Options.SKIPPED_SCREENS.add(parentScreen);
            Core.changed();
        }
    }

    private void footer(int margin, boolean advanced) {
        int gap = 4, each = Math.min(100, (width - margin * 2 - gap * 3) / 4), x = (width - each * 4 - gap * 3) / 2, y = height - 26;
        if (button(advanced ? "Reset page" : "Reset", WHITE, x, y, each, CONTROL, true, "reset", advanced ? "Reset page" : "Reset",
            advanced ? "Puts every setting of this page back to its default." : "Puts every setting listed here back to its default.", null)) {
            String pageName = advanced ? Options.PAGES.get(page) : null;
            for (Opt opt : Options.ALL) if (pageName == null ? opt.basic : opt.page.equals(pageName)) Options.change(opt, opt.def);
            Options.applyQuality();
            editing = null;
            Core.changed();
            say(advanced ? pageName + " page reset." : "Basic settings reset.");
        }
        if (button("Copy look", WHITE, x + (each + gap), y, each, CONTROL, true, "copy", "Copy look",
            "Copies the whole look to the clipboard as one line of text, to share or keep.", null)) {
            host.clipboard(Options.export());
            say("Look copied to the clipboard.");
        }
        if (button("Paste look", WHITE, x + (each + gap) * 2, y, each, CONTROL, true, "paste", "Paste look", "Applies a look that Copy look put on the clipboard.", null)) {
            if (Options.importText(host.clipboard())) {
                Core.changed();
                editing = null;
                say("Look applied.");
            } else say("The clipboard holds no Many Cursor Trails look.");
        }
        if (button("Done", WHITE, x + (each + gap) * 3, y, each, CONTROL, true, "done", "Done", "Saves and closes.", null)) host.closeSettings();
    }

    private void change(Opt opt, double value) {
        Options.change(opt, value);
        Core.changed();
    }

    private void say(String message) {
        status = message;
        statusUntil = Core.now() + 2.5;
    }

    private boolean over(int x, int y, int wide, int high) {
        return mouseX >= x && mouseX < x + wide && mouseY >= y && mouseY < y + high && mouseY >= clipTop && mouseY < clipBottom;
    }

    /** Left or right arrow on the control that was drawn last. */
    private boolean steered(int direction) {
        return controls - 1 == focus && key == (direction < 0 ? Key.LEFT : Key.RIGHT);
    }

    /** Notes what the mouse or the keyboard rests on. Its text appears once it has rested there for {@code delay} seconds. */
    private void hover(Object id, float delay, String title, String body, String foot) {
        hovered = id;
        tipDelay = delay;
        tipTitle = title;
        tipBody = body;
        tipFoot = foot;
    }

    private boolean button(String text, int color, int x, int y, int wide, int high, boolean enabled, Object id, String title, String body, String foot) {
        boolean inside = over(x, y, wide, high), focused = controls++ == focus;
        host.button(x, y, wide, high, !enabled ? Host.DISABLED : inside || focused ? Host.HOVERED : Host.NORMAL);
        if (focused) {
            outline(x, y, x + wide, y + high, WHITE);
            focusTop = y;
        }
        if (!text.isEmpty()) host.text(text, x + (wide - host.textWidth(text)) / 2, y + (high - 8) / 2, enabled ? color : GRAY, true);
        if (inside || focused) hover(id, 0.6f, title, body, foot);
        boolean clicked = enabled && (inside && pressed || focused && key == Key.ACTIVATE);
        if (clicked) host.clickSound();
        return clicked;
    }

    /**
     * A slider from 0 to 1. Returns where it stands after this frame's mouse and keys. With {@code ramp} 0, 1 or 2 its
     * track shows the hues, saturations or brightnesses it chooses between.
     */
    private float slider(Object id, String text, int x, int y, int wide, float value, float step, int ramp, String title, String body, String foot) {
        boolean inside = over(x, y, wide, CONTROL), focused = controls++ == focus;
        if (inside && pressed) {
            dragging = id;
            host.clickSound();
        }
        if (dragging == id) value = Fx.clamp01((mouseX - x - 4) / (float) (wide - 8));
        if (focused) {
            if (key == Key.LEFT) value = Fx.clamp01(value - step);
            else if (key == Key.RIGHT) value = Fx.clamp01(value + step);
            focusTop = y;
        }
        host.button(x, y, wide, CONTROL, Host.SLIDER_TRACK);
        if (ramp >= 0) {
            int bands = 24, inner = wide - 2;
            for (int n = 0; n < bands; n++) {
                float f = (n + 0.5f) / bands;
                int color = ramp == 0 ? Fx.hsv(f * 0.9999f, 1, 1) : ramp == 1 ? Fx.hsv(hsv[0], f, hsv[2]) : Fx.hsv(hsv[0], hsv[1], f);
                host.fill(x + 1 + inner * n / bands, y + 1, x + 1 + inner * (n + 1) / bands, y + CONTROL - 1, color);
            }
        }
        host.button(x + Math.round(value * (wide - 8)), y, 8, CONTROL, inside || focused || dragging == id ? Host.SLIDER_HANDLE_HOVERED : Host.SLIDER_HANDLE);
        if (focused) outline(x, y, x + wide, y + CONTROL, WHITE);
        if (!text.isEmpty()) host.text(text, x + (wide - host.textWidth(text)) / 2, y + 6, WHITE, true);
        if ((inside || focused) && dragging == null && body != null) hover(id, 0.6f, title, body, foot);
        return value;
    }

    /** An inventory slot. Sprite slots are dark inside, because the sprites are white. */
    private void slot(int x, int y, boolean selected, boolean inside, boolean dark) {
        host.fill(x, y, x + SLOT, y + SLOT, dark ? 0xFF2B2B2B : 0xFF8B8B8B);
        host.fill(x, y, x + SLOT - 1, y + 1, dark ? 0xFF101010 : 0xFF373737);
        host.fill(x, y, x + 1, y + SLOT - 1, dark ? 0xFF101010 : 0xFF373737);
        host.fill(x + 1, y + SLOT - 1, x + SLOT, y + SLOT, dark ? 0xFF555555 : 0xFFFFFFFF);
        host.fill(x + SLOT - 1, y + 1, x + SLOT, y + SLOT, dark ? 0xFF555555 : 0xFFFFFFFF);
        if (inside) host.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0x50FFFFFF);
        if (selected) outline(x, y, x + SLOT, y + SLOT, YELLOW);
    }

    private void outline(int x0, int y0, int x1, int y1, int color) {
        host.fill(x0 - 1, y0 - 1, x1 + 1, y0, color);
        host.fill(x0 - 1, y1, x1 + 1, y1 + 1, color);
        host.fill(x0 - 1, y0, x0, y1, color);
        host.fill(x1, y0, x1 + 1, y1, color);
    }

    /** The game's tooltip box next to the mouse, once it has rested on something long enough. */
    private void tooltip(double now) {
        if (hovered == null || !hovered.equals(lastHovered)) {
            lastHovered = hovered;
            hoveredSince = now;
            return;
        }
        if (now - hoveredSince < tipDelay || held) return;
        int widest = Math.min(210, width - 24);
        List<String> lines = tipBody == null ? new ArrayList<String>() : wrap(tipBody, widest);
        int wide = host.textWidth(tipTitle);
        for (String line : lines) wide = Math.max(wide, host.textWidth(line));
        if (tipFoot != null) wide = Math.max(wide, Math.min(widest, host.textWidth(tipFoot)));
        int high = 8 + lines.size() * 10 + (lines.isEmpty() ? 0 : 3) + (tipFoot == null ? 0 : 12);
        int x = Math.max(6, Math.min(width - wide - 6, mouseX + 12)), y = Math.max(6, Math.min(height - high - 6, mouseY - 12));

        host.layer(true);
        int dark = 0xF0100010, bright = 0xFF5000FF, dim = 0xFF28007F;
        host.fill(x - 3, y - 4, x + wide + 3, y - 3, dark);
        host.fill(x - 3, y + high + 3, x + wide + 3, y + high + 4, dark);
        host.fill(x - 4, y - 3, x + wide + 4, y + high + 3, dark);
        host.fill(x - 3, y - 3, x + wide + 3, y - 2, bright);
        host.fill(x - 3, y + high + 2, x + wide + 3, y + high + 3, dim);
        int steps = 6;
        for (int n = 0; n < steps; n++) {
            int y0 = y - 2 + (high + 4) * n / steps, y1 = y - 2 + (high + 4) * (n + 1) / steps, color = Fx.mix(bright, dim, (n + 0.5f) / steps);
            host.fill(x - 3, y0, x - 2, y1, color);
            host.fill(x + wide + 2, y0, x + wide + 3, y1, color);
        }
        host.text(tipTitle, x, y, YELLOW, true);
        int line = y + 11;
        for (String text : lines) {
            host.text(text, x, line, WHITE, true);
            line += 10;
        }
        if (tipFoot != null) host.text(fit(tipFoot, widest), x, line + (lines.isEmpty() ? 0 : 3), GRAY, true);
        host.layer(false);
    }

    /** The text, shortened with dots when it is wider than {@code wide}. */
    private String fit(String text, int wide) {
        if (host.textWidth(text) <= wide) return text;
        while (text.length() > 1 && host.textWidth(text + "...") > wide) text = text.substring(0, text.length() - 1);
        return text + "...";
    }

    private List<String> wrap(String text, int wide) {
        List<String> lines = new ArrayList<String>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() > 0 && host.textWidth(line + " " + word) > wide) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }
}
