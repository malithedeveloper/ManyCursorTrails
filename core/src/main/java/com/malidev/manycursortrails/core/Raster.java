package com.malidev.manycursortrails.core;

/**
 * Draws batches into a pixel array on the processor, for the window that recordings leave out. It follows what the
 * game's renderer does with the same quads: colors blend from corner to corner, textures are sampled without
 * smoothing, and an edge two quads share is drawn once.
 */
final class Raster {
    /** Premultiplied ARGB, {@link #width} pixels per row, covering the window pixels from {@link #left},{@link #top}. */
    int[] pixels = new int[0];
    int left, top, width, height;
    private int[] sheet, custom;
    private int sheetWidth, sheetHeight, customWidth, customHeight;

    private String customName;

    /** Loads the mod's sprite sheet. Without it, sprites are left out. */
    void sheet(java.io.InputStream png) {
        java.awt.image.BufferedImage image = read(png);
        if (image == null) return;
        sheetWidth = image.getWidth();
        sheetHeight = image.getHeight();
        sheet = image.getRGB(0, 0, sheetWidth, sheetHeight, null, 0, sheetWidth);
    }

    /** Loads the custom image, or drops it for a missing file. Does nothing when that file is loaded already. */
    void custom(java.io.File png) {
        String name = png == null ? null : png.getPath();
        if (name == null ? customName == null : name.equals(customName)) return;
        customName = name;
        custom = null;
        java.awt.image.BufferedImage image = null;
        try {
            if (png != null && png.isFile()) image = read(new java.io.FileInputStream(png));
        } catch (java.io.IOException unreadable) {
            image = null;
        }
        if (image == null) return;
        customWidth = image.getWidth();
        customHeight = image.getHeight();
        custom = image.getRGB(0, 0, customWidth, customHeight, null, 0, customWidth);
    }

    private static java.awt.image.BufferedImage read(java.io.InputStream png) {
        if (png == null) return null;
        try {
            java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(png);
            png.close();
            return image != null && image.getWidth() <= 1024 && image.getHeight() <= 1024 ? image : null;
        } catch (java.io.IOException | RuntimeException unreadable) {
            return null;
        }
    }

    /** Draws the batches given in GUI pixels at {@code scale} window pixels each. Returns false when nothing lands inside the window. */
    boolean draw(Batch plain, Batch sheetQuads, Batch customQuads, float scale, int windowWidth, int windowHeight) {
        float[] box = {Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};
        grow(box, plain);
        if (sheet != null) grow(box, sheetQuads);
        if (custom != null) grow(box, customQuads);
        int x0 = Math.max(0, (int) Math.floor(box[0] * scale)), y0 = Math.max(0, (int) Math.floor(box[1] * scale));
        int x1 = Math.min(windowWidth, (int) Math.ceil(box[2] * scale) + 1), y1 = Math.min(windowHeight, (int) Math.ceil(box[3] * scale) + 1);
        if (x1 <= x0 || y1 <= y0) return false;
        left = x0;
        top = y0;
        width = x1 - x0;
        height = y1 - y0;
        if (pixels.length < width * height) pixels = new int[width * height];
        java.util.Arrays.fill(pixels, 0, width * height, 0);
        quads(plain, scale, null, 0, 0);
        if (sheet != null) quads(sheetQuads, scale, sheet, sheetWidth, sheetHeight);
        if (custom != null) quads(customQuads, scale, custom, customWidth, customHeight);
        return true;
    }

    private static void grow(float[] box, Batch batch) {
        float[] v = batch.xyuv;
        for (int n = 0, end = batch.quads * 16; n < end; n += 4) {
            box[0] = Math.min(box[0], v[n]);
            box[1] = Math.min(box[1], v[n + 1]);
            box[2] = Math.max(box[2], v[n]);
            box[3] = Math.max(box[3], v[n + 1]);
        }
    }

    private final float[] x = new float[4], y = new float[4];

    private void quads(Batch batch, float scale, int[] texture, int textureWidth, int textureHeight) {
        float[] v = batch.xyuv;
        for (int q = 0; q < batch.quads; q++) {
            int p = q * 16, c = q * 4;
            for (int k = 0; k < 4; k++) {
                x[k] = v[p + k * 4] * scale - left;
                y[k] = v[p + k * 4 + 1] * scale - top;
            }
            // Split the way the game splits a quad: corners 0 1 2 and 2 3 0.
            triangle(0, 1, 2, v, p, batch.argb, c, texture, textureWidth, textureHeight);
            triangle(2, 3, 0, v, p, batch.argb, c, texture, textureWidth, textureHeight);
        }
    }

    /**
     * The edge function of a and b at a point, worked out from the lower of the two corners so that the triangle on
     * the other side of the edge gets exactly the negated value. Positive means the point lies to the left.
     */
    private static float edge(float ax, float ay, float bx, float by, float px, float py) {
        if (ay < by || ay == by && ax < bx) return (bx - ax) * (py - ay) - (by - ay) * (px - ax);
        return -((ax - bx) * (py - by) - (ay - by) * (px - bx));
    }

    /** Whether a point exactly on the edge from a to b belongs to the triangle, so that a shared edge is drawn once. */
    private static boolean owns(float ax, float ay, float bx, float by) { return ay == by ? bx < ax : by < ay; }

    private void triangle(int a, int b, int c, float[] v, int p, int[] argb, int base, int[] texture, int textureWidth, int textureHeight) {
        float ax = x[a], ay = y[a], bx = x[b], by = y[b], cx = x[c], cy = y[c];
        float area = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
        if (area == 0) return;
        if (area < 0) {
            // Turned around so that the inside lies left of every edge.
            int t = b; b = c; c = t;
            bx = x[b]; by = y[b]; cx = x[c]; cy = y[c];
            area = -area;
        }
        int minX = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx)))), maxX = Math.min(width - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx))));
        int minY = Math.max(0, (int) Math.floor(Math.min(ay, Math.min(by, cy)))), maxY = Math.min(height - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy))));
        boolean ownA = owns(bx, by, cx, cy), ownB = owns(cx, cy, ax, ay), ownC = owns(ax, ay, bx, by);
        int ca = argb[base + a], cb = argb[base + b], cc = argb[base + c];
        float ua = v[p + a * 4 + 2], va = v[p + a * 4 + 3], ub = v[p + b * 4 + 2], vb = v[p + b * 4 + 3], uc = v[p + c * 4 + 2], vc = v[p + c * 4 + 3];
        for (int py = minY; py <= maxY; py++) {
            float sy = py + 0.5f;
            for (int px = minX; px <= maxX; px++) {
                float sx = px + 0.5f;
                float wa = edge(bx, by, cx, cy, sx, sy), wb = edge(cx, cy, ax, ay, sx, sy), wc = edge(ax, ay, bx, by, sx, sy);
                if (wa < 0 || wb < 0 || wc < 0 || wa == 0 && !ownA || wb == 0 && !ownB || wc == 0 && !ownC) continue;
                wa /= area;
                wb /= area;
                wc = 1 - wa - wb;
                float alpha = (wa * (ca >>> 24) + wb * (cb >>> 24) + wc * (cc >>> 24)) / 255f;
                float red = (wa * (ca >> 16 & 255) + wb * (cb >> 16 & 255) + wc * (cc >> 16 & 255)) / 255f;
                float green = (wa * (ca >> 8 & 255) + wb * (cb >> 8 & 255) + wc * (cc >> 8 & 255)) / 255f;
                float blue = (wa * (ca & 255) + wb * (cb & 255) + wc * (cc & 255)) / 255f;
                if (texture != null) {
                    float u = wa * ua + wb * ub + wc * uc, t = wa * va + wb * vb + wc * vc;
                    int tx = Math.min(textureWidth - 1, Math.max(0, (int) (u * textureWidth))), ty = Math.min(textureHeight - 1, Math.max(0, (int) (t * textureHeight)));
                    int texel = texture[ty * textureWidth + tx];
                    alpha *= (texel >>> 24) / 255f;
                    red *= (texel >> 16 & 255) / 255f;
                    green *= (texel >> 8 & 255) / 255f;
                    blue *= (texel & 255) / 255f;
                }
                if (alpha <= 0) continue;
                int at = py * width + px, under = pixels[at];
                float keep = 1 - alpha;
                // Premultiplied "over": what the layered window expects.
                int outA = Math.round(alpha * 255 + (under >>> 24) * keep);
                int outR = Math.round(red * alpha * 255 + (under >> 16 & 255) * keep);
                int outG = Math.round(green * alpha * 255 + (under >> 8 & 255) * keep);
                int outB = Math.round(blue * alpha * 255 + (under & 255) * keep);
                pixels[at] = Math.min(255, outA) << 24 | Math.min(255, outR) << 16 | Math.min(255, outG) << 8 | Math.min(255, outB);
            }
        }
    }
}
