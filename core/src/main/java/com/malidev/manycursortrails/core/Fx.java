package com.malidev.manycursortrails.core;

/** Small math the trail, the particles and the settings screen share. */
final class Fx {
    static final float TAU = (float) (Math.PI * 2);

    private Fx() {}

    static float clamp01(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }

    static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    /** The four curves the settings offer: linear, ease in, ease out, smooth. */
    static float curve(int kind, float t) {
        switch (kind) {
            case 1: return t * t;
            case 2: return 1 - (1 - t) * (1 - t);
            case 3: return t * t * (3 - 2 * t);
            default: return t;
        }
    }

    static int alpha(int argb, float factor) {
        int a = Math.round((argb >>> 24) * clamp01(factor));
        return a << 24 | argb & 0xFFFFFF;
    }

    static int mix(int a, int b, float t) {
        if (t <= 0) return a;
        if (t >= 1) return b;
        int aa = a >>> 24, ar = a >> 16 & 255, ag = a >> 8 & 255, ab = a & 255;
        int ba = b >>> 24, br = b >> 16 & 255, bg = b >> 8 & 255, bb = b & 255;
        return Math.round(aa + (ba - aa) * t) << 24 | Math.round(ar + (br - ar) * t) << 16 | Math.round(ag + (bg - ag) * t) << 8 | Math.round(ab + (bb - ab) * t);
    }

    /** Hue in turns (any real number), saturation and value in 0..1. The result is opaque. */
    static int hsv(float h, float s, float v) {
        h = (h - (float) Math.floor(h)) * 6;
        int sector = (int) h;
        float f = h - sector, p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        float r, g, b;
        switch (sector) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q; break;
        }
        return 0xFF000000 | Math.round(r * 255) << 16 | Math.round(g * 255) << 8 | Math.round(b * 255);
    }

    /** Writes hue (turns), saturation and value of a color into {@code out}. */
    static void toHsv(int rgb, float[] out) {
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        float h = 0;
        if (d > 0) {
            if (max == r) h = (g - b) / d % 6;
            else if (max == g) h = (b - r) / d + 2;
            else h = (r - g) / d + 4;
            h /= 6;
            if (h < 0) h += 1;
        }
        out[0] = h;
        out[1] = max == 0 ? 0 : d / max;
        out[2] = max;
    }

    /** Turns the hue of a color by {@code turns}, keeping its alpha. */
    static int shiftHue(int argb, float turns, float[] scratch) {
        toHsv(argb, scratch);
        return hsv(scratch[0] + turns, scratch[1], scratch[2]) & 0xFFFFFF | argb & 0xFF000000;
    }

    /** A repeatable random number in 0..1 for a whole number. */
    static float hash(int n) {
        n = (n ^ 61) ^ (n >>> 16);
        n *= 9;
        n ^= n >>> 4;
        n *= 0x27d4eb2d;
        n ^= n >>> 15;
        return (n & 0xFFFFFF) / (float) 0x1000000;
    }

    /** Smooth random values in 0..1 along a line; whole numbers of {@code x} are the control points. */
    static float noise(double x, int seed) {
        double floor = Math.floor(x);
        int cell = (int) (long) floor;
        float t = (float) (x - floor);
        t = t * t * (3 - 2 * t);
        return lerp(hash(cell * 7919 + seed), hash((cell + 1) * 7919 + seed), t);
    }

    /** The same over a plane. */
    static float noise(double x, double y, int seed) {
        double floor = Math.floor(y);
        int row = (int) (long) floor;
        float t = (float) (y - floor);
        t = t * t * (3 - 2 * t);
        return lerp(noise(x, seed + row * 104729), noise(x, seed + (row + 1) * 104729), t);
    }

    /** One period of a wave per whole number of {@code turns}, in -1..1. Shapes: sine, triangle, square, sawtooth, noise. */
    static float wave(int shape, double turns, int seed) {
        float t = (float) (turns - Math.floor(turns));
        switch (shape) {
            case 1: return t < 0.25f ? t * 4 : t < 0.75f ? 2 - t * 4 : t * 4 - 4;
            case 2: return t < 0.5f ? 1 : -1;
            case 3: return t * 2 - 1;
            case 4: return noise(turns * 2, seed) * 2 - 1;
            default: return (float) Math.sin(t * TAU);
        }
    }
}
