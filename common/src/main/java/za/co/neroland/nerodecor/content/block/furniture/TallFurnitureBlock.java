package za.co.neroland.nerodecor.content.block.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Furniture two blocks tall ({@code half}). The lower half drops the item; either half takes the other with it. */
public abstract class TallFurnitureBlock extends FurnitureBlock implements TwoPartBlock {

    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    protected TallFurnitureBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER));
    }

    static boolean lower(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER;
    }

    @Override
    public BlockPos otherPart(BlockState state, BlockPos pos) {
        return lower(state) ? pos.above() : pos.below();
    }

    @Override
    public boolean isPair(BlockState one, BlockState other) {
        return other.is(one.getBlock()) && one.getValue(HALF) != other.getValue(HALF);
    }

    @Override
    public boolean dropsItem(BlockState state) {
        return lower(state);
    }

    /** Whether the block above is free for the upper half. */
    static boolean roomAbove(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        return !context.getLevel().isOutsideBuildHeight(above)
                && context.getLevel().getBlockState(above).canBeReplaced(context);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return roomAbove(context) ? super.getStateForPlacement(context) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide()) {
            BlockPos above = pos.above();
            level.setBlock(above, joined(state.setValue(HALF, DoubleBlockHalf.UPPER), level, above), Block.UPDATE_ALL);
        }
    }

    @Override
    protected boolean joinsSideways(BlockState state, BlockState there) {
        return super.joinsSideways(state, there) && there.getValue(HALF) == state.getValue(HALF);
    }

    @Override
    protected BlockState onNeighbourShape(BlockState state, LevelReader level, BlockPos pos, Direction direction,
                                          BlockPos neighbourPos, BlockState neighbourState) {
        if (direction == (lower(state) ? Direction.UP : Direction.DOWN) && !isPair(state, neighbourState)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.onNeighbourShape(state, level, pos, direction, neighbourPos, neighbourState);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        TwoPartBlock.brokenBy(level, pos, state, player);
        return super.playerWillDestroy(level, pos, state, player);
    }
}
