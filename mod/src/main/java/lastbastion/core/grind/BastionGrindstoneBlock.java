package lastbastion.core.grind;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.GrindstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * {@code lastbastion_core:grindstone}: the vanilla grindstone's shape and block states (the model reuses it), but it
 * opens the Bastion Grindstone menu. No block entity and no inventory: items go back to the player on close.
 */
public class BastionGrindstoneBlock extends GrindstoneBlock {
    public static final MapCodec<GrindstoneBlock> CODEC = simpleCodec(BastionGrindstoneBlock::new);

    public BastionGrindstoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<GrindstoneBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        player.openMenu(state.getMenuProvider(level, pos));
        return InteractionResult.CONSUME;
    }

    @Override
    protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return GrindMenu.provider(level, pos);
    }
}
