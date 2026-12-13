package lbsampler;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.*;

/**
 * /lbwhy <structure set> <x> <z> <size>   for every grid place of the set in that square: which of its structures fit the biome there, and what Structurify's checks say.
 * spread: height difference under the corners and centres of the pieces (the number behind "flat"). wet: share of them under water. blocked by: who claimed the place.
 */
class LbWhy {
    static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("lbwhy").requires(s -> s.hasPermission(4)).then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> {
            try { run(c.getSource(), StringArgumentType.getString(c, "args").trim().split("\\s+")); } catch (Throwable t) { t.printStackTrace(); LbSampler.say(c.getSource(), "lbwhy failed: " + t); } return 1; })));
        e.getDispatcher().register(Commands.literal("lbbase").requires(s -> s.hasPermission(4)).then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> {
            try { base(c.getSource(), StringArgumentType.getString(c, "args").trim().split("\\s+")); } catch (Throwable t) { t.printStackTrace(); LbSampler.say(c.getSource(), "lbbase failed: " + t); } return 1; })));
        e.getDispatcher().register(Commands.literal("lbfind").requires(s -> s.hasPermission(4)).then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> {
            try { find(c.getSource(), StringArgumentType.getString(c, "args").trim().split("\\s+")); } catch (Throwable t) { t.printStackTrace(); LbSampler.say(c.getSource(), "lbfind failed: " + t); } return 1; })));
    }

    /** /lbfind <block> <x> <y> <z> <radius>   builds the chunks and lists where that block is. */
    static void find(CommandSourceStack src, String[] a) {
        var level = src.getServer().overworld(); int x = Integer.parseInt(a[1]), y = Integer.parseInt(a[2]), z = Integer.parseInt(a[3]), r = Integer.parseInt(a[4]); List<String> hits = new ArrayList<>();
        for (var q : BlockPos.betweenClosed(x - r, y - r, z - r, x + r, y + r, z + r)) if (String.valueOf(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(q).getBlock())).equals(a[0])) hits.add(q.toShortString());
        LbSampler.say(src, "find " + a[0] + ": " + hits.size() + " at " + hits.stream().limit(12).toList());
    }

    /** /lbbase <x> <z> [<x> <z> ...]   builds the chunks around each place for real and measures the air under the floor of the building there. */
    static void base(CommandSourceStack src, String[] a) {
        var level = src.getServer().overworld(); var reg = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (int i = 0; i + 1 < a.length; i += 2) { int x = Integer.parseInt(a[i]), z = Integer.parseInt(a[i + 1]); Set<Object> seen = new HashSet<>();
            for (int cx = (x >> 4) - 6; cx <= (x >> 4) + 6; cx++) for (int cz = (z >> 4) - 6; cz <= (z >> 4) + 6; cz++) for (var en : level.getChunk(cx, cz, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getAllStarts().entrySet()) {
                var start = en.getValue(); if (!start.isValid() || !start.getBoundingBox().isInside(new BlockPos(x, start.getBoundingBox().minY(), z)) || !seen.add(start)) continue;
                String id = String.valueOf(reg.getKey(en.getKey())); if (LbStruct.SKIP.contains(id)) continue; int cols = 0, open = 0, worst = 0, sum = 0; var pos = new BlockPos.MutableBlockPos();
                for (var p : start.getPieces()) { var b = p.getBoundingBox(); if (start.getPieces().stream().anyMatch(q -> q != p && q.getBoundingBox().minY() < b.minY() && q.getBoundingBox().intersects(b.minX(), b.minZ(), b.maxX(), b.maxZ()))) continue;
                    for (int px = b.minX(); px <= b.maxX(); px++) for (int pz = b.minZ(); pz <= b.maxZ(); pz++) { int y = b.minY(); while (y < b.minY() + 12 && !level.getBlockState(pos.set(px, y, pz)).blocksMotion()) y++; if (y == b.minY() + 12) continue; // lowest solid block of the column
                        int g = 0; while (g < 40 && !level.getBlockState(pos.set(px, y - 1 - g, pz)).blocksMotion()) g++; cols++; sum += g; if (g > 1) open++; worst = Math.max(worst, g); } }
                LbSampler.say(src, String.format(Locale.ROOT, "base %s at %d %d: %d floor columns, %.0f%% with more than 1 block of air below, mean %.1f, worst %d", id, x, z, cols, 100.0 * open / Math.max(1, cols), 1.0 * sum / Math.max(1, cols), worst)); } }
    }

    static void run(CommandSourceStack src, String[] a) throws Exception {
        var level = src.getServer().overworld(); var gen = level.getChunkSource().getGenerator(); var rs = level.getChunkSource().randomState(); var ra = level.registryAccess(); var reg = ra.registryOrThrow(Registries.STRUCTURE);
        var set = ra.registryOrThrow(Registries.STRUCTURE_SET).getOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, ResourceLocation.parse(a[0]))); var p = (RandomSpreadStructurePlacement) set.placement();
        int x0 = Integer.parseInt(a[1]) >> 4, z0 = Integer.parseInt(a[2]) >> 4, n = Integer.parseInt(a[3]) >> 4;
        Map<?, ?> claims = null; for (var m : gen.getClass().getMethods()) if (m.getName().equals("structurify$getStructureSectionClaims")) claims = (Map<?, ?>) m.invoke(gen);
        Set<Long> seen = new HashSet<>();
        for (int cx = x0; cx < x0 + n; cx++) for (int cz = z0; cz < z0 + n; cz++) { var c = p.getPotentialStructureChunk(level.getSeed(), cx, cz); if (c.x < x0 || c.z < z0 || c.x >= x0 + n || c.z >= z0 + n || !seen.add(c.toLong())) continue;
            LbSampler.say(src, "place " + c.getMiddleBlockX() + " " + c.getMiddleBlockZ());
            for (var entry : set.structures()) { var st = entry.structure().value(); // not st.generate: that already runs the checks and claims the place
                var stub = st.findValidGenerationPoint(new Structure.GenerationContext(ra, gen, gen.getBiomeSource(), rs, level.getStructureManager(), level.getSeed(), c, level, st.biomes()::contains)); if (stub.isEmpty()) continue;
                var start = new StructureStart(st, c, 0, stub.get().getPiecesBuilder().build()); if (!start.isValid()) continue;
                int lo = 999, hi = -99, wet = 0, all = 0; Map<String, Integer> by = new TreeMap<>(); Set<Long> done = new HashSet<>();
                for (var piece : start.getPieces()) { var b = piece.getBoundingBox(); int[][] at = {{b.minX(), b.minZ()}, {b.minX(), b.maxZ()}, {b.maxX(), b.minZ()}, {b.maxX(), b.maxZ()}, {(b.minX() + b.maxX()) / 2, (b.minZ() + b.maxZ()) / 2}};
                    if (b.getXSpan() > 2 && b.getZSpan() > 2) for (var q : at) { int y = gen.getFirstOccupiedHeight(q[0], q[1], Heightmap.Types.OCEAN_FLOOR_WG, level, rs); lo = Math.min(lo, y); hi = Math.max(hi, y); all++; if (gen.getFirstFreeHeight(q[0], q[1], Heightmap.Types.WORLD_SURFACE_WG, level, rs) - y != 1) wet++; }
                    if (claims != null) for (int x = (b.minX() >> 4) - 1; x <= (b.maxX() >> 4) + 1; x++) for (int y = (b.minY() >> 4) - 1; y <= (b.maxY() >> 4) + 1; y++) for (int z = (b.minZ() >> 4) - 1; z <= (b.maxZ() >> 4) + 1; z++) { long key = SectionPos.asLong(x, y, z); if (!done.add(key)) continue; Object o = claims.get(key); if (o != null) by.merge((String) o.getClass().getMethod("structureId").invoke(o), 1, Integer::sum); } }
                var box = start.getBoundingBox(); LbSampler.say(src, String.format(Locale.ROOT, "  %s weight %d: spread %d, wet %d%% of %d, y %d to %d, %dx%d, blocked by %s", reg.getKey(st), entry.weight(), hi - lo, 100 * wet / Math.max(1, all), all, box.minY(), box.maxY(), box.getXSpan(), box.getZSpan(), by)); } }
    }
}
