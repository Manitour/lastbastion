package lastbastion.core.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;

/**
 * Immutable snapshot of the balancing files in {@code data/lastbastion/forging/}, swapped as a whole on /reload.
 * Percent values are plain percent (90 = 90 %). Unknown JSON keys are ignored (used for "_doc" notes).
 * A part that fails to parse keeps the last good one; before the first load every part is empty.
 */
public record GearData(Stats stats, Qualities qualities, Grind grind) {
    public static final GearData EMPTY = new GearData(Stats.EMPTY, Qualities.EMPTY, Grind.EMPTY);

    public static final Codec<GearData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Stats.CODEC.fieldOf("stats").forGetter(GearData::stats),
            Qualities.CODEC.fieldOf("quality").forGetter(GearData::qualities),
            Grind.CODEC.fieldOf("grind").forGetter(GearData::grind)
    ).apply(i, GearData::new));

    public GearData withStats(Stats s) { return new GearData(s, qualities, grind); }
    public GearData withQualities(Qualities q) { return new GearData(stats, q, grind); }
    public GearData withGrind(Grind g) { return new GearData(stats, qualities, g); }

    // ---------------------------------------------------------------- stats.json (owner gear)

    /** @param weaponCategories Apotheosis loot categories that count as weapons (isWeapon). */
    public record Stats(List<ResourceLocation> weaponCategories, List<WeaponClass> classes) {
        public static final Stats EMPTY = new Stats(List.of(), List.of());
        public static final Codec<Stats> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.listOf().optionalFieldOf("weapon_categories", List.of()).forGetter(Stats::weaponCategories),
                WeaponClass.CODEC.listOf().optionalFieldOf("classes", List.of()).forGetter(Stats::classes)
        ).apply(i, Stats::new));

        public Stats {
            weaponCategories = List.copyOf(weaponCategories);
            classes = classes.stream().sorted(Comparator.comparingInt(WeaponClass::priority).reversed()).toList();
        }
    }

    /**
     * A weapon class; the matching class with the highest priority wins.
     * Matches when the Apotheosis category is in {@code categories} or the item is in one of {@code tags}.
     * @param perLevel cumulative bonus in percent for +1..+10 (10 entries)
     */
    public record WeaponClass(String id, int priority, List<ResourceLocation> categories, List<TagKey<Item>> tags,
                              ResourceLocation attribute, AttributeModifier.Operation operation, List<Double> perLevel) {
        public static final Codec<WeaponClass> CODEC = RecordCodecBuilder.<WeaponClass>create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(WeaponClass::id),
                Codec.INT.optionalFieldOf("priority", 0).forGetter(WeaponClass::priority),
                ResourceLocation.CODEC.listOf().optionalFieldOf("categories", List.of()).forGetter(WeaponClass::categories),
                TagKey.codec(Registries.ITEM).listOf().optionalFieldOf("tags", List.of()).forGetter(WeaponClass::tags),
                ResourceLocation.CODEC.fieldOf("attribute").forGetter(WeaponClass::attribute),
                AttributeModifier.Operation.CODEC.optionalFieldOf("operation", AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL).forGetter(WeaponClass::operation),
                Codec.DOUBLE.listOf().fieldOf("per_level").forGetter(WeaponClass::perLevel)
        ).apply(i, WeaponClass::new));

        /** Null when fine, else what is wrong (the loader keeps the last good file). */
        public String problem() {
            return perLevel.size() == WeaponData.MAX_LEVEL ? null : "class " + id + ": per_level needs " + WeaponData.MAX_LEVEL + " entries";
        }

        /** Cumulative percent at level 1..10, 0 for level 0. */
        public double percentAt(int level) {
            return level <= 0 ? 0 : perLevel.get(Math.min(level, perLevel.size()) - 1);
        }
    }

    // ---------------------------------------------------------------- quality.json (owner gear)

    public record Qualities(List<Quality> list) {
        public static final Qualities EMPTY = new Qualities(List.of());
        public static final Codec<Qualities> CODEC = RecordCodecBuilder.create(i -> i.group(
                Quality.CODEC.listOf().optionalFieldOf("qualities", List.of()).forGetter(Qualities::list)
        ).apply(i, Qualities::new));

        public Optional<Quality> get(ResourceLocation id) {
            return list.stream().filter(q -> q.id().equals(id)).findFirst();
        }
    }

    /**
     * @param bonus percent on the class attribute, same operation as the class (-10 = Crude)
     * @param name  lang key of the name
     */
    public record Quality(ResourceLocation id, String name, TextColor color, double bonus) {
        public static final Codec<Quality> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("id").forGetter(Quality::id),
                Codec.STRING.fieldOf("name").forGetter(Quality::name),
                TextColor.CODEC.optionalFieldOf("color", TextColor.fromRgb(0xAAAAAA)).forGetter(Quality::color),
                Codec.DOUBLE.optionalFieldOf("bonus", 0.0).forGetter(Quality::bonus)
        ).apply(i, Quality::new));
    }

    // ---------------------------------------------------------------- grind.json (owner grind; parsed here)

    /**
     * @param levels       exactly 10 entries, index 0 = target +1
     * @param announceFrom chat line to all for every finished try with this target level or higher
     */
    public record Grind(List<Level> levels, Failstack failstack, Needle needle, Rune rune, Break brk,
                        DoubleOrNothing dbl, int announceFrom) {
        public static final Grind EMPTY = new Grind(List.of(), Failstack.DEFAULT, Needle.DEFAULT, Rune.DEFAULT, Break.DEFAULT, DoubleOrNothing.DEFAULT, 7);
        public static final Codec<Grind> CODEC = RecordCodecBuilder.<Grind>create(i -> i.group(
                Level.CODEC.listOf().fieldOf("levels").forGetter(Grind::levels),
                Failstack.CODEC.optionalFieldOf("failstack", Failstack.DEFAULT).forGetter(Grind::failstack),
                Needle.CODEC.optionalFieldOf("needle", Needle.DEFAULT).forGetter(Grind::needle),
                Rune.CODEC.optionalFieldOf("rune", Rune.DEFAULT).forGetter(Grind::rune),
                Break.CODEC.optionalFieldOf("break", Break.DEFAULT).forGetter(Grind::brk),
                DoubleOrNothing.CODEC.optionalFieldOf("double", DoubleOrNothing.DEFAULT).forGetter(Grind::dbl),
                Codec.INT.optionalFieldOf("announce_from", 7).forGetter(Grind::announceFrom)
        ).apply(i, Grind::new));

        /** Null when fine, else what is wrong (the loader keeps the last good file). */
        public String problem() {
            if (levels.size() != WeaponData.MAX_LEVEL) return "levels needs " + WeaponData.MAX_LEVEL + " entries, has " + levels.size();
            for (int n = 0; n < levels.size(); n++) {
                Level l = levels.get(n);
                if (l.success() + l.down() + l.brk() > 100.0001 || l.success() < 0 || l.down() < 0 || l.brk() < 0) return "level +" + (n + 1) + ": success + down + break must be 0..100";
            }
            return null;
        }

        /** The row for target level 1..10, or null when not loaded or out of range. */
        public Level level(int target) {
            return target >= 1 && target <= levels.size() ? levels.get(target - 1) : null;
        }
    }

    /** One target level. Percent; "stays" is the rest (100 - success - down - break). */
    public record Level(double success, double down, double brk, List<Cost> cost) {
        public static final Codec<Level> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.DOUBLE.fieldOf("success").forGetter(Level::success),
                Codec.DOUBLE.optionalFieldOf("down", 0.0).forGetter(Level::down),
                Codec.DOUBLE.optionalFieldOf("break", 0.0).forGetter(Level::brk),
                Cost.CODEC.listOf().optionalFieldOf("cost", List.of()).forGetter(Level::cost)
        ).apply(i, Level::new));

        public double stays() {
            return Math.max(0, 100 - success - down - brk);
        }
    }

    /** Items of a tag, taken from the player's inventory per try. */
    public record Cost(TagKey<Item> tag, int count) {
        public static final Codec<Cost> CODEC = RecordCodecBuilder.create(i -> i.group(
                TagKey.codec(Registries.ITEM).fieldOf("tag").forGetter(Cost::tag),
                Codec.INT.fieldOf("count").forGetter(Cost::count)
        ).apply(i, Cost::new));
    }

    /** @param perFail percent success per fail · @param max most failstacks an item can hold */
    public record Failstack(double perFail, int max) {
        public static final Failstack DEFAULT = new Failstack(2, 25);
        public static final Codec<Failstack> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.DOUBLE.optionalFieldOf("per_fail", 2.0).forGetter(Failstack::perFail),
                Codec.INT.optionalFieldOf("max", 25).forGetter(Failstack::max)
        ).apply(i, Failstack::new));
    }

    /**
     * Timing needle. Times in ms; {@code sweepMs} is one way across the bar.
     * @param maxBonus the ring bonus is capped at this percent
     */
    public record Needle(int sweepMs, int readyMs, Zone perfect, Zone good, int timeoutMs, int graceMs, double maxBonus) {
        public static final Needle DEFAULT = new Needle(550, 800, new Zone(100, 10), new Zone(150, 5), 8000, 100, 10);
        public static final Codec<Needle> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("sweep_ms", 550).forGetter(Needle::sweepMs),
                Codec.INT.optionalFieldOf("ready_ms", 800).forGetter(Needle::readyMs),
                Zone.CODEC.optionalFieldOf("perfect", new Zone(100, 10)).forGetter(Needle::perfect),
                Zone.CODEC.optionalFieldOf("good", new Zone(150, 5)).forGetter(Needle::good),
                Codec.INT.optionalFieldOf("timeout_ms", 8000).forGetter(Needle::timeoutMs),
                Codec.INT.optionalFieldOf("grace_ms", 100).forGetter(Needle::graceMs),
                Codec.DOUBLE.optionalFieldOf("max_bonus", 10.0).forGetter(Needle::maxBonus)
        ).apply(i, Needle::new));

    }

    /** @param size permille of the bar (good: on each side of PERFECT) · @param bonus percent success */
    public record Zone(int size, double bonus) {
        public static final Codec<Zone> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("size").forGetter(Zone::size),
                Codec.DOUBLE.fieldOf("bonus").forGetter(Zone::bonus)
        ).apply(i, Zone::new));
    }

    /** @param consume "on_save" (used up only when it turns a break into down) or "always" */
    public record Rune(String consume) {
        public static final Rune DEFAULT = new Rune("on_save");
        public static final Codec<Rune> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("consume", "on_save").forGetter(Rune::consume)
        ).apply(i, Rune::new));

        public boolean onlyOnSave() {
            return !"always".equals(consume);
        }
    }

    /** @param gemPop percent per gem to survive · @param refund percent of this try's materials back · @param refundMin at least */
    public record Break(double gemPop, double refund, int refundMin) {
        public static final Break DEFAULT = new Break(50, 30, 1);
        public static final Codec<Break> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.DOUBLE.optionalFieldOf("gem_pop", 50.0).forGetter(Break::gemPop),
                Codec.DOUBLE.optionalFieldOf("refund", 30.0).forGetter(Break::refund),
                Codec.INT.optionalFieldOf("refund_min", 1).forGetter(Break::refundMin)
        ).apply(i, Break::new));
    }

    /**
     * Double or nothing. break = max(table break x breakMult, minBreak) + chainAdd per earlier link;
     * success = table success x successMult + ring bonus, capped at 100 - break.
     */
    public record DoubleOrNothing(double successMult, double breakMult, double minBreak, double chainAdd, int maxChain, int offerTicks) {
        public static final DoubleOrNothing DEFAULT = new DoubleOrNothing(0.75, 2, 10, 5, 3, 200);
        public static final Codec<DoubleOrNothing> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.DOUBLE.optionalFieldOf("success_mult", 0.75).forGetter(DoubleOrNothing::successMult),
                Codec.DOUBLE.optionalFieldOf("break_mult", 2.0).forGetter(DoubleOrNothing::breakMult),
                Codec.DOUBLE.optionalFieldOf("min_break", 10.0).forGetter(DoubleOrNothing::minBreak),
                Codec.DOUBLE.optionalFieldOf("chain_add", 5.0).forGetter(DoubleOrNothing::chainAdd),
                Codec.INT.optionalFieldOf("max_chain", 3).forGetter(DoubleOrNothing::maxChain),
                Codec.INT.optionalFieldOf("offer_ticks", 200).forGetter(DoubleOrNothing::offerTicks)
        ).apply(i, DoubleOrNothing::new));
    }
}
