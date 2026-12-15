package lastbastion.core.grind.client;

import com.mojang.logging.LogUtils;
import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

/**
 * The client's view of the open grindstone: the last odds card and the listener (the open {@link GrindScreen}).
 * Plain Java on purpose (no client classes): the S2C payload handlers are registered on both sides.
 *
 * <p>Wiring: each S2C handler in {@code GrindNet} calls {@code GrindClientState.accept(payload)} on the main thread
 * (inside {@code context.enqueueWork}). {@link #accept} reads the record components by the names fixed in
 * slices/FORGE-grind.md, so this package compiles without the server classes. Ints are permille.
 */
public final class GrindClientState {
    private static final Logger LOGGER = LogUtils.getLogger();

    /** {@code GrindOddsPayload}. blockReason 0 = can grind. */
    public record Odds(int target, int success, int same, int down, int brk, int fails, boolean runeOk,
                       List<ItemStack> cost, List<Integer> have, int blockReason) {}

    /** {@code GrindSpinPayload}; zones in permille of the bar, good zones on each side of PERFECT. */
    public record Spin(int sweepMs, int readyMs, int perfectStart, int perfectLen, int goodLen, int timeoutMs, boolean isDouble) {}

    /** {@code GrindResultPayload}. Outcomes 0 success, 1 stays, 2 down, 3 saved by rune, 4 break, 5 nothing; ringTier 0 poor, 1 good, 2 PERFECT. */
    public record Result(int outcome, int level, int fails, int ringTier, int gemsOut, int gemsLost, List<ItemStack> remnant,
                         boolean doubleOffer, int dblSuccess, int dblBreak, int dblNothingLevel) {}

    public interface Listener {
        void onOdds(Odds odds);
        void onSpin(Spin spin);
        void onResult(Result result);
    }

    private static Odds lastOdds;
    private static Listener listener;
    private static boolean warned;

    private GrindClientState() {}

    /** One entry for all three S2C grind payloads. Call on the client main thread. */
    public static void accept(Object payload) {
        try {
            switch (payload.getClass().getSimpleName()) {
                case "GrindOddsPayload" -> onOdds(new Odds(i(payload, "target"), i(payload, "success"), i(payload, "same"),
                        i(payload, "down"), i(payload, "brk"), i(payload, "fails"), b(payload, "runeOk"),
                        stacks(payload, "cost"), ints(payload, "have"), i(payload, "blockReason")));
                case "GrindSpinPayload" -> onSpin(new Spin(i(payload, "sweepMs"), i(payload, "readyMs"), i(payload, "perfectStart"),
                        i(payload, "perfectLen"), i(payload, "goodLen"), i(payload, "timeoutMs"), b(payload, "isDouble")));
                case "GrindResultPayload" -> onResult(new Result(i(payload, "outcome"), i(payload, "level"), i(payload, "fails"),
                        i(payload, "ringTier"), i(payload, "gemsOut"), i(payload, "gemsLost"), stacks(payload, "remnant"),
                        b(payload, "doubleOffer"), i(payload, "dblSuccess"), i(payload, "dblBreak"), i(payload, "dblNothingLevel")));
                default -> warnOnce("unknown grind payload " + payload.getClass().getName());
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            warnOnce("grind payload " + payload.getClass().getName() + " does not match FORGE-grind: " + e);
        }
    }

    public static void onOdds(Odds odds) {
        lastOdds = odds;
        if (listener != null) listener.onOdds(odds);
    }

    public static void onSpin(Spin spin) {
        if (listener != null) listener.onSpin(spin);
    }

    public static void onResult(Result result) {
        if (listener != null) listener.onResult(result);
    }

    public static Odds lastOdds() {
        return lastOdds;
    }

    static void listen(Listener l) {
        listener = l;
    }

    /** Screen closed: forget everything; the next screen waits for fresh odds. */
    static void clear(Listener l) {
        if (listener == l) listener = null;
        lastOdds = null;
    }

    static void clearAll() {
        listener = null;
        lastOdds = null;
    }

    // ---------------------------------------------------------------- record access by component name

    private static Object get(Object rec, String name) throws ReflectiveOperationException {
        RecordComponent[] parts = rec.getClass().getRecordComponents();
        if (parts == null) throw new NoSuchFieldException("not a record");
        for (RecordComponent c : parts) {
            if (c.getName().equals(name)) {
                var accessor = c.getAccessor();
                accessor.setAccessible(true);
                return accessor.invoke(rec);
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static int i(Object rec, String name) throws ReflectiveOperationException {
        Object v = get(rec, name);
        if (v instanceof Boolean bool) return bool ? 1 : 0;
        return ((Number) v).intValue();
    }

    private static boolean b(Object rec, String name) throws ReflectiveOperationException {
        Object v = get(rec, name);
        return v instanceof Boolean bool ? bool : ((Number) v).intValue() != 0;
    }

    private static List<ItemStack> stacks(Object rec, String name) throws ReflectiveOperationException {
        List<ItemStack> out = new ArrayList<>();
        if (get(rec, name) instanceof List<?> list) {
            for (Object o : list) if (o instanceof ItemStack s) out.add(s);
        }
        return List.copyOf(out);
    }

    private static List<Integer> ints(Object rec, String name) throws ReflectiveOperationException {
        List<Integer> out = new ArrayList<>();
        if (get(rec, name) instanceof List<?> list) {
            for (Object o : list) out.add(o instanceof Number n ? n.intValue() : 0);
        }
        return List.copyOf(out);
    }

    private static void warnOnce(String msg) {
        if (warned) return;
        warned = true;
        LOGGER.warn("[lastbastion_core] {}", msg);
    }
}
