package lbsampler;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.io.PrintWriter;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/**
 * /lbstruct <name> <x> <z> <size>   builds the structure starts of a square area (no blocks) and reports surface structures, overlapping boxes and gaps under the base.
 * Every structure goes to server/local/sampler/struct-<name>.csv. Use it in a new world: existing chunks keep their old structures.
 * Gap: the share of the ground floor whose box bottom is more than 2 blocks above the terrain, before the beard of the terrain adaptation fills it.
 */
class LbStruct {
    static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("lbstruct").requires(s -> s.hasPermission(4)).then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> {
            try { run(c.getSource(), StringArgumentType.getString(c, "args").trim().split("\\s+")); } catch (Throwable t) { t.printStackTrace(); LbSampler.say(c.getSource(), "lbstruct failed: " + t); } return 1; })));
    }

    /** Trees, rocks, single chests and shafts: no buildings. */
    static final Set<String> SKIP = Set.of("tensura:ancient_forest/tree", "tensura:ancient_forest/mushroom", "tensura:ancient_forest/rock", "minecraft:buried_treasure", "minecraft:mineshaft", "minecraft:mineshaft_mesa");
    static class One { String id, adapt; BoundingBox box; List<BoundingBox> pieces = new ArrayList<>(); int ground; boolean surface; double gap, deep, worst; int spread, x, z; }

    static void run(CommandSourceStack src, String[] a) throws Exception {
        var level = src.getServer().overworld(); var w = LbClimate.world(src); var rs = level.getChunkSource().randomState(); var reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        int x0 = Integer.parseInt(a[1]) >> 4, z0 = Integer.parseInt(a[2]) >> 4, n = Integer.parseInt(a[3]) >> 4; long t0 = System.nanoTime(); List<One> all = new ArrayList<>();
        for (int i = 0; i < n; i += 8) {
            for (int d = i; d < Math.min(n, i + 8); d++) for (int k = 0; k < n; k++) for (var e : level.getChunk(x0 + d, z0 + k, ChunkStatus.STRUCTURE_STARTS).getAllStarts().entrySet()) { if (!e.getValue().isValid()) continue;
                One o = new One(); o.id = String.valueOf(reg.getKey(e.getKey())); if (SKIP.contains(o.id)) continue; o.adapt = e.getKey().terrainAdaptation().getSerializedName(); o.box = e.getValue().getBoundingBox(); for (var p : e.getValue().getPieces()) o.pieces.add(p.getBoundingBox());
                o.x = o.box.getCenter().getX(); o.z = o.box.getCenter().getZ(); all.add(o); } }
        double gen = (System.nanoTime() - t0) / 1e9;
        all.parallelStream().forEach(o -> { // terrain under the ground floor: pieces with no other piece below them
            int lo = 999, hi = -99, cells = 0, gap = 0, deep = 0, worst = 0; o.ground = w.gen().getBaseHeight(o.x, o.z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs);
            for (var p : o.pieces) { if (p.maxY() >= w.gen().getBaseHeight(p.getCenter().getX(), p.getCenter().getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level, rs) + 2) o.surface = true;
                if (o.pieces.stream().anyMatch(q -> q != p && q.minY() < p.minY() && q.minX() <= p.maxX() && q.maxX() >= p.minX() && q.minZ() <= p.maxZ() && q.maxZ() >= p.minZ())) continue;
                int sx = Math.max(3, p.getXSpan() / 5), sz = Math.max(3, p.getZSpan() / 5);
                for (int x = p.minX() + 1; x <= p.maxX() - 1 || x == p.minX() + 1; x += sx) for (int z = p.minZ() + 1; z <= p.maxZ() - 1 || z == p.minZ() + 1; z += sz) { int y = w.gen().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, rs); lo = Math.min(lo, y); hi = Math.max(hi, y);
                    int g = p.minY() - y; cells++; if (g > 2) gap++; if (g > 12) deep++; worst = Math.max(worst, g); } }
            o.gap = 100.0 * gap / Math.max(1, cells); o.deep = 100.0 * deep / Math.max(1, cells); o.worst = worst; o.spread = hi - lo; });
        List<One> s = all.stream().filter(o -> o.surface).toList(); int pairs = 0, near = 0; List<String> hit = new ArrayList<>(); Map<String, Integer> who = new HashMap<>();
        for (int i = 0; i < s.size(); i++) for (int k = i + 1; k < s.size(); k++) { One p = s.get(i), q = s.get(k); if (!p.box.inflatedBy(8).intersects(q.box)) continue;
            if (p.pieces.stream().anyMatch(u -> q.pieces.stream().anyMatch(u::intersects))) { pairs++; hit.add(p.id + " + " + q.id + " at " + (p.x + q.x) / 2 + " " + (p.z + q.z) / 2); who.merge(p.id, 1, Integer::sum); who.merge(q.id, 1, Integer::sum); }
            else if (p.pieces.stream().anyMatch(u -> q.pieces.stream().anyMatch(v -> u.inflatedBy(8).intersects(v)))) near++; }
        Path dir = Path.of("local", "sampler"); Files.createDirectories(dir);
        try (PrintWriter f = new PrintWriter(dir.resolve("struct-" + a[0] + ".csv").toFile())) { f.println("id,surface,adapt,x,z,minY,maxY,ground,sizeX,sizeZ,pieces,gapShare,deepShare,worstGap,terrainSpread"); for (One o : all) f.printf(Locale.ROOT, "%s,%b,%s,%d,%d,%d,%d,%d,%d,%d,%d,%.0f,%.0f,%.0f,%d%n", o.id, o.surface, o.adapt, o.x, o.z, o.box.minY(), o.box.maxY(), o.ground, o.box.getXSpan(), o.box.getZSpan(), o.pieces.size(), o.gap, o.deep, o.worst, o.spread); for (String h : hit) f.println("PAIR," + h); }
        long bare = s.stream().filter(o -> o.adapt.equals("none") && o.gap >= 15).count(), beard = s.stream().filter(o -> !o.adapt.equals("none") && o.deep >= 10).count();
        LbSampler.say(src, String.format(Locale.ROOT, "struct %s: %d chunks in %.0f s | %d structures, %d on the surface (%d kinds) | %d pairs overlap, %d more within 8 blocks | gap over 2 without adaptation %d, gap over 12 with adaptation %d, terrain spread over 16: %d",
            a[0], n * n, gen, all.size(), s.size(), s.stream().map(o -> o.id).distinct().count(), pairs, near, bare, beard, s.stream().filter(o -> o.spread > 16).count()));
    }
}
