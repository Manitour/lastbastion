package lastbastion.core.grind;

import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * {@code lastbastion_core:grindstone}, the Bastion Forge Table (MF ForgingTableBlock): 3x3 grid on top (right-click a cell),
 * left-click with a hammer strikes, right-click with a hammer finalizes, water bucket quenches. Locked while forging.
 */
public class ForgeTableBlock extends BaseEntityBlock {
    public static final MapCodec<ForgeTableBlock> CODEC = simpleCodec(ForgeTableBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(1, 0, 1, 15, 4, 15), Block.box(3, 4, 3, 13, 10, 13), Block.box(0, 10, 0, 16, 16, 16));

    public ForgeTableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** Locked while forging: cannot be mined. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ForgeTableBlockEntity be && be.isForgingStarted()) return 0.0F;
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ForgeTableBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, GrindInit.TABLE_BE.get(), ForgeTableBlockEntity::tick);
    }

    /** MF animateTick: forge-mouth flame and smoke at the front, now and then a blast furnace crackle. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < 0.35) {
            Direction facing = state.getValue(FACING);
            double cx = pos.getX() + 0.5 + facing.getStepX() * 0.42;
            double cy = pos.getY() + 0.45;
            double cz = pos.getZ() + 0.5 + facing.getStepZ() * 0.42;
            double jitter = (random.nextDouble() - 0.5) * 0.3;
            double px = cx + (facing.getAxis() == Direction.Axis.Z ? jitter : 0.0);
            double pz = cz + (facing.getAxis() == Direction.Axis.X ? jitter : 0.0);
            level.addParticle(ParticleTypes.FLAME, px, cy, pz, 0.0, 0.01, 0.0);
            level.addParticle(ParticleTypes.SMOKE, px, cy + 0.05, pz, 0.0, 0.02, 0.0);
        }
        if (random.nextDouble() < 0.08) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS,
                    0.6F, 0.9F + random.nextFloat() * 0.2F, false);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!(level.getBlockEntity(pos) instanceof ForgeTableBlockEntity be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (be.isForgingStarted() && held.is(Items.WATER_BUCKET) && be.onWaterQuench(player, hand)) return ItemInteractionResult.sidedSuccess(level.isClientSide);
        if (be.isForgingStarted() && held.getItem() instanceof ForgeHammerItem && be.onFinalize(player)) return ItemInteractionResult.sidedSuccess(level.isClientSide);
        int slot = getHitGridSlot(pos, hit, state.getValue(FACING));
        return be.interactWithSlot(player, hand, slot) ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ForgeTableBlockEntity be)) return InteractionResult.PASS;
        int slot = getHitGridSlot(pos, hit, state.getValue(FACING));
        return be.interactWithSlot(player, InteractionHand.MAIN_HAND, slot) ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.SUCCESS;
    }

    /** MF attack(): a strike when the left click reaches the block (the LeftClickBlock hook usually gets there first). */
    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof ForgeTableBlockEntity be)) return;
        ItemStack held = player.getMainHandItem();
        if (held.getItem() instanceof ForgeHammerItem hammer) be.onHammerStrike(player, held, hammer);
        else if (be.isForgingStarted() && !level.isClientSide) player.displayClientMessage(Component.translatable("message.lastbastion_core.forge.table_locked").withStyle(ChatFormatting.RED), true);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ForgeTableBlockEntity be) be.dropAllContents();
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** MF getHitGridSlot: row * 3 + col as seen from the front. */
    public static int getHitGridSlot(BlockPos pos, BlockHitResult hit, Direction facing) {
        Vec3 v = hit.getLocation();
        double lx = Mth.clamp(v.x - pos.getX(), 0.001, 0.999);
        double lz = Mth.clamp(v.z - pos.getZ(), 0.001, 0.999);
        double u;
        double w;
        switch (facing) {
            case NORTH -> { u = 1.0 - lx; w = 1.0 - lz; }
            case EAST -> { u = 1.0 - lz; w = lx; }
            case WEST -> { u = lz; w = 1.0 - lx; }
            default -> { u = lx; w = lz; }
        }
        int col = Mth.clamp((int) (u * 3.0), 0, 2);
        int row = Mth.clamp((int) (w * 3.0), 0, 2);
        return row * 3 + col;
    }

    /** MF getSlotLocalPos. */
    public static double[] getSlotLocalPos(int row, int col, Direction facing) {
        double u = 0.2 + col * 0.3;
        double v = 0.2 + row * 0.3;
        return switch (facing) {
            case NORTH -> new double[]{1.0 - u, 1.0 - v};
            case EAST -> new double[]{v, 1.0 - u};
            case WEST -> new double[]{1.0 - v, u};
            default -> new double[]{u, v};
        };
    }
}
