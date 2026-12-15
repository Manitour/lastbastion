package lastbastion.core.grind;

import lastbastion.core.gear.GearData;
import net.minecraft.util.RandomSource;

/**
 * Pure grind math (no world access): odds, rolls and the timing needle. All chances are permille (1000 = 100 %).
 * Rules: slices/FORGE-grind.md. Failstacks and the needle bonus eat "stays" first, then "down", never "break".
 */
public final class GrindRoll {
    private GrindRoll() {}

    public static final byte SUCCESS = 0, STAYS = 1, DOWN = 2, SAVED = 3, BREAK = 4, NOTHING = 5;
    /** Timing grades (GrindResultPayload.ringTier). */
    public static final byte POOR = 0, GOOD = 1, PERFECT = 2;

    /** Odds in permille; {@code same} is "stays" (normal try) or "nothing" (double or nothing). */
    public record Odds(int success, int same, int down, int brk) {
        public static final Odds NONE = new Odds(0, 0, 0, 0);
    }

    private static int pm(double percent) {
        return (int) Math.round(percent * 10);
    }

    /** Failstack bonus in permille for {@code fails} (capped at failstack.max). */
    public static int failBonus(GearData.Grind data, int fails) {
        return pm(Math.min(Math.max(fails, 0), data.failstack().max()) * data.failstack().perFail());
    }

    /** The needle bonus in permille for a grade, capped at needle.max_bonus. */
    public static int gradeBonus(GearData.Grind data, byte grade) {
        GearData.Needle n = data.needle();
        double b = grade == PERFECT ? n.perfect().bonus() : grade == GOOD ? n.good().bonus() : 0;
        return Math.max(0, Math.min(pm(b), pm(n.maxBonus())));
    }

    /** Odds of a normal try at {@code target} (1..10) with failstacks and an extra bonus (needle) in permille. */
    public static Odds odds(GearData.Grind data, int target, int fails, int bonusPermille) {
        GearData.Level l = data.level(target);
        if (l == null) return Odds.NONE;
        int s = clamp(pm(l.success())), d = clamp(pm(l.down())), b = clamp(pm(l.brk()));
        if (s + d + b > 1000) d = Math.max(0, 1000 - s - b);
        int st = 1000 - s - d - b;
        int bonus = Math.max(0, failBonus(data, fails)) + Math.max(0, bonusPermille);
        int t = Math.min(bonus, st);
        st -= t;
        s += t;
        bonus -= t;
        t = Math.min(bonus, d);
        d -= t;
        s += t;
        return new Odds(s, st, d, b);
    }

    /**
     * Odds of a double-or-nothing link at {@code target} with {@code link} earlier links (0 for the first offer):
     * break = max(table break x break_mult, min_break) + chain_add x link; success = table success x success_mult + bonus,
     * capped at 1000 - break; the rest is "nothing".
     */
    public static Odds doubleOdds(GearData.Grind data, int target, int link, int bonusPermille) {
        GearData.Level l = data.level(target);
        if (l == null) return Odds.NONE;
        GearData.DoubleOrNothing dn = data.dbl();
        int b = clamp(pm(Math.max(l.brk() * dn.breakMult(), dn.minBreak()) + dn.chainAdd() * Math.max(0, link)));
        int s = Math.max(0, Math.min(pm(l.success() * dn.successMult()) + Math.max(0, bonusPermille), 1000 - b));
        return new Odds(s, 1000 - s - b, 0, b);
    }

    /** One normal try: SUCCESS, STAYS, DOWN, SAVED (rune turned a break into down) or BREAK. */
    public static byte roll(GearData.Grind data, int target, int fails, int bonusPermille, boolean rune, RandomSource random) {
        Odds o = odds(data, target, fails, bonusPermille);
        int r = random.nextInt(1000);
        if (r < o.success()) return SUCCESS;
        r -= o.success();
        if (r < o.same()) return STAYS;
        r -= o.same();
        if (r < o.down()) return DOWN;
        return rune ? SAVED : BREAK;
    }

    /** One double-or-nothing link: SUCCESS, NOTHING or BREAK (rune and failstacks never count). */
    public static byte rollDouble(GearData.Grind data, int target, int link, int bonusPermille, RandomSource random) {
        Odds o = doubleOdds(data, target, link, bonusPermille);
        int r = random.nextInt(1000);
        if (r < o.success()) return SUCCESS;
        if (r < o.success() + o.same()) return NOTHING;
        return BREAK;
    }

    // ---------------------------------------------------------------- timing needle

    /**
     * Needle position in permille of the bar (0 = left edge) {@code elapsedMs} after it started moving:
     * it starts at the left edge, reaches the right edge after sweepMs, comes back after 2 x sweepMs, and so on.
     * The client screen must draw the needle with this same formula.
     */
    public static int needleAt(int sweepMs, long elapsedMs) {
        if (sweepMs <= 0 || elapsedMs <= 0) return 0;
        long t = elapsedMs % (2L * sweepMs);
        long p = t <= sweepMs ? t : 2L * sweepMs - t;
        return (int) (p * 1000 / sweepMs);
    }

    /** Grade of a needle at {@code pos}: PERFECT inside [start, start+perfectLen], good up to goodLen on each side. */
    public static byte grade(int pos, int perfectStart, int perfectLen, int goodLen) {
        if (pos >= perfectStart && pos <= perfectStart + perfectLen) return PERFECT;
        if (pos >= perfectStart - goodLen && pos <= perfectStart + perfectLen + goodLen) return GOOD;
        return POOR;
    }

    /**
     * Whether a strike's client time is believable: within the server's own elapsed time minus max(ping, 50) + grace
     * and plus grace, not negative and not after the timeout.
     */
    public static boolean strikeValid(int elapsedMs, long serverElapsedMs, int pingMs, int graceMs, int timeoutMs) {
        if (elapsedMs < 0 || elapsedMs > timeoutMs) return false;
        return elapsedMs >= serverElapsedMs - Math.max(pingMs, 50) - graceMs && elapsedMs <= serverElapsedMs + graceMs;
    }

    /** A random PERFECT start (permille) so the good zones on both sides stay on the bar. */
    public static int perfectStart(int perfectLen, int goodLen, RandomSource random) {
        int lo = Math.max(0, goodLen), hi = 1000 - Math.max(0, perfectLen) - Math.max(0, goodLen);
        return hi <= lo ? Math.max(0, (1000 - perfectLen) / 2) : lo + random.nextInt(hi - lo + 1);
    }

    private static int clamp(int pm) {
        return Math.max(0, Math.min(1000, pm));
    }
}
