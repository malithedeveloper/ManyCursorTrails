package com.malidev.manycursortrails.core;

/**
 * The Minecraft items the settings screen shows as pictures. They are drawn from the game's own item textures, so a
 * resource pack changes them too, and they work on the title screen, where the newest versions cannot draw real items yet.
 */
public final class Icons {
    public static final int BOOK = 0, STRING = 1, FEATHER = 2, PAINTING = 3, WATER_BUCKET = 4, GUNPOWDER = 5, BLAZE_POWDER = 6, ARROW = 7,
        COMPARATOR = 8, LEAD = 9, DIAMOND = 10, REDSTONE = 11, ENDER_EYE = 12, BLAZE_ROD = 13, EMERALD = 14, NETHER_STAR = 15, GHAST_TEAR = 16,
        SLIME_BALL = 17, LAPIS = 18, SNOWBALL = 19, GOLDEN_APPLE = 20, NOTE_BLOCK = 21, INK = 22, COPPER = 23, COUNT = 24;
    /** One per settings page, in the order of the pages. */
    static final int[] PAGES = {BOOK, STRING, FEATHER, PAINTING, WATER_BUCKET, GUNPOWDER, BLAZE_POWDER, ARROW, COMPARATOR, LEAD};
    /** One per preset, starting with the first real one. */
    static final int[] PRESETS = {DIAMOND, REDSTONE, ENDER_EYE, BLAZE_ROD, EMERALD, NETHER_STAR, GHAST_TEAR, SLIME_BALL, LAPIS, SNOWBALL,
        GOLDEN_APPLE, NOTE_BLOCK, INK, COPPER};

    /** Texture names since the 1.13 renaming, and the ones before it. */
    private static final String[] MODERN = {"item/book", "item/string", "item/feather", "item/painting", "item/water_bucket", "item/gunpowder",
        "item/blaze_powder", "item/arrow", "item/comparator", "item/lead", "item/diamond", "item/redstone", "item/ender_eye", "item/blaze_rod",
        "item/emerald", "item/nether_star", "item/ghast_tear", "item/slime_ball", "item/lapis_lazuli", "item/snowball", "item/golden_apple",
        "block/note_block", "item/glow_ink_sac", "item/copper_ingot"};
    private static final String[] LEGACY = {"items/book_normal", "items/string", "items/feather", "items/painting", "items/bucket_water",
        "items/gunpowder", "items/blaze_powder", "items/arrow", "items/comparator", "items/lead", "items/diamond", "items/redstone_dust",
        "items/ender_eye", "items/blaze_rod", "items/emerald", "items/nether_star", "items/ghast_tear", "items/slimeball", "items/dye_powder_blue",
        "items/snowball", "items/apple_golden", "blocks/noteblock", "items/dye_powder_black", "items/brick"};

    private Icons() {}

    /**
     * The path of an icon's picture below "textures/", without ".png".
     *
     * @param era 0 for Minecraft before 1.13, 1 for 1.13 to 1.16, 2 for 1.17 and later (glow ink and copper exist)
     */
    public static String texture(int icon, int era) {
        if (era == 0) return LEGACY[icon];
        if (era == 1 && icon == INK) return "item/ink_sac";
        if (era == 1 && icon == COPPER) return "item/brick";
        return MODERN[icon];
    }
}
