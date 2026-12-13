package lbsampler;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.*;

/**
 * Building sites in the world of the server, distances are square like the border.
 * /lbspot <min distance> <max distance> <half size> <min y> <max y> <biome regex>   flat and dry sites with that biome, plus the structures around the best ones
 * /lbportal <radius> [more]   Ancient Forest trees with a small Labyrinth portal in the trunk
 */
class LbSpot {
    static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("lbspot").requires(s -> s.hasPermission(4)).then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> {
            try { spot(c.getSource(), StringArgumentType.getString(c, "args").trim().split("\\s+")); } catch (Throwable t) { t.printStackTrace(); LbSampler.say(c.getSource(), "lbspot failed: " + t); } return 1; })));
        e.getDispatcher().register(Commands.literal("lbportal").requires(s -> s.hasPermission(4)).then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> {
            try { portal(c.getSource(), Integer.parseInt(StringArgumentType.getString(c, "args").trim())); } catch (Throwable t) { t.printStackTrace(); LbSampler.say(c.getSource(), "lbportal failed: " + t); } return 1; })));
    }

    record Site(int x, int z, int lo, int hi, int mid, int share, int trees, String biomes, double score) {}

    static void spot(CommandSourceStack src, String[] a) {
        var w = LbClimate.world(src); var rs = w.level().getChunkSource().randomState(); int min = Integer.parseInt(a[0]), max = Integer.parseInt(a[1]), half = Integer.parseInt(a[2]), lowY = Integer.parseInt(a[3]), highY = Integer.parseInt(a[4]); Pattern want = Pattern.compile(a[5]);
        int step = max > 5000 ? 96 : 48, n = 2 * max / step + 1; long t0 = System.nanoTime();
        List<Site> all = IntStream.range(0, n * n).parallel().mapToObj(p -> { int x = -max + p / n * step, z = -max + p % n * step, d = Math.max(Math.abs(x), Math.abs(z)); if (d < min || d > max) return null;
            if (!want.matcher(LbClimate.name(w.bs().getNoiseBiome(x >> 2, 18, z >> 2, rs.sampler()))).find()) return null;
            int lo = 999, hi = 0, hits = 0, cnt = 0; long sum = 0; Map<String, Integer> kinds = new TreeMap<>(); int st = Math.max(8, half / 4);
            for (int i = -half; i <= half; i += st) for (int k = -half; k <= half; k += st) { int y = w.gen().getBaseHeight(x + i, z + k, Heightmap.Types.OCEAN_FLOOR_WG, w.level(), rs);
                if (y < 63 || y < lowY || y > highY) return null; lo = Math.min(lo, y); hi = Math.max(hi, y); if (hi - lo > 30) return null; sum += y; cnt++;
                String b = LbClimate.name(w.bs().getNoiseBiome((x + i) >> 2, y >> 2, (z + k) >> 2, rs.sampler())); kinds.merge(b, 1, Integer::sum); if (want.matcher(b).find()) hits++; }
            int share = 100 * hits / cnt; if (share < 80) return null;
            return new Site(x, z, lo, hi, (int) (sum / cnt), share, 0, kinds.keySet().toString(), hi - lo + (100 - share) / 4.0); }).filter(Objects::nonNull).sorted(Comparator.comparingDouble(Site::score)).toList();
        List<Site> best = new ArrayList<>(); for (Site s : all) if (best.size() < 8 && best.stream().noneMatch(o -> Math.hypot(o.x - s.x, o.z - s.z) < 700)) best.add(s);
        LbSampler.say(src, "spot " + String.join(" ", a) + ": " + all.size() + " sites in " + (System.nanoTime() - t0) / 1000000000L + " s");
        for (Site s : best) LbSampler.say(src, "spot " + s.x + " " + s.z + " ring distance " + Math.max(Math.abs(s.x), Math.abs(s.z)) + " y " + s.lo + "-" + s.hi + " mean " + s.mid + " biome share " + s.share + "% " + s.biomes + " | structures near: " + near(w, s.x, s.z, (half + 60) / 16 + 1));
    }

    static String near(LbClimate.World w, int x, int z, int r) {
        var reg = w.level().registryAccess().registryOrThrow(Registries.STRUCTURE); Set<String> out = new TreeSet<>();
        for (int i = -r; i <= r; i++) for (int k = -r; k <= r; k++) for (var e : w.level().getChunk((x >> 4) + i, (z >> 4) + k, ChunkStatus.STRUCTURE_STARTS).getAllStarts().entrySet())
            if (e.getValue().isValid()) { var b = e.getValue().getBoundingBox(); out.add(reg.getKey(e.getKey()) + " at " + b.getCenter().getX() + " " + b.minY() + " " + b.getCenter().getZ()); }
        return out.isEmpty() ? "none" : String.join(", ", out);
    }

    static void portal(CommandSourceStack src, int radius) {
        var w = LbClimate.world(src); var rs = w.level().getChunkSource().randomState(); var reg = w.level().registryAccess().registryOrThrow(Registries.STRUCTURE); int c = radius / 16, forest = 0, trees = 0; List<int[]> out = new ArrayList<>(); int[] near = {99999, 0, 0};
        for (int i = -c; i <= c; i++) for (int k = -c; k <= c; k++) { int x = i * 16 + 8, z = k * 16 + 8; boolean in = false;
            for (int d = 0; d < 5 && !in; d++) in = LbClimate.name(w.bs().getNoiseBiome((x + (d == 1 ? 8 : d == 2 ? -8 : 0)) >> 2, 20, (z + (d == 3 ? 8 : d == 4 ? -8 : 0)) >> 2, rs.sampler())).equals("ancient_forest");
            if (!in) continue; forest++; int far = Math.max(Math.abs(x), Math.abs(z)); if (far < near[0]) near = new int[]{far, x, z};
            for (var e : w.level().getChunk(i, k, ChunkStatus.STRUCTURE_STARTS).getAllStarts().entrySet()) if (e.getValue().isValid() && String.valueOf(reg.getKey(e.getKey())).equals("tensura:ancient_forest/tree")) { trees++;
                for (var p : e.getValue().getPieces()) if (p instanceof PoolElementStructurePiece q && q.getElement().toString().contains("ancient_forest_labyrinth_tree")) { var b = p.getBoundingBox(); out.add(new int[]{b.getCenter().getX(), b.minY(), b.getCenter().getZ()}); } } }
        out.sort(Comparator.comparingInt(p -> Math.max(Math.abs(p[0]), Math.abs(p[2]))));
        LbSampler.say(src, "portal: " + forest + " Ancient Forest chunks within " + radius + ", nearest " + near[1] + " " + near[2] + " | " + trees + " trees, " + out.size() + " with a Labyrinth portal: " + out.stream().limit(12).map(p -> p[0] + " " + p[1] + " " + p[2]).collect(Collectors.joining(", ")));
    }
}
