package lbsampler;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.*;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.PrintWriter;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.*;

/**
 * Local tool, never in the pack. /lbfort <first seed> <seconds> [no new check or map after this many seconds]
 * Looks for 0,0 on a river island (loop within 250, river at most 48 wide) inside a C of mountains (250 to 900 blocks away) on a big continent.
 * Cheapest test first. Hits go to server/local/sampler/fort.csv, the best 3 are drawn from the real height into exports/maps/fort-<seed>.png.
 */
class LbFort {
    static final int G = 12, M = 25, W = 2 * M + 1; // grid of 12 blocks, 300 blocks to each side
    record Hit(long seed, boolean closed, int size, int width, int widthMax, double share, int gap, int open, double linked, double score) {}

    static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("lbfort").requires(s -> s.hasPermission(4))
            .then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> {
                try { run(c.getSource(), StringArgumentType.getString(c, "args").trim().split("\\s+")); }
                catch (Throwable t) { t.printStackTrace(); LbSampler.say(c.getSource(), "lbfort failed: " + t); }
                return 1; })));
    }

    /** Only the cheap noises: building the full router takes most of the time per seed. */
    static NoiseGeneratorSettings slim(NoiseGeneratorSettings g) { DensityFunction z = DensityFunctions.zero(); NoiseRouter r = g.noiseRouter();
        return new NoiseGeneratorSettings(g.noiseSettings(), g.defaultBlock(), g.defaultFluid(), new NoiseRouter(z, z, z, z, z, z, r.continents(), r.erosion(), r.depth(), r.ridges(), z, z, z, z, z), g.surfaceRule(), g.spawnTarget(),
            g.seaLevel(), g.disableMobGeneration(), g.aquifersEnabled(), g.oreVeinsEnabled(), g.useLegacyRandomSource()); }

    interface Ground { int y(int x, int z); }

    /** Null = no island. Else {closed 1 or 0, size, river width p80, river width max}. A loop may have up to 2 of 36 directions without water (land bridge). */
    static int[] island(Ground g) {
        int miss = 0; double sum = 0;
        for (int q = 0; q < 36; q++) { double a = Math.toRadians(q * 130 % 360 + q / 36 * 5); int r = 36; // 130 degree steps: opposite sides early
            while (r <= 250 && g.y((int) (Math.cos(a) * r), (int) (Math.sin(a) * r)) >= LbTerrain.SEA) r += 12;
            if (r > 250 && ++miss > 2) return null; sum += Math.min(r, 250); if (r <= 36) return null; }
        boolean[][] dry = new boolean[W][W], isl = new boolean[W][W];
        for (int i = 0; i < W; i++) for (int k = 0; k < W; k++) dry[i][k] = g.y((i - M) * G, (k - M) * G) >= LbTerrain.SEA;
        ArrayDeque<int[]> q = new ArrayDeque<>(); q.add(new int[]{M, M}); isl[M][M] = true; int n = 0, lx = W, hx = 0, lz = W, hz = 0; boolean out = false;
        while (!q.isEmpty() && !out) { int[] p = q.poll(); n++; lx = Math.min(lx, p[0]); hx = Math.max(hx, p[0]); lz = Math.min(lz, p[1]); hz = Math.max(hz, p[1]);
            if (Math.hypot(p[0] - M, p[1] - M) * G > 250) out = true;
            for (int[] v : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) { int a = p[0] + v[0], b = p[1] + v[1]; if (a >= 0 && b >= 0 && a < W && b < W && dry[a][b] && !isl[a][b]) { isl[a][b] = true; q.add(new int[]{a, b}); } } }
        if (out) return new int[]{0, (int) (sum / 18), 0, 0};
        int size = Math.min(Math.min(hx - lx + 1, hz - lz + 1) * G, (int) (Math.sqrt(n * 4 / Math.PI) * G)); if (size < 100) return null;
        List<Integer> w = new ArrayList<>(); // river width: from each shore cell of the island to the nearest other land
        for (int i = 1; i < W - 1; i++) for (int k = 1; k < W - 1; k++) if (isl[i][k] && (!dry[i + 1][k] || !dry[i - 1][k] || !dry[i][k + 1] || !dry[i][k - 1])) { double d = 999;
            for (int a = Math.max(0, i - 12); a <= Math.min(W - 1, i + 12); a++) for (int b = Math.max(0, k - 12); b <= Math.min(W - 1, k + 12); b++) if (dry[a][b] && !isl[a][b]) d = Math.min(d, Math.hypot(a - i, b - k) * G - G);
            w.add((int) d); }
        int[] s = w.stream().mapToInt(v -> v).sorted().toArray();
        return new int[]{1, size, LbSampler.pct(s, 80), s[s.length - 1]};
    }

    static Hit test(long seed, NoiseGeneratorSettings set, net.minecraft.core.HolderGetter<net.minecraft.world.level.levelgen.synth.NormalNoise.NoiseParameters> noises, AtomicLong[] cnt) {
        NoiseRouter nr = RandomState.create(set, noises, seed).router(); cnt[0].incrementAndGet();
        if (LbTerrain.at(nr.continents(), 0, 64, 0) < -0.1 || Math.abs(LbTerrain.at(nr.ridges(), 0, 64, 0)) < 0.08 || LbTerrain.at(nr.erosion(), 0, 64, 0) < -0.05) return null;
        cnt[1].incrementAndGet(); int[] is = island((x, z) -> LbTerrain.base(nr, x, z)); if (is == null) return null;
        if (is[0] == 1) { cnt[2].incrementAndGet(); if (is[2] <= 48) cnt[3].incrementAndGet(); else if (is[2] > 72) return null; } else cnt[4].incrementAndGet();
        boolean[] m = new boolean[36]; int hits = 0;
        for (int d = 0; d < 36; d++) { double a = Math.toRadians(d * 10); for (int r = 250; r <= 900 && !m[d]; r += 50) { int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r);
            m[d] = LbTerrain.at(nr.erosion(), x, 64, z) < -0.05 && LbTerrain.base(nr, x, z) > 125; } if (m[d]) hits++; }
        int gap = 0, at = 0; for (int d = 0; d < 36; d++) { int l = 0; while (l < 36 && !m[(d + l) % 36]) l++; if (l > gap) { gap = l; at = d; } }
        double share = hits / 36.0; if (share < 0.5 || gap < 4 || gap > 13) return null;
        cnt[5].incrementAndGet(); if (share >= 0.65) cnt[6].incrementAndGet();
        double linked = LbSampler.row(seed, nr.continents(), true).linked(); if (linked >= 85) cnt[7].incrementAndGet();
        int other = 36 - hits - gap; // directions without mountains outside the one opening
        return new Hit(seed, is[0] == 1, is[1], is[2], is[3], share, gap * 10, (int) ((at + (gap - 1) / 2.0) * 10) % 360, linked,
            (linked >= 85 ? 2000 : 10 * linked) + (is[0] == 1 ? 1000 - 10 * Math.max(0, is[2] - 48) : 0) + (share >= 0.65 ? 500 : 0) + 100 * share - 8 * other + Math.min(40, is[1] / 6.0));
    }

    static String compass(int deg) { return new String[]{"east", "south-east", "south", "south-west", "west", "north-west", "north", "north-east"}[(int) Math.round(deg / 45.0) % 8]; }

    static void run(CommandSourceStack src, String[] a) throws Exception {
        var level = src.getServer().overworld(); var gen = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator(); var full = gen.generatorSettings().value(); var set = slim(full);
        var noises = level.registryAccess().lookupOrThrow(Registries.NOISE); long first = Long.parseLong(a[0]), end = System.nanoTime() + Long.parseLong(a[1]) * 1_000_000_000L, stop = a.length > 2 ? System.currentTimeMillis() + Long.parseLong(a[2]) * 1000 : Long.MAX_VALUE;
        AtomicLong[] cnt = Stream.generate(AtomicLong::new).limit(8).toArray(AtomicLong[]::new); AtomicLong next = new AtomicLong(first); List<Hit> hits = Collections.synchronizedList(new ArrayList<>());
        List<Thread> ts = new ArrayList<>(); for (int t = 0; t < Math.max(1, Runtime.getRuntime().availableProcessors() - 2); t++) { Thread th = new Thread(() -> { while (System.nanoTime() < end) { try { Hit h = test(next.getAndIncrement(), set, noises, cnt); if (h != null) hits.add(h); } catch (Throwable x) { x.printStackTrace(); return; } } }); th.start(); ts.add(th); }
        for (Thread t : ts) t.join();
        LbSampler.say(src, String.format("fort: %d seeds from %d | 0,0 low land %d | closed loop, island 100+ %d | river up to 48 %d | loop with land bridge %d | mountains 50%%+ with one gap %d (65%%+ %d) | continent 85%%+ %d", cnt[0].get(), first, cnt[1].get(), cnt[2].get(), cnt[3].get(), cnt[4].get(), cnt[5].get(), cnt[6].get(), cnt[7].get()));
        List<Hit> best = hits.stream().sorted(Comparator.comparingDouble(h -> -h.score)).toList(); Files.createDirectories(Path.of("local", "sampler"));
        try (PrintWriter w = new PrintWriter(Path.of("local", "sampler", "fort.csv").toFile())) { w.println("seed,closed,island,river80,riverMax,mountainShare,gapDegrees,opening,linked15,score");
            for (Hit h : best) w.printf(Locale.ROOT, "%d,%b,%d,%d,%d,%.2f,%d,%s,%.1f,%.0f%n", h.seed, h.closed, h.size, h.width, h.widthMax, h.share, h.gap, compass(h.open), h.linked, h.score); }
        record Real(Hit h, int[] is, int y) {} List<Real> real = new ArrayList<>();
        for (Hit h : best.subList(0, Math.min(6, best.size()))) { if (System.currentTimeMillis() > stop) break; RandomState rs = RandomState.create(full, noises, h.seed); int[][] y = new int[W][W];
            IntStream.range(0, W * W).parallel().forEach(p -> y[p / W][p % W] = gen.getBaseHeight((p / W - M) * G, (p % W - M) * G, Heightmap.Types.OCEAN_FLOOR_WG, level, rs));
            int[] is = island((x, z) -> y[Math.max(0, Math.min(W - 1, Math.round(x / (float) G) + M))][Math.max(0, Math.min(W - 1, Math.round(z / (float) G) + M))]); real.add(new Real(h, is, y[M][M]));
            LbSampler.say(src, String.format(Locale.ROOT, "fort %d: closed %b island %d river %d (max %d) mountains %.0f%% gap %d to %s linked %.1f | real: y0 %d %s", h.seed, h.closed, h.size, h.width, h.widthMax, 100 * h.share, h.gap, compass(h.open), h.linked, y[M][M], is == null ? "NO island" : "closed " + (is[0] == 1) + " island " + is[1] + " river " + is[2] + " (max " + is[3] + ")")); }
        real.sort(Comparator.comparingDouble(r -> -r.h.score - (r.is == null ? -3000 : r.is[0] * 2000 - (r.is[2] > 48 ? 300 : 0))));
        for (Real r : real.subList(0, Math.min(3, real.size()))) if (System.currentTimeMillis() < stop) draw(src, gen, level, r.h.seed, 2400, 8, 3, "fort-" + r.h.seed);
        if (!real.isEmpty() && System.currentTimeMillis() < stop) draw(src, gen, level, real.get(0).h.seed, 10000, 20, 2, "fort-" + real.get(0).h.seed + "-10000");
    }

    /** Height colours only: TerraBlender's biomes belong to the seed of the server, so biome colours would be wrong here. */
    static void draw(CommandSourceStack src, NoiseBasedChunkGenerator gen, net.minecraft.server.level.ServerLevel level, long seed, int area, int px, int zoom, String name) throws Exception {
        long t0 = System.nanoTime(); RandomState rs = RandomState.create(gen.generatorSettings().value(), level.registryAccess().lookupOrThrow(Registries.NOISE), seed); int n = area / px; int[][] h = new int[n + 1][n + 1];
        IntStream.range(0, (n + 1) * (n + 1)).parallel().forEach(p -> h[p / (n + 1)][p % (n + 1)] = gen.getBaseHeight(p / (n + 1) * px - area / 2, p % (n + 1) * px - area / 2, Heightmap.Types.OCEAN_FLOOR_WG, level, rs));
        int[][] ramp = {{63, 0x7FB25A}, {80, 0x9CC46A}, {105, 0xC9C27A}, {135, 0xA98B62}, {175, 0x8F8A86}, {230, 0xC9C9CC}, {300, 0xFFFFFF}};
        BufferedImage im = new BufferedImage(n * zoom, n * zoom + 64, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < n; i++) for (int k = 0; k < n; k++) { int y = h[i][k]; double[] c = new double[3];
            if (y < LbTerrain.SEA) { double d = Math.min(1, (LbTerrain.SEA - y) / 30.0); c = new double[]{80 - 55 * d, 150 - 80 * d, 225 - 75 * d}; }
            else { int s = 0; while (s < ramp.length - 2 && y >= ramp[s + 1][0]) s++; double f = Math.min(1, (y - ramp[s][0]) / (double) (ramp[s + 1][0] - ramp[s][0])), sh = Math.max(0.5, Math.min(1.3, 0.95 + 0.4 * (h[i + 1][k] + h[i][k + 1] - 2 * y) / px));
                for (int j = 0; j < 3; j++) { int u = ramp[s][1] >> 16 - 8 * j & 255, v = ramp[s + 1][1] >> 16 - 8 * j & 255; c[j] = (u + (v - u) * f) * sh; } }
            int rgb = LbTerrain.clamp(c[0]) << 16 | LbTerrain.clamp(c[1]) << 8 | LbTerrain.clamp(c[2]); for (int u = 0; u < zoom; u++) for (int v = 0; v < zoom; v++) im.setRGB(i * zoom + u, 64 + k * zoom + v, rgb); }
        Graphics2D g = im.createGraphics(); g.setColor(Color.WHITE); g.fillRect(0, 0, n * zoom, 64); g.setColor(Color.BLACK); g.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g.drawString("Seed " + seed + ", " + area + " x " + area + " blocks around 0,0, north is up. Circles: 250 and 900 blocks.", 8, 20);
        int lx = 8; for (int[] s : ramp) { g.setColor(new Color(s[1])); g.fillRect(lx, 34, 22, 16); g.setColor(Color.BLACK); g.drawString("y " + s[0], lx + 26, 47); lx += 82; } g.setColor(new Color(0x5096E1)); g.fillRect(lx, 34, 22, 16); g.setColor(Color.BLACK); g.drawString("water", lx + 26, 47);
        g.setColor(Color.RED); double f = zoom / (double) px; int o = n * zoom / 2; for (int r : new int[]{250, 900}) { int q = (int) (r * f); g.drawOval(o - q, 64 + o - q, 2 * q, 2 * q); } g.drawLine(o - 6, 64 + o, o + 6, 64 + o); g.drawLine(o, 58 + o, o, 70 + o); g.dispose();
        Path f2 = Path.of("..", "exports", "maps", name + ".png"); Files.createDirectories(f2.getParent()); javax.imageio.ImageIO.write(im, "png", f2.toFile());
        LbSampler.say(src, String.format(Locale.ROOT, "map %s in %.0f s", f2.toAbsolutePath().normalize(), (System.nanoTime() - t0) / 1e9));
    }
}
