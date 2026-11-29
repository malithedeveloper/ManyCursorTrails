package com.malidev.manycursortrails.core;

/** The built-in looks. Each one lists only what differs from the defaults. */
final class Presets {
    private static final String[][] PRESETS = {
        {"Custom"},
        {"Diamond"},
        {"Redstone", "style=Pixels", "pixel_size=3", "width_head=3", "lifetime=600", "color_mode=Gradient", "color_a=FFFF2A1A", "color_b=FF5A0A00",
            "particles=true", "p_sprite=Pixel", "p_per_distance=18", "p_size_start=3", "p_size_end=2", "p_speed=15", "p_gravity=60",
            "p_color_mode=Solid", "p_color_a=FFFF3B2A", "p_life=500"},
        {"Ender", "color_mode=Gradient", "color_a=FFD070FF", "color_b=FF3B0A6B", "width_head=7", "lifetime=600", "aura=true", "aura_size=6",
            "aura_opacity=35", "particles=true", "p_sprite=Rune", "p_color_mode=Fade", "p_color_a=FFE7B5FF", "p_color_b=FF7A2BD0", "p_gravity=-60",
            "p_speed=20", "p_per_distance=20", "p_size_start=8", "p_size_end=6", "p_life=900"},
        {"Blaze", "color_mode=Gradient", "color_a=FFFFE066", "color_b=FFFF4A00", "use_color_c=true", "color_c=FF7A1200", "width_head=9",
            "lifetime=380", "gravity=-120", "jitter=2", "jitter_scale=8", "jitter_speed=12", "particles=true", "p_sprite=Flame", "p_gravity=-140",
            "p_speed=25", "p_per_distance=12", "p_color_mode=Fade", "p_color_a=FFFFF2A0", "p_color_b=FFFF5A00", "p_life=600", "p_size_start=9",
            "p_size_end=3"},
        {"Emerald", "style=Dashes", "dash_length=10", "gap_length=6", "color_a=FF17DD62", "width_head=5", "width_tail=5", "lifetime=700",
            "outline=true", "outline_color=FF04350F"},
        {"Rainbow", "color_mode=Rainbow", "rainbow_spread=1.5", "rainbow_speed=0.5", "width_head=8", "lifetime=700"},
        {"Soul fire", "color_mode=Gradient", "color_a=FF9BFFF4", "color_b=FF0E6B78", "lifetime=700", "width_head=8", "gravity=-80", "wave=true",
            "wave_amplitude=3", "wave_length=30", "wave_speed=60", "particles=true", "p_sprite=Smoke", "p_gravity=-90", "p_color_mode=Fade",
            "p_color_a=FF7DFFF0", "p_color_b=FF134C55", "p_size_start=6", "p_size_end=10", "p_life=1000", "p_per_distance=22", "p_speed=10"},
        {"Slime", "style=Dots", "spacing=10", "width_head=7", "width_tail=2", "color_a=FF7BC850", "follow=Spring", "spring_stiffness=90",
            "spring_damping=0.35", "lifetime=800", "outline=true", "outline_color=FF2F5A1F"},
        {"Lapis", "strands=2", "strand_spacing=0", "wave=true", "wave_amplitude=7", "wave_length=44", "strand_phase=180", "color_mode=Gradient",
            "color_a=FF4C7DFF", "color_b=FF0F2A8A", "width_head=3", "width_tail=1", "lifetime=800"},
        {"Snow", "trail=false", "particles=true", "p_sprite=Snowflake", "p_emit=Both", "p_per_distance=16", "p_per_second=10", "p_idle_rate=4",
            "p_gravity=70", "p_speed=18", "p_drag=0.5", "p_turbulence=80", "p_life=1800", "p_size_start=7", "p_size_end=7", "p_color_mode=Solid",
            "p_rotation=Spin", "p_spin=60", "click_left=Burst", "burst_sprite=Snowflake"},
        {"Hearts", "style=Sprites", "stamp_sprite=Heart", "spacing=14", "width_head=9", "width_tail=5", "color_mode=Gradient", "color_a=FFFF5577",
            "color_b=FFFF99BB", "lifetime=900", "gravity=-40", "click_left=Ripple and burst", "burst_sprite=Heart", "burst_count=8"},
        {"Note block", "style=Sprites", "stamp_sprite=Note", "spacing=16", "width_head=9", "width_tail=7", "color_mode=Rainbow",
            "rainbow_spread=2", "rainbow_speed=0.2", "lifetime=1000", "gravity=-50"},
        {"Glow squid", "color_a=FF3FE0C5", "aura=true", "aura_size=10", "aura_opacity=45", "width_head=4", "lifetime=900", "pulse_amount=30",
            "pulse_speed=1.5", "particles=true", "p_sprite=Spark", "p_color_mode=Solid", "p_color_a=FF9BFFE9", "p_per_distance=26", "p_twinkle=60",
            "p_speed=12", "p_life=1100"},
        {"Copper", "style=Pixels", "pixel_size=2", "color_mode=Gradient", "color_a=FFE77C56", "color_b=FF4FAB90", "lifetime=1200", "width_head=6",
            "width_tail=6", "color_steps=5"},
    };

    private Presets() {}

    static String[] names() {
        String[] names = new String[PRESETS.length];
        for (int n = 0; n < names.length; n++) names[n] = PRESETS[n][0];
        return names;
    }

    /** Resets the look to its defaults and lays the preset over it. Custom (0) changes nothing. */
    static void apply(int index) {
        if (index <= 0 || index >= PRESETS.length) return;
        for (Opt opt : Options.ALL) if (Options.look(opt)) opt.reset();
        String[] pairs = PRESETS[index];
        for (int n = 1; n < pairs.length; n++) {
            int eq = pairs[n].indexOf('=');
            Opt opt = Options.byKey(pairs[n].substring(0, eq));
            if (opt == null) throw new IllegalStateException("preset " + pairs[0] + " names unknown setting " + pairs[n]);
            opt.decode(pairs[n].substring(eq + 1));
        }
    }

    static int count() { return PRESETS.length; }
}
