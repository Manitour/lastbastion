package lastbastion.core.grind.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;

/** Screen effects of the grind result: shake, flash and sparks, drawn with fills. Times in ms of the client clock. */
final class GrindFx {
    private static final class Spark {
        float x, y, vx, vy, life, max;
        int color, size;
        boolean gem;
    }

    private final List<Spark> sparks = new ArrayList<>();
    private final Random random = new Random();
    private long last = -1;
    private float shakeAmp, shakeLeft, shakeTotal;
    private int flashColor;
    private float flashLeft, flashTotal;

    /** Advance by the real time since the last frame. */
    void update() {
        long now = System.nanoTime();
        float dt = last < 0 ? 0 : Math.min(100, (now - last) / 1_000_000f);
        last = now;
        shakeLeft = Math.max(0, shakeLeft - dt);
        flashLeft = Math.max(0, flashLeft - dt);
        float s = dt / 1000f;
        for (Iterator<Spark> it = sparks.iterator(); it.hasNext(); ) {
            Spark p = it.next();
            p.life -= dt;
            if (p.life <= 0) {
                it.remove();
                continue;
            }
            p.x += p.vx * s;
            p.y += p.vy * s;
            p.vy += (p.gem ? 260 : 420) * s;
            p.vx *= 1 - 1.5f * s;
        }
    }

    /** Current shake offset in GUI pixels. */
    float[] shake() {
        if (shakeLeft <= 0) return new float[] {0, 0};
        float a = shakeAmp * shakeLeft / shakeTotal;
        return new float[] {(random.nextFloat() * 2 - 1) * a, (random.nextFloat() * 2 - 1) * a};
    }

    void shake(float amp, float ms) {
        shakeAmp = amp;
        shakeLeft = shakeTotal = ms;
    }

    void flash(int rgb, float ms) {
        flashColor = rgb & 0xFFFFFF;
        flashLeft = flashTotal = ms;
    }

    /** A burst of sparks from (x, y): speed in px per second, colors picked at random. */
    void burst(float x, float y, int count, float speed, int... colors) {
        for (int n = 0; n < count; n++) {
            Spark p = new Spark();
            double ang = random.nextDouble() * Math.PI * 2;
            float v = speed * (0.35f + random.nextFloat() * 0.65f);
            p.x = x;
            p.y = y;
            p.vx = (float) Math.cos(ang) * v;
            p.vy = (float) Math.sin(ang) * v - speed * 0.35f;
            p.life = p.max = 350 + random.nextInt(450);
            p.color = colors[random.nextInt(colors.length)];
            p.size = random.nextInt(4) == 0 ? 2 : 1;
            sparks.add(p);
        }
    }

    /** Gems flying out of the weapon: bigger, slower, longer. */
    void gems(float x, float y, int count, int color) {
        for (int n = 0; n < count; n++) {
            Spark p = new Spark();
            p.x = x;
            p.y = y;
            p.vx = (random.nextFloat() * 2 - 1) * 90;
            p.vy = -110 - random.nextFloat() * 80;
            p.life = p.max = 1100 + random.nextInt(300);
            p.color = color;
            p.size = 3;
            p.gem = true;
            sparks.add(p);
        }
    }

    boolean busy() {
        return !sparks.isEmpty() || shakeLeft > 0 || flashLeft > 0;
    }

    /** Flash over the area, then the sparks. */
    void render(GuiGraphics g, int x0, int y0, int x1, int y1) {
        if (flashLeft > 0) {
            int alpha = (int) (110 * flashLeft / flashTotal);
            g.fill(x0, y0, x1, y1, alpha << 24 | flashColor);
        }
        for (Spark p : sparks) {
            int alpha = (int) (255 * Math.min(1, p.life / (p.max * 0.4f)));
            int c = alpha << 24 | (p.color & 0xFFFFFF);
            int x = Math.round(p.x), y = Math.round(p.y);
            if (p.gem) {
                // small diamond with a light core
                g.fill(x - 1, y - 2, x + 2, y + 3, c);
                g.fill(x - 2, y - 1, x + 3, y + 2, c);
                g.fill(x, y - 1, x + 1, y, alpha << 24 | 0xFFFFFF);
            } else {
                g.fill(x, y, x + p.size, y + p.size, c);
            }
        }
    }
}
