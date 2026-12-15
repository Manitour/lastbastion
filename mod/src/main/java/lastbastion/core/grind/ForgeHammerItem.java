package lastbastion.core.grind;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** MF ForgingHammerItem: left-click the table to strike, right-click to finalize; evolves into its mastered tier. */
public class ForgeHammerItem extends Item {
    private final HammerTier tier;

    public ForgeHammerItem(HammerTier tier, Properties properties) {
        super(properties.stacksTo(1));
        this.tier = tier;
    }

    public HammerTier tier() {
        return tier;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return tier.mastered() || super.isFoil(stack);
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !(state.getBlock() instanceof ForgeTableBlock) && super.canAttackBlock(state, level, pos, player);
    }

    /** The mastered item of this tier (itself when already mastered). */
    public Item masteredVariant() {
        return switch (tier) {
            case IRON -> GrindInit.MASTERED_IRON_HAMMER.get();
            case DIAMOND -> GrindInit.MASTERED_DIAMOND_HAMMER.get();
            case NETHERITE -> GrindInit.MASTERED_NETHERITE_HAMMER.get();
            default -> this;
        };
    }

    /** MF createMasteredStack: the mastered hammer keeps the components (strike count, name). */
    public ItemStack createMasteredStack(ItemStack old) {
        return old.transmuteCopy(masteredVariant(), 1);
    }

    public static int strikes(ItemStack s) {
        Integer n = s.get(GrindInit.HAMMER_STRIKES.get());
        return n == null ? 0 : n;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        var d = tier.data();
        tooltip.add(Component.translatable("tooltip.lastbastion_core.hammer.tier").withStyle(ChatFormatting.GRAY)
                .append(tier.title().withStyle(tier.color(), ChatFormatting.BOLD)));
        tooltip.add(Component.translatable("tooltip.lastbastion_core.hammer.stats", Math.round(d.stability() * 100), Math.round(d.great() * 100)).withStyle(ChatFormatting.YELLOW));
        if (d.quench() > 0) tooltip.add(Component.translatable("tooltip.lastbastion_core.hammer.quench_bonus", d.quench()).withStyle(ChatFormatting.AQUA));
        int strikes = strikes(stack);
        if (!tier.mastered()) {
            tooltip.add(Component.translatable("tooltip.lastbastion_core.hammer.progress", strikes, d.mastery()).withStyle(ChatFormatting.GREEN));
        } else {
            tooltip.add(Component.translatable("tooltip.lastbastion_core.hammer.mastered", strikes).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            if (tier == HammerTier.MASTERED_IRON) tooltip.add(Component.translatable("tooltip.lastbastion_core.hammer.upgrade_diamond").withStyle(ChatFormatting.DARK_AQUA));
            else if (tier == HammerTier.MASTERED_DIAMOND) tooltip.add(Component.translatable("tooltip.lastbastion_core.hammer.upgrade_netherite").withStyle(ChatFormatting.GOLD));
            else if (tier == HammerTier.MASTERED_NETHERITE) tooltip.add(Component.translatable("tooltip.lastbastion_core.hammer.pinnacle").withStyle(ChatFormatting.RED));
        }
    }
}
