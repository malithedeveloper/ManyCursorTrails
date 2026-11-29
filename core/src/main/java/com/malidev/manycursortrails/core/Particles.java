package com.malidev.manycursortrails.core;

import static com.malidev.manycursortrails.core.Options.*;

/** The particle pool. Plain arrays and no objects per particle, so a busy trail never makes the garbage collector pause the game. */
final class Particles {
    private static final int CAP = 2048;
    private static final float CELL = 1 / 8f, INSET = 0.01f / 64;

    private final float[] x = new float[CAP], y = new float[CAP], vx = new float[CAP], vy = new float[CAP];
    private final float[] life = new float[CAP], size0 = new float[CAP], size1 = new float[CAP], rot = new float[CAP], spin = new float[CAP];
    private final float[] alpha0 = new float[CAP], alpha1 = new float[CAP], seed = new float[CAP];
    private final double[] born = new double[CAP];
    private final int[] color0 = new int[CAP], color1 = new int[CAP];
    private final byte[] sprite = new byte[CAP], turn = new byte[CAP];
    int count;
    private int random = 0x9E3779B9;
    private double distanceDebt, timeDebt, idleDebt;

    void clear() {
        count = 0;
        distanceDebt = timeDebt = idleDebt = 0;
    }

    private float rnd() {
        random ^= random << 13;
        random ^= random >>> 17;
        random ^= random << 5;
        return (random & 0xFFFFFF) / (float) 0x1000000;
    }

    /**
     * Spawns what a piece of cursor travel earns: from (x0,y0) at time t0 to (x1,y1) at time t1. Particles are spread evenly
     * over the piece, so a slow frame gives the same line of particles as many fast ones.
     */
    void travel(float x0, float y0, double t0, float x1, float y1, double t1, float scale, float rate, int trailColor) {
        if (!particles.on()) return;
        float dx = x1 - x0, dy = y1 - y0, distance = (float) Math.sqrt(dx * dx + dy * dy);
        double dt = t1 - t0;
        if (dt <= 0) return;
        float cvx = (float) (dx / dt), cvy = (float) (dy / dt);
        float angle = (float) Math.atan2(dy, dx);
        boolean moving = distance / dt > 4 * scale;
        int mode = pEmit.i();
        if (moving && mode != 1) {
            float gap = Math.max(0.5f, pPerDistance.f() * scale / rate);
            distanceDebt += distance;
            while (distanceDebt >= gap) {
                distanceDebt -= gap;
                float f = distance <= 0 ? 1 : Fx.clamp01((float) (1 - distanceDebt / distance));
                spawn(x0 + dx * f, y0 + dy * f, t0 + dt * f, t1, angle, cvx, cvy, scale, pSprite.i(), pSpeed.f(), trailColor);
            }
        }
        if (moving && mode != 0) timeDebt += dt * pPerSecond.f() * rate;
        if (!moving) idleDebt += dt * pIdleRate.f() * rate;
        while (timeDebt >= 1 || idleDebt >= 1) {
            if (timeDebt >= 1) timeDebt -= 1;
            else idleDebt -= 1;
            float f = rnd();
            spawn(x0 + dx * f, y0 + dy * f, t0 + dt * f, t1, moving ? angle : rnd() * Fx.TAU, cvx, cvy, scale, pSprite.i(), pSpeed.f(), trailColor);
        }
    }

    /** A ring of particles thrown outwards from one spot. */
    void burst(float px, float py, double now, int amount, float speed, int spriteIndex, float scale, int trailColor) {
        for (int n = 0; n < amount; n++) {
            int at = spawn(px, py, now, now, 0, 0, 0, scale, spriteIndex, 0, trailColor);
            if (at < 0) return;
            float angle = (n + rnd() * 0.6f) / amount * Fx.TAU, v = speed * scale * (0.6f + rnd() * 0.4f);
            vx[at] = (float) Math.cos(angle) * v;
            vy[at] = (float) Math.sin(angle) * v;
        }
    }

    private int spawn(float px, float py, double birth, double now, float motion, float cvx, float cvy, float scale, int spriteIndex, float speed, int trailColor) {
        if (count >= Math.min(CAP, pMax.i())) return -1;
        int at = count++;
        float direction;
        float spread = (rnd() - 0.5f) * pSpread.f() * Fx.TAU / 360;
        switch (pDirection.i()) {
            case 1: direction = motion + (float) Math.PI + spread; break;
            case 2: direction = motion + spread; break;
            case 3: direction = -Fx.TAU / 4 + spread; break;
            case 4: direction = Fx.TAU / 4 + spread; break;
            case 5: direction = motion + (rnd() < 0.5f ? Fx.TAU / 4 : -Fx.TAU / 4) + spread; break;
            default: direction = rnd() * Fx.TAU;
        }
        float v = speed * scale * (1 - rnd() * pSpeedRandom.pct()), push = pInherit.pct();
        vx[at] = (float) Math.cos(direction) * v + cvx * push;
        vy[at] = (float) Math.sin(direction) * v + cvy * push;
        float radius = pSpawnRadius.f() * scale * (float) Math.sqrt(rnd()), around = rnd() * Fx.TAU;
        float lived = (float) (now - birth);
        x[at] = px + (float) Math.cos(around) * radius + vx[at] * lived;
        y[at] = py + (float) Math.sin(around) * radius + vy[at] * lived;
        born[at] = birth;
        life[at] = pLife.f() * 0.001f * (1 - rnd() * pLifeRandom.pct());
        float shrink = 1 - rnd() * pSizeRandom.pct();
        size0[at] = pSizeStart.f() * scale * shrink;
        size1[at] = pSizeEnd.f() * scale * shrink;
        alpha0[at] = pOpacityStart.pct();
        alpha1[at] = pOpacityEnd.pct();
        seed[at] = rnd();
        sprite[at] = (byte) spriteIndex;
        turn[at] = (byte) pRotation.i();
        rot[at] = turn[at] == 1 || turn[at] == 2 ? rnd() * Fx.TAU : 0;
        spin[at] = pSpin.f() * Fx.TAU / 360 * (0.6f + seed[at] * 0.8f);
        switch (pColorMode.i()) {
            case 1: color0[at] = color1[at] = pColorA.i(); break;
            case 2: color0[at] = pColorA.i(); color1[at] = pColorB.i(); break;
            case 3: color0[at] = color1[at] = Fx.hsv((float) (birth * 0.5), 0.85f, 1); break;
            case 4: color0[at] = color1[at] = Fx.hsv(rnd(), 0.8f, 1); break;
            default: color0[at] = color1[at] = trailColor | 0xFF000000;
        }
        return at;
    }

    void update(double now, float dt, float cursorX, float cursorY, float width, float height, float scale) {
        float gravity = pGravity.f() * scale, turbulence = pTurbulence.f() * scale, pull = pAttract.f() * scale;
        float keep = (float) Math.exp(-pDrag.f() * dt);
        boolean bounce = pBounce.on();
        for (int n = count - 1; n >= 0; n--) {
            if (now - born[n] >= life[n]) {
                remove(n);
                continue;
            }
            float ax = 0, ay = gravity;
            if (turbulence != 0) {
                double phase = seed[n] * 512 + now * 1.3;
                ax += turbulence * (Fx.noise(phase, 11) * 2 - 1);
                ay += turbulence * (Fx.noise(phase + 77.7, 23) * 2 - 1);
            }
            if (pull != 0) {
                float dx = cursorX - x[n], dy = cursorY - y[n], far = (float) Math.sqrt(dx * dx + dy * dy);
                if (far > 1e-3f) {
                    ax += dx / far * pull;
                    ay += dy / far * pull;
                }
            }
            vx[n] = (vx[n] + ax * dt) * keep;
            vy[n] = (vy[n] + ay * dt) * keep;
            x[n] += vx[n] * dt;
            y[n] += vy[n] * dt;
            if (bounce) {
                if (x[n] < 0 && vx[n] < 0 || x[n] > width && vx[n] > 0) vx[n] *= -0.7f;
                if (y[n] < 0 && vy[n] < 0 || y[n] > height && vy[n] > 0) vy[n] *= -0.7f;
            }
        }
    }

    private void remove(int n) {
        int last = --count;
        x[n] = x[last]; y[n] = y[last]; vx[n] = vx[last]; vy[n] = vy[last];
        life[n] = life[last]; size0[n] = size0[last]; size1[n] = size1[last]; rot[n] = rot[last]; spin[n] = spin[last];
        alpha0[n] = alpha0[last]; alpha1[n] = alpha1[last]; seed[n] = seed[last]; born[n] = born[last];
        color0[n] = color0[last]; color1[n] = color1[last]; sprite[n] = sprite[last]; turn[n] = turn[last];
    }

    void render(double now, Batch sheet, Batch custom, float master) {
        float twinkle = pTwinkle.pct();
        boolean snap = pSnap.on();
        for (int n = 0; n < count; n++) {
            float age = (float) (now - born[n]), f = Fx.clamp01(age / life[n]);
            float opacity = Fx.lerp(alpha0[n], alpha1[n], f) * master;
            if (twinkle > 0) opacity *= 1 - twinkle * Fx.noise(now * 7 + seed[n] * 512, 41);
            int color = Fx.alpha(Fx.mix(color0[n], color1[n], f), opacity);
            float half = Fx.lerp(size0[n], size1[n], f) * 0.5f;
            if (half <= 0 || color >>> 24 == 0) continue;
            float angle = rot[n];
            if (turn[n] == 2) angle += spin[n] * age;
            else if (turn[n] == 3) angle = (float) Math.atan2(vy[n], vx[n]) + Fx.TAU / 4;
            float px = x[n], py = y[n];
            if (snap) {
                px = Math.round(px);
                py = Math.round(py);
            }
            stamp(sprite[n], sheet, custom, px, py, half, angle, color);
        }
    }

    /** Draws one picture of the sprite sheet, or the custom image for the last index. */
    static void stamp(int index, Batch sheet, Batch custom, float px, float py, float half, float angle, int color) {
        if (index == CUSTOM_SPRITE) {
            custom.sprite(px, py, half, angle, 0, 0, 1, 1, color);
            return;
        }
        float u = (index & 7) * CELL, v = (index >> 3) * CELL;
        sheet.sprite(px, py, half, angle, u + INSET, v + INSET, u + CELL - INSET, v + CELL - INSET, color);
    }
}
