package lbsampler;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.serialization.Lifecycle;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.synth.NormalNoise.NoiseParameters;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.atomic.*;
import java.util.regex.Pattern;
import java.util.stream.*;

/**
 * Local tool, never in the pack. Other climates on the land of the running seed: noises lastbastion:temperature_<n> and vegetation_<n> with the parameters of minecraft:temperature and vegetation.
 * /lbclimate search <first n> <seconds>   tries names in memory (run it on the pack without a climate override), writes server/local/sampler/climate.csv and the old heights for the comparison
 * /lbclimate map <file name>   biome maps of 2,400 and 10,000 blocks plus a report, with the climate the server really runs
 */
class LbClimate {
    static final int HIGH = 130;
    static final Pattern WOW = Pattern.compile("lavender|sakura|cherry|bloom|blossom|jacaranda|moonlight|flower|mystic|orchard|origin_valley|aspen|meadow|clover"),
        INV = Pattern.compile("^(forest|plains|sunflower_plains|birch_forest|old_growth_birch_forest|pasture|grassland|field|forested_field|valley_clearing|lush_valley|temperate_highlands|shield_clearing|shield|highlands?|forested_highlands|woodland|old_growth_woodland|maple_woods|seasonal_forest|pumpkin_patch|prairie|mediterranean_forest|moor|overgrown_greens|alpine_highlands|yosemite_lowlands|lush_savanna)$"),
        BAD = Pattern.compile("jungle|rainforest|tropic|swamp|bog|marsh|muskeg|bayou|wetland|floodplain|mangrove|desert|dark_forest|badlands|mesa|waste|dead|ominous|volcan|erupting|fungal|canyon|barren|miasmic|oasis|sands|dryland|mushroom"),
        HARSH = Pattern.compile("desert|badlands|mesa|volcan|waste|dead|ominous|swamp|bog$|marsh|muskeg|bayou|dark_forest|ashen|barren|crag|spire|basalt|glaci|dryland|scrub|erupting|cold_|rocky|canyon"),
        WET = Pattern.compile("river|ocean|beach|shore");
    static final int[] BANDS = {2000, 5000, 10000, 15000};

    static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("lbclimate").requires(s -> s.hasPermission(4))
            .then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> {
                try { String[] a = StringArgumentType.getString(c, "args").trim().split("\\s+"); if (a[0].equals("search")) search(c.getSource(), a); else map(c.getSource(), a[1]); }
                catch (Throwable t) { t.printStackTrace(); LbSampler.say(c.getSource(), "lbclimate failed: " + t); }
                return 1; })));
    }

    static boolean snowy(Holder<Biome> b) { return b.value().getBaseTemperature() < 0.15F; }
    static String name(Holder<Biome> b) { return b.unwrapKey().get().location().getPath(); }
    static boolean wow(Holder<Biome> b) { return !snowy(b) && WOW.matcher(name(b)).find(); }
    static boolean inviting(Holder<Biome> b) { return wow(b) || !snowy(b) && INV.matcher(name(b)).matches(); }
    static boolean bad(Holder<Biome> b) { return snowy(b) || BAD.matcher(name(b)).find(); }
    static boolean harsh(Holder<Biome> b) { return snowy(b) || HARSH.matcher(name(b)).find(); }
    static String style(String n) { return n.contains("lavender") ? "lavender" : n.matches(".*(sakura|cherry|bloom|blossom|jacaranda).*") ? "blossom" : n.matches(".*(moonlight|mystic|origin).*") ? "magic" : n.matches(".*(meadow|flower|orchard|clover).*") ? "flowers" : n.matches(".*(aspen|maple|seasonal|pumpkin).*") ? "autumn" : n.matches(".*(forest|wood).*") ? "forest" : n; }

    record World(ServerLevel level, NoiseBasedChunkGenerator gen, HolderLookup.RegistryLookup<NoiseParameters> noises, BiomeSource bs) {}
    static World world(CommandSourceStack src) { ServerLevel l = src.getServer().overworld(); var g = (NoiseBasedChunkGenerator) l.getChunkSource().getGenerator(); return new World(l, g, l.registryAccess().lookupOrThrow(Registries.NOISE), g.getBiomeSource()); }

    static NoiseGeneratorSettings with(NoiseGeneratorSettings g, NoiseRouter r) { return new NoiseGeneratorSettings(g.noiseSettings(), g.defaultBlock(), g.defaultFluid(), r, g.surfaceRule(), g.spawnTarget(), g.seaLevel(), g.disableMobGeneration(), g.aquifersEnabled(), g.oreVeinsEnabled(), g.useLegacyRandomSource()); }
    static NoiseRouter slim(NoiseRouter r, boolean terrain) { DensityFunction z = DensityFunctions.zero(); return new NoiseRouter(z, z, z, z, r.temperature(), r.vegetation(), terrain ? r.continents() : z, terrain ? r.erosion() : z, terrain ? r.depth() : z, terrain ? r.ridges() : z, z, z, z, z, z); }

    /** Random state with the noises temperature_n and vegetation_n, exactly as the game would build it from the data files. */
    static RandomState climate(World w, NoiseGeneratorSettings set, int n) {
        var reg = new MappedRegistry<NoiseParameters>(Registries.NOISE, Lifecycle.stable()); Map<ResourceKey<NoiseParameters>, Holder.Reference<NoiseParameters>> own = new HashMap<>();
        for (String s : new String[]{"temperature", "vegetation"}) { NoiseParameters p = w.noises.getOrThrow(ResourceKey.create(Registries.NOISE, ResourceLocation.withDefaultNamespace(s))).value();
            var key = ResourceKey.create(Registries.NOISE, ResourceLocation.fromNamespaceAndPath("lastbastion", s + "_" + n)); own.put(ResourceKey.create(Registries.NOISE, ResourceLocation.withDefaultNamespace(s)), reg.register(key, new NoiseParameters(p.firstOctave(), p.amplitudes()), RegistrationInfo.BUILT_IN)); }
        reg.freeze();
        NoiseRouter r = set.noiseRouter().mapAll(new DensityFunction.Visitor() {
            public DensityFunction apply(DensityFunction f) { return f; }
            public DensityFunction.NoiseHolder visitNoise(DensityFunction.NoiseHolder h) { var o = h.noiseData().unwrapKey().map(own::get).orElse(null); return o == null ? h : new DensityFunction.NoiseHolder(o); } });
        HolderGetter<NoiseParameters> get = new HolderGetter<>() {
            public Optional<Holder.Reference<NoiseParameters>> get(ResourceKey<NoiseParameters> k) { return k.location().getNamespace().equals("lastbastion") ? own.values().stream().filter(h -> h.key().equals(k)).findFirst() : w.noises.get(k); }
            public Optional<HolderSet.Named<NoiseParameters>> get(TagKey<NoiseParameters> k) { return w.noises.get(k); } };
        return RandomState.create(with(set, r), get, w.level.getSeed());
    }

    record Spot(int x, int z, HolderSet<Biome> biomes) { double d() { return Math.hypot(x, z); } }
    /** Every chunk within 5,000 where the placement allows the structure, nearest first. The biome decides later. */
    static List<Spot> spots(World w, List<Holder<Structure>> list, int max) {
        var st = w.level.getChunkSource().getGeneratorState(); List<Spot> out = new ArrayList<>();
        for (var h : list) for (var p : st.getPlacementsForStructure(h)) for (int x = -max / 16; x <= max / 16; x++) for (int z = -max / 16; z <= max / 16; z++) { int bx = x * 16 + 8, bz = z * 16 + 8;
            if (Math.max(Math.abs(bx), Math.abs(bz)) >= 570 && Math.hypot(bx, bz) <= max && p.isStructureChunk(st, x, z)) out.add(new Spot(bx, bz, h.value().biomes())); }
        out.sort(Comparator.comparingDouble(Spot::d)); return out;
    }
    static List<Spot> labyrinth(World w) { return spots(w, List.of(w.level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, ResourceLocation.parse("tensura:labyrinth/labyrinth_tree")))), 10000); }
    static List<Spot> villages(World w) { return spots(w, w.level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(net.minecraft.tags.StructureTags.VILLAGE).stream().toList(), 5000); }

    static class Look {
        final World w; final RandomState rs; final NoiseRouter nr; Look(World w, RandomState rs) { this.w = w; this.rs = rs; nr = rs.router(); }
        int y(int x, int z) { return LbTerrain.base(nr, x, z); }
        Holder<Biome> biome(int x, int y, int z) { return w.bs.getNoiseBiome(x >> 2, Math.max(y, LbTerrain.SEA) >> 2, z >> 2, rs.sampler()); }
        Spot first(List<Spot> l) { for (Spot s : l) if (s.biomes.contains(biome(s.x, y(s.x, s.z), s.z))) return s; return null; }
    }

    static class Cand { int n; String style, at; double wow, inv, score, snowFar, snowNear, forest; int kinds; double[] harsh = new double[4]; Spot lab, vil; Map<String, Integer> near = new HashMap<>(); int[] is, real; double mount, low;
        String text() { int sum = near.values().stream().mapToInt(v -> v).sum(); return String.format(Locale.ROOT, "%d [%s] score %.0f | at 0,0 %s | within 500: %s (wow %.0f%% inviting %.0f%%) | forest %.0f labyrinth %s village %s | snow nearest %.0f, share 10-15k %.0f%% | harsh %.0f/%.0f/%.0f/%.0f%% | ring 1 biomes %d | island %s real %s, water in %.0f%% of directions mountains %.0f%%",
            n, style, score, at, near.entrySet().stream().sorted((a, b) -> b.getValue() - a.getValue()).limit(5).map(v -> v.getKey() + " " + 100 * v.getValue() / Math.max(1, sum) + "%").collect(Collectors.joining(", ")), 100 * wow, 100 * inv, forest, lab == null ? "none" : "" + (int) lab.d(), vil == null ? "none" : "" + (int) vil.d(), snowNear, 100 * snowFar, 100 * harsh[0], 100 * harsh[1], 100 * harsh[2], 100 * harsh[3], kinds, Arrays.toString(is), Arrays.toString(real), 100 * low, 100 * mount); } }

    /** Null = a must failed (only with strict). fail counts the reason. */
    static Cand judge(Look l, int n, List<Spot> lab, List<Spot> vil, boolean strict, AtomicLong[] fail) {
        Cand c = new Cand(); c.n = n; int land = 0, wow = 0, inv = 0, bad = 0;
        int y0 = l.y(0, 0); var b0 = l.biome(0, y0, 0); c.at = name(b0); if (strict && !inviting(b0)) { fail[1].incrementAndGet(); return null; }
        for (int x = -500; x <= 500; x += 50) for (int z = -500; z <= 500; z += 50) { if (Math.hypot(x, z) > 500) continue; int y = l.y(x, z); if (y < 63 || y > HIGH) continue; var b = l.biome(x, y, z); if (WET.matcher(name(b)).find()) continue;
            land++; c.near.merge(name(b), 1, Integer::sum); if (wow(b)) wow++; if (inviting(b)) inv++; if (bad(b)) bad++; if (strict && bad > 4) { fail[2].incrementAndGet(); return null; } }
        if (land == 0) return null; c.wow = wow / (double) land; c.inv = inv / (double) land; if (strict && c.inv < 0.7) { fail[3].incrementAndGet(); return null; }
        c.style = style(c.near.entrySet().stream().max(Map.Entry.comparingByValue()).get().getKey());
        int snow = 0, low = 0; c.snowNear = 99999; Set<String> kinds = new HashSet<>(); int[] tot = new int[4], har = new int[4]; int far = 0, farSnow = 0; c.forest = 99999;
        for (int x = -2000; x <= 2000; x += 125) for (int z = -2000; z <= 2000; z += 125) { double d = Math.hypot(x, z); if (d > 2000) continue; int y = l.y(x, z); if (y < 63 || y > HIGH) continue; low++; var b = l.biome(x, y, z); tot[0]++; if (harsh(b)) har[0]++; if (snowy(b)) { c.snowNear = Math.min(c.snowNear, d); if (++snow > 2 && strict) { fail[4].incrementAndGet(); return null; } } }
        c.is = ring(l::y); if (strict && c.is[0] == 0 && oldClosed) { fail[5].incrementAndGet(); return null; }
        for (int x = -5000; x <= 5000; x += 200) for (int z = -5000; z <= 5000; z += 200) { double d = Math.hypot(x, z); if (d > 5000) continue; int y = l.y(x, z); if (y < 63) continue; var b = l.biome(x, y, z); String s = name(b); if (WET.matcher(s).find()) continue; kinds.add(s); if (s.equals("ancient_forest")) c.forest = Math.min(c.forest, d); if (d > 2000) { tot[1]++; if (harsh(b)) har[1]++; } if (snowy(b) && y <= HIGH) c.snowNear = Math.min(c.snowNear, d); }
        c.kinds = kinds.size(); if (strict && c.forest > 5000) { fail[6].incrementAndGet(); return null; }
        c.lab = l.first(lab); if (strict && c.lab == null && needLab) { fail[7].incrementAndGet(); return null; } c.vil = l.first(vil); if (strict && c.vil == null) { fail[8].incrementAndGet(); return null; }
        for (int x = -15000; x <= 15000; x += 500) for (int z = -15000; z <= 15000; z += 500) { double d = Math.hypot(x, z); if (d > 15000 || d <= 5000) continue; int y = l.y(x, z); if (y < 63) continue; var b = l.biome(x, y, z); if (WET.matcher(name(b)).find()) continue; int q = d > 10000 ? 3 : 2; tot[q]++; if (harsh(b)) har[q]++; if (snowy(b) && y <= HIGH) c.snowNear = Math.min(c.snowNear, d); if (q == 3) { far++; if (snowy(b) && y <= HIGH) farSnow++; } }
        for (int i = 0; i < 4; i++) c.harsh[i] = har[i] / (double) Math.max(1, tot[i]); c.snowFar = farSnow / (double) Math.max(1, far); if (strict && c.snowFar < 0.04) { fail[9].incrementAndGet(); return null; }
        int hits = 0; for (int d = 0; d < 36; d++) { double a = Math.toRadians(d * 10); for (int r = 250; r <= 900; r += 50) { int x = (int) (Math.cos(a) * r), z = (int) (Math.sin(a) * r); if (LbTerrain.at(l.nr.erosion(), x, 64, z) < -0.05 && l.y(x, z) > 125) { hits++; break; } } } c.mount = hits / 36.0;
        double grow = 0; for (int i = 1; i < 4; i++) grow += c.harsh[i] >= c.harsh[i - 1] ? 12 : -8;
        c.low = dirs(l::y); c.score = (c.is[0] == 1 ? 300 : 0) + 200 * c.low + 70 * c.wow + 50 * c.inv - 60.0 * bad / land - 30 * c.harsh[0] + grow + 60 * Math.min(0.35, Math.max(c.harsh[2], c.harsh[3]) - c.harsh[0]) + 60 * Math.min(0.25, c.snowFar) + Math.min(24, c.kinds) - (c.lab == null ? 0 : c.lab.d() / 150) - (c.vil == null ? 0 : c.vil.d() / 400) + (WOW.matcher(c.at).find() ? 15 : 0);
        return c;
    }

    static int[] heights(World w, RandomState rs) { int[] y = new int[151 * 151]; IntStream.range(0, y.length).parallel().forEach(p -> y[p] = w.gen.getBaseHeight((p / 151 - 75) * 16, (p % 151 - 75) * 16, Heightmap.Types.OCEAN_FLOOR_WG, w.level, rs)); return y; }

    /** Share of 72 directions from 0,0 that meet water within 450 blocks. */
    static double dirs(LbFort.Ground g) { int n = 0; for (int q = 0; q < 72; q++) { double a = Math.toRadians(q * 5); for (int r = 36; r <= 450; r += 12) if (g.y((int) (Math.cos(a) * r), (int) (Math.sin(a) * r)) < LbTerrain.SEA) { n++; break; } } return n / 72.0; }
    static LbFort.Ground ground(World w, RandomState rs) { return (x, z) -> w.gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, w.level, rs); }
    static boolean oldClosed, needLab = true;
    static final int RM = 50, RW = 2 * RM + 1;
    /** {closed, size, river width p80, max}: dry land connected to 0,0 on a grid of 12 blocks, open when it gets 588 blocks away. */
    static int[] ring(LbFort.Ground g) {
        Boolean[][] dry = new Boolean[RW][RW]; boolean[][] isl = new boolean[RW][RW]; ArrayDeque<int[]> q = new ArrayDeque<>(); q.add(new int[]{RM, RM}); isl[RM][RM] = true; int n = 0; List<int[]> shore = new ArrayList<>();
        while (!q.isEmpty()) { int[] p = q.poll(); n++; if (p[0] <= 1 || p[1] <= 1 || p[0] >= RW - 2 || p[1] >= RW - 2) return new int[]{0, 0, 0, 0}; boolean edge = false;
            for (int[] v : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) { int a = p[0] + v[0], b = p[1] + v[1]; if (dry(g, dry, a, b)) { if (!isl[a][b]) { isl[a][b] = true; q.add(new int[]{a, b}); } } else edge = true; } if (edge) shore.add(p); }
        List<Integer> w = new ArrayList<>(); for (int[] p : shore) { double d = 999; for (int a = Math.max(0, p[0] - 12); a <= Math.min(RW - 1, p[0] + 12); a++) for (int b = Math.max(0, p[1] - 12); b <= Math.min(RW - 1, p[1] + 12); b++) if (!isl[a][b] && dry(g, dry, a, b)) d = Math.min(d, Math.hypot(a - p[0], b - p[1]) * 12 - 12); w.add((int) d); }
        int[] s = w.stream().mapToInt(v -> v).sorted().toArray(); return new int[]{1, (int) (Math.sqrt(n * 4 / Math.PI) * 12), LbSampler.pct(s, 80), s[s.length - 1]}; }
    static boolean dry(LbFort.Ground g, Boolean[][] d, int a, int b) { if (d[a][b] == null) d[a][b] = g.y((a - RM) * 12, (b - RM) * 12) >= LbTerrain.SEA; return d[a][b]; }

    /** For each spot the temperature and vegetation (steps of 0.05 from -1) that would give the structure its biome there: the mod's biome regions stay the same in every climate. */
    static boolean[][] windows(World w, Look l, List<Spot> spots) { boolean[][] out = new boolean[spots.size()][1681]; var o = l.rs.sampler();
        for (int i = 0; i < out.length; i++) { Spot s = spots.get(i); int y = Math.max(63, l.y(s.x, s.z)); for (int t = 0; t < 41; t++) for (int v = 0; v < 41; v++) out[i][t * 41 + v] = s.biomes.contains(w.bs.getNoiseBiome(s.x >> 2, y >> 2, s.z >> 2, new Climate.Sampler(DensityFunctions.constant(t * 0.05 - 1), DensityFunctions.constant(v * 0.05 - 1), o.continentalness(), o.erosion(), o.depth(), o.weirdness(), o.spawnTarget()))); }
        return out; }
    static int cell(double v) { return Math.max(0, Math.min(40, (int) Math.round((v + 1) * 20))); }

    static int[] island(World w, RandomState rs) { int W = RW; int[] y = new int[W * W]; IntStream.range(0, W * W).parallel().forEach(p -> y[p] = w.gen.getBaseHeight((p / W - RM) * 12, (p % W - RM) * 12, Heightmap.Types.OCEAN_FLOOR_WG, w.level, rs)); return y; }
    static int[] real(int[] y) { return ring((x, z) -> y[(x / 12 + RM) * RW + z / 12 + RM]); }

    static void search(CommandSourceStack src, String[] a) throws Exception {
        World w = world(src); var full = w.gen.generatorSettings().value(); var set1 = with(full, slim(full.noiseRouter(), false)); var set2 = with(full, slim(full.noiseRouter(), true));
        List<Spot> lab = labyrinth(w), vil = villages(w); LbSampler.say(src, "climate: seed " + w.level.getSeed() + ", placement chunks: labyrinth within 10,000 " + lab.size() + ", village " + vil.size());
        Cand old = judge(new Look(w, RandomState.create(set2, w.noises, w.level.getSeed())), 0, lab, vil, false, null); LbSampler.say(src, "climate old: " + old.text()); oldClosed = old.is[0] == 1;
        boolean[][] win = windows(w, new Look(w, RandomState.create(set2, w.noises, w.level.getSeed())), lab); for (int i = 0; i < win.length; i++) { int cells = 0, t0 = 99, t1 = -1, v0 = 99, v1 = -1; for (int p = 0; p < 1681; p++) if (win[i][p]) { cells++; t0 = Math.min(t0, p / 41); t1 = Math.max(t1, p / 41); v0 = Math.min(v0, p % 41); v1 = Math.max(v1, p % 41); } if (cells > 0) LbSampler.say(src, String.format(Locale.ROOT, "climate labyrinth spot %d %d (%.0f) possible: %d cells, temperature %.2f to %.2f, vegetation %.2f to %.2f", lab.get(i).x, lab.get(i).z, lab.get(i).d(), cells, t0 * 0.05 - 1, t1 * 0.05 - 1, v0 * 0.05 - 1, v1 * 0.05 - 1)); }
        boolean canLab = needLab = Arrays.stream(win).anyMatch(x -> { for (boolean v : x) if (v) return true; return false; }); if (!canLab) LbSampler.say(src, "climate: NO labyrinth spot within 5,000 can have its biome in any climate");
        Files.createDirectories(Path.of("local", "sampler")); int[] y = heights(w, w.level.getChunkSource().randomState()); try (var o = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(Path.of("local", "sampler", "climate-heights.bin"))))) { for (int v : y) o.writeInt(v); }
        AtomicInteger next = new AtomicInteger(Integer.parseInt(a[1])); long end = System.nanoTime() + Long.parseLong(a[2]) * 1_000_000_000L; AtomicLong[] f = Stream.generate(AtomicLong::new).limit(11).toArray(AtomicLong[]::new); AtomicLong tried = new AtomicLong(); List<Cand> ok = Collections.synchronizedList(new ArrayList<>());
        List<Thread> ts = new ArrayList<>(); for (int t = 0; t < Math.max(1, Runtime.getRuntime().availableProcessors() - 2); t++) { Thread th = new Thread(() -> { while (System.nanoTime() < end) try { int n = next.getAndIncrement(); tried.incrementAndGet();
            var cr = climate(w, set1, n).router(); var t1 = cr.temperature(); double t0 = LbTerrain.at(t1, 0, 64, 0); int cold = 0, hot = 0, farCold = 0, far = 0; boolean no = t0 < -0.4 || t0 > 0.5;
            for (int x = -2000; x <= 2000 && !no; x += 500) for (int z = -2000; z <= 2000; z += 500) if (Math.hypot(x, z) <= 2000 && LbTerrain.at(t1, x, 64, z) < -0.45 && ++cold > 4) no = true;
            for (int x = -15000; x <= 15000 && !no; x += 1500) for (int z = -15000; z <= 15000; z += 1500) { double d = Math.hypot(x, z); if (d > 10000 && d <= 15000) { far++; if (LbTerrain.at(t1, x, 64, z) < -0.45) farCold++; } }
            if (no || farCold < far * 0.04) { f[0].incrementAndGet(); continue; }
            if (canLab) { boolean hit = false; for (int i = 0; i < win.length && !hit; i++) { Spot s = lab.get(i); hit = win[i][cell(LbTerrain.at(t1, s.x, 64, s.z)) * 41 + cell(LbTerrain.at(cr.vegetation(), s.x, 64, s.z))]; } if (!hit) { f[10].incrementAndGet(); continue; } }
            Cand c = judge(new Look(w, climate(w, set2, n)), n, lab, vil, true, f); if (c != null) ok.add(c); } catch (Throwable x) { x.printStackTrace(); return; } }); th.setPriority(Thread.MIN_PRIORITY); th.setDaemon(true); th.start(); ts.add(th); }
        for (Thread t : ts) t.join();
        LbSampler.say(src, String.format("climate: %d names from %s | failed: temperature %d, labyrinth window %d, biome at 0,0 %d, unfriendly within 500 %d, inviting below 70%% %d, snow within 2,000 %d, island %d, forest %d, labyrinth %d, village %d, snow far %d | passed %d", tried.get(), a[1], f[0].get(), f[10].get(), f[1].get(), f[2].get(), f[3].get(), f[4].get(), f[5].get(), f[6].get(), f[7].get(), f[8].get(), f[9].get(), ok.size()));
        List<Cand> best = ok.stream().sorted(Comparator.comparingDouble(c -> -c.score)).toList(); try (PrintWriter o = new PrintWriter("local/sampler/climate.csv")) { for (Cand c : best) o.println(c.text()); }
        Map<String, Integer> seen = new TreeMap<>(), shown = new TreeMap<>(); RandomState lv = w.level.getChunkSource().randomState(), mk = RandomState.create(full, w.noises, w.level.getSeed());
        int[] y2 = heights(w, mk); int same = 0; for (int p = 0; p < y.length; p++) if (y[p] == y2[p]) same++;
        LbSampler.say(src, "climate old real ring: level " + Arrays.toString(ring(ground(w, lv))) + " dirs " + dirs(ground(w, lv)) + ", rebuilt " + Arrays.toString(ring(ground(w, mk))) + " dirs " + dirs(ground(w, mk)) + ", equal columns " + same + " of " + y.length + ", base dirs " + old.low + "; passed with closed base ring " + ok.stream().filter(c -> c.is[0] == 1).count());
        List<Cand> pick = new ArrayList<>(); for (Cand c : best) if (pick.size() < 120 && seen.merge(c.style, 1, Integer::sum) <= 15) pick.add(c); long stop = System.nanoTime() + 45_000_000_000L;
        pick.parallelStream().forEach(c -> { if (System.nanoTime() < stop) { var g = ground(w, climate(w, full, c.n)); c.real = ring(g); c.low = dirs(g); } });
        int checked = (int) pick.stream().filter(c -> c.real != null).count(), closed = (int) pick.stream().filter(c -> c.real != null && c.real[0] == 1).count();
        pick.stream().filter(c -> c.real != null).sorted(Comparator.comparingDouble(c -> -c.score - 400 * c.low - 400 * c.real[0])).filter(c -> shown.merge(c.style, 1, Integer::sum) <= 3).limit(30).forEach(c -> LbSampler.say(src, "climate " + c.text()));
        LbSampler.say(src, "climate styles " + seen + ", real island checked " + checked + ", closed ring " + closed);
    }

    static final String[][] COL = {{"C08CE6", "lavender"}, {"F4A6C6", "sakura|cherry|bloom|blossom|jacaranda"}, {"1F5C3A", "ancient_forest"}, {"7C8FE0", "moonlight|mystic|origin"}, {"F0E27A", "flower|meadow|orchard|clover"}, {"E39A3C", "aspen|maple|seasonal|pumpkin|autumn"}};
    static int color(Holder<Biome> b, Map<String, Integer> idx) { String n = name(b); int c = -1; if (snowy(b)) c = 0xEAF2F7; else for (String[] s : COL) if (c < 0 && Pattern.compile(s[1]).matcher(n).find()) c = Integer.parseInt(s[0], 16); if (c < 0) c = Integer.parseInt(LbTerrain.GROUPS[LbTerrain.group("x:" + n)][1], 16);
        int k = idx.computeIfAbsent(n, q -> idx.size()); float[] h = Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, null); return Color.HSBtoRGB(h[0] + (k * 7 % 5 - 2) * 0.014F, Math.max(0, Math.min(1, h[1] + (k * 3 % 5 - 2) * 0.05F)), Math.max(0, Math.min(1, h[2] + (k * 11 % 5 - 2) * 0.045F))) & 0xFFFFFF; }

    static void map(CommandSourceStack src, String file) throws Exception {
        System.setProperty("java.awt.headless", "true"); World w = world(src); RandomState rs = w.level.getChunkSource().randomState(); Look l = new Look(w, rs);
        Cand c = judge(l, 0, labyrinth(w), villages(w), false, null); LbSampler.say(src, "climate real: " + c.text());
        int[] y = heights(w, rs); int[] g = island(w, rs);
        LbSampler.say(src, "climate real island {closed, size, river p80, river max}: " + Arrays.toString(real(g)) + ", y at 0,0: " + g[RM * RW + RM]);
        Path hp = Path.of("local", "sampler", "climate-heights.bin"); if (Files.exists(hp)) try (var in = new DataInputStream(new BufferedInputStream(Files.newInputStream(hp)))) { int same = 0, wet = 0, n4 = 0, s4 = 0, w4 = 0, hi = 0, hid = 0, top = 0, topOld = 0; double mid = 0;
            for (int p = 0; p < y.length; p++) { int o = in.readInt(), d = Math.abs(o - y[p]); boolean ws = o < 63 == y[p] < 63; if (d <= 3) same++; if (ws) wet++; if (Math.hypot(p / 151 - 75, p % 151 - 75) * 16 <= 300) { n4++; mid += d; if (d <= 3) s4++; if (ws) w4++; } if (o > 130) { hi++; if (y[p] > 130) hid++; } top = Math.max(top, y[p]); topOld = Math.max(topOld, o); }
            LbSampler.say(src, String.format(Locale.ROOT, "climate real against the old climate: within 300 same height (3 blocks) %.1f%%, same water %.1f%%, mean difference %.1f | 2,400 x 2,400: same height %.1f%%, same water %.1f%%, old mountains still above 130 %.1f%%, top %d (old %d)", 100.0 * s4 / n4, 100.0 * w4 / n4, mid / n4, 100.0 * same / y.length, 100.0 * wet / y.length, 100.0 * hid / hi, top, topOld)); }
        draw(src, w, l, c, file, 2400, 8, 3); draw(src, w, l, c, file + "-10000", 10000, 20, 2);
    }

    static void draw(CommandSourceStack src, World w, Look l, Cand c, String file, int area, int px, int zoom) throws Exception {
        long t0 = System.nanoTime(); int n = area / px, s = n * zoom, top = 30; int[][] h = new int[n + 1][n + 1]; @SuppressWarnings("unchecked") Holder<Biome>[][] b = new Holder[n][n];
        IntStream.range(0, (n + 1) * (n + 1)).parallel().forEach(p -> { int i = p / (n + 1), k = p % (n + 1), x = i * px - area / 2, z = k * px - area / 2; h[i][k] = w.gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, w.level, l.rs); if (i < n && k < n) b[i][k] = l.biome(x, h[i][k], z); });
        Map<String, Integer> idx = new HashMap<>(), cnt = new HashMap<>(); Map<String, Integer> col = new HashMap<>(); BufferedImage im = new BufferedImage(s + 290, s + top, BufferedImage.TYPE_INT_RGB); Graphics2D g = im.createGraphics(); g.setColor(Color.WHITE); g.fillRect(0, 0, im.getWidth(), im.getHeight()); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); int land = 0;
        for (int i = 0; i < n; i++) for (int k = 0; k < n; k++) { int y = h[i][k], v; if (y < LbTerrain.SEA) { double d = Math.min(1, (LbTerrain.SEA - y) / 35.0); v = (int) (95 - 65 * d) << 16 | (int) (160 - 85 * d) << 8 | (int) (225 - 75 * d); }
            else { land++; cnt.merge(name(b[i][k]), 1, Integer::sum); int q = color(b[i][k], idx); col.put(name(b[i][k]), q); double sh = Math.max(0.5, Math.min(1.3, 0.96 + 0.35 * (h[i + 1][k] + h[i][k + 1] - 2 * y) / px)); v = LbTerrain.clamp((q >> 16 & 255) * sh) << 16 | LbTerrain.clamp((q >> 8 & 255) * sh) << 8 | LbTerrain.clamp((q & 255) * sh); }
            for (int u = 0; u < zoom; u++) for (int o = 0; o < zoom; o++) im.setRGB(i * zoom + u, top + k * zoom + o, v); }
        g.setColor(Color.BLACK); g.setFont(new Font("SansSerif", Font.PLAIN, 14)); g.drawString(file + ", seed " + w.level.getSeed() + ", " + area + " x " + area + " blocks, north is up", 8, 20); double f = zoom / (double) px; int o = s / 2; g.setStroke(new BasicStroke(2)); g.setColor(Color.RED); for (int r : area > 5000 ? new int[]{500, 2000} : new int[]{250, 500, 900}) { int q = (int) (r * f); g.drawOval(o - q, top + o - q, 2 * q, 2 * q); } g.drawLine(o - 6, top + o, o + 6, top + o); g.drawLine(o, top + o - 6, o, top + o + 6);
        int lx = s + 12, ly = 24; g.setFont(new Font("SansSerif", Font.PLAIN, 13)); g.setColor(Color.BLACK); for (String t : new String[]{"Red circles: " + (area > 5000 ? "500 and 2,000" : "250, 500 and 900") + " blocks", "Dark slopes face away from the light", ""}) { g.drawString(t, lx, ly); ly += 18; }
        int total = land; for (var e : cnt.entrySet().stream().sorted((p, q) -> q.getValue() - p.getValue()).limit(area > 5000 ? 42 : 34).toList()) { g.setColor(new Color(col.get(e.getKey()))); g.fillRect(lx, ly, 30, 15); g.setColor(Color.BLACK); g.setStroke(new BasicStroke(1)); g.drawRect(lx, ly, 30, 15); g.drawString(e.getKey().replace('_', ' ') + String.format(Locale.ROOT, " %.1f%%", 100.0 * e.getValue() / total), lx + 38, ly + 12); ly += 20; }
        if (area > 5000) { mark(g, c.lab, "Labyrinth", o, top, f, s); mark(g, c.vil, "Village", o, top, f, s); }
        g.dispose(); Path p = Path.of("..", "exports", "maps", file + ".png"); Files.createDirectories(p.getParent()); javax.imageio.ImageIO.write(im, "png", p.toFile()); LbSampler.say(src, String.format(Locale.ROOT, "map %s in %.0f s, %d land biomes", p.toAbsolutePath().normalize(), (System.nanoTime() - t0) / 1e9, cnt.size()));
    }
    static void mark(Graphics2D g, Spot p, String t, int o, int top, double f, int s) { if (p == null || Math.max(Math.abs(p.x), Math.abs(p.z)) > 5000) return; int x = o + (int) (p.x * f), y = top + o + (int) (p.z * f); g.setColor(Color.WHITE); g.fillRect(x - 5, y - 5, 11, 11); g.setColor(Color.RED); g.fillRect(x - 3, y - 3, 7, 7); int tx = Math.min(x + 9, s - 75); g.setColor(Color.WHITE); g.fillRect(tx - 2, y - 8, 70, 17); g.setColor(Color.BLACK); g.drawString(t, tx, y + 5); }
}
