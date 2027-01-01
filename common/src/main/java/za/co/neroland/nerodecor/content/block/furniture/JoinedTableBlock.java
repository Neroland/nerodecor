package za.co.neroland.nerodecor.content.block.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerodecor.content.DecorProperties;
import za.co.neroland.nerodecor.content.block.gantry.ModelShapes;
import za.co.neroland.nerodecor.content.block.gantry.ShapedBlock;

/**
 * Tables and the rug: pieces side by side become one. {@code north} / {@code east} / {@code south} / {@code west} say on
 * which sides the same block goes on, whatever its paint.
 */
public class JoinedTableBlock extends ShapedBlock {

    private final int topFrom;
    private final int topTo;

    /**
     * @param topFrom the underside of the top in pixels; 0 for a rug, which has no legs and lies on the block below
     * @param topTo   the upper side of the top in pixels
     */
    public JoinedTableBlock(Properties properties, int topFrom, int topTo) {
        super(properties);
        this.topFrom = topFrom;
        this.topTo = topTo;
        registerDefaultState(FurnitureBlock.switchesOff(defaultBlockState()));
        bakeShapes();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DecorProperties.COLOR, BlockStateProperties.NORTH, BlockStateProperties.EAST,
                BlockStateProperties.SOUTH, BlockStateProperties.WEST);
    }

    private static boolean joins(BlockState state, Direction side) {
        return state.getValue(ModelShapes.side(side));
    }

    @Override
    protected VoxelShape shape(BlockState state) {
        VoxelShape out = ModelShapes.box(0, topFrom, 0, 16, topTo, 16);
        if (topFrom == 0) {
            return out;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (FurnitureRules.leg(joins(state, side), joins(state, side.getClockWise()))) {
                // The corner between a side and the next one clockwise; drawn for north and east.
                out = ModelShapes.or(out, ModelShapes.rotate(ModelShapes.box(12, 0, 1, 15, topFrom, 4), 0,
                        ModelShapes.yRot(side)));
            }
        }
        return out;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            state = state.setValue(ModelShapes.side(side),
                    context.getLevel().getBlockState(context.getClickedPos().relative(side)).is(this));
        }
        return state;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return topFrom > 0 || !level.getBlockState(pos.below()).isAir();
    }

    @Override
    protected BlockState onNeighbourShape(BlockState state, LevelReader level, BlockPos pos, Direction direction,
                                          BlockPos neighbourPos, BlockState neighbourState) {
        if (direction.getAxis().isHorizontal()) {
            return state.setValue(ModelShapes.side(direction), neighbourState.is(this));
        }
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return ModelShapes.rotateSides(state, rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return ModelShapes.mirrorSides(state, mirror);
    }
}
