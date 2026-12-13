package com.malidev.manycursortrails.core;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Every setting of the mod, in the order the settings screen lists them. */
public final class Options {
    public static final List<Opt> ALL = new ArrayList<Opt>();
    public static final List<String> PAGES = new ArrayList<String>();
    private static final Map<String, Opt> BY_KEY = new LinkedHashMap<String, Opt>();
    /** Screens the trail stays off, by class name. */
    public static final TreeSet<String> SKIPPED_SCREENS = new TreeSet<String>();
    /** Program names, lower case without ".exe", that count as recording besides the ones the mod knows. Replaced whole, never changed in place. */
    public static volatile java.util.Set<String> EXTRA_RECORDERS = new TreeSet<String>();
    /** File name of the picture behind the Custom image sprite choice. */
    public static String customImage = "";
    /** Whether the settings screen shows every page or the short list. */
    public static boolean advancedMode;
    private static String page, section = "";

    public static final String[] SPRITES = {"Pixel", "Spark", "Star", "Heart", "Note", "Flame", "Smoke", "Bubble",
        "Snowflake", "Leaf", "Gem", "Drop", "Rune", "Ring", "Crit", "Slime", "Custom image"};
    public static final int CUSTOM_SPRITE = 16;
    private static final String[] CURVES = {"Linear", "Ease in", "Ease out", "Smooth"};
    private static final String[] HOTKEYS = {"None", "F6", "F7", "F8", "F9", "F10", "F12"};
    /** The function key behind each hotkey choice. */
    public static final int[] HOTKEY_NUMBERS = {0, 6, 7, 8, 9, 10, 12};

    public static final int STYLE_RIBBON = 0, STYLE_PIXELS = 1, STYLE_DOTS = 2, STYLE_DASHES = 3, STYLE_SPRITES = 4;
    public static final int FOLLOW_DIRECT = 0, FOLLOW_SMOOTH = 1, FOLLOW_SPRING = 2, FOLLOW_ROPE = 3;
    public static final int COLOR_SOLID = 0, COLOR_GRADIENT = 1, COLOR_RAINBOW = 2, COLOR_SPEED = 3;
    public static final int QUALITY_CUSTOM = 4;
    public static final int RECORDINGS_SHOW = 0, RECORDINGS_OFF = 1, RECORDINGS_HIDDEN = 2;

    static { page("General"); }
    static { section("Mod"); }
    public static final Opt enabled = bool("enabled", "Cursor trails", true, "Master switch for everything this mod draws.").basic();
    public static final Opt preset = pick("preset", "Preset", 1, "A ready-made look. Changing any setting afterwards turns this into Custom.", Presets.names()).basic();
    public static final Opt opacity = num("opacity", "Opacity", 100, 5, 100, 1, "%", "Scales the opacity of the trail, the particles and the click effects together.").basic();
    public static final Opt scale = num("scale", "Size", 1, 0.25, 4, 0.05, "x", "Scales every size and distance of the effect together.").basic();
    public static final Opt sizeUnit = pick("size_unit", "Size unit", 0, "GUI pixels grow with the GUI Scale video setting. Screen pixels stay the same size on the monitor.", "GUI pixels", "Screen pixels");
    static { section("Where to draw"); }
    public static final Opt showTitle = bool("show_title", "On the main menu", true, "Draw on the title screen.");
    public static final Opt showContainers = bool("show_containers", "In inventories", true, "Draw on inventories, chests and other container screens.");
    public static final Opt showChat = bool("show_chat", "In chat", true, "Draw while the chat is open.");
    public static final Opt showPause = bool("show_pause", "On the pause menu", true, "Draw on the game menu.");
    public static final Opt showOther = bool("show_other", "On other screens", true, "Draw on every screen not listed above, including screens added by other mods.");
    static { section("Recordings"); }
    public static final Opt recordings = pick("recordings", "In recordings", RECORDINGS_SHOW,
        "Visible: recordings and streams show the trail like you see it. Off while recording: the trail is off for everyone while a recording or streaming program such as OBS runs. "
            + "Only you: the trail is drawn in a see-through window that recordings and streams leave out. Only you needs Windows 10 version 2004 or newer, windowed or borderless mode, "
            + "and Minecraft 1.12 or newer; anywhere else the trail is not drawn at all.",
        "Visible", "Off while recording", "Only you").basic();
    static { section("Hotkeys"); }
    public static final Opt hotkeySettings = pick("hotkey_settings", "Settings hotkey", 4, "Opens this screen from any menu, the pause menu included. Function keys only, so typing never triggers it.", HOTKEYS);
    public static final Opt hotkeyToggle = pick("hotkey_toggle", "Toggle hotkey", 0, "Switches the mod on and off from any menu.", HOTKEYS);

    static { page("Trail"); }
    static { section("Shape"); }
    public static final Opt trail = bool("trail", "Trail", true, "Draw the trail itself. Particles and click effects work without it.").basic();
    public static final Opt style = pick("style", "Style", 0, "Ribbon is a smooth line. Pixels snaps to a block grid. Dots, Dashes and Sprites leave marks that stay where they were drawn.", "Ribbon", "Pixels", "Dots", "Dashes", "Sprites").basic();
    public static final Opt lifetime = num("lifetime", "Length (time)", 450, 50, 5000, 10, "ms", "How long a point of the trail lives before it is gone.").basic();
    public static final Opt maxLength = num("max_length", "Length limit", 0, 0, 2000, 10, "px", "Cuts the trail at this distance from the cursor. 0 means no limit.");
    public static final Opt widthHead = num("width_head", "Width", 6, 0.5, 48, 0.5, "px", "Width at the cursor.").basic();
    public static final Opt widthTail = num("width_tail", "Tail width", 0, 0, 48, 0.5, "px", "Width at the far end of the trail.");
    public static final Opt taper = pick("taper", "Taper curve", 0, "How the width moves from the head width to the tail width.", CURVES);
    public static final Opt spindle = num("spindle", "Head taper", 0, 0, 50, 1, "%", "Thins the trail towards the cursor as well, over this share of its length.");
    public static final Opt strands = integer("strands", "Strands", 1, 1, 5, "", "Number of parallel trails.");
    public static final Opt strandSpacing = num("strand_spacing", "Strand spacing", 6, 0, 40, 0.5, "px", "Distance between neighbouring strands.").when(strands, 2, 3, 4, 5);
    static { section("Style details"); }
    public static final Opt pixelSize = num("pixel_size", "Block size", 3, 1, 16, 1, "px", "Edge of one block of the Pixels style.").when(style, STYLE_PIXELS);
    public static final Opt spacing = num("spacing", "Mark spacing", 8, 2, 64, 0.5, "px", "Distance between two dots or sprites along the path.").when(style, STYLE_DOTS, STYLE_SPRITES);
    public static final Opt dotShape = pick("dot_shape", "Dot shape", 0, "Shape of each dot.", "Square", "Diamond", "Circle").when(style, STYLE_DOTS);
    public static final Opt dashLength = num("dash_length", "Dash length", 10, 1, 64, 0.5, "px", "Length of one dash.").when(style, STYLE_DASHES);
    public static final Opt gapLength = num("gap_length", "Gap length", 6, 1, 64, 0.5, "px", "Empty space between two dashes.").when(style, STYLE_DASHES);
    public static final Opt dashFlow = num("dash_flow", "Dash flow", 0, -200, 200, 5, "px/s", "Moves the dashes along the trail. Negative values flow towards the cursor.").when(style, STYLE_DASHES);
    public static final Opt stampSprite = pick("stamp_sprite", "Sprite", 1, "The picture the Sprites style stamps along the path.", SPRITES).when(style, STYLE_SPRITES);
    public static final Opt stampRotation = pick("stamp_rotation", "Sprite rotation", 0, "How each stamped sprite is turned.", "Upright", "Follow path", "Spin", "Random").when(style, STYLE_SPRITES);
    public static final Opt stampSpin = num("stamp_spin", "Sprite spin", 180, -720, 720, 15, "deg/s", "Turning speed for the Spin rotation.").when(stampRotation, 2);
    static { section("Fading"); }
    public static final Opt fadeCurve = pick("fade_curve", "Fade curve", 0, "How the opacity moves from the head opacity to the tail opacity.", CURVES);
    public static final Opt headFade = num("head_fade", "Head fade-in", 0, 0, 50, 1, "%", "Fades the trail in over this share of its length, starting at the cursor.");
    static { section("Edges and glow"); }
    public static final Opt outline = bool("outline", "Outline", false, "Draws a border around the trail.");
    public static final Opt outlineWidth = num("outline_width", "Outline width", 1, 0.5, 6, 0.5, "px", "Thickness of the border.").when(outline);
    public static final Opt outlineColor = color("outline_color", "Outline color", 0xFF000000, "Color of the border.").when(outline);
    public static final Opt shadow = bool("shadow", "Drop shadow", false, "Draws a dark copy below the trail, like the shadow under Minecraft text.");
    public static final Opt shadowX = num("shadow_x", "Shadow offset X", 1, -8, 8, 0.5, "px", "Sideways shift of the shadow.").when(shadow);
    public static final Opt shadowY = num("shadow_y", "Shadow offset Y", 1, -8, 8, 0.5, "px", "Downwards shift of the shadow.").when(shadow);
    public static final Opt shadowOpacity = num("shadow_opacity", "Shadow opacity", 50, 5, 100, 5, "%", "Strength of the shadow.").when(shadow);
    public static final Opt aura = bool("aura", "Aura", false, "A soft glow around the trail that fades out with distance.");
    public static final Opt auraSize = num("aura_size", "Aura size", 6, 1, 32, 0.5, "px", "How far the glow reaches past the trail.").when(aura);
    public static final Opt auraOpacity = num("aura_opacity", "Aura opacity", 40, 5, 100, 5, "%", "Strength of the glow right at the trail.").when(aura);
    public static final Opt smoothEdges = bool("smooth_edges", "Smooth edges", true, "Softens every edge over one screen pixel, so lines and curves show no steps. Switch it off for hard, pixel-sharp edges. The Pixels style is always sharp.");

    static { page("Motion"); }
    static { section("Following"); }
    public static final Opt delay = num("delay", "Delay", 0, 0, 1000, 10, "ms", "The trail appears this long after the cursor passed.").basic();
    public static final Opt follow = pick("follow", "Follow mode", 0, "Direct copies the cursor path. Smooth rounds it off. Spring overshoots and swings back. Rope is dragged behind on a string.", "Direct", "Smooth", "Spring", "Rope");
    public static final Opt smoothTime = num("smooth_time", "Smoothing", 80, 10, 600, 10, "ms", "How far the Smooth mode lags behind the cursor.").when(follow, FOLLOW_SMOOTH);
    public static final Opt springStiffness = num("spring_stiffness", "Spring stiffness", 120, 10, 600, 10, "", "Higher values pull the trail head to the cursor harder.").when(follow, FOLLOW_SPRING);
    public static final Opt springDamping = num("spring_damping", "Spring damping", 0.5, 0.05, 2, 0.05, "", "Below 1 the head swings past the cursor before it settles.").when(follow, FOLLOW_SPRING);
    public static final Opt ropeLength = num("rope_length", "Rope length", 24, 2, 200, 1, "px", "The head only moves once the cursor is this far away.").when(follow, FOLLOW_ROPE);
    public static final Opt minStep = num("min_step", "Point spacing", 1, 0.25, 16, 0.25, "px", "The cursor has to move this far before a new point is stored.");
    public static final Opt spline = bool("spline", "Curve smoothing", true, "Bends the path through the stored points, so fast moves and low frame rates still give round curves.");
    public static final Opt splineDetail = num("spline_detail", "Curve detail", 3, 1, 12, 0.5, "px", "Length of one drawn piece of a curve. Smaller is rounder and costs more.").when(spline);
    static { section("Forces"); }
    public static final Opt gravity = num("gravity", "Gravity", 0, -600, 600, 10, "px/s2", "Old parts of the trail fall. Negative values make them rise.");
    public static final Opt driftX = num("drift_x", "Drift X", 0, -300, 300, 5, "px/s", "Old parts of the trail slide sideways.");
    public static final Opt driftY = num("drift_y", "Drift Y", 0, -300, 300, 5, "px/s", "Old parts of the trail slide down. Negative values slide up.");
    static { section("Speed"); }
    public static final Opt speedMin = num("speed_min", "Minimum speed", 0, 0, 2000, 10, "px/s", "The trail is only drawn while the cursor moves at least this fast.");
    public static final Opt speedRef = num("speed_ref", "Fast speed", 1200, 100, 5000, 50, "px/s", "The cursor speed that counts as fast for the three speed settings below and the Speed color mode.");
    public static final Opt speedWidth = num("speed_width", "Speed to width", 0, -100, 200, 5, "%", "Width change at fast speed. Negative values thin the trail on fast moves.");
    public static final Opt speedOpacity = num("speed_opacity", "Speed to opacity", 0, -100, 100, 5, "%", "Negative values fade the trail on fast moves, positive values fade it on slow moves.");
    static { section("Timing"); }
    public static final Opt hitchReset = num("hitch_reset", "Stall break", 400, 100, 3000, 50, "ms", "After a freeze longer than this the trail starts fresh, so a lag spike never draws a straight line across the screen.");
    public static final Opt prediction = num("prediction", "Lag compensation", 0, 0, 50, 1, "ms", "Pushes the trail head ahead along the cursor's motion to hide the delay between the mouse and the frame.");

    static { page("Color"); }
    static { section("Color"); }
    public static final Opt colorMode = pick("color_mode", "Color mode", 0, "Solid uses one color. Gradient blends along the trail. Rainbow cycles hues. Speed blends by cursor speed.", "Solid", "Gradient", "Rainbow", "Speed").basic();
    public static final Opt colorA = color("color_a", "Color", 0xFF55FFFF, "Main color. The head color of a gradient and the slow color of the Speed mode.").basic().when(colorMode, COLOR_SOLID, COLOR_GRADIENT, COLOR_SPEED);
    public static final Opt colorB = color("color_b", "Second color", 0xFF5555FF, "Tail color of a gradient and the fast color of the Speed mode.").basic().when(colorMode, COLOR_GRADIENT, COLOR_SPEED);
    public static final Opt useColorC = bool("use_color_c", "Three-color gradient", false, "Adds a third color at the end of the gradient.").when(colorMode, COLOR_GRADIENT);
    public static final Opt colorC = color("color_c", "Third color", 0xFFAA00AA, "Last color of the gradient.").when(useColorC);
    public static final Opt gradientFlow = num("gradient_flow", "Gradient flow", 0, -3, 3, 0.05, "/s", "Slides the gradient along the trail this many times per second.").when(colorMode, COLOR_GRADIENT);
    public static final Opt rainbowSpeed = num("rainbow_speed", "Rainbow speed", 0.25, -3, 3, 0.05, "/s", "Full hue cycles per second.").when(colorMode, COLOR_RAINBOW);
    public static final Opt rainbowSpread = num("rainbow_spread", "Rainbow spread", 1, 0, 6, 0.1, "x", "Hue cycles laid out along the trail. 0 colors the whole trail the same.").when(colorMode, COLOR_RAINBOW);
    public static final Opt rainbowSaturation = num("rainbow_saturation", "Rainbow saturation", 100, 0, 100, 5, "%", "Lower values wash the rainbow out towards white.").when(colorMode, COLOR_RAINBOW);
    public static final Opt rainbowBrightness = num("rainbow_brightness", "Rainbow brightness", 100, 10, 100, 5, "%", "Lower values darken the rainbow.").when(colorMode, COLOR_RAINBOW);
    static { section("Opacity"); }
    public static final Opt headOpacity = num("head_opacity", "Head opacity", 100, 0, 100, 5, "%", "Opacity at the cursor.");
    public static final Opt tailOpacity = num("tail_opacity", "Tail opacity", 0, 0, 100, 5, "%", "Opacity at the far end of the trail.");
    public static final Opt colorSteps = integer("color_steps", "Color steps", 0, 0, 16, "", "Splits the color and opacity change into this many flat bands, like a low-color texture. 0 keeps it smooth.");
    public static final Opt pulseAmount = num("pulse_amount", "Pulse", 0, 0, 100, 5, "%", "The opacity breathes by this much.");
    public static final Opt pulseSpeed = num("pulse_speed", "Pulse speed", 1, 0.1, 10, 0.1, "Hz", "Pulses per second.").when(pulseAmount);

    static { page("Wave"); }
    static { section("Wave"); }
    public static final Opt wave = bool("wave", "Wave", false, "Bends the trail into a repeating wave.");
    public static final Opt waveShape = pick("wave_shape", "Wave shape", 0, "Outline of one wave.", "Sine", "Triangle", "Square", "Sawtooth", "Noise").when(wave);
    public static final Opt waveAmplitude = num("wave_amplitude", "Wave height", 6, 0, 60, 0.5, "px", "How far the wave swings to each side.").when(wave);
    public static final Opt waveLength = num("wave_length", "Wave length", 40, 4, 400, 2, "px", "Distance along the path that one full wave takes.").when(wave);
    public static final Opt waveSpeed = num("wave_speed", "Wave travel", 0, -400, 400, 10, "px/s", "Moves the wave along the trail. 0 leaves it where it was drawn.").when(wave);
    public static final Opt waveGrow = num("wave_grow", "Wave ease-in", 100, 0, 100, 5, "%", "At 100 the wave starts flat at the cursor and grows over the first wave length.").when(wave);
    public static final Opt strandPhase = num("strand_phase", "Strand phase", 0, 0, 360, 15, "deg", "Shifts the wave of each further strand. 180 with two strands gives a braid.").when(wave);
    static { section("Width"); }
    public static final Opt widthWave = num("width_wave", "Width beads", 0, 0, 100, 5, "%", "Swells and thins the width along the path, like beads on a string.");
    public static final Opt widthWaveLength = num("width_wave_length", "Bead length", 24, 4, 400, 2, "px", "Distance between two swellings.").when(widthWave);

    static { page("Random"); }
    static { section("Random"); }
    public static final Opt jitter = num("jitter", "Jitter", 0, 0, 30, 0.5, "px", "Shakes the trail sideways by a random amount.");
    public static final Opt jitterScale = num("jitter_scale", "Jitter grain", 12, 2, 100, 1, "px", "Distance along the path between two random offsets. Small values look rough, large ones wobbly.").when(jitter);
    public static final Opt jitterSpeed = num("jitter_speed", "Jitter change", 0, 0, 30, 0.5, "Hz", "How often the shake is rerolled. 0 freezes it in place.").when(jitter);
    public static final Opt widthRandom = num("width_random", "Width variation", 0, 0, 100, 5, "%", "Random change of the width along the path.");
    public static final Opt hueRandom = num("hue_random", "Hue variation", 0, 0, 180, 5, "deg", "Random hue shift along the path.");
    public static final Opt alphaFlicker = num("alpha_flicker", "Flicker", 0, 0, 100, 5, "%", "Random opacity drops that change over time, like a torch.");
    public static final Opt strokeHue = bool("stroke_hue", "New hue per stroke", false, "Every time the cursor starts moving again after a stop, the trail picks a new random hue.");
    public static final Opt seed = integer("seed", "Seed", 0, 0, 999, "", "Changes every random pattern above. The same seed always gives the same pattern.");

    static { page("Particles"); }
    static { section("Spawning"); }
    public static final Opt particles = bool("particles", "Particles", false, "Spawn particles along the cursor path.").basic();
    public static final Opt pSprite = pick("p_sprite", "Particle", 1, "The picture each particle shows. Custom image uses a PNG from the particles folder.", SPRITES).basic().when(particles);
    public static final Opt pEmit = pick("p_emit", "Spawn by", 0, "Distance spawns one particle every few pixels moved. Time spawns at a steady rate while moving.", "Distance", "Time", "Both").when(particles);
    public static final Opt pPerDistance = num("p_per_distance", "Spawn distance", 14, 2, 200, 1, "px", "Cursor travel between two particles.").when(pEmit, 0, 2);
    public static final Opt pPerSecond = num("p_per_second", "Spawn rate", 30, 1, 300, 1, "/s", "Particles per second while the cursor moves.").when(pEmit, 1, 2);
    public static final Opt pIdleRate = num("p_idle_rate", "Idle rate", 0, 0, 60, 1, "/s", "Particles per second while the cursor rests.").when(particles);
    public static final Opt pSpawnRadius = num("p_spawn_radius", "Spawn radius", 2, 0, 40, 0.5, "px", "Particles start at a random spot within this distance of the cursor.").when(particles);
    static { section("Life and size"); }
    public static final Opt pLife = num("p_life", "Lifetime", 700, 100, 5000, 50, "ms", "How long a particle lives.").when(particles);
    public static final Opt pLifeRandom = num("p_life_random", "Lifetime variation", 30, 0, 100, 5, "%", "Random shortening of the lifetime.").when(particles);
    public static final Opt pSizeStart = num("p_size_start", "Start size", 8, 1, 64, 0.5, "px", "Size at birth.").when(particles);
    public static final Opt pSizeEnd = num("p_size_end", "End size", 4, 0, 64, 0.5, "px", "Size at the end of the lifetime.").when(particles);
    public static final Opt pSizeRandom = num("p_size_random", "Size variation", 25, 0, 100, 5, "%", "Random shrinking of single particles.").when(particles);
    static { section("Movement"); }
    public static final Opt pSpeed = num("p_speed", "Speed", 40, 0, 600, 5, "px/s", "Starting speed.").when(particles);
    public static final Opt pSpeedRandom = num("p_speed_random", "Speed variation", 50, 0, 100, 5, "%", "Random slowing of single particles.").when(particles);
    public static final Opt pDirection = pick("p_direction", "Direction", 0, "Where particles fly at birth.", "Random", "Away from motion", "With motion", "Up", "Down", "Sideways").when(particles);
    public static final Opt pSpread = num("p_spread", "Spread", 60, 0, 360, 5, "deg", "Width of the cone around the direction.").when(pDirection, 1, 2, 3, 4, 5);
    public static final Opt pInherit = num("p_inherit", "Cursor push", 0, 0, 100, 5, "%", "Share of the cursor's own speed a particle starts with.").when(particles);
    public static final Opt pGravity = num("p_gravity", "Gravity", 0, -800, 800, 10, "px/s2", "Pulls particles down. Negative values lift them.").when(particles);
    public static final Opt pDrag = num("p_drag", "Drag", 1.5, 0, 10, 0.1, "/s", "Air resistance. 0 keeps the starting speed forever.").when(particles);
    public static final Opt pTurbulence = num("p_turbulence", "Turbulence", 0, 0, 600, 10, "px/s2", "Random swirling force.").when(particles);
    public static final Opt pAttract = num("p_attract", "Pull to cursor", 0, -800, 800, 10, "px/s2", "Draws particles back to the cursor. Negative values push them away.").when(particles);
    public static final Opt pBounce = bool("p_bounce", "Bounce off edges", false, "Particles bounce off the window border instead of leaving.").when(particles);
    static { section("Look"); }
    public static final Opt pRotation = pick("p_rotation", "Rotation", 0, "How a particle is turned.", "Upright", "Random", "Spin", "Face motion").when(particles);
    public static final Opt pSpin = num("p_spin", "Spin speed", 180, -720, 720, 15, "deg/s", "Turning speed for the Spin rotation.").when(pRotation, 2);
    public static final Opt pColorMode = pick("p_color_mode", "Particle color", 0, "Trail color follows the Color page. Fade blends from the first to the second color over the lifetime.", "Trail color", "Solid", "Fade", "Rainbow", "Random hue").when(particles);
    public static final Opt pColorA = color("p_color_a", "Particle color 1", 0xFFFFFFFF, "Color at birth.").when(pColorMode, 1, 2);
    public static final Opt pColorB = color("p_color_b", "Particle color 2", 0xFFFFAA00, "Color at the end of the lifetime.").when(pColorMode, 2);
    public static final Opt pOpacityStart = num("p_opacity_start", "Start opacity", 100, 0, 100, 5, "%", "Opacity at birth.").when(particles);
    public static final Opt pOpacityEnd = num("p_opacity_end", "End opacity", 0, 0, 100, 5, "%", "Opacity at the end of the lifetime.").when(particles);
    public static final Opt pTwinkle = num("p_twinkle", "Twinkle", 0, 0, 100, 5, "%", "Particles blink at random.").when(particles);
    public static final Opt pSnap = bool("p_snap", "Snap to pixels", true, "Keeps particles on the GUI pixel grid, like the game's own sprites.").when(particles);

    static { page("Click"); }
    static { section("Effects"); }
    public static final Opt clickFx = bool("click_fx", "Click effects", true, "Effects when a mouse button goes down.").basic();
    private static final String[] CLICKS = {"None", "Ripple", "Burst", "Ripple and burst"};
    public static final Opt clickLeft = pick("click_left", "Left click", 1, "Effect of the left mouse button.", CLICKS).when(clickFx);
    public static final Opt clickRight = pick("click_right", "Right click", 1, "Effect of the right mouse button.", CLICKS).when(clickFx);
    public static final Opt clickMiddle = pick("click_middle", "Middle click", 0, "Effect of the mouse wheel button.", CLICKS).when(clickFx);
    public static final Opt releaseFx = bool("release_fx", "Also on release", false, "Plays a smaller copy of the effect when the button comes back up.").when(clickFx);
    static { section("Ripple"); }
    public static final Opt rippleShape = pick("ripple_shape", "Ripple shape", 0, "Outline of the ripple. Pixel ring is a circle built from blocks.", "Circle", "Square", "Diamond", "Pixel ring").when(clickFx);
    public static final Opt rippleRadius = num("ripple_radius", "Ripple size", 28, 4, 200, 1, "px", "Radius the ripple grows to.").when(clickFx);
    public static final Opt rippleTime = num("ripple_time", "Ripple time", 350, 50, 2000, 10, "ms", "How long one ripple lasts.").when(clickFx);
    public static final Opt rippleThickness = num("ripple_thickness", "Ripple thickness", 2, 0.5, 16, 0.5, "px", "Line width of the ripple.").when(clickFx);
    public static final Opt rippleCount = integer("ripple_count", "Ripple rings", 1, 1, 4, "", "Rings per click, one after another.").when(clickFx);
    public static final Opt rippleOwnColor = bool("ripple_own_color", "Own ripple color", false, "Off uses the trail color.").when(clickFx);
    public static final Opt rippleColor = color("ripple_color", "Ripple color", 0xFFFFFFFF, "Color of the ripple.").when(rippleOwnColor);
    static { section("Burst"); }
    public static final Opt burstCount = integer("burst_count", "Burst particles", 12, 1, 64, "", "Particles thrown out per click.").when(clickFx);
    public static final Opt burstSpeed = num("burst_speed", "Burst speed", 120, 10, 800, 10, "px/s", "Starting speed of the thrown particles.").when(clickFx);
    public static final Opt burstSprite = pick("burst_sprite", "Burst particle", 14, "The picture each thrown particle shows.", SPRITES).when(clickFx);
    static { section("While held"); }
    public static final Opt holdWidth = num("hold_width", "Width while held", 100, 25, 400, 5, "%", "Trail width while a mouse button is held down.");
    public static final Opt holdColorOn = bool("hold_color_on", "Color while held", false, "Switches the trail to another color while a mouse button is held down.");
    public static final Opt holdColor = color("hold_color", "Held color", 0xFFFFAA00, "The trail color while a button is held.").when(holdColorOn);
    public static final Opt dragOnly = bool("drag_only", "Only while held", false, "The trail is only drawn while a mouse button is held down, like a brush.");

    static { page("Performance"); }
    static { section("Quality"); }
    public static final Opt quality = pick("quality", "Quality", 2, "Sets the four limits below in one step.", "Low", "Medium", "High", "Ultra", "Custom").basic();
    public static final Opt maxPoints = integer("max_points", "Trail points", 320, 32, 1000, "", "Most path points kept at once. Long, slow trails need more.");
    public static final Opt pMax = integer("p_max", "Particle limit", 400, 10, 2000, "", "Most particles alive at once.");
    public static final Opt adaptive = bool("adaptive", "Adaptive detail", true, "Lowers curve detail and particle counts while the game runs below the target frame rate, and restores them afterwards.");
    public static final Opt adaptiveFps = integer("adaptive_fps", "Target frame rate", 45, 15, 120, "fps", "Adaptive detail steps in below this frame rate.").when(adaptive);
    static { section("Other"); }
    public static final Opt pauseUnfocused = bool("pause_unfocused", "Pause in background", true, "Draws nothing while the game window is not the active window.");
    public static final Opt stats = bool("stats", "Show statistics", false, "Prints point, particle and quad counts and the frame time in the corner.");

    static { page("Compatibility"); }
    static { section("Cursor"); }
    public static final Opt cursorSource = pick("cursor_source", "Cursor source", 0, "Auto follows the system cursor, and switches to the position the game reports when a controller or virtual cursor mod moves it.", "Auto", "System cursor", "Game cursor");
    public static final Opt offsetX = num("offset_x", "Offset X", 0, -32, 32, 0.5, "px", "Shifts the trail sideways. Use it to line the trail up with the tip of a custom cursor image.");
    public static final Opt offsetY = num("offset_y", "Offset Y", 0, -32, 32, 0.5, "px", "Shifts the trail up or down.");

    static {
        Presets.apply(preset.i());
    }

    private Options() {}

    private static void page(String name) {
        page = name;
        section = "";
        PAGES.add(name);
    }

    /** The settings declared from here on are listed under this heading. */
    private static void section(String name) { section = name; }

    private static Opt add(Opt opt) {
        ALL.add(opt);
        if (BY_KEY.put(opt.key, opt) != null) throw new IllegalStateException("duplicate setting " + opt.key);
        return opt;
    }

    private static Opt bool(String key, String label, boolean def, String tip) {
        return add(new Opt(page, section, key, label, tip, Opt.Kind.BOOL, def ? 1 : 0, 0, 1, 1, "", null));
    }

    private static Opt num(String key, String label, double def, double min, double max, double step, String unit, String tip) {
        return add(new Opt(page, section, key, label, tip, Opt.Kind.FLOAT, def, min, max, step, unit, null));
    }

    private static Opt integer(String key, String label, int def, int min, int max, String unit, String tip) {
        return add(new Opt(page, section, key, label, tip, Opt.Kind.INT, def, min, max, 1, unit, null));
    }

    private static Opt pick(String key, String label, int def, String tip, String... choices) {
        return add(new Opt(page, section, key, label, tip, Opt.Kind.ENUM, def, 0, choices.length - 1, 1, "", choices));
    }

    private static Opt color(String key, String label, int argb, String tip) {
        return add(new Opt(page, section, key, label, tip, Opt.Kind.COLOR, argb, 0, 0, 0, "", null));
    }

    public static Opt byKey(String key) { return BY_KEY.get(key); }

    /** Changes a setting from the settings screen and keeps Preset and Quality truthful about it. */
    public static void change(Opt opt, double value) {
        if (!opt.set(value)) return;
        if (opt == preset) Presets.apply(opt.i());
        else if (opt == quality) applyQuality();
        else {
            if (opt == maxPoints || opt == pMax || opt == splineDetail) quality.set(QUALITY_CUSTOM);
            if (look(opt)) preset.set(0);
        }
    }

    private static final double[][] QUALITY = {{96, 80, 6}, {192, 200, 4}, {320, 400, 3}, {640, 1000, 2}};

    static void applyQuality() {
        if (quality.i() >= QUALITY.length) return;
        double[] row = QUALITY[quality.i()];
        maxPoints.set(row[0]);
        pMax.set(row[1]);
        splineDetail.set(row[2]);
    }

    /** The look as one line of text: every setting of the look pages that differs from its default. */
    public static String export() {
        StringBuilder out = new StringBuilder("MCT1");
        for (Opt opt : ALL) if (look(opt) && !opt.isDefault()) out.append(';').append(opt.key).append('=').append(opt.encode());
        return out.toString();
    }

    /** Applies a line made by {@link #export}. Returns false when the text is something else. */
    public static boolean importText(String text) {
        if (text == null || !text.trim().startsWith("MCT1")) return false;
        for (Opt opt : ALL) if (look(opt)) opt.reset();
        for (String part : text.trim().split(";")) {
            int eq = part.indexOf('=');
            Opt opt = eq < 0 ? null : BY_KEY.get(part.substring(0, eq).trim());
            if (opt != null && look(opt)) opt.decode(part.substring(eq + 1).trim());
        }
        preset.set(0);
        return true;
    }

    /** Settings that describe the look, as opposed to where and how fast it is drawn. */
    static boolean look(Opt opt) {
        return !opt.page.equals("General") && !opt.page.equals("Performance") && !opt.page.equals("Compatibility");
    }

    public static void load(File file) {
        if (!file.isFile()) return;
        try {
            JsonObject root = new JsonParser().parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject values = root.getAsJsonObject("settings");
            if (values != null) for (Map.Entry<String, JsonElement> entry : values.entrySet()) {
                Opt opt = BY_KEY.get(entry.getKey());
                if (opt != null && entry.getValue().isJsonPrimitive()) opt.decode(entry.getValue().getAsString());
            }
            if (root.has("custom_image")) customImage = root.get("custom_image").getAsString();
            if (root.has("advanced_mode")) advancedMode = root.get("advanced_mode").getAsBoolean();
            SKIPPED_SCREENS.clear();
            JsonArray skipped = root.getAsJsonArray("skipped_screens");
            if (skipped != null) for (JsonElement name : skipped) SKIPPED_SCREENS.add(name.getAsString());
            TreeSet<String> recorders = new TreeSet<String>();
            JsonArray extra = root.getAsJsonArray("recorder_programs");
            if (extra != null) for (JsonElement name : extra) recorders.add(name.getAsString().trim().toLowerCase(java.util.Locale.ROOT).replaceAll("\\.exe$", ""));
            EXTRA_RECORDERS = recorders;
        } catch (IOException | RuntimeException broken) {
            // A config that cannot be read is kept under another name instead of being overwritten by the defaults.
            try {
                Files.copy(file.toPath(), new File(file.getPath() + ".broken").toPath(), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
            }
        }
    }

    public static void save(File file) {
        JsonObject values = new JsonObject();
        for (Opt opt : ALL) values.addProperty(opt.key, opt.encode());
        JsonArray skipped = new JsonArray();
        for (String name : SKIPPED_SCREENS) skipped.add(new com.google.gson.JsonPrimitive(name));
        JsonArray recorders = new JsonArray();
        for (String name : EXTRA_RECORDERS) recorders.add(new com.google.gson.JsonPrimitive(name));
        JsonObject root = new JsonObject();
        root.addProperty("advanced_mode", advancedMode);
        root.addProperty("custom_image", customImage);
        root.add("settings", values);
        root.add("skipped_screens", skipped);
        root.add("recorder_programs", recorders);
        try {
            file.getParentFile().mkdirs();
            File fresh = new File(file.getPath() + ".tmp");
            Files.write(fresh.toPath(), new GsonBuilder().setPrettyPrinting().create().toJson(root).getBytes(StandardCharsets.UTF_8));
            Files.move(fresh.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
            // Settings stay in memory for this session; the next change tries again.
        }
    }
}
