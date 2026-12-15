package lastbastion.core.grind;

import lastbastion.core.gear.GearData;
import lastbastion.core.gear.WeaponData;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** MF ForgingCalculator 1:1, with the quality row replaced by the +N row of grind.json. Shared by server, HUD and /lbgear sim. */
public final class ForgeCalc {
    public enum Stone {
        NONE, ICE, FIRE;

        public static Stone of(ItemStack offhand) {
            if (offhand.isEmpty() || !(offhand.getItem() instanceof ForgeStoneItem s)) return NONE;
            return s.kind() == ForgeStoneItem.Kind.ICE ? ICE : FIRE;
        }
    }

    public static final int GREAT = 0, UP = 1, HOLD = 2, DOWN = 3, CRACK = 4;
    /** MF StrikeOutcomeType colours. */
    public static final int[] OUTCOME_RGB = {0xFFD700, 0x55FF55, 0xDDDDDD, 0xFF8C00, 0xFF2222};

    public record Odds(double great, double up, double hold, double down, double crack) {
        public static final Odds NONE = new Odds(0, 0, 0, 0, 0);

        public double negative() {
            return down + crack;
        }
    }

    private ForgeCalc() {}

    /** MF rollInitialEnhancement. */
    public static int startBar(GearData.Grind g, RandomSource r, HammerTier tier) {
        GearData.Session s = g.session();
        return Mth.clamp(s.startBase() + r.nextInt(Math.max(1, s.startRand())) + tier.level(), s.startMin(), s.startMax());
    }

    /** MF calculateProbabilities; level = current +N (0..9, +10 uses the +9 row). */
    public static Odds odds(GearData.Grind g, int level, int enhancement, HammerTier tier, boolean buff, Stone stone) {
        GearData.Level row = g.level(Math.min(level, WeaponData.MAX_LEVEL - 1));
        if (row == null) return Odds.NONE;
        GearData.Hammer h = g.hammer(tier.ordinal());
        int clampedEnh = Mth.clamp(enhancement, 0, 100);
        double normEnh = clampedEnh / 100.0;
        boolean belowEpic = level < g.epicFrom();
        double extraCrack;
        double extraLoss;
        if (belowEpic) {
            extraCrack = clampedEnh < 93 ? 0.02 * Math.pow(normEnh, 2.0) : 0.02 + 0.26 * Math.pow((clampedEnh - 92) / 8.0, 1.5);
            extraLoss = 0.12 * normEnh + 0.15 * Math.pow(normEnh, 2.5);
        } else {
            extraCrack = 0.06 * normEnh + 0.5 * Math.pow(normEnh, 3.0);
            extraLoss = 0.08 * normEnh + 0.08 * Math.pow(normEnh, 2.0);
        }
        double mitigation = h.stability() * 0.65 + (buff ? g.session().quenchBuff() : 0.0);
        double crackFloor = row.crackMin() >= 0 ? row.crackMin() : (belowEpic ? 0.005 : 0.01);
        double crack = Math.max(crackFloor, row.crack() + extraCrack - mitigation * 0.65);
        double loss = Math.max(0.02, row.down() + extraLoss - mitigation * 0.35);
        double totalNeg = crack + loss;
        if (totalNeg > 0.9) {
            double scale = 0.9 / totalNeg;
            crack *= scale;
            loss *= scale;
            totalNeg = 0.9;
        }
        double remaining = Math.max(0.1, 1.0 - totalNeg);
        double adjGreat = row.great() + h.great() * 0.45 + (buff ? 0.04 : 0.0);
        double adjHold = Math.max(0.05, row.hold() - h.stability() * 0.2);
        double total = adjGreat + row.up() + adjHold;
        double great = remaining * (adjGreat / total);
        double up = remaining * (row.up() / total);
        double hold = Math.max(0.0, remaining - great - up);
        if (stone == Stone.ICE) {
            // the ice stone stops a crack with chance ice_save (then it slips down instead)
            double saved = crack * Mth.clamp(g.session().iceSave(), 0.0, 1.0);
            loss += saved;
            crack -= saved;
        } else if (stone == Stone.FIRE) {
            double halfCrack = crack * 0.5;
            double halfLoss = loss * 0.5;
            crack -= halfCrack;
            loss -= halfLoss;
            great += halfCrack;
            up += halfLoss;
        }
        return new Odds(great, up, hold, loss, crack);
    }

    /** MF rollStrikeOutcome. */
    public static int roll(RandomSource random, Odds d) {
        double jitter = (random.nextDouble() - 0.5) * 0.03;
        double r = Mth.clamp(random.nextDouble() + jitter, 0.0, 0.9999);
        if ((r -= d.great()) < 0) return GREAT;
        if ((r -= d.up()) < 0) return UP;
        if ((r -= d.hold()) < 0) return HOLD;
        if (r - d.down() < 0) return DOWN;
        return d.crack() <= 1.0E-4 ? DOWN : CRACK;
    }

    public static int between(RandomSource r, int min, int max) {
        return min + r.nextInt(Math.max(min, max) - min + 1);
    }
}
