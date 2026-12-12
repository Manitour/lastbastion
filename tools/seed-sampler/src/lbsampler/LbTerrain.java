package lbsampler;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.*;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.stream.*;

/**
 * Local tool, never in the pack. Both use the config and the data of the running server, so old and new values need one boot each.
 * /lbstat <first seed> <count>   water, mountains, flat land, hills, plateaus and slopes within 5,000
 * /lbmap <file name> [blocks per pixel]   PNG of 10,000 x 10,000 around 0,0 for the seed of the server, into exports/maps/
 */
class LbTerrain {
    static final int SEA = 63;

    static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("lbstat").requires(s -> s.hasPermission(4))
            .then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> {
                try { stat(c.getSource(), StringArgumentType.getString(c, "args").trim().split("\\s+")); }
                catch (Throwable t) { t.printStackTrace(); LbSampler.say(c.getSource(), "lbstat failed: " + t); }
                return 1; })));
        e.getDispatcher().register(Commands.literal("lbmap").requires(s -> s.hasPermission(4))
            .then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> {
                try { map(c.getSource(), StringArgumentType.getString(c, "args").trim().split("\\s+")); }
                catch (Throwable t) { t.printStackTrace(); LbSampler.say(c.getSource(), "lbmap failed: " + t); }
                return 1; })));
    }

    static double at(DensityFunction f, int x, int y, int z) { return f.compute(new DensityFunction.SinglePointContext(x, y, z)); }

    /** Ground height from the 2D terrain shape, without jaggedness and small 3D noise: about 100 times faster than the real height. The depth is cut off at 1.5 (192 blocks), so it is read in the middle. */
    static int base(NoiseRouter nr, int x, int z) { return (int) Math.round(192 + at(nr.depth(), x, 192, z) * 128); }

    static class Acc {
        long land, water, river, mountain, flat, hill, plateauRegion, plateau, flatRegion, crossings, lineLand, h130, h200;
        double waterWidth; int max; List<Integer> step = new ArrayList<>(), mstep = new ArrayList<>(), mesa = new ArrayList<>(); double line;
        void add(Acc o) { land += o.land; water += o.water; river += o.river; mountain += o.mountain; flat += o.flat; hill += o.hill; plateauRegion += o.plateauRegion; plateau += o.plateau;
            flatRegion += o.flatRegion; crossings += o.crossings; lineLand += o.lineLand; h130 += o.h130; h200 += o.h200; waterWidth += o.waterWidth; max = Math.max(max, o.max); step.addAll(o.step); mstep.addAll(o.mstep); mesa.addAll(o.mesa); }
    }

    static void stat(CommandSourceStack src, String[] a) {
        ServerLevel level = src.getServer().overworld();
        NoiseBasedChunkGenerator gen = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var noises = level.registryAccess().lookupOrThrow(Registries.NOISE);
        long first = Long.parseLong(a[0]); int count = Integer.parseInt(a[1]); long t0 = System.nanoTime();
        Acc sum = new Acc(); List<Integer> peaks = new ArrayList<>();
        LongStream.range(first, first + count).parallel().mapToObj(seed -> {
            Acc r = new Acc(); RandomState rs = RandomState.create(gen.generatorSettings().value(), noises, seed); NoiseRouter nr = rs.router(); List<int[]> top = new ArrayList<>();
            for (int i = 0; i < 40; i++) for (int k = 0; k < 40; k++) {
                int x = (i - 20) * 250 + 125, z = (k - 20) * 250 + 125;
                if (at(nr.continents(), x, 64, z) < LbSampler.COAST) continue;
                int[] h = new int[7]; int[][] d = {{0, 0}, {40, 0}, {-40, 0}, {0, 40}, {0, -40}, {16, 0}, {0, 16}};
                for (int j = 0; j < 7; j++) h[j] = base(nr, x + d[j][0], z + d[j][1]);
                int lo = 999, hi = 0; for (int j = 0; j < 5; j++) { lo = Math.min(lo, h[j]); hi = Math.max(hi, h[j]); }
                int st = Math.max(Math.abs(h[5] - h[0]), Math.abs(h[6] - h[0])); double er = at(nr.erosion(), x, 64, z);
                r.land++; top.add(new int[]{h[0], x, z}); if (h[0] > 130) r.h130++; if (h[0] > 200) r.h200++;
                boolean wet = h[0] < SEA; if (wet) { r.water++; if (Math.abs(at(nr.ridges(), x, 64, z)) < 0.1) r.river++; }
                // Tectonic gives each region its own erosion value: below -0.05 mountains, near 0 plateaus, 0.3 low land.
                if (er < -0.05) { r.mountain++; r.mstep.add(st); }
                else if (er < 0.15) { r.plateauRegion++; if (Math.abs(er) < 0.002 && lo > SEA + 2) (at(nr.temperature(), x, 64, z) > 0.55 ? r.mesa : r.step).add(st); if (h[0] > 95) r.plateau++; }
                else r.flatRegion++;
                if (!wet && er >= -0.05) { if (hi - lo <= 6) r.flat++; else if (hi - lo <= 40 && h[0] <= 130) r.hill++; }
            }
            // Real height with jaggedness at the 12 highest points, for the peaks.
            top.sort((p, q) -> q[0] - p[0]); for (int[] p : top.subList(0, Math.min(12, top.size()))) r.max = Math.max(r.max, gen.getBaseHeight(p[1], p[2], Heightmap.Types.OCEAN_FLOOR_WG, level, rs));
            // Straight lines of 10,000: how often you meet water. 
            for (int l = 0; l < 10; l++) { int run = 0;
                for (int i = -312; i < 312; i++) { int p = i * 16, q = (l / 2 - 2) * 2000, x = l % 2 == 0 ? p : q, z = l % 2 == 0 ? q : p;
                    if (at(nr.continents(), x, 64, z) < LbSampler.COAST) { run = 0; continue; }
                    r.lineLand++; boolean w = base(nr, x, z) < SEA;
                    if (w) run++; else if (run > 0) { r.crossings++; r.waterWidth += run * 16; run = 0; } } }
            return r; }).toList().forEach(r -> { sum.add(r); peaks.add(r.max); });
        double n = sum.land / 100.0; int[] ms = sum.mstep.stream().mapToInt(v -> v).sorted().toArray(), pk = peaks.stream().mapToInt(v -> v).sorted().toArray();
        LbSampler.say(src, String.format(Locale.ROOT, "stat %d seeds, share of land: water %.1f%% (river %.1f%%, lake and wetland %.1f%%) | mountains %.1f%% (above 130 %.1f%%, above 200 %.1f%%) | low land region %.1f%%, plateau region %.1f%%, high plateau %.1f%% | flat %.1f%%, hills %.1f%%",
            count, sum.water / n, sum.river / n, (sum.water - sum.river) / n, sum.mountain / n, sum.h130 / n, sum.h200 / n, sum.flatRegion / n, sum.plateauRegion / n, sum.plateau / n, sum.flat / n, sum.hill / n));
        LbSampler.say(src, String.format(Locale.ROOT, "stat water on a line: %.2f per 1,000 blocks, mean width %.0f | rise over 16 blocks: plateau %s, hot mesa %s, mountain p50 %d p90 %d p99 %d | highest point per seed: p10 %d p50 %d p90 %d max %d | %.0f s",
            1000.0 * sum.crossings / (sum.lineLand * 16), sum.waterWidth / Math.max(1, sum.crossings), steps(sum.step), steps(sum.mesa),
            LbSampler.pct(ms, 50), LbSampler.pct(ms, 90), LbSampler.pct(ms, 99), LbSampler.pct(pk, 10), LbSampler.pct(pk, 50), LbSampler.pct(pk, 90), pk[pk.length - 1], (System.nanoTime() - t0) / 1e9));
    }

    static String steps(List<Integer> l) { int[] s = l.stream().mapToInt(v -> v).sorted().toArray(); int n = s.length;
        return String.format(Locale.ROOT, "n%d p50 %d p75 %d p90 %d p95 %d p99 %d max %d over 12: %.1f%%", n, LbSampler.pct(s, 50), LbSampler.pct(s, 75), LbSampler.pct(s, 90), LbSampler.pct(s, 95), LbSampler.pct(s, 99), n == 0 ? 0 : s[n - 1], 100.0 * Arrays.stream(s).filter(v -> v > 12).count() / Math.max(1, n)); }

    static final String[][] GROUPS = {
        {"Ocean", "2F5FA8", "ocean"}, {"River", "4F8FD8", "river"}, {"Beach and shore", "E8DDA0", "beach|shore|dune_beach|gravel"},
        {"Swamp and wetland", "4C6B4A", "swamp|bog|marsh|wetland|fen|mangrove|bayou|mire|muskeg|floodplain|wasteland"}, {"Snow and ice", "EAF2F7", "snow|frozen|ice|glaci|frost|winter|siberian|alpine|cold_desert|tundra|auroral"},
        {"Badlands and volcano", "C4643A", "badlands|mesa|volcan|canyon|basalt|painted|bryce|crag|rocky_shrub|red_oasis|outback"}, {"Desert", "E6C66A", "desert|oasis|dune|sand"},
        {"Savanna and dry land", "B9A845", "savanna|steppe|shrub|brush|scrub|prairie|arid|dryland|chaparral"}, {"Jungle and rainforest", "2E8B2E", "jungle|rainforest|tropic|amethyst"},
        {"Taiga and conifers", "3C7259", "taiga|conifer|spruce|pine|fir_|redwood|highland"}, {"Mountain", "9A9690", "peak|mountain|slope|stony|windswept|cliff|caldera|scarlet|haze|hill|rock|jade|emerald"},
        {"Forest", "4FA04A", "forest|wood|grove|orchard|birch|maple|thicket|garden|lavender|sakura|blossom|valley"}, {"Plains and meadow", "9CCB62", "plain|meadow|field|grass|pasture|clover|heath|moor|lush"}, {"Other", "B080B0", ""}};

    static int group(String id) { String p = id.substring(id.indexOf(':') + 1); for (int g = 0; g < GROUPS.length - 1; g++) for (String w : GROUPS[g][2].split("\\|")) if (p.contains(w)) return g; return GROUPS.length - 1; }

    static void map(CommandSourceStack src, String[] a) throws Exception {
        System.setProperty("java.awt.headless", "true");
        ServerLevel level = src.getServer().overworld(); NoiseBasedChunkGenerator gen = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        RandomState rs = level.getChunkSource().randomState(); var bs = gen.getBiomeSource(); int px = a.length > 1 ? Integer.parseInt(a[1]) : 8, n = 10000 / px, m = 30; long t0 = System.nanoTime();
        int[][] h = new int[n + 1][n + 1]; String[][] b = new String[n][n];
        IntStream.range(0, (n + 1) * (n + 1)).parallel().forEach(p -> { int i = p / (n + 1), k = p % (n + 1), x = i * px - 5000, z = k * px - 5000;
            h[i][k] = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs);
            if (i < n && k < n) b[i][k] = bs.getNoiseBiome(x >> 2, Math.max(h[i][k], SEA) >> 2, z >> 2, rs.sampler()).unwrapKey().get().location().toString(); });
        BufferedImage im = new BufferedImage(n + 2 * m + 290, n + 2 * m, BufferedImage.TYPE_INT_RGB); Graphics2D g = im.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); g.setColor(Color.WHITE); g.fillRect(0, 0, im.getWidth(), im.getHeight());
        long[] cnt = new long[GROUPS.length]; long wet = 0, high = 0; int top = 0; Map<String, Integer> kinds = new HashMap<>();
        for (int i = 0; i < n; i++) for (int k = 0; k < n; k++) {
            int y = h[i][k], gr = group(b[i][k]); cnt[gr]++; kinds.merge(b[i][k], 1, Integer::sum); if (y > 130) high++; top = Math.max(top, y);
            double r, gg, bl;
            if (y < SEA) { wet++; double d = Math.min(1, (SEA - y) / 35.0); r = 95 - 65 * d; gg = 160 - 85 * d; bl = 225 - 75 * d; }
            else {
                int c = Integer.parseInt(GROUPS[gr][1], 16), v = (b[i][k].hashCode() * 31 >>> 8) % 25 - 12; // small tint per biome, so that neighbours of the same group differ
                double s = (h[i + 1][k] - y + h[i][k + 1] - y) / (double) px, sh = Math.max(0.45, Math.min(1.35, 0.95 + 0.45 * s)) ;
                double lift = Math.max(0, Math.min(0.45, (y - 110) / 300.0));
                r = (((c >> 16 & 255) + v) * (1 - lift) + 255 * lift) * sh; gg = (((c >> 8 & 255) + v) * (1 - lift) + 250 * lift) * sh; bl = (((c & 255) + v) * (1 - lift) + 245 * lift) * sh; }
            im.setRGB(m + i, m + k, clamp(r) << 16 | clamp(gg) << 8 | clamp(bl)); }
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        for (int v = -5000; v <= 5000; v += 1000) { int p = m + (v + 5000) / px; g.setColor(new Color(0, 0, 0, 40)); g.drawLine(p, m, p, m + n); g.drawLine(m, p, m + n, p); g.setColor(Color.BLACK);
            if (v < 5000) { g.drawString("" + v, p + 2, m - 5); g.drawString(v / 1000 + "k", 3, p + 12); } }
        int o = m + 5000 / px; g.setColor(Color.RED); g.setStroke(new BasicStroke(2)); g.drawLine(o - 12, o, o + 12, o); g.drawLine(o, o - 12, o, o + 12); g.drawOval(o - 400 / px, o - 400 / px, 800 / px, 800 / px);
        int lx = 2 * m + n, ly = m + 14; g.setColor(Color.BLACK); g.setFont(new Font("SansSerif", Font.BOLD, 16)); g.drawString(a[0], lx, ly); g.setFont(new Font("SansSerif", Font.PLAIN, 13));
        String[] info = {"Seed " + level.getSeed(), "10,000 x 10,000 blocks, north is up", "1 pixel = " + px + " blocks, grid 1,000", "Red: 0,0 and the castle zone (400)", "", "Water " + pc(wet, n) + ", above y 130 " + pc(high, n), "Highest point y " + top + ", " + kinds.size() + " biomes", "", "Lighter = higher, dark slopes face", "away from the light", ""};
        for (String s : info) g.drawString(s, lx, ly += 20);
        g.setColor(new Color(95, 160, 225)); g.fillRect(lx, ly += 6, 24, 16); g.setColor(new Color(30, 75, 150)); g.fillRect(lx + 24, ly, 24, 16); g.setColor(Color.BLACK); g.drawString("Water, shallow to deep", lx + 56, ly + 13); ly += 22;
        for (int q = 2; q < GROUPS.length; q++) if (cnt[q] > 0) { g.setColor(new Color(Integer.parseInt(GROUPS[q][1], 16))); g.fillRect(lx, ly, 48, 16); g.setColor(Color.BLACK); g.drawRect(lx, ly, 48, 16); g.drawString(GROUPS[q][0] + " " + pc(cnt[q], n), lx + 56, ly + 13); ly += 22; }
        ly += 24; g.drawString("Largest biomes:", lx, ly);
        for (var en : kinds.entrySet().stream().filter(x -> group(x.getKey()) > 1).sorted((x, y) -> y.getValue() - x.getValue()).limit(14).toList()) g.drawString(en.getKey().replaceAll(".*:", "").replace('_', ' ') + " " + pc(en.getValue(), n), lx, ly += 18);
        g.dispose(); Path dir = Path.of("..", "exports", "maps"); Files.createDirectories(dir); Path f = dir.resolve(a[0] + ".png"); javax.imageio.ImageIO.write(im, "png", f.toFile());
        LbSampler.say(src, String.format(Locale.ROOT, "map %s in %.0f s, water %s, above 130 %s, highest %d, %d biomes, other: %s", f.toAbsolutePath().normalize(), (System.nanoTime() - t0) / 1e9, pc(wet, n), pc(high, n), top, kinds.size(),
            kinds.keySet().stream().filter(x -> group(x) == GROUPS.length - 1).sorted().collect(Collectors.joining(" "))));
    }
    static String pc(long v, int n) { return String.format(Locale.ROOT, "%.1f%%", 100.0 * v / ((long) n * n)); }
    static int clamp(double v) { return (int) Math.max(0, Math.min(255, v)); }
}
