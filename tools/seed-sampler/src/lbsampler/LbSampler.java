package lbsampler;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import dev.worldgen.tectonic.Tectonic;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.io.PrintWriter;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/**
 * Local tool, never in the pack. Judges seeds from the continentalness noise without generating chunks.
 * /lbsample <offset> <continents scale> <first seed> <count>   ("cfg" for offset and scale = values of the config)
 * /lbcheck <radius>   generates chunks around the nearest sea (13 x 13 grid, at least 64 blocks apart) and compares them with the noise
 * Seed rows go to server/local/sampler/<offset>_<scale>.csv
 */
@Mod("lbsampler")
public class LbSampler {
    static final double COAST = -0.19;
    static final int STEP = 250, R = 15000, N = 2 * R / STEP + 1, C = N / 2;

    public LbSampler() { NeoForge.EVENT_BUS.addListener(LbSampler::commands); NeoForge.EVENT_BUS.addListener(LbTerrain::commands); NeoForge.EVENT_BUS.addListener(LbFort::commands); NeoForge.EVENT_BUS.addListener(LbClimate::commands); NeoForge.EVENT_BUS.addListener(LbSpot::commands); NeoForge.EVENT_BUS.addListener(LbStruct::commands); NeoForge.EVENT_BUS.addListener(LbWhy::commands); }

    static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("lbsample").requires(s -> s.hasPermission(4))
            .then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> {
                try { sample(c.getSource(), StringArgumentType.getString(c, "args").trim().split("\\s+")); }
                catch (Throwable t) { t.printStackTrace(); say(c.getSource(), "lbsample failed: " + t); }
                return 1; })));
        e.getDispatcher().register(Commands.literal("lbhill").requires(s -> s.hasPermission(4))
            .then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> {
                try { hill(c.getSource(), StringArgumentType.getString(c, "args").trim().split("\\s+")); }
                catch (Throwable t) { t.printStackTrace(); say(c.getSource(), "lbhill failed: " + t); }
                return 1; })));
        e.getDispatcher().register(Commands.literal("lbheight").requires(s -> s.hasPermission(4))
            .then(Commands.argument("seeds", IntegerArgumentType.integer(1)).executes(c -> {
                try { height(c.getSource(), IntegerArgumentType.getInteger(c, "seeds")); }
                catch (Throwable t) { t.printStackTrace(); say(c.getSource(), "lbheight failed: " + t); }
                return 1; })));
        // /lbbiome: how far you walk on a straight line before the biome changes, for the seed of the server (rivers and shores are skipped)
        e.getDispatcher().register(Commands.literal("lbbiome").requires(s -> s.hasPermission(4)).executes(c -> { biome(c.getSource()); return 1; }));
        // /lbres <path in data/minecraft>: size and first pack of a data file, to see which mod or overlay wins
        e.getDispatcher().register(Commands.literal("lbres").requires(s -> s.hasPermission(4))
            .then(Commands.argument("id", StringArgumentType.greedyString()).executes(c -> {
                var r = c.getSource().getServer().getResourceManager().getResource(net.minecraft.resources.ResourceLocation.parse(StringArgumentType.getString(c, "id")));
                try { say(c.getSource(), r.isEmpty() ? "none" : r.get().sourcePackId() + " " + r.get().open().readAllBytes().length + " bytes"); } catch (java.io.IOException x) { say(c.getSource(), "lbres failed: " + x); }
                return 1; })));
        e.getDispatcher().register(Commands.literal("lbcheck").requires(s -> s.hasPermission(4))
            .then(Commands.argument("radius", IntegerArgumentType.integer(64)).executes(c -> {
                try { check(c.getSource(), IntegerArgumentType.getInteger(c, "radius")); }
                catch (Throwable t) { t.printStackTrace(); say(c.getSource(), "lbcheck failed: " + t); }
                return 1; })));
    }

    static void say(CommandSourceStack s, String m) { s.sendSuccess(() -> Component.literal("[sampler] " + m), false); }

    record Row(long seed, double land5, double land15, double deep15, int ocean, int[] chords, int[] runs, int far, double linked, double linked5, double loose) {}

    static NoiseGeneratorSettings variant(NoiseGeneratorSettings g, String off, String scale) {
        if (off.equals("cfg")) return g;
        double o = Double.parseDouble(off), sc = Double.parseDouble(scale);
        // Tectonic's own functions turn into vanilla ones inside mapAll, so match on the result: the only constant with the
        // value of ocean_offset, and the shifted noise that uses the continentalness noise.
        double o0 = Tectonic.CONFIG.getState().getValue("ocean_offset"); int[] hit = new int[2];
        DensityFunction c = g.noiseRouter().continents().mapAll(f -> {
            if (f.minValue() == o0 && f.maxValue() == o0) { hit[0]++; return DensityFunctions.constant(o); }
            if (f.getClass().getSimpleName().equals("ShiftedNoise")) {
                var h = (DensityFunction.NoiseHolder) part(f, "noise");
                if (h.noiseData().unwrapKey().map(k -> k.location().getPath().equals("parameter/continentalness")).orElse(false)) {
                    hit[1]++;
                    return DensityFunctions.shiftedNoise2d((DensityFunction) part(f, "shiftX"), (DensityFunction) part(f, "shiftZ"), sc, h.noiseData());
                }
            }
            return f;
        });
        if (hit[0] == 0 || hit[1] == 0) throw new IllegalStateException("offset or scale not found in the noise tree: " + hit[0] + " " + hit[1]);
        DensityFunction z = DensityFunctions.zero();
        NoiseRouter r = new NoiseRouter(z, z, z, z, z, z, c, z, z, z, z, z, z, z, z);
        return new NoiseGeneratorSettings(g.noiseSettings(), g.defaultBlock(), g.defaultFluid(), r, g.surfaceRule(), g.spawnTarget(),
            g.seaLevel(), g.disableMobGeneration(), g.aquifersEnabled(), g.oreVeinsEnabled(), g.useLegacyRandomSource());
    }

    static Object part(Object record, String name) {
        try { var m = record.getClass().getDeclaredMethod(name); m.setAccessible(true); return m.invoke(record); }
        catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }

    static void sample(CommandSourceStack src, String[] a) throws Exception {
        ServerLevel level = src.getServer().overworld();
        NoiseGeneratorSettings base = ((NoiseBasedChunkGenerator) level.getChunkSource().getGenerator()).generatorSettings().value();
        NoiseGeneratorSettings g = variant(base, a[0], a[1]);
        long first = Long.parseLong(a[2]); int count = Integer.parseInt(a[3]);
        var noises = level.registryAccess().lookupOrThrow(Registries.NOISE);
        long t0 = System.nanoTime();
        List<Row> rows = LongStream.range(first, first + count).parallel()
            .mapToObj(s -> row(s, RandomState.create(g, noises, s).router().continents(), true)).collect(Collectors.toList());
        double sec = (System.nanoTime() - t0) / 1e9;
        Path dir = Path.of("local", "sampler"); Files.createDirectories(dir);
        try (PrintWriter w = new PrintWriter(dir.resolve(a[0] + "_" + a[1] + ".csv").toFile())) {
            w.println("seed,linked15,linked5,loose15,land5,land15,deep15,oceanDist,chordMedian,chordP90,farthestFromLand");
            for (Row r : rows) w.printf(Locale.ROOT, "%d,%.1f,%.1f,%.1f,%.1f,%.1f,%.1f,%d,%d,%d,%d%n", r.seed, r.linked, r.linked5, r.loose, r.land5, r.land15, r.deep15, r.ocean, pct(r.chords, 50), pct(r.chords, 90), r.far);
        }
        int[] ch = rows.stream().flatMapToInt(r -> Arrays.stream(r.chords)).sorted().toArray();
        int[] ru = rows.stream().flatMapToInt(r -> Arrays.stream(r.runs)).sorted().toArray();
        double[] l15 = rows.stream().mapToDouble(Row::land15).sorted().toArray();
        List<Row> good = rows.stream().filter(r -> r.linked >= 85).toList();
        int[] gch = good.stream().flatMapToInt(r -> Arrays.stream(r.chords)).sorted().toArray();
        say(src, String.format(Locale.ROOT,
            "%s %s n%d: linked>=85: %.2f%% >=75: %.1f%% >=60: %.1f%% (loose>=85: %.1f%%) | land15 %.0f (%.0f-%.0f) land5 %.0f deep %.1f | crossing narrow p50 %d p90 %d <=1500 %.0f%%, straight p50 %d p90 %d <=1500 %.0f%% | good seeds: land15 %.0f deep %.1f, oceanDist p50 %d, narrow p50 %d p90 %d <=1500 %.0f%% | %.0f seeds/min",
            a[0], a[1], count, 100.0 * good.size() / count, 100.0 * rows.stream().filter(r -> r.linked >= 75).count() / count,
            100.0 * rows.stream().filter(r -> r.linked >= 60).count() / count, 100.0 * rows.stream().filter(r -> r.loose >= 85).count() / count,
            rows.stream().mapToDouble(Row::land15).average().orElse(0), l15[count / 10], l15[count * 9 / 10],
            rows.stream().mapToDouble(Row::land5).average().orElse(0), rows.stream().mapToDouble(Row::deep15).average().orElse(0),
            pct(ch, 50), pct(ch, 90), share(ch), pct(ru, 50), pct(ru, 90), share(ru),
            good.stream().mapToDouble(Row::land15).average().orElse(0), good.stream().mapToDouble(Row::deep15).average().orElse(0),
            pct(good.stream().mapToInt(Row::ocean).sorted().toArray(), 50), pct(gch, 50), pct(gch, 90), share(gch), count / sec * 60));
    }

    static int pct(int[] sorted, int p) { return sorted.length == 0 ? 0 : sorted[Math.min(sorted.length - 1, (int) ((long) sorted.length * p / 100))]; }
    static double share(int[] s) { return s.length == 0 ? 100 : 100.0 * Arrays.stream(s).filter(v -> v <= 1500).count() / s.length; }

    /** Tectonic makes sea where |noise| is small, so a strait always separates positive from negative land, however narrow. */
    static DensityFunction signed(DensityFunction cont) {
        DensityFunction[] out = new DensityFunction[1];
        cont.mapAll(f -> {
            if (f.getClass().getSimpleName().equals("ShiftedNoise") && ((DensityFunction.NoiseHolder) part(f, "noise")).noiseData()
                .unwrapKey().map(k -> k.location().getPath().equals("parameter/continentalness")).orElse(false)) out[0] = f;
            return f;
        });
        return out[0];
    }

    static Row row(long seed, DensityFunction cont, boolean strict) {
        DensityFunction sign = signed(cont); boolean[][] pos = new boolean[N][N];
        boolean[][] sea = new boolean[N][N];
        int l5 = 0, n5 = 0, l15 = 0, deep = 0; double best = 1e9;
        for (int i = 0; i < N; i++) for (int k = 0; k < N; k++) {
            int x = (i - C) * STEP, z = (k - C) * STEP;
            double c = cont.compute(new DensityFunction.SinglePointContext(x, 64, z));
            boolean s = c < COAST; sea[i][k] = s; pos[i][k] = sign.compute(new DensityFunction.SinglePointContext(x, 64, z)) > 0;
            boolean in5 = Math.abs(x) <= 5000 && Math.abs(z) <= 5000;
            if (in5) n5++;
            if (s) { best = Math.min(best, Math.hypot(x, z)); if (c < -0.455) deep++; } else { l15++; if (in5) l5++; }
        }
        // Narrowest crossing: for each sea point the shortest of 4 straight chords. Cut off at the edge, so slightly low there.
        int[][] d = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};
        List<Integer> ch = new ArrayList<>(), runs = new ArrayList<>(); int far = 0;
        for (int i = 0; i < N; i++) for (int k = 0; k < N; k++) if (sea[i][k]) {
            double m = 1e9;
            for (int[] v : d) {
                int a = 0, b = 0;
                while (sea(sea, i + v[0] * (a + 1), k + v[1] * (a + 1))) a++;
                while (sea(sea, i - v[0] * (b + 1), k - v[1] * (b + 1))) b++;
                m = Math.min(m, (a + b + 1) * STEP * Math.hypot(v[0], v[1]));
            }
            ch.add((int) m);
        }
        for (int i = 0; i < N; i++) { runs(sea, i, true, runs); runs(sea, i, false, runs); }
        int[] dist = new int[N * N]; Arrays.fill(dist, -1); ArrayDeque<Integer> q = new ArrayDeque<>();
        for (int i = 0; i < N * N; i++) if (!sea[i / N][i % N]) { dist[i] = 0; q.add(i); }
        while (!q.isEmpty()) { int p = q.poll(), i = p / N, k = p % N; far = Math.max(far, dist[p]);
            for (int di = -1; di <= 1; di++) for (int dk = -1; dk <= 1; dk++) { int a = i + di, b = k + dk;
                if (a >= 0 && b >= 0 && a < N && b < N && dist[a * N + b] < 0) { dist[a * N + b] = dist[p] + 1; q.add(a * N + b); } } }
        int tot = N * N;
        return new Row(seed, 100.0 * l5 / n5, 100.0 * l15 / tot, 100.0 * deep / tot, (int) best,
            ch.stream().mapToInt(x -> x).sorted().toArray(), runs.stream().mapToInt(x -> x).sorted().toArray(), far * STEP, 100.0 * linked(sea, pos, N) / tot, 100.0 * linked(sea, pos, 2 * 5000 / STEP + 1) / n5, 100.0 * linked(sea, new boolean[N][N], N) / tot);
    }
    /** Land cells connected to 0,0 (4 directions) inside the middle square of n x n cells. 0 when 0,0 is sea. */
    static int linked(boolean[][] sea, boolean[][] pos, int n) {
        if (sea[C][C]) return 0;
        int lo = C - n / 2, hi = C + n / 2, cnt = 0; boolean[][] seen = new boolean[N][N]; ArrayDeque<Integer> q = new ArrayDeque<>();
        q.add(C * N + C); seen[C][C] = true;
        while (!q.isEmpty()) { int p = q.poll(), i = p / N, k = p % N; cnt++;
            for (int[] v : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) { int a = i + v[0], b = k + v[1];
                if (a >= lo && b >= lo && a <= hi && b <= hi && !sea[a][b] && pos[a][b] == pos[i][k] && !seen[a][b]) { seen[a][b] = true; q.add(a * N + b); } } }
        return cnt;
    }
    static boolean sea(boolean[][] s, int i, int k) { return i >= 0 && k >= 0 && i < N && k < N && s[i][k]; }
    static void runs(boolean[][] s, int line, boolean row, List<Integer> out) {
        int run = 0; boolean landBefore = false;
        for (int j = 0; j < N; j++) { boolean w = row ? s[line][j] : s[j][line];
            if (w) run++; else { if (run > 0 && landBefore) out.add(run * STEP); run = 0; landBefore = true; } }
    }

    /** /lbhill <csv name without .csv> <min linked15> <max seeds> [min and max distance of the sea]: real terrain height around 0,0 for the best seeds, with the config of the server. */
    static void hill(CommandSourceStack src, String[] a) throws Exception {
        ServerLevel level = src.getServer().overworld();
        NoiseBasedChunkGenerator gen = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var noises = level.registryAccess().lookupOrThrow(Registries.NOISE); double min = Double.parseDouble(a[1]);
        List<String> in = Files.readAllLines(Path.of("local", "sampler", a[0] + ".csv"));
        List<String> pick = in.stream().skip(1).filter(l -> Double.parseDouble(l.split(",")[1]) >= min && (a.length < 5 || (Integer.parseInt(l.split(",")[7]) >= Integer.parseInt(a[3]) && Integer.parseInt(l.split(",")[7]) <= Integer.parseInt(a[4]))))
            .sorted(Comparator.comparingDouble(l -> -Double.parseDouble(l.split(",")[1]))).limit(Integer.parseInt(a[2])).toList();
        long t0 = System.nanoTime();
        record Hill(double score, String line) {}
        List<Hill> out = pick.parallelStream().map(l -> {
            RandomState rs = RandomState.create(gen.generatorSettings().value(), noises, Long.parseLong(l.split(",")[0]));
            int n = 10, st = 32; int[][] h = new int[2 * n + 1][2 * n + 1];
            for (int i = -n; i <= n; i++) for (int k = -n; k <= n; k++) h[i + n][k + n] = gen.getBaseHeight(i * st, k * st, Heightmap.Types.OCEAN_FLOOR_WG, level, rs);
            int h0 = h[n][n], lo = 999, hi = 0, top = 0, tx = 0, tz = 0, water = 0;
            for (int i = -n; i <= n; i++) for (int k = -n; k <= n; k++) { int y = h[i + n][k + n]; double d = Math.hypot(i, k) * st;
                if (d <= 70) { lo = Math.min(lo, y); hi = Math.max(hi, y); } if (y < 62) water++;
                if (d <= 250 && y > top) { top = y; tx = i * st; tz = k * st; } }
            double score = (top - h0) - 2 * Math.max(0, hi - lo - 25) - (h0 < 64 ? 200 : 0) - Math.max(0, h0 - 140);
            return new Hill(score, String.format(Locale.ROOT, "score %.0f y0 %d within70 %d-%d top250 %d at %d %d water %d%% | %s", score, h0, lo, hi, top, tx, tz, 100 * water / 441, l));
        }).sorted(Comparator.comparingDouble(h -> -h.score)).toList();
        say(src, String.format(Locale.ROOT, "hill: %d seeds in %.1f s; %s", pick.size(), (System.nanoTime() - t0) / 1e9, in.get(0)));
        out.stream().limit(15).forEach(h -> say(src, h.line));
    }

    /** /lbheight <seeds>: spread of the real terrain height within 10,000, with the config of the server. */
    static void height(CommandSourceStack src, int seeds) {
        ServerLevel level = src.getServer().overworld();
        NoiseBasedChunkGenerator gen = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var noises = level.registryAccess().lookupOrThrow(Registries.NOISE);
        int[][] v = IntStream.rangeClosed(1, seeds).boxed().flatMap(sd -> { RandomState rs = RandomState.create(gen.generatorSettings().value(), noises, sd);
            return IntStream.range(0, 2500).mapToObj(i -> new int[]{sd, (i % 50 - 25) * 400, (i / 50 - 25) * 400}).map(p -> new Object[]{rs, p}); })
            .toList().parallelStream().map(o -> { RandomState rs = (RandomState) o[0]; int[] p = (int[]) o[1];
                return new int[]{gen.getBaseHeight(p[1], p[2], Heightmap.Types.OCEAN_FLOOR_WG, level, rs),
                    rs.router().continents().compute(new DensityFunction.SinglePointContext(p[1], 64, p[2])) < COAST ? 1 : 0}; }).toArray(int[][]::new);
        int[] land = Arrays.stream(v).filter(p -> p[1] == 0).mapToInt(p -> p[0]).sorted().toArray(), sea = Arrays.stream(v).filter(p -> p[1] == 1).mapToInt(p -> p[0]).sorted().toArray();
        say(src, String.format(Locale.ROOT, "heights, %d seeds: land p10 %d p50 %d p75 %d p90 %d p99 %d max %d, above 130: %.1f%%, above 200: %.1f%%, land under water %.1f%% | sea floor p10 %d p50 %d p90 %d, above water %.1f%% | build limit %d",
            seeds, pct(land, 10), pct(land, 50), pct(land, 75), pct(land, 90), pct(land, 99), land[land.length - 1],
            100.0 * Arrays.stream(land).filter(y -> y > 130).count() / land.length, 100.0 * Arrays.stream(land).filter(y -> y > 200).count() / land.length,
            100.0 * Arrays.stream(land).filter(y -> y < 62).count() / land.length, pct(sea, 10), pct(sea, 50), pct(sea, 90),
            sea.length == 0 ? 0 : 100.0 * Arrays.stream(sea).filter(y -> y >= 63).count() / sea.length, level.getMaxBuildHeight()));
    }

    static void biome(CommandSourceStack src) {
        ServerLevel level = src.getServer().overworld(); var bs = level.getChunkSource().getGenerator().getBiomeSource(); var sm = level.getChunkSource().randomState().sampler();
        List<Integer> runs = new ArrayList<>(); Map<String, Integer> mods = new TreeMap<>(); Set<String> all = new HashSet<>(); Map<String, int[]> near = new HashMap<>(); int n = 0;
        for (int line = 0; line < 60; line++) { String last = null; int run = 0;
            for (int i = -320; i < 320; i++) { int a = i * 32, b = (line / 2 - 15) * 650, x = line % 2 == 0 ? a : b, z = line % 2 == 0 ? b : a;
                var h = bs.getNoiseBiome(x >> 2, 75, z >> 2, sm);
                if (h.is(BiomeTags.IS_RIVER) || h.is(BiomeTags.IS_BEACH)) { run++; continue; }
                String id = h.unwrapKey().get().location().toString(); n++; all.add(id); mods.merge(id.split(":")[0], 1, Integer::sum);
                int far = (int) Math.hypot(x, z); if (!near.containsKey(id) || far < near.get(id)[0]) near.put(id, new int[]{far, x, z});
                if (id.equals(last)) run++; else { if (last != null) runs.add(run * 32); last = id; run = 1; } } }
        for (String mod : mods.keySet()) if (!mod.equals("minecraft")) say(src, "nearest " + near.entrySet().stream().filter(m -> m.getKey().startsWith(mod + ":"))
            .sorted(Comparator.comparingInt(m -> m.getValue()[0])).limit(6).map(m -> m.getKey() + " " + m.getValue()[1] + " " + m.getValue()[2] + " (" + m.getValue()[0] + ")").collect(Collectors.joining(", ")));
        int[] r = runs.stream().mapToInt(x -> x).sorted().toArray(); int total = n;
        say(src, String.format(Locale.ROOT, "biomes: %d kinds, stretch mean %.0f p50 %d p90 %d | share %s", all.size(), Arrays.stream(r).average().orElse(0), pct(r, 50), pct(r, 90),
            mods.entrySet().stream().map(m -> m.getKey() + " " + 100 * m.getValue() / total + "%").collect(Collectors.joining(", "))));
    }

    static void check(CommandSourceStack src, int radius) {
        ServerLevel level = src.getServer().overworld();
        DensityFunction cont = level.getChunkSource().randomState().router().continents();
        // Centre: the sea point closest to 0,0 on a 100 block grid, so that the area holds a coast.
        int cx = 0, cz = 0; double best = 1e9;
        for (int x = -15000; x <= 15000; x += 100) for (int z = -15000; z <= 15000; z += 100)
            if (Math.hypot(x, z) < best && cont.compute(new DensityFunction.SinglePointContext(x, 64, z)) < COAST) { best = Math.hypot(x, z); cx = x; cz = z; }
        int n = 0, seaN = 0, seaW = 0, seaB = 0, agreeB = 0, agreeW = 0, maxY = 0, high = 0;
        int step = Math.max(64, radius / 6);
        for (int x = cx - radius; x <= cx + radius; x += step) for (int z = cz - radius; z <= cz + radius; z += step) {
            ChunkAccess ch = level.getChunk(x >> 4, z >> 4);
            boolean a = cont.compute(new DensityFunction.SinglePointContext(x, 64, z)) < COAST;
            int y = ch.getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15);
            boolean w = y < 61 && !ch.getFluidState(new BlockPos(x, 62, z)).isEmpty();
            boolean b = level.getBiome(new BlockPos(x, 62, z)).is(BiomeTags.IS_OCEAN);
            n++; if (a) seaN++; if (w) seaW++; if (b) seaB++; if (a == b) agreeB++; if (a == w) agreeW++;
            maxY = Math.max(maxY, y); if (y > 160) high++;
        }
        say(src, String.format(Locale.ROOT, "seed %d sea at %d %d, radius %d points %d: sea by noise %.1f%%, ocean biome %.1f%%, water column %.1f%% (with rivers and lakes) | agree with biome %.1f%%, with water %.1f%% | highest %d, above y160 %.1f%%",
            level.getSeed(), cx, cz, radius, n, 100.0 * seaN / n, 100.0 * seaB / n, 100.0 * seaW / n, 100.0 * agreeB / n, 100.0 * agreeW / n, maxY, 100.0 * high / n));
    }
}
