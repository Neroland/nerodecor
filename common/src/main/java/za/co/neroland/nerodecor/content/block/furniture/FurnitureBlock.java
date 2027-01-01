package za.co.neroland.nerodecor.content.block.furniture;

import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerodecor.content.DecorProperties;
import za.co.neroland.nerodecor.content.block.gantry.ModelShapes;
import za.co.neroland.nerodecor.content.block.gantry.ShapedBlock;

/**
 * Furniture with a front. {@code facing} is the side the front looks at: towards whoever places it. Seen from there
 * {@code left} is the clockwise side of {@code facing} (east for a piece that faces north).
 *
 * <p>Two joining rules are ready for a subclass that lists the property: {@code left} / {@code right} (the same block on
 * that side with the same facing) and {@code shape} (corners, as vanilla stairs whose tall side is the back).
 */
public abstract class FurnitureBlock extends ShapedBlock {

    public static final BooleanProperty LEFT = BooleanProperty.create("left");
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");
    public static final EnumProperty<StairsShape> SHAPE = BlockStateProperties.STAIRS_SHAPE;

    protected FurnitureBlock(Properties properties) {
        super(properties);
        registerDefaultState(turned(switchesOff(defaultBlockState()), Direction.NORTH));
    }

    /** Whether the piece has a front; asked from the super constructor. Without one there is no {@code facing}. */
    protected boolean hasFront() {
        return true;
    }

    /** The properties besides {@code facing}. Asked from the super constructor: return constants only. */
    protected abstract Property<?>[] stateProperties();

    /** The outline of a state as if it faced north (front at z = 0). */
    protected abstract VoxelShape north(BlockState state);

    /** Every switch and join off, which is how a piece of furniture starts. */
    static BlockState switchesOff(BlockState state) {
        BlockState out = state;
        for (Property<?> p : state.getProperties()) {
            if (p instanceof BooleanProperty b) {
                out = out.setValue(b, false);
            }
        }
        return out.hasProperty(SHAPE) ? out.setValue(SHAPE, StairsShape.STRAIGHT) : out;
    }

    static Direction facing(BlockState state) {
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.NORTH;
    }

    private static BlockState turned(BlockState state, Direction facing) {
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing) : state;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        if (hasFront()) {
            builder.add(BlockStateProperties.HORIZONTAL_FACING);
        }
        builder.add(stateProperties());
    }

    @Override
    protected VoxelShape shape(BlockState state) {
        return ModelShapes.rotate(north(state), 0, ModelShapes.yRot(facing(state)));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = turned(defaultBlockState(), context.getHorizontalDirection().getOpposite());
        return joined(state, context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState onNeighbourShape(BlockState state, LevelReader level, BlockPos pos, Direction direction,
                                          BlockPos neighbourPos, BlockState neighbourState) {
        return direction.getAxis().isHorizontal() ? joined(state, level, pos) : state;
    }

    /** {@code state} with its joins worked out from what stands around {@code pos}. */
    protected BlockState joined(BlockState state, LevelReader level, BlockPos pos) {
        BlockState out = state;
        if (state.hasProperty(SHAPE)) {
            out = out.setValue(SHAPE, FurnitureRules.corner(facing(state).getOpposite(), side -> {
                BlockState there = level.getBlockState(pos.relative(side));
                return there.is(this) ? facing(there).getOpposite() : null;
            }));
        }
        if (state.hasProperty(LEFT)) {
            Direction left = facing(state).getClockWise();
            Predicate<Direction> joins = side -> {
                BlockState there = level.getBlockState(pos.relative(side));
                return there.is(this) && joinsSideways(state, there);
            };
            out = out.setValue(LEFT, joins.test(left)).setValue(RIGHT, joins.test(left.getOpposite()));
        }
        return out;
    }

    /** Whether a piece runs on into the same kind of piece {@code there}, which stands to its left or right. */
    protected boolean joinsSideways(BlockState state, BlockState there) {
        return facing(there) == facing(state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return turned(state, rotation.rotate(facing(state)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) {
            return state;
        }
        BlockState out = turned(state, mirror.mirror(facing(state)));
        if (state.hasProperty(SHAPE)) {
            out = out.setValue(SHAPE, FurnitureRules.mirrored(state.getValue(SHAPE)));
        }
        if (state.hasProperty(LEFT)) {
            out = out.setValue(LEFT, state.getValue(RIGHT)).setValue(RIGHT, state.getValue(LEFT));
        }
        return out;
    }

    /** {@link DecorProperties#COLOR} and {@code more}: the properties of a piece that takes paint. */
    static Property<?>[] painted(Property<?>... more) {
        Property<?>[] out = new Property<?>[more.length + 1];
        out[0] = DecorProperties.COLOR;
        System.arraycopy(more, 0, out, 1, more.length);
        return out;
    }
}
