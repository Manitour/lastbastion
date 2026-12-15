package lastbastion.core.grind;

import com.mojang.serialization.Codec;
import java.util.Locale;
import lastbastion.core.LastBastionCore;
import lastbastion.core.gear.GearApi;
import lastbastion.core.gear.GearData;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Grind package: Bastion Forge Table (Master Forging port), 6 forging hammers, ice and fire stone; wires /lbgear sim. */
public final class GrindInit {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(LastBastionCore.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LastBastionCore.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, LastBastionCore.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, LastBastionCore.MODID);

    /** {@code lastbastion_core:grindstone} (id kept), the Bastion Forge Table. */
    public static final DeferredBlock<ForgeTableBlock> GRINDSTONE = BLOCKS.register("grindstone", () -> new ForgeTableBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(3.5F, 1200.0F)
                    .sound(SoundType.ANVIL).noOcclusion().pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> GRINDSTONE_ITEM = ITEMS.registerSimpleBlockItem("grindstone", GRINDSTONE);
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ForgeTableBlockEntity>> TABLE_BE = BLOCK_ENTITIES.register("grindstone",
            () -> BlockEntityType.Builder.of(ForgeTableBlockEntity::new, GRINDSTONE.get()).build(null));

    /** Strikes done with a hammer (mastery progress). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> HAMMER_STRIKES = COMPONENTS.registerComponentType("hammer_strikes",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredItem<ForgeHammerItem> IRON_HAMMER = hammer(HammerTier.IRON, Rarity.COMMON);
    public static final DeferredItem<ForgeHammerItem> MASTERED_IRON_HAMMER = hammer(HammerTier.MASTERED_IRON, Rarity.UNCOMMON);
    public static final DeferredItem<ForgeHammerItem> DIAMOND_HAMMER = hammer(HammerTier.DIAMOND, Rarity.UNCOMMON);
    public static final DeferredItem<ForgeHammerItem> MASTERED_DIAMOND_HAMMER = hammer(HammerTier.MASTERED_DIAMOND, Rarity.RARE);
    public static final DeferredItem<ForgeHammerItem> NETHERITE_HAMMER = hammer(HammerTier.NETHERITE, Rarity.RARE);
    public static final DeferredItem<ForgeHammerItem> MASTERED_NETHERITE_HAMMER = hammer(HammerTier.MASTERED_NETHERITE, Rarity.EPIC);
    public static final DeferredItem<ForgeStoneItem> ICE_STONE = ITEMS.registerItem("ice_stone", p -> new ForgeStoneItem(ForgeStoneItem.Kind.ICE, p), new Item.Properties());
    public static final DeferredItem<ForgeStoneItem> FIRE_STONE = ITEMS.registerItem("fire_stone", p -> new ForgeStoneItem(ForgeStoneItem.Kind.FIRE, p), new Item.Properties());

    private GrindInit() {}

    private static DeferredItem<ForgeHammerItem> hammer(HammerTier tier, Rarity rarity) {
        Item.Properties props = new Item.Properties().rarity(rarity);
        if (tier.ordinal() >= HammerTier.NETHERITE.ordinal()) props = props.fireResistant();
        Item.Properties fp = props;
        return ITEMS.registerItem(tier.name().toLowerCase(Locale.ROOT) + "_forging_hammer", p -> new ForgeHammerItem(tier, fp));
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        COMPONENTS.register(modBus);
        modBus.addListener(GrindInit::creativeTabs);
        NeoForge.EVENT_BUS.addListener(GrindInit::onLeftClickBlock);
        GearApi.setSimHandler(GrindInit::sim);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) e.accept(GRINDSTONE_ITEM.get());
        if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            e.accept(IRON_HAMMER.get());
            e.accept(MASTERED_IRON_HAMMER.get());
            e.accept(DIAMOND_HAMMER.get());
            e.accept(MASTERED_DIAMOND_HAMMER.get());
            e.accept(NETHERITE_HAMMER.get());
            e.accept(MASTERED_NETHERITE_HAMMER.get());
        }
        if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            e.accept(ICE_STONE.get());
            e.accept(FIRE_STONE.get());
        }
    }

    /** MF onLeftClickBlock: a hammer on the table never mines it; the server strikes on the start of the click. */
    private static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock e) {
        if (!(e.getLevel().getBlockEntity(e.getPos()) instanceof ForgeTableBlockEntity be)) return;
        if (!(e.getItemStack().getItem() instanceof ForgeHammerItem hammer)) return;
        e.setCanceled(true);
        if (!e.getLevel().isClientSide && e.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) be.onHammerStrike(e.getEntity(), e.getItemStack(), hammer);
    }

    /**
     * /lbgear sim level hammer n: n strikes with the MF rules starting at +level (bar 0), no stones, no quench; prints the
     * rolled outcome shares next to the odds at bar 0 and the mean strikes until +level+1 or a shatter.
     */
    private static int sim(CommandSourceStack src, int level, int hammer, int n) {
        GearData.Grind g = GearApi.data().grind();
        if (g.level(level) == null || g.hammers().size() != 6) {
            src.sendFailure(Component.literal("grind.json is not loaded"));
            return 0;
        }
        HammerTier tier = HammerTier.byOrdinal(hammer);
        RandomSource r = RandomSource.create();
        int[] hits = new int[5];
        for (int i = 0; i < n; i++) hits[ForgeCalc.roll(r, ForgeCalc.odds(g, level, 0, tier, false, ForgeCalc.Stone.NONE))]++;
        ForgeCalc.Odds o = ForgeCalc.odds(g, level, 0, tier, false, ForgeCalc.Stone.NONE);
        // sessions: start bar, strike until the level rises, falls, or shatters
        int sessions = Math.max(1, n / 20);
        long strikes = 0;
        int up = 0, down = 0, shatter = 0;
        for (int s = 0; s < sessions; s++) {
            int lv = level, enh = ForgeCalc.startBar(g, r, tier), cracks = 0, k = 0;
            while (k < 1000) {
                k++;
                int out = ForgeCalc.roll(r, ForgeCalc.odds(g, lv, enh, tier, false, ForgeCalc.Stone.NONE));
                if (out == ForgeCalc.GREAT) enh += ForgeCalc.between(r, g.gains().greatMin(), g.gains().greatMax());
                else if (out == ForgeCalc.UP) enh += ForgeCalc.between(r, g.gains().upMin(), g.gains().upMax());
                else if (out == ForgeCalc.DOWN) enh -= ForgeCalc.between(r, g.gains().downMin(), g.gains().downMax());
                else if (out == ForgeCalc.CRACK && ++cracks >= g.session().maxCracks()) { shatter++; break; }
                if (enh >= 100) { up++; break; }
                if (enh < 0 && lv > 0) { down++; break; }
                if (enh < 0) enh = 0;
            }
            strikes += k;
        }
        String line = String.format(Locale.ROOT, "sim +%d %s n=%d at bar 0: great %.2f (%.2f) up %.2f (%.2f) hold %.2f (%.2f) down %.2f (%.2f) crack %.2f (%.2f)",
                level, tier.name().toLowerCase(Locale.ROOT), n, pct(hits[0], n), o.great() * 100, pct(hits[1], n), o.up() * 100, pct(hits[2], n), o.hold() * 100,
                pct(hits[3], n), o.down() * 100, pct(hits[4], n), o.crack() * 100);
        String line2 = String.format(Locale.ROOT, "sessions=%d: to +%d %.1f%%, to +%d %.1f%%, shatter %.1f%%, mean strikes %.2f",
                sessions, level + 1, up * 100.0 / sessions, Math.max(0, level - 1), down * 100.0 / sessions, shatter * 100.0 / sessions, strikes / (double) sessions);
        src.sendSuccess(() -> Component.literal(line).withStyle(ChatFormatting.WHITE), false);
        src.sendSuccess(() -> Component.literal(line2).withStyle(ChatFormatting.GRAY), false);
        return hits[0] + hits[1];
    }

    private static double pct(int hits, int n) {
        return hits * 100.0 / n;
    }
}
