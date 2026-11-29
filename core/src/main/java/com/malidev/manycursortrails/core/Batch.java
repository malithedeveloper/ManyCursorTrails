package com.malidev.manycursortrails.core;

/** Quads waiting to be drawn: four corners each, a position, a texture coordinate and a color per corner. */
public final class Batch {
    /** Hard limit, so a wrong setting can never eat the frame. */
    private static final int MAX_QUADS = 20000;
    /** Per corner: x, y, u, v. */
    public float[] xyuv = new float[1024 * 16];
    /** Per corner: ARGB. */
    public int[] argb = new int[1024 * 4];
    public int quads;

    public void clear() { quads = 0; }

    /** Adds a quad given in either winding; it is stored the way the game's own GUI quads are wound. */
    public void quad(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, int c0, int c1, int c2, int c3) {
        quad(x0, y0, 0, 0, x1, y1, 0, 0, x2, y2, 0, 0, x3, y3, 0, 0, c0, c1, c2, c3);
    }

    public void quad(float x0, float y0, float u0, float v0, float x1, float y1, float u1, float v1, float x2, float y2, float u2, float v2,
                     float x3, float y3, float u3, float v3, int c0, int c1, int c2, int c3) {
        if ((c0 | c1 | c2 | c3) >>> 24 == 0) return;
        if (quads == MAX_QUADS) return;
        if (quads * 16 == xyuv.length) {
            xyuv = java.util.Arrays.copyOf(xyuv, xyuv.length * 2);
            argb = java.util.Arrays.copyOf(argb, argb.length * 2);
        }
        int p = quads * 16, c = quads * 4;
        float area = (x0 * y1 - x1 * y0) + (x1 * y2 - x2 * y1) + (x2 * y3 - x3 * y2) + (x3 * y0 - x0 * y3);
        if (area > 0) {
            // Swapping the second and fourth corner turns the quad around.
            float t;
            t = x1; x1 = x3; x3 = t;
            t = y1; y1 = y3; y3 = t;
            t = u1; u1 = u3; u3 = t;
            t = v1; v1 = v3; v3 = t;
            int k = c1; c1 = c3; c3 = k;
        }
        xyuv[p] = x0; xyuv[p + 1] = y0; xyuv[p + 2] = u0; xyuv[p + 3] = v0;
        xyuv[p + 4] = x1; xyuv[p + 5] = y1; xyuv[p + 6] = u1; xyuv[p + 7] = v1;
        xyuv[p + 8] = x2; xyuv[p + 9] = y2; xyuv[p + 10] = u2; xyuv[p + 11] = v2;
        xyuv[p + 12] = x3; xyuv[p + 13] = y3; xyuv[p + 14] = u3; xyuv[p + 15] = v3;
        argb[c] = c0; argb[c + 1] = c1; argb[c + 2] = c2; argb[c + 3] = c3;
        quads++;
    }

    /** An axis-aligned rectangle in one color. */
    public void rect(float x0, float y0, float x1, float y1, int color) {
        quad(x0, y0, x0, y1, x1, y1, x1, y0, color, color, color, color);
    }

    /** A square of the given half size around a centre, turned by {@code angle} radians and showing the texture rectangle u0,v0..u1,v1. */
    public void sprite(float cx, float cy, float half, float angle, float u0, float v0, float u1, float v1, int color) {
        float ax = half, ay = 0;
        if (angle != 0) {
            ax = (float) Math.cos(angle) * half;
            ay = (float) Math.sin(angle) * half;
        }
        // (ax,ay) points along the sprite's right edge, (-ay,ax) down its bottom edge.
        float bx = -ay, by = ax;
        quad(cx - ax - bx, cy - ay - by, u0, v0, cx - ax + bx, cy - ay + by, u0, v1, cx + ax + bx, cy + ay + by, u1, v1, cx + ax - bx, cy + ay - by, u1, v0,
            color, color, color, color);
    }
}
