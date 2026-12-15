package lastbastion.core.grind;

import io.netty.buffer.ByteBuf;
import java.util.List;
import lastbastion.core.LastBastionCore;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Grindstone payloads (slices/FORGE-grind.md). Ints are permille unless named ms. The server reads everything from the
 * open {@link GrindMenu}; S2C payloads are stored in the client's open GrindMenu ({@link GrindMenu#odds()} etc.).
 */
public final class GrindNet {
    private GrindNet() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(LastBastionCore.MODID, path);
    }

    // ---------------------------------------------------------------- client to server

    /** Grind button: check, take materials, lock the slots, start the spin. */
    public record GrindStartPayload() implements CustomPacketPayload {
        public static final Type<GrindStartPayload> TYPE = new Type<>(id("grind_start"));
        public static final StreamCodec<ByteBuf, GrindStartPayload> STREAM_CODEC = StreamCodec.unit(new GrindStartPayload());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Strike: ms since the needle started moving (after the ready pause), measured by the client. */
    public record GrindStrikePayload(int elapsedMs) implements CustomPacketPayload {
        public static final Type<GrindStrikePayload> TYPE = new Type<>(id("grind_strike"));
        public static final StreamCodec<ByteBuf, GrindStrikePayload> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(GrindStrikePayload::new, GrindStrikePayload::elapsedMs);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Answer to the double-or-nothing offer: true = spin again, false = walk away. */
    public record GrindDoublePayload(boolean accept) implements CustomPacketPayload {
        public static final Type<GrindDoublePayload> TYPE = new Type<>(id("grind_double"));
        public static final StreamCodec<ByteBuf, GrindDoublePayload> STREAM_CODEC = ByteBufCodecs.BOOL.map(GrindDoublePayload::new, GrindDoublePayload::accept);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ---------------------------------------------------------------- server to client

    /**
     * The odds card, sent on every slot or inventory change (and when the menu state changes).
     * @param target      level the next try aims at (0 when there is no weapon)
     * @param success     permille incl. failstacks, without needle bonus; {@code same} = stays
     * @param brk         break permille without the rune; with {@code runeOk} a break becomes down one level
     * @param fails       failstacks on the weapon
     * @param cost        one stack per cost entry (the item the player has most of in that tag, count = needed)
     * @param have        how many of each cost entry the player carries
     * @param blockReason {@link #OK} or why Grind is not possible
     */
    public record GrindOddsPayload(int target, int success, int same, int down, int brk, int fails, boolean runeOk,
                                   List<ItemStack> cost, List<Integer> have, byte blockReason) implements CustomPacketPayload {
        public static final byte OK = 0, NO_WEAPON = 1, NOT_WEAPON = 2, MAX_LEVEL = 3, NO_MATERIALS = 4, BUSY = 5, NO_DATA = 6;
        public static final Type<GrindOddsPayload> TYPE = new Type<>(id("grind_odds"));
        private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> STACKS = ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(16));
        private static final StreamCodec<ByteBuf, List<Integer>> INTS = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(16));
        public static final StreamCodec<RegistryFriendlyByteBuf, GrindOddsPayload> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.target);
            b.writeVarInt(p.success);
            b.writeVarInt(p.same);
            b.writeVarInt(p.down);
            b.writeVarInt(p.brk);
            b.writeVarInt(p.fails);
            b.writeBoolean(p.runeOk);
            STACKS.encode(b, p.cost);
            INTS.encode(b, p.have);
            b.writeByte(p.blockReason);
        }, b -> new GrindOddsPayload(b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(),
                b.readBoolean(), STACKS.decode(b), INTS.decode(b), b.readByte()));

        /** Same card (ItemStack has no value equals). */
        public boolean sameAs(GrindOddsPayload o) {
            if (o == null || target != o.target || success != o.success || same != o.same || down != o.down || brk != o.brk
                    || fails != o.fails || runeOk != o.runeOk || blockReason != o.blockReason || !have.equals(o.have) || cost.size() != o.cost.size()) return false;
            for (int i = 0; i < cost.size(); i++) if (!ItemStack.matches(cost.get(i), o.cost.get(i))) return false;
            return true;
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * A spin starts: show "ready..." for readyMs, then the needle moves ({@link GrindRoll#needleAt}); zones in permille of
     * the bar: PERFECT [perfectStart, perfectStart+perfectLen], good goodLen on each side, the rest poor.
     * Send {@link GrindStrikePayload} with the ms since the needle started; the server rolls by itself after timeoutMs.
     */
    public record GrindSpinPayload(int sweepMs, int readyMs, int perfectStart, int perfectLen, int goodLen, int timeoutMs,
                                   boolean isDouble) implements CustomPacketPayload {
        public static final Type<GrindSpinPayload> TYPE = new Type<>(id("grind_spin"));
        public static final StreamCodec<ByteBuf, GrindSpinPayload> STREAM_CODEC = StreamCodec.of((b, p) -> {
            ByteBufCodecs.VAR_INT.encode(b, p.sweepMs);
            ByteBufCodecs.VAR_INT.encode(b, p.readyMs);
            ByteBufCodecs.VAR_INT.encode(b, p.perfectStart);
            ByteBufCodecs.VAR_INT.encode(b, p.perfectLen);
            ByteBufCodecs.VAR_INT.encode(b, p.goodLen);
            ByteBufCodecs.VAR_INT.encode(b, p.timeoutMs);
            b.writeBoolean(p.isDouble);
        }, b -> new GrindSpinPayload(ByteBufCodecs.VAR_INT.decode(b), ByteBufCodecs.VAR_INT.decode(b), ByteBufCodecs.VAR_INT.decode(b),
                ByteBufCodecs.VAR_INT.decode(b), ByteBufCodecs.VAR_INT.decode(b), ByteBufCodecs.VAR_INT.decode(b), b.readBoolean()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * Result of a try. outcome: {@link GrindRoll#SUCCESS} 0, STAYS 1, DOWN 2, SAVED 3 (rune), BREAK 4, NOTHING 5 (double lost).
     * @param level      weapon level now (after a break: the level it had)
     * @param ringTier   timing grade {@link GrindRoll#POOR} 0, GOOD 1, PERFECT 2 (timeout, closing or a rejected strike = 0)
     * @param remnant    materials given back after a break
     * @param doubleOffer the server offers double or nothing (valid double.offer_ticks): dblSuccess/dblBreak permille
     *                    without needle bonus, dblNothingLevel = the level a "nothing" falls back to
     */
    public record GrindResultPayload(byte outcome, int level, int fails, byte ringTier, int gemsOut, int gemsLost, List<ItemStack> remnant,
                                     boolean doubleOffer, int dblSuccess, int dblBreak, int dblNothingLevel) implements CustomPacketPayload {
        public static final Type<GrindResultPayload> TYPE = new Type<>(id("grind_result"));
        private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> STACKS = ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(64));
        public static final StreamCodec<RegistryFriendlyByteBuf, GrindResultPayload> STREAM_CODEC = StreamCodec.of((b, p) -> {
            b.writeByte(p.outcome);
            b.writeVarInt(p.level);
            b.writeVarInt(p.fails);
            b.writeByte(p.ringTier);
            b.writeVarInt(p.gemsOut);
            b.writeVarInt(p.gemsLost);
            STACKS.encode(b, p.remnant);
            b.writeBoolean(p.doubleOffer);
            b.writeVarInt(p.dblSuccess);
            b.writeVarInt(p.dblBreak);
            b.writeVarInt(p.dblNothingLevel);
        }, b -> new GrindResultPayload(b.readByte(), b.readVarInt(), b.readVarInt(), b.readByte(), b.readVarInt(), b.readVarInt(),
                STACKS.decode(b), b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ---------------------------------------------------------------- registration

    static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("1");
        r.playToServer(GrindStartPayload.TYPE, GrindStartPayload.STREAM_CODEC, (p, c) -> server(c, m -> m.start((ServerPlayer) c.player())));
        r.playToServer(GrindStrikePayload.TYPE, GrindStrikePayload.STREAM_CODEC, (p, c) -> server(c, m -> m.strike((ServerPlayer) c.player(), p.elapsedMs())));
        r.playToServer(GrindDoublePayload.TYPE, GrindDoublePayload.STREAM_CODEC, (p, c) -> server(c, m -> m.answerDouble((ServerPlayer) c.player(), p.accept())));
        r.playToClient(GrindOddsPayload.TYPE, GrindOddsPayload.STREAM_CODEC, (p, c) -> client(c, p, m -> m.clientReceive(p)));
        r.playToClient(GrindSpinPayload.TYPE, GrindSpinPayload.STREAM_CODEC, (p, c) -> client(c, p, m -> m.clientReceive(p)));
        r.playToClient(GrindResultPayload.TYPE, GrindResultPayload.STREAM_CODEC, (p, c) -> client(c, p, m -> m.clientReceive(p)));
    }

    private static void server(IPayloadContext c, java.util.function.Consumer<GrindMenu> action) {
        c.enqueueWork(() -> {
            if (c.player() instanceof ServerPlayer sp && sp.containerMenu instanceof GrindMenu m) action.accept(m);
        });
    }

    /**
     * No client classes are linked here: the payload goes into the client's open GrindMenu and to the screen's
     * {@code lastbastion.core.grind.client.GrindClientState.accept(payload)} (looked up by name, client dist only;
     * may become a direct call when the client package is merged).
     */
    private static void client(IPayloadContext c, CustomPacketPayload payload, java.util.function.Consumer<GrindMenu> action) {
        c.enqueueWork(() -> {
            Player p = c.player();
            if (p != null && p.containerMenu instanceof GrindMenu m) action.accept(m);
            clientHook(payload);
        });
    }

    private static volatile java.util.Map<Class<?>, java.lang.reflect.Method> hooks;

    private static void clientHook(CustomPacketPayload payload) {
        if (!net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) return;
        if (hooks == null) {
            java.util.Map<Class<?>, java.lang.reflect.Method> found = new java.util.HashMap<>();
            try {
                Class<?> cls = Class.forName("lastbastion.core.grind.client.GrindClientState");
                for (Class<?> type : List.of(GrindOddsPayload.class, GrindSpinPayload.class, GrindResultPayload.class))
                    for (java.lang.reflect.Method mt : cls.getMethods())
                        if (mt.getName().equals("accept") && java.lang.reflect.Modifier.isStatic(mt.getModifiers()) && mt.getParameterCount() == 1
                                && mt.getParameterTypes()[0].isAssignableFrom(type)
                                && (!found.containsKey(type) || found.get(type).getParameterTypes()[0].isAssignableFrom(mt.getParameterTypes()[0])))
                            found.put(type, mt); // the most specific overload wins
            } catch (ClassNotFoundException e) {
                com.mojang.logging.LogUtils.getLogger().warn("grind: lastbastion.core.grind.client.GrindClientState not found, the screen reads the menu only");
            }
            hooks = found;
        }
        java.lang.reflect.Method mt = hooks.get(payload.getClass());
        if (mt == null) return;
        try {
            mt.invoke(null, payload);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("grind client hook failed for " + payload.type().id(), e);
        }
    }
}
