package com.malidev.manycursortrails.core;

import static com.malidev.manycursortrails.core.Options.*;

/**
 * The trail engine. It records where the cursor went, turns that path into a smooth curve once per frame and writes the
 * quads of the chosen style into batches. Everything runs on wall-clock time, so a slow or uneven frame rate changes how
 * often the picture is refreshed and nothing else.
 */
public final class Trails {
    private static final int RAW = 1024, DENSE = 6000, STROKES = 64, RIPPLES = 24;

    // The recorded path, oldest point first, in a ring that starts at `first`.
    private final float[] rx = new float[RAW], ry = new float[RAW], rv = new float[RAW];
    private final double[] rt = new double[RAW], rs = new double[RAW];
    /** Stroke number of each point. Two neighbours with different numbers are not connected. */
    private final int[] rk = new int[RAW];
    private int first, count, stroke;
    private boolean breakNext = true;

    // The point that draws the trail: the cursor itself, or something that follows it.
    private float fx, fy, fvx, fvy, speed, cx, cy;
    private double lastTime;
    private boolean tracking, recording;

    // The part of the path that is visible this frame, oldest first.
    private final float[] tx = new float[RAW + 2], ty = new float[RAW + 2], tv = new float[RAW + 2];
    private final double[] tt = new double[RAW + 2], ts = new double[RAW + 2];
    private final int[] tk = new int[RAW + 2];

    // The curve through it, newest first: position, share of the lifetime used up, distance from the head, speed.
    private final float[] qx = new float[DENSE], qy = new float[DENSE], qu = new float[DENSE], qd = new float[DENSE], qv = new float[DENSE];
    /** Distance along the whole path since the mod started; patterns are anchored to it so they stay where they were drawn. */
    private final double[] qs = new double[DENSE];
    private final float[] nx = new float[DENSE], ny = new float[DENSE];
    private final int[] strokeFrom = new int[STROKES], strokeTo = new int[STROKES], strokeId = new int[STROKES];
    private int strokes, dense;

    // One strand of it, ready to draw: centre line, side direction, half width, color.
    private final float[] sx = new float[DENSE], sy = new float[DENSE], mx = new float[DENSE], my = new float[DENSE], hw = new float[DENSE];
    private final int[] col = new int[DENSE];

    private final float[] rippleX = new float[RIPPLES], rippleY = new float[RIPPLES], rippleScale = new float[RIPPLES];
    private final double[] rippleStart = new double[RIPPLES];
    private int rippleNext;

    final Particles particles = new Particles();
    private final float[] hsv = new float[3];

    /** Size of one settings pixel in GUI pixels, and the same with the Size setting multiplied in. */
    float unit = 1, scale = 1;
    /** Size of one pixel of the screen in GUI pixels, and half of it while edges are smoothed. */
    float pixel = 0.5f;
    private float soft;
    /** Above 1 while adaptive detail is saving work. */
    float coarse = 1;
    float master = 1;
    private double now;
    private boolean held;
    int statPoints, statDense;

    public void clear() {
        count = 0;
        breakNext = true;
        tracking = false;
        particles.clear();
        for (int n = 0; n < RIPPLES; n++) rippleStart[n] = -1e9;
    }

    Trails() { clear(); }

    /** Moves the trail head to where the cursor is now and records the way there. */
    void update(double time, float cursorX, float cursorY, boolean buttonHeld, float width, float height) {
        double dt = time - lastTime;
        if (!tracking || dt < 0 || dt > hitchReset.f() * 0.001) {
            fx = cx = cursorX;
            fy = cy = cursorY;
            fvx = fvy = speed = 0;
            breakNext = true;
            tracking = true;
            dt = 0;
            lastTime = time;
        }
        now = time;
        held = buttonHeld;
        recording = trail.on() && (!dragOnly.on() || buttonHeld);
        if (dt > 0) {
            int mode = follow.i();
            // The spring and the smoothing are integrated in small fixed steps, so they behave the same at 20 and at 200 frames a second.
            int steps = mode == FOLLOW_SMOOTH || mode == FOLLOW_SPRING ? (int) Math.max(1, Math.min(48, Math.ceil(dt * 240))) : 1;
            float h = (float) (dt / steps);
            float slowest = speedMin.f() * unit;
            for (int n = 1; n <= steps; n++) {
                float k = n / (float) steps, targetX = cx + (cursorX - cx) * k, targetY = cy + (cursorY - cy) * k;
                float oldX = fx, oldY = fy;
                if (mode == FOLLOW_SMOOTH) {
                    float a = 1 - (float) Math.exp(-h / (smoothTime.f() * 0.001f));
                    fx += (targetX - fx) * a;
                    fy += (targetY - fy) * a;
                } else if (mode == FOLLOW_SPRING) {
                    float stiffness = springStiffness.f(), damping = 2 * springDamping.f() * (float) Math.sqrt(stiffness);
                    fvx += (stiffness * (targetX - fx) - damping * fvx) * h;
                    fvy += (stiffness * (targetY - fy) - damping * fvy) * h;
                    fx += fvx * h;
                    fy += fvy * h;
                } else if (mode == FOLLOW_ROPE) {
                    float dx = targetX - fx, dy = targetY - fy, far = (float) Math.sqrt(dx * dx + dy * dy), rope = ropeLength.f() * scale;
                    if (far > rope) {
                        fx = targetX - dx / far * rope;
                        fy = targetY - dy / far * rope;
                    }
                } else {
                    fx = targetX;
                    fy = targetY;
                }
                float vx = (fx - oldX) / h, vy = (fy - oldY) / h;
                if (mode != FOLLOW_SPRING) {
                    fvx = vx;
                    fvy = vy;
                }
                speed += ((float) Math.sqrt(vx * vx + vy * vy) - speed) * (1 - (float) Math.exp(-h / 0.05f));
                double stepTime = lastTime + dt * k;
                particles.travel(oldX, oldY, stepTime - h, fx, fy, stepTime, scale, 1 / coarse, headColor());
                if (recording && speed >= slowest) push(fx, fy, stepTime, speed);
                else breakNext = true;
            }
            particles.update(time, (float) Math.min(dt, 0.1), cursorX, cursorY, width, height, scale);
        }
        cx = cursorX;
        cy = cursorY;
        lastTime = time;
        double oldest = time - (lifetime.f() + delay.f()) * 0.001;
        while (count > 0 && rt[first] < oldest) {
            first = (first + 1) % RAW;
            count--;
        }
        statPoints = count;
    }

    private void push(float x, float y, double time, float v) {
        double s = 0;
        if (count > 0) {
            int last = (first + count - 1) % RAW;
            s = rs[last];
            if (!breakNext) {
                float dx = x - rx[last], dy = y - ry[last], moved = (float) Math.sqrt(dx * dx + dy * dy);
                if (moved < minStep.f() * unit) return;
                s += moved;
            }
        }
        if (breakNext) stroke++;
        breakNext = false;
        int room = Math.min(RAW, maxPoints.i());
        while (count >= room) {
            first = (first + 1) % RAW;
            count--;
        }
        int at = (first + count++) % RAW;
        rx[at] = x;
        ry[at] = y;
        rt[at] = time;
        rs[at] = s;
        rv[at] = v;
        rk[at] = stroke;
    }

    /** A mouse button went down, or came up when {@code release} is set. */
    void click(float x, float y, int button, boolean release) {
        if (!clickFx.on() || release && !releaseFx.on()) return;
        int effect = (button == 0 ? clickLeft : button == 1 ? clickRight : clickMiddle).i();
        float size = release ? 0.6f : 1;
        if ((effect & 1) != 0) {
            rippleX[rippleNext] = x;
            rippleY[rippleNext] = y;
            rippleScale[rippleNext] = size;
            rippleStart[rippleNext] = now;
            rippleNext = (rippleNext + 1) % RIPPLES;
        }
        if ((effect & 2) != 0) particles.burst(x, y, now, Math.round(burstCount.i() * size / coarse), burstSpeed.f() * size, burstSprite.i(), scale, headColor());
    }

    /** The trail color at the cursor right now, without opacity. Ripples and particles borrow it. */
    int headColor() {
        if (held && holdColorOn.on()) return holdColor.i();
        if (colorMode.i() == COLOR_RAINBOW) return Fx.hsv((float) (now * rainbowSpeed.f()), rainbowSaturation.pct(), rainbowBrightness.pct());
        return colorA.i();
    }

    void render(Batch plain, Batch sheet, Batch custom) {
        statDense = 0;
        // Half a screen pixel of soft edge on each side is what makes a line look smooth without multisampling.
        soft = smoothEdges.on() ? pixel * 0.5f : 0;
        if (trail.on()) {
            double shown = now - delay.f() * 0.001;
            build(gather(shown), shown);
            statDense = dense;
            if (dense > 0) {
                int copies = strands.i();
                boolean sprites = style.i() == STYLE_SPRITES;
                if (shadow.on()) for (int k = 0; k < copies; k++) pass(k, plain, sheet, custom, 0, soft, soft, shadowX.f() * scale, shadowY.f() * scale, 0xFF000000, shadowOpacity.pct());
                if (aura.on() && !sprites) for (int k = 0; k < copies; k++) pass(k, plain, sheet, custom, 0, 0, auraSize.f() * scale, 0, 0, 0, auraOpacity.pct());
                if (outline.on() && !sprites)
                    for (int k = 0; k < copies; k++) pass(k, plain, sheet, custom, outlineWidth.f() * scale, soft, soft, 0, 0, outlineColor.i() | 0xFF000000, (outlineColor.i() >>> 24) / 255f);
                for (int k = 0; k < copies; k++) pass(k, plain, sheet, custom, 0, soft, soft, 0, 0, 0, 1);
            }
        }
        ripples(plain);
        particles.render(now, sheet, custom, master);
    }

    /** Copies the visible part of the path into the t-arrays and returns how many points that is. */
    private int gather(double shown) {
        int n = 0;
        for (int i = 0; i < count; i++) {
            int at = (first + i) % RAW;
            tx[n] = rx[at];
            ty[n] = ry[at];
            tt[n] = rt[at];
            ts[n] = rs[at];
            tv[n] = rv[at];
            tk[n++] = rk[at];
        }
        // The live end: from the last stored point to the head itself, pushed ahead by the lag compensation.
        if (n > 0 && recording && !breakNext) {
            float ahead = prediction.f() * 0.001f, hx = fx + fvx * ahead, hy = fy + fvy * ahead;
            float dx = hx - tx[n - 1], dy = hy - ty[n - 1], gap = (float) Math.sqrt(dx * dx + dy * dy);
            if (gap > 1e-3f) {
                tx[n] = hx;
                ty[n] = hy;
                tt[n] = now;
                ts[n] = ts[n - 1] + gap;
                tv[n] = speed;
                tk[n] = tk[n - 1];
                n++;
            }
        }
        if (shown >= now) return n;
        // With a delay the trail ends where the head was `delay` ago, between two stored points.
        int m = n;
        while (m > 0 && tt[m - 1] > shown) m--;
        if (m > 0 && m < n && tk[m] == tk[m - 1]) {
            float f = (float) ((shown - tt[m - 1]) / (tt[m] - tt[m - 1]));
            tx[m] = Fx.lerp(tx[m - 1], tx[m], f);
            ty[m] = Fx.lerp(ty[m - 1], ty[m], f);
            ts[m] = ts[m - 1] + (ts[m] - ts[m - 1]) * f;
            tv[m] = Fx.lerp(tv[m - 1], tv[m], f);
            tt[m] = shown;
            m++;
        }
        return m;
    }

    /** Lays a curve through the visible points, newest first, and cuts it where the trail ends. */
    private void build(int n, double shown) {
        dense = strokes = 0;
        if (n < 2) return;
        float life = lifetime.f() * 0.001f, longest = maxLength.f() * scale, detail = Math.max(0.75f, splineDetail.f() * scale * coarse);
        float fallX = driftX.f() * scale, fallY = driftY.f() * scale, pull = gravity.f() * scale * 0.5f;
        boolean curved = spline.on();
        double headS = ts[n - 1];
        boolean ended = false;
        for (int newest = n - 1; newest >= 1 && !ended && strokes < STROKES; ) {
            int oldest = newest;
            while (oldest > 0 && tk[oldest - 1] == tk[newest]) oldest--;
            int from = dense;
            for (int p = newest; p > oldest && !ended; p--) {
                float x1 = tx[p], y1 = ty[p], x2 = tx[p - 1], y2 = ty[p - 1];
                float length = (float) (ts[p] - ts[p - 1]);
                int pieces = curved ? Math.max(1, Math.min(24, (int) Math.ceil(length / detail))) : 1;
                // Neighbours for the curve; past either end of the stroke the segment is mirrored instead.
                float x0 = p < newest ? tx[p + 1] : 2 * x1 - x2, y0 = p < newest ? ty[p + 1] : 2 * y1 - y2;
                float x3 = p - 2 >= oldest ? tx[p - 2] : 2 * x2 - x1, y3 = p - 2 >= oldest ? ty[p - 2] : 2 * y2 - y1;
                float k0 = knot(x0, y0, x1, y1), k1 = k0 + knot(x1, y1, x2, y2), k2 = k1 + knot(x2, y2, x3, y3);
                for (int c = p == newest ? 0 : 1; c <= pieces; c++) {
                    float f = c / (float) pieces, x, y;
                    if (pieces == 1 || c == 0 || c == pieces) {
                        x = Fx.lerp(x1, x2, f);
                        y = Fx.lerp(y1, y2, f);
                    } else {
                        // Centripetal Catmull-Rom: unlike the uniform kind it cannot loop or overshoot between unevenly spaced points.
                        float t = Fx.lerp(k0, k1, f);
                        float a1 = (k0 - t) / k0, a2 = (k1 - t) / (k1 - k0), a3 = (k2 - t) / (k2 - k1);
                        float ax = a1 * x0 + (1 - a1) * x1, ay = a1 * y0 + (1 - a1) * y1;
                        float bx = a2 * x1 + (1 - a2) * x2, by = a2 * y1 + (1 - a2) * y2;
                        float cxx = a3 * x2 + (1 - a3) * x3, cyy = a3 * y2 + (1 - a3) * y3;
                        float b1 = (k1 - t) / k1, b2 = (k2 - t) / (k2 - k0);
                        float dx = b1 * ax + (1 - b1) * bx, dy = b1 * ay + (1 - b1) * by;
                        float ex = b2 * bx + (1 - b2) * cxx, ey = b2 * by + (1 - b2) * cyy;
                        x = a2 * dx + (1 - a2) * ex;
                        y = a2 * dy + (1 - a2) * ey;
                    }
                    double s = ts[p] + (ts[p - 1] - ts[p]) * f;
                    float age = (float) (shown - (tt[p] + (tt[p - 1] - tt[p]) * f)), far = (float) (headS - s);
                    float used = age / life;
                    if (longest > 0) used = Math.max(used, far / longest);
                    x += fallX * age;
                    y += fallY * age + pull * age * age;
                    float v = Fx.lerp(tv[p], tv[p - 1], f);
                    if (used >= 1) {
                        if (dense > from) {
                            int b = dense - 1;
                            float g = (1 - qu[b]) / (used - qu[b]);
                            add(Fx.lerp(qx[b], x, g), Fx.lerp(qy[b], y, g), 1, qs[b] + (s - qs[b]) * g, Fx.lerp(qd[b], far, g), Fx.lerp(qv[b], v, g));
                        }
                        ended = true;
                        break;
                    }
                    if (dense >= DENSE - 1) {
                        ended = true;
                        break;
                    }
                    add(x, y, Math.max(0, used), s, far, v);
                }
            }
            if (dense - from >= 2) {
                strokeFrom[strokes] = from;
                strokeTo[strokes] = dense;
                strokeId[strokes++] = tk[newest];
            } else dense = from;
            newest = oldest - 1;
        }
        for (int st = 0; st < strokes; st++) sides(qx, qy, nx, ny, strokeFrom[st], strokeTo[st]);
    }

    private static float knot(float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay;
        return Math.max(1e-3f, (float) Math.sqrt(Math.sqrt(dx * dx + dy * dy)));
    }

    private void add(float x, float y, float used, double s, float far, float v) {
        qx[dense] = x;
        qy[dense] = y;
        qu[dense] = used;
        qs[dense] = s;
        qd[dense] = far;
        qv[dense++] = v;
    }

    /** For each point of a line, the unit vector pointing to its side. */
    private static void sides(float[] px, float[] py, float[] ox, float[] oy, int from, int to) {
        float lastX = 0, lastY = 1;
        for (int i = from; i < to; i++) {
            int a = Math.max(from, i - 1), b = Math.min(to - 1, i + 1);
            float dx = px[b] - px[a], dy = py[b] - py[a], length = (float) Math.sqrt(dx * dx + dy * dy);
            if (length > 1e-4f) {
                lastX = -dy / length;
                lastY = dx / length;
            }
            ox[i] = lastX;
            oy[i] = lastY;
        }
    }

    /**
     * Draws one strand once. {@code grow} widens it (outline), {@code shrink} and {@code spread} set where its soft edge
     * starts inside and ends outside (half a pixel each for smoothing, a wide spread for the aura), {@code ox,oy} shifts
     * it (shadow), a non-zero {@code tint} replaces its colors and {@code fade} scales its opacity.
     */
    private void pass(int strand, Batch plain, Batch sheet, Batch custom, float grow, float shrink, float spread, float ox, float oy, int tint, float fade) {
        if (fade <= 0) return;
        int kind = style.i();
        for (int st = 0; st < strokes; st++) {
            int from = strokeFrom[st], to = strokeTo[st];
            shape(strand, from, to, strokeId[st]);
            if (kind == STYLE_PIXELS) pixels(plain, from, to, grow + spread - soft, ox, oy, tint, fade);
            else if (kind == STYLE_DOTS || kind == STYLE_SPRITES) marks(kind == STYLE_SPRITES ? null : plain, sheet, custom, from, to, grow, shrink, spread, ox, oy, tint, fade);
            else ribbon(plain, from, to, grow, shrink, spread, ox, oy, tint, fade, kind == STYLE_DASHES);
        }
    }

    /** Fills the s-arrays for one strand of one stroke: where its centre runs, how wide it is and what color. */
    private void shape(int strand, int from, int to, int id) {
        int seedValue = seed.i() * 7919;
        float side = (strand - (strands.i() - 1) * 0.5f) * strandSpacing.f() * scale;
        boolean waving = wave.on();
        float height = waveAmplitude.f() * scale, period = waveLength.f() * scale, grown = waveGrow.pct();
        double travel = waveSpeed.f() * scale * now;
        float shake = jitter.f() * scale, grain = jitterScale.f() * scale;
        double reroll = now * jitterSpeed.f();
        float head = widthHead.f() * scale, tail = widthTail.f() * scale, thin = spindle.pct();
        float beads = widthWave.pct(), beadLength = widthWaveLength.f() * scale, rough = widthRandom.pct();
        float fast = speedRef.f() * unit, byWidth = speedWidth.pct(), byOpacity = speedOpacity.pct();
        float pressed = held ? holdWidth.pct() : 1;
        int bands = colorSteps.i(), mode = colorMode.i();
        boolean override = held && holdColorOn.on();
        int a = colorA.i(), b = colorB.i(), c = colorC.i();
        boolean three = useColorC.on();
        double flow = gradientFlow.f() * now, hue = rainbowSpeed.f() * now;
        float spread = rainbowSpread.f(), saturation = rainbowSaturation.pct(), brightness = rainbowBrightness.pct();
        float hueShake = hueRandom.f() / 360, strokeTurn = strokeHue.on() ? Fx.hash(id * 131 + seedValue) : 0;
        float headAlpha = headOpacity.pct(), tailAlpha = tailOpacity.pct(), fadeIn = headFade.pct(), flicker = alphaFlicker.pct();
        float breath = master * (1 - pulseAmount.pct() * (0.5f - 0.5f * (float) Math.cos(now * pulseSpeed.f() * Fx.TAU)));
        int taperCurve = taper.i(), fade = fadeCurve.i();

        for (int i = from; i < to; i++) {
            float u = qu[i], offset = side;
            double s = qs[i];
            if (waving) {
                float ease = Fx.lerp(1, Fx.clamp01(qd[i] / period), grown);
                offset += height * ease * Fx.wave(waveShape.i(), (s + travel) / period + strand * strandPhase.f() / 360, seedValue + strand);
            }
            if (shake > 0) offset += shake * (Fx.noise(s / grain, reroll, seedValue + 17 + strand * 31) * 2 - 1);
            sx[i] = qx[i] + nx[i] * offset;
            sy[i] = qy[i] + ny[i] * offset;

            float quick = Fx.clamp01(qv[i] / fast);
            float w = Fx.lerp(head, tail, Fx.curve(taperCurve, u)) * pressed * Math.max(0, 1 + byWidth * quick);
            if (thin > 0 && u < thin) w *= u / thin;
            if (beads > 0) w *= 1 - beads * (0.5f + 0.5f * (float) Math.cos(s / beadLength * Fx.TAU));
            if (rough > 0) w *= 1 - rough * Fx.noise(s / (8 * scale), seedValue + 53 + strand);
            hw[i] = w * 0.5f;

            float cu = bands > 0 ? (float) Math.floor(u * bands) / bands : u;
            int rgb;
            if (override) rgb = holdColor.i();
            else if (mode == COLOR_GRADIENT) {
                float g = cu;
                if (flow != 0) {
                    double moved = (cu + flow) % 2;
                    if (moved < 0) moved += 2;
                    g = (float) (1 - Math.abs(moved - 1));
                }
                rgb = !three ? Fx.mix(a, b, g) : g < 0.5f ? Fx.mix(a, b, g * 2) : Fx.mix(b, c, g * 2 - 1);
            } else if (mode == COLOR_RAINBOW) rgb = Fx.hsv((float) (hue + cu * spread), saturation, brightness);
            else if (mode == COLOR_SPEED) rgb = Fx.mix(a, b, quick);
            else rgb = a;
            if (hueShake > 0) rgb = Fx.shiftHue(rgb, (Fx.noise(s / (16 * scale), seedValue + 5) - 0.5f) * 2 * hueShake, hsv);
            if (strokeTurn != 0) rgb = Fx.shiftHue(rgb, strokeTurn, hsv);

            float opacity = Fx.lerp(headAlpha, tailAlpha, Fx.curve(fade, cu)) * breath;
            if (fadeIn > 0 && u < fadeIn) opacity *= u / fadeIn;
            if (flicker > 0) opacity *= 1 - flicker * Fx.noise(s / (10 * scale), now * 9, seedValue + 9);
            if (byOpacity < 0) opacity *= 1 + byOpacity * quick;
            else if (byOpacity > 0) opacity *= 1 - byOpacity * (1 - quick);
            col[i] = Fx.alpha(rgb, opacity);
        }
        sides(sx, sy, mx, my, from, to);
    }

    private static int tinted(int color, int tint, float fade) {
        return Fx.alpha(tint == 0 ? color : tint & 0xFFFFFF | color & 0xFF000000, fade);
    }

    /** A grown strand still has to end in a point where the strand itself does. */
    private float grown(int i, float grow) {
        return hw[i] + grow * Fx.clamp01(hw[i] / (0.5f * scale));
    }

    private void ribbon(Batch out, int from, int to, float grow, float shrink, float spread, float ox, float oy, int tint, float fade, boolean dashed) {
        float dash = dashLength.f() * scale, period = dash + gapLength.f() * scale;
        double flow = dashFlow.f() * scale * now;
        for (int i = from; i < to - 1; i++) {
            if (!dashed) {
                piece(out, i, 0, 1, grow, shrink, spread, ox, oy, tint, fade);
                continue;
            }
            // Dashes are cut at their exact ends inside the piece, so they do not wobble as the curve is rebuilt.
            double high = qs[i], low = qs[i + 1], span = high - low;
            if (span <= 1e-6) continue;
            for (double s = low; s < high - 1e-6; ) {
                double phase = (s + flow) % period;
                if (phase < 0) phase += period;
                boolean on = phase < dash;
                double end = Math.min(high, s + (on ? dash - phase : period - phase) + 1e-7);
                if (on) piece(out, i, (float) ((high - end) / span), (float) ((high - s) / span), grow, shrink, spread, ox, oy, tint, fade);
                s = end;
            }
        }
        if (dashed) return;
        // Round ends: the head sits right under the cursor, where a square cut would show.
        cap(out, from, from + 1, grow, shrink, spread, ox, oy, tint, fade);
        cap(out, to - 1, to - 2, grow, shrink, spread, ox, oy, tint, fade);
    }

    /** The part of the ribbon between point i and i+1, from f0 to f1 of the way: a solid middle and a soft edge on each side. */
    private void piece(Batch out, int i, float f0, float f1, float grow, float shrink, float spread, float ox, float oy, int tint, float fade) {
        int j = i + 1;
        float hi = grown(i, grow), hj = grown(j, grow);
        int ci = tinted(col[i], tint, fade), cj = tinted(col[j], tint, fade);
        float ax = Fx.lerp(sx[i], sx[j], f0) + ox, ay = Fx.lerp(sy[i], sy[j], f0) + oy, bx = Fx.lerp(sx[i], sx[j], f1) + ox, by = Fx.lerp(sy[i], sy[j], f1) + oy;
        float anx = Fx.lerp(mx[i], mx[j], f0), any = Fx.lerp(my[i], my[j], f0), bnx = Fx.lerp(mx[i], mx[j], f1), bny = Fx.lerp(my[i], my[j], f1);
        float ah = Fx.lerp(hi, hj, f0), bh = Fx.lerp(hi, hj, f1);
        if (ah <= 0 && bh <= 0) return;
        int ac = Fx.mix(ci, cj, f0), bc = Fx.mix(ci, cj, f1);
        // A line thinner than its own soft edge is drawn fainter instead, which is what a thin line looks like.
        if (shrink > 0) {
            ac = Fx.alpha(ac, ah / shrink);
            bc = Fx.alpha(bc, bh / shrink);
        }
        float ai = Math.max(0, ah - shrink), bi = Math.max(0, bh - shrink), ao = ah + spread, bo = bh + spread;
        if (ai > 0 || bi > 0) out.quad(ax + anx * ai, ay + any * ai, ax - anx * ai, ay - any * ai, bx - bnx * bi, by - bny * bi, bx + bnx * bi, by + bny * bi, ac, ac, bc, bc);
        if (shrink + spread <= 0) return;
        int a0 = ac & 0xFFFFFF, b0 = bc & 0xFFFFFF;
        out.quad(ax + anx * ao, ay + any * ao, ax + anx * ai, ay + any * ai, bx + bnx * bi, by + bny * bi, bx + bnx * bo, by + bny * bo, a0, ac, bc, b0);
        out.quad(ax - anx * ao, ay - any * ao, ax - anx * ai, ay - any * ai, bx - bnx * bi, by - bny * bi, bx - bnx * bo, by - bny * bo, a0, ac, bc, b0);
    }

    /** Half a disc closing the ribbon at point i, bulging away from its neighbour. */
    private void cap(Batch out, int i, int neighbour, float grow, float shrink, float spread, float ox, float oy, int tint, float fade) {
        float half = grown(i, grow);
        if (half <= 0) return;
        float tx = sx[i] - sx[neighbour], ty = sy[i] - sy[neighbour], length = (float) Math.sqrt(tx * tx + ty * ty);
        if (length < 1e-4f) return;
        tx /= length;
        ty /= length;
        int color = tinted(col[i], tint, fade);
        if (shrink > 0) color = Fx.alpha(color, half / shrink);
        float inner = Math.max(0, half - shrink), outer = half + spread, cx = sx[i] + ox, cy = sy[i] + oy;
        int steps = Math.max(2, Math.min(12, (int) Math.ceil(half / pixel * 0.7f))), clear = color & 0xFFFFFF;
        float lastCos = 1, lastSin = 0;
        for (int n = 1; n <= steps; n++) {
            double angle = Math.PI * n / steps;
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
            // Directions sweep from one side of the ribbon over its tip to the other side.
            float ax = mx[i] * lastCos + tx * lastSin, ay = my[i] * lastCos + ty * lastSin, bx = mx[i] * cos + tx * sin, by = my[i] * cos + ty * sin;
            if (inner > 0) out.quad(cx, cy, cx + ax * inner, cy + ay * inner, cx + bx * inner, cy + by * inner, cx, cy, color, color, color, color);
            if (outer > inner) out.quad(cx + ax * inner, cy + ay * inner, cx + ax * outer, cy + ay * outer, cx + bx * outer, cy + by * outer, cx + bx * inner, cy + by * inner,
                color, clear, clear, color);
            lastCos = cos;
            lastSin = sin;
        }
    }

    private void pixels(Batch out, int from, int to, float grow, float ox, float oy, int tint, float fade) {
        float cell = Math.max(0.25f, pixelSize.f() * scale);
        int lastX = Integer.MIN_VALUE, lastY = 0, lastSize = 0;
        for (int i = from; i < to - 1; i++) {
            float dx = sx[i + 1] - sx[i], dy = sy[i + 1] - sy[i];
            // Half a block per step, so a diagonal never skips a block.
            int steps = Math.max(1, Math.min(64, (int) Math.ceil(Math.sqrt(dx * dx + dy * dy) / (cell * 0.5f))));
            for (int n = 0; n < steps; n++) {
                float f = n / (float) steps;
                int blocks = Math.max(1, Math.round(Fx.lerp(hw[i], hw[i + 1], f) * 2 / cell));
                int gx = (int) Math.floor((sx[i] + dx * f) / cell) - (blocks - 1) / 2, gy = (int) Math.floor((sy[i] + dy * f) / cell) - (blocks - 1) / 2;
                if (gx == lastX && gy == lastY && blocks == lastSize) continue;
                lastX = gx;
                lastY = gy;
                lastSize = blocks;
                float x0 = gx * cell + ox - grow, y0 = gy * cell + oy - grow, edge = blocks * cell + grow * 2;
                out.rect(x0, y0, x0 + edge, y0 + edge, tinted(Fx.mix(col[i], col[i + 1], f), tint, fade));
            }
        }
    }

    /** Dots or sprites at fixed distances along the whole path. A null {@code plain} means sprites. */
    private void marks(Batch plain, Batch sheet, Batch custom, int from, int to, float grow, float shrink, float spread, float ox, float oy, int tint, float fade) {
        double gap = Math.max(0.5, spacing.f() * scale);
        int shape = dotShape.i(), picture = stampSprite.i(), turn = stampRotation.i();
        float spin = stampSpin.f() * Fx.TAU / 360;
        for (int i = from; i < to - 1; i++) {
            double high = qs[i], low = qs[i + 1], span = high - low;
            if (span <= 1e-6) continue;
            for (long k = (long) Math.floor(high / gap); k * gap > low; k--) {
                float f = (float) ((high - k * gap) / span);
                float px = Fx.lerp(sx[i], sx[i + 1], f) + ox, py = Fx.lerp(sy[i], sy[i + 1], f) + oy;
                float half = Fx.lerp(hw[i], hw[i + 1], f);
                if (half <= 0) continue;
                half += grow;
                int color = tinted(Fx.mix(col[i], col[i + 1], f), tint, fade);
                if (plain == null) {
                    float angle = 0;
                    if (turn == 1) angle = (float) Math.atan2(sy[i] - sy[i + 1], sx[i] - sx[i + 1]) + Fx.TAU / 4;
                    else if (turn == 2) angle = (float) (now * spin) + Fx.hash((int) k) * Fx.TAU;
                    else if (turn == 3) angle = Fx.hash((int) k) * Fx.TAU;
                    Particles.stamp(picture, sheet, custom, px, py, half + spread - soft, angle, color);
                } else if (shape == 0) disc(plain, px, py, half * 1.41421f, 4, Fx.TAU / 8, color, shrink, spread);
                else if (shape == 1) disc(plain, px, py, half, 4, 0, color, shrink, spread);
                else disc(plain, px, py, half, Math.max(10, Math.min(40, (int) (half / pixel * 1.5f))), 0, color, shrink, spread);
            }
        }
    }

    /** A filled shape with {@code corners} corners at {@code radius} from its centre, solid inside and soft at the edge. */
    private static void disc(Batch out, float x, float y, float radius, int corners, float turn, int color, float shrink, float spread) {
        if (shrink > 0) color = Fx.alpha(color, radius / shrink);
        float inner = Math.max(0, radius - shrink), outer = radius + spread;
        int clear = color & 0xFFFFFF;
        float lastCos = (float) Math.cos(turn), lastSin = (float) Math.sin(turn);
        for (int n = 1; n <= corners; n++) {
            double angle = turn + n * (double) Fx.TAU / corners;
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
            if (inner > 0) out.quad(x, y, x + lastCos * inner, y + lastSin * inner, x + cos * inner, y + sin * inner, x, y, color, color, color, color);
            if (outer > inner) out.quad(x + lastCos * inner, y + lastSin * inner, x + lastCos * outer, y + lastSin * outer, x + cos * outer, y + sin * outer,
                x + cos * inner, y + sin * inner, color, clear, clear, color);
            lastCos = cos;
            lastSin = sin;
        }
    }

    private void ripples(Batch out) {
        float time = rippleTime.f() * 0.001f, reach = rippleRadius.f() * scale, line = rippleThickness.f() * scale;
        int rings = rippleCount.i(), shape = rippleShape.i();
        int rgb = rippleOwnColor.on() ? rippleColor.i() : headColor();
        for (int n = 0; n < RIPPLES; n++) {
            float progress = (float) ((now - rippleStart[n]) / time);
            if (progress < 0 || progress > 1 + rings * 0.18f) continue;
            for (int ring = 0; ring < rings; ring++) {
                float p = progress - ring * 0.18f;
                if (p <= 0 || p >= 1) continue;
                float radius = reach * rippleScale[n] * Fx.curve(2, p), thick = Math.max(0.25f, line * (1 - 0.5f * p));
                int color = Fx.alpha(rgb, (1 - p) * (1 - p) * master);
                ring(out, shape, rippleX[n], rippleY[n], radius, thick, color);
            }
        }
    }

    private void ring(Batch out, int shape, float x, float y, float radius, float thick, int color) {
        if (shape == 3) {
            // A circle out of blocks: walk around it and fill each block the line passes once.
            float cell = Math.max(1, thick);
            int steps = Math.max(8, Math.min(720, (int) Math.ceil(radius * Fx.TAU / (cell * 0.5f))));
            int lastX = Integer.MIN_VALUE, lastY = 0;
            for (int n = 0; n < steps; n++) {
                double angle = n * (double) Fx.TAU / steps;
                int gx = (int) Math.floor((x + Math.cos(angle) * radius) / cell), gy = (int) Math.floor((y + Math.sin(angle) * radius) / cell);
                if (gx == lastX && gy == lastY) continue;
                lastX = gx;
                lastY = gy;
                out.rect(gx * cell, gy * cell, (gx + 1) * cell, (gy + 1) * cell, color);
            }
            return;
        }
        // A square is a four-cornered ring turned by an eighth, with its corners pushed out to where a square's are.
        int corners = shape == 0 ? Math.max(16, Math.min(96, (int) (radius / pixel * 0.6f))) : 4;
        float turn = shape == 1 ? Fx.TAU / 8 : 0, stretch = shape == 1 ? 1.41421f : 1;
        float half = thick * 0.5f, middle = (radius - half) * stretch;
        if (soft > 0) color = Fx.alpha(color, half / soft);
        float inner = Math.max(0, half - soft) * stretch, outer = (half + soft) * stretch;
        int clear = color & 0xFFFFFF;
        float lastCos = (float) Math.cos(turn), lastSin = (float) Math.sin(turn);
        for (int n = 1; n <= corners; n++) {
            double angle = turn + n * (double) Fx.TAU / corners;
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
            band(out, x, y, lastCos, lastSin, cos, sin, middle - inner, middle + inner, color, color);
            if (soft > 0) {
                band(out, x, y, lastCos, lastSin, cos, sin, middle + inner, middle + outer, color, clear);
                band(out, x, y, lastCos, lastSin, cos, sin, Math.max(0, middle - outer), middle - inner, clear, color);
            }
            lastCos = cos;
            lastSin = sin;
        }
    }

    /** One slice of a ring between two directions, from radius r0 to r1. */
    private static void band(Batch out, float x, float y, float cos0, float sin0, float cos1, float sin1, float r0, float r1, int c0, int c1) {
        out.quad(x + cos0 * r0, y + sin0 * r0, x + cos0 * r1, y + sin0 * r1, x + cos1 * r1, y + sin1 * r1, x + cos1 * r0, y + sin1 * r0, c0, c1, c1, c0);
    }
}
