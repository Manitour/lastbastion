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
     * Bastion Forge Table (Master Forging rules, +N instead of qualities). Chances are fractions (0.24 = 24 %).
     * @param levels       exactly 10 rows, index = the weapon's current +N (0..9)
     * @param epicFrom     rows from this +N use MF's Epic heat curve and crack floor
     * @param hammers      6 rows: iron, mastered iron, diamond, mastered diamond, netherite, mastered netherite
     * @param announceFrom chat line to all when a finalize ends at this +N or higher
     */
    public record Grind(List<Level> levels, int epicFrom, Gains gains, Session session, List<Hammer> hammers, int announceFrom) {
        public static final Grind EMPTY = new Grind(List.of(), 5, Gains.DEFAULT, Session.DEFAULT, List.of(), 7);
        public static final Codec<Grind> CODEC = RecordCodecBuilder.<Grind>create(i -> i.group(
                Level.CODEC.listOf().fieldOf("levels").forGetter(Grind::levels),
                Codec.INT.optionalFieldOf("epic_from", 5).forGetter(Grind::epicFrom),
                Gains.CODEC.optionalFieldOf("gains", Gains.DEFAULT).forGetter(Grind::gains),
                Session.CODEC.optionalFieldOf("session", Session.DEFAULT).forGetter(Grind::session),
                Hammer.CODEC.listOf().fieldOf("hammers").forGetter(Grind::hammers),
                Codec.INT.optionalFieldOf("announce_from", 7).forGetter(Grind::announceFrom)
        ).apply(i, Grind::new));

        /** Null when fine, else what is wrong (the loader keeps the last good file). */
        public String problem() {
            if (levels.size() != WeaponData.MAX_LEVEL) return "levels needs " + WeaponData.MAX_LEVEL + " entries (+0..+9), has " + levels.size();
            if (hammers.size() != 6) return "hammers needs 6 entries, has " + hammers.size();
            for (int n = 0; n < levels.size(); n++) {
                Level l = levels.get(n);
                double sum = l.great() + l.up() + l.hold() + l.down() + l.crack();
                if (l.great() < 0 || l.up() < 0 || l.hold() < 0 || l.down() < 0 || l.crack() < 0 || sum <= 0) return "level +" + n + ": chances must be >= 0";
                if (l.look() < 0 || l.look() > 6) return "level +" + n + ": look must be 0..6";
            }
            return null;
        }

        /** The row for current level 0..9, or null when not loaded or out of range. */
        public Level level(int current) {
            return current >= 0 && current < levels.size() ? levels.get(current) : null;
        }

        /** Hammer row by tier ordinal 0..5 (falls back to an all-zero hammer when not loaded). */
        public Hammer hammer(int tier) {
            return tier >= 0 && tier < hammers.size() ? hammers.get(tier) : Hammer.NONE;
        }
    }

    /**
     * One +N row. MF base odds (great, up, hold, down, crack) before the heat curve; look = MF quality style 0..6
     * (Rough..??) for colours and effects. fee: paid once per session, the first time the session works on that level. crack_min: the lowest crack
     * chance per strike after hammer and quench (-1 = MF default 0.005 below epic_from, 0.01 from it); keeps a small
     * shatter risk on low levels even with the best hammer.
     */
    public record Level(int look, double great, double up, double hold, double down, double crack, double crackMin, List<Cost> fee) {
        public static final Codec<Level> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("look", 0).forGetter(Level::look),
                Codec.DOUBLE.fieldOf("great").forGetter(Level::great),
                Codec.DOUBLE.fieldOf("up").forGetter(Level::up),
                Codec.DOUBLE.fieldOf("hold").forGetter(Level::hold),
                Codec.DOUBLE.fieldOf("down").forGetter(Level::down),
                Codec.DOUBLE.fieldOf("crack").forGetter(Level::crack),
                Codec.DOUBLE.optionalFieldOf("crack_min", -1.0).forGetter(Level::crackMin),
                Cost.CODEC.listOf().optionalFieldOf("fee", List.of()).forGetter(Level::fee)
        ).apply(i, Level::new));
    }

    /** Items of a tag, taken from the outer table slots. */
    public record Cost(TagKey<Item> tag, int count) {
        public static final Codec<Cost> CODEC = RecordCodecBuilder.create(i -> i.group(
                TagKey.codec(Registries.ITEM).fieldOf("tag").forGetter(Cost::tag),
                Codec.INT.fieldOf("count").forGetter(Cost::count)
        ).apply(i, Cost::new));
    }

    /** Bar steps, inclusive min..max (MF config successGain, greatSuccessGain, lossPenalty, quenchReduce). */
    public record Gains(int upMin, int upMax, int greatMin, int greatMax, int downMin, int downMax, int quenchMin, int quenchMax) {
        public static final Gains DEFAULT = new Gains(17, 24, 45, 55, 16, 25, 1, 10);
        public static final Codec<Gains> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("up_min", 17).forGetter(Gains::upMin),
                Codec.INT.optionalFieldOf("up_max", 24).forGetter(Gains::upMax),
                Codec.INT.optionalFieldOf("great_min", 45).forGetter(Gains::greatMin),
                Codec.INT.optionalFieldOf("great_max", 55).forGetter(Gains::greatMax),
                Codec.INT.optionalFieldOf("down_min", 16).forGetter(Gains::downMin),
                Codec.INT.optionalFieldOf("down_max", 25).forGetter(Gains::downMax),
                Codec.INT.optionalFieldOf("quench_min", 1).forGetter(Gains::quenchMin),
                Codec.INT.optionalFieldOf("quench_max", 10).forGetter(Gains::quenchMax)
        ).apply(i, Gains::new));
    }

    /**
     * Session rules. Start bar = clamp(startBase + rand(startRand) + hammer tier, startMin, startMax).
     * @param refund   percent chance per paid fee item to come back on a shatter
     * @param gemPop   percent chance per socketed gem to survive a shatter
     * @param cooldown ticks between two strikes
     */
    public record Session(int startBase, int startRand, int startMin, int startMax, int maxCracks, int quenchLimit, double quenchBuff,
                          double refund, double gemPop, int cooldown, double iceSave) {
        public static final Session DEFAULT = new Session(15, 32, 10, 55, 2, 5, 0.12, 50, 50, 6, 0.5);
        public static final Codec<Session> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("start_base", 15).forGetter(Session::startBase),
                Codec.INT.optionalFieldOf("start_rand", 32).forGetter(Session::startRand),
                Codec.INT.optionalFieldOf("start_min", 10).forGetter(Session::startMin),
                Codec.INT.optionalFieldOf("start_max", 55).forGetter(Session::startMax),
                Codec.INT.optionalFieldOf("max_cracks", 2).forGetter(Session::maxCracks),
                Codec.INT.optionalFieldOf("quench_limit", 5).forGetter(Session::quenchLimit),
                Codec.DOUBLE.optionalFieldOf("quench_buff", 0.12).forGetter(Session::quenchBuff),
                Codec.DOUBLE.optionalFieldOf("refund", 50.0).forGetter(Session::refund),
                Codec.DOUBLE.optionalFieldOf("gem_pop", 50.0).forGetter(Session::gemPop),
                Codec.INT.optionalFieldOf("cooldown", 6).forGetter(Session::cooldown),
                Codec.DOUBLE.optionalFieldOf("ice_save", 0.5).forGetter(Session::iceSave)
        ).apply(i, Session::new));
    }

    /** MF HammerTier numbers. mastery = strikes until it turns into the mastered hammer (0 = already mastered). */
    public record Hammer(double stability, double great, int quench, int mastery) {
        public static final Hammer NONE = new Hammer(0, 0, 0, 0);
        public static final Codec<Hammer> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.DOUBLE.optionalFieldOf("stability", 0.0).forGetter(Hammer::stability),
                Codec.DOUBLE.optionalFieldOf("great", 0.0).forGetter(Hammer::great),
                Codec.INT.optionalFieldOf("quench", 0).forGetter(Hammer::quench),
                Codec.INT.optionalFieldOf("mastery", 0).forGetter(Hammer::mastery)
        ).apply(i, Hammer::new));
    }
}
