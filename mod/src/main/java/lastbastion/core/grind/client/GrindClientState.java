package lastbastion.core.grind.client;

import java.util.List;
import lastbastion.core.grind.GrindNet;
import net.minecraft.world.item.ItemStack;

/**
 * The client's view of the open grindstone: the last odds card and the listener (the open {@link GrindScreen}).
 * Only reached from {@code GrindNet}'s client-only hook (client dist), on the main thread inside
 * {@code context.enqueueWork}. Ints are permille.
 */
public final class GrindClientState {
    /** {@code GrindOddsPayload}. blockReason 0 = can grind (see {@link GrindNet.GrindOddsPayload} constants). */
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

    private GrindClientState() {}

    public static void accept(GrindNet.GrindOddsPayload p) {
        onOdds(new Odds(p.target(), p.success(), p.same(), p.down(), p.brk(), p.fails(), p.runeOk(),
                List.copyOf(p.cost()), List.copyOf(p.have()), p.blockReason()));
    }

    public static void accept(GrindNet.GrindSpinPayload p) {
        onSpin(new Spin(p.sweepMs(), p.readyMs(), p.perfectStart(), p.perfectLen(), p.goodLen(), p.timeoutMs(), p.isDouble()));
    }

    public static void accept(GrindNet.GrindResultPayload p) {
        onResult(new Result(p.outcome(), p.level(), p.fails(), p.ringTier(), p.gemsOut(), p.gemsLost(), List.copyOf(p.remnant()),
                p.doubleOffer(), p.dblSuccess(), p.dblBreak(), p.dblNothingLevel()));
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
}
