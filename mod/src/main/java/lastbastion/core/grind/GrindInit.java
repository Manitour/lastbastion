package lastbastion.core.grind;

import lastbastion.core.LastBastionCore;
import lastbastion.core.gear.GearApi;
import lastbastion.core.gear.GearData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Grind package: Bastion Grindstone block, protection rune, menu, payloads, roll; wires /lbgear sim. */
public final class GrindInit {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(LastBastionCore.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LastBastionCore.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, LastBastionCore.MODID);

    /** {@code lastbastion_core:grindstone}, no recipe (Forge Hall only). */
    public static final DeferredBlock<BastionGrindstoneBlock> GRINDSTONE = BLOCKS.register("grindstone", () -> new BastionGrindstoneBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(2.0F, 6.0F)
                    .sound(SoundType.STONE).pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> GRINDSTONE_ITEM = ITEMS.registerSimpleBlockItem("grindstone", GRINDSTONE);
    /** {@code lastbastion_core:protection_rune}: in the rune slot a break becomes down one level. */
    public static final DeferredItem<Item> PROTECTION_RUNE = ITEMS.registerSimpleItem("protection_rune", new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final DeferredHolder<MenuType<?>, MenuType<GrindMenu>> MENU = MENUS.register("grindstone", () -> new MenuType<>(GrindMenu::new, FeatureFlags.VANILLA_SET));

    private GrindInit() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(GrindNet::register);
        modBus.addListener(GrindInit::creativeTabs);
        GearApi.setSimHandler(GrindInit::sim);
    }

    private static void creativeTabs(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) e.accept(GRINDSTONE_ITEM.get());
        if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) e.accept(PROTECTION_RUNE.get());
    }

    /** /lbgear sim target fails n: n normal rolls (no needle bonus, no rune) against the table, plus the double odds. */
    private static int sim(CommandSourceStack src, int target, int fails, int n) {
        GearData.Grind g = GearApi.data().grind();
        if (g.level(target) == null) {
            src.sendFailure(Component.literal("grind.json is not loaded"));
            return 0;
        }
        RandomSource r = RandomSource.create();
        int[] hits = new int[6];
        for (int i = 0; i < n; i++) hits[GrindRoll.roll(g, target, fails, 0, false, r)]++;
        GrindRoll.Odds o = GrindRoll.odds(g, target, fails, 0);
        GrindRoll.Odds dn = GrindRoll.doubleOdds(g, target, 0, 0);
        String line = "sim +" + target + " fails " + fails + " n=" + n + ": success " + pct(hits[GrindRoll.SUCCESS], n) + " (table " + GrindMenu.percent(o.success())
                + ") stays " + pct(hits[GrindRoll.STAYS], n) + " (" + GrindMenu.percent(o.same()) + ") down " + pct(hits[GrindRoll.DOWN], n)
                + " (" + GrindMenu.percent(o.down()) + ") break " + pct(hits[GrindRoll.BREAK], n) + " (" + GrindMenu.percent(o.brk()) + ")";
        String line2 = "needle bonus perfect " + GrindMenu.percent(GrindRoll.gradeBonus(g, GrindRoll.PERFECT)) + " good " + GrindMenu.percent(GrindRoll.gradeBonus(g, GrindRoll.GOOD))
                + " · double at +" + target + " (first link): success " + GrindMenu.percent(dn.success()) + " nothing " + GrindMenu.percent(dn.same()) + " break " + GrindMenu.percent(dn.brk());
        src.sendSuccess(() -> Component.literal(line), false);
        src.sendSuccess(() -> Component.literal(line2), false);
        return hits[GrindRoll.SUCCESS];
    }

    private static String pct(int hits, int n) {
        return String.format(java.util.Locale.ROOT, "%.2f", hits * 100.0 / n);
    }
}
