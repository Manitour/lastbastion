package lastbastion.core.gear;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lastbastion.core.gear.compat.ApothCompat;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/** /lbgear (op): set, info, top, sim (level hammer n: n forge strikes at +level with hammer tier 0..5). */
final class GearCommands {
    private GearCommands() {}

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("lbgear").requires(s -> s.hasPermission(2))
                .then(Commands.literal("set")
                        .then(Commands.argument("level", IntegerArgumentType.integer(0, WeaponData.MAX_LEVEL))
                                .executes(c -> set(c, IntegerArgumentType.getInteger(c, "level"), -1))
                                .then(Commands.argument("fails", IntegerArgumentType.integer(0, 1000))
                                        .executes(c -> set(c, IntegerArgumentType.getInteger(c, "level"), IntegerArgumentType.getInteger(c, "fails"))))))
                .then(Commands.literal("info").executes(GearCommands::info))
                .then(Commands.literal("top").executes(GearCommands::top))
                .then(Commands.literal("sim")
                        .then(Commands.argument("level", IntegerArgumentType.integer(0, WeaponData.MAX_LEVEL - 1))
                                .then(Commands.argument("hammer", IntegerArgumentType.integer(0, 5))
                                        .then(Commands.argument("n", IntegerArgumentType.integer(1, 10_000_000))
                                                .executes(GearCommands::sim))))));
    }

    private static int set(CommandContext<CommandSourceStack> c, int level, int fails) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ItemStack s = p.getMainHandItem();
        if (!GearApi.isWeapon(s)) {
            c.getSource().sendFailure(Component.translatable("lastbastion_core.gear.cmd.not_weapon"));
            return 0;
        }
        WeaponData d = GearApi.get(s).withLevel(level);
        if (fails >= 0) d = d.withFails(fails);
        GearApi.set(s, d);
        WeaponData done = d;
        c.getSource().sendSuccess(() -> Component.translatable("lastbastion_core.gear.cmd.set", s.getHoverName(), done.level(), done.fails()), true);
        return 1;
    }

    private static int info(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        ItemStack s = p.getMainHandItem();
        WeaponData d = GearApi.get(s);
        GearData.WeaponClass wc = GearApi.weaponClass(s);
        GearData g = GearApi.data();
        List<String> lines = new ArrayList<>();
        lines.add("item " + BuiltInRegistries.ITEM.getKey(s.getItem()) + " weapon=" + GearApi.isWeapon(s)
                + " category=" + ApothCompat.category(s).map(Object::toString).orElse("-")
                + " class=" + (wc == null ? "-" : wc.id() + " (" + wc.attribute() + ")")
                + " rarity=" + ApothCompat.rarity(s).map(Object::toString).orElse("-") + " gems=" + ApothCompat.gemCount(s));
        lines.add("component level=" + d.level() + " fails=" + d.fails() + " quality=" + d.quality().map(Object::toString).orElse("-")
                + " smith=" + d.smith().orElse("-") + " design=" + d.design().map(Object::toString).orElse("-")
                + " bonus=" + (wc == null ? 0 : wc.percentAt(d.level())) + "%");
        lines.add("held attack_damage=" + String.format(java.util.Locale.ROOT, "%.3f", p.getAttributeValue(Attributes.ATTACK_DAMAGE))
                + (wc == null ? "" : " " + wc.attribute() + "=" + attr(p, wc)));
        lines.add("data classes=" + g.stats().classes().size() + " qualities=" + g.qualities().list().size() + " grind levels=" + g.grind().levels().size() + " " + syncCheck(g, d));
        for (String l : lines) c.getSource().sendSuccess(() -> Component.literal(l), false);
        return 1;
    }

    /** Encodes and decodes the sync payload and the held component like the network does (a broken codec kicks players). */
    private static String syncCheck(GearData g, WeaponData d) {
        io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer();
        try {
            GearDataSyncPayload.STREAM_CODEC.encode(b, new GearDataSyncPayload(g));
            int n = b.readableBytes();
            boolean ok = GearDataSyncPayload.STREAM_CODEC.decode(b).data().equals(g);
            b.clear();
            WeaponData.STREAM_CODEC.encode(b, d);
            boolean okW = WeaponData.STREAM_CODEC.decode(b).equals(d);
            return "sync=" + n + "B " + (ok && okW ? "ok" : "MISMATCH data=" + ok + " weapon=" + okW);
        } catch (RuntimeException e) {
            return "sync FAILED " + e.getMessage();
        } finally {
            b.release();
        }
    }

    private static String attr(ServerPlayer p, GearData.WeaponClass wc) {
        var h = GearAttributes.attribute(wc.attribute());
        return h == null || p.getAttribute(h) == null ? "-" : String.format(java.util.Locale.ROOT, "%.3f", p.getAttributeValue(h));
    }

    private static int top(CommandContext<CommandSourceStack> c) {
        List<ForgeRecords.Entry> all = ForgeRecords.get(c.getSource().getServer()).entries();
        if (all.isEmpty()) {
            c.getSource().sendSuccess(() -> Component.translatable("lastbastion_core.gear.cmd.top_empty"), false);
            return 0;
        }
        Map<UUID, List<ForgeRecords.Entry>> byPlayer = new LinkedHashMap<>();
        for (ForgeRecords.Entry e : all) byPlayer.computeIfAbsent(e.player(), k -> new ArrayList<>()).add(e);
        List<List<ForgeRecords.Entry>> rows = new ArrayList<>(byPlayer.values());
        rows.sort(Comparator.<List<ForgeRecords.Entry>>comparingInt(List::size).reversed().thenComparingLong(l -> l.get(0).time()));
        c.getSource().sendSuccess(() -> Component.translatable("lastbastion_core.gear.cmd.top_head"), false);
        for (int i = 0; i < Math.min(10, rows.size()); i++) {
            List<ForgeRecords.Entry> r = rows.get(i);
            int rank = i + 1;
            c.getSource().sendSuccess(() -> Component.translatable("lastbastion_core.gear.cmd.top_row", rank, r.get(0).name(), r.size(), r.get(0).item()), false);
        }
        return rows.size();
    }

    private static int sim(CommandContext<CommandSourceStack> c) {
        GearApi.SimHandler h = GearApi.simHandler();
        if (h == null) {
            c.getSource().sendFailure(Component.translatable("lastbastion_core.gear.cmd.no_sim"));
            return 0;
        }
        return h.run(c.getSource(), IntegerArgumentType.getInteger(c, "level"), IntegerArgumentType.getInteger(c, "hammer"), IntegerArgumentType.getInteger(c, "n"));
    }
}
