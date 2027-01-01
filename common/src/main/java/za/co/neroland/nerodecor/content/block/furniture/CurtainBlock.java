package za.co.neroland.nerodecor.content.block.furniture;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerodecor.content.DecorProperties;
import za.co.neroland.nerodecor.content.block.gantry.ModelShapes;
import za.co.neroland.nerodecor.content.block.gantry.ShapedBlock;

/**
 * Curtain: a cloth along {@code axis}. Pieces side by side and above each other are one curtain, which opens and closes
 * as a whole (up to {@link FurnitureRules#CURTAIN_CAP} pieces). Cloth never stops anybody.
 */
public class CurtainBlock extends ShapedBlock {

    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty POS_LINK = BooleanProperty.create("pos_link");
    public static final BooleanProperty NEG_LINK = BooleanProperty.create("neg_link");
    public static final BooleanProperty UP = BlockStateProperties.UP;

    private static final VoxelShape ALONG_X = ModelShapes.box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape ALONG_Z = ModelShapes.box(6, 0, 0, 10, 16, 16);

    public CurtainBlock(Properties properties) {
        super(properties);
        registerDefaultState(FurnitureBlock.switchesOff(defaultBlockState()).setValue(AXIS, Direction.Axis.X));
        bakeShapes();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DecorProperties.COLOR, AXIS, OPEN, POS_LINK, NEG_LINK, UP);
    }

    @Override
    protected VoxelShape shape(BlockState state) {
        return state.getValue(AXIS) == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    @Override
    protected VoxelShape collision(BlockState state) {
        return Shapes.empty();
    }

    private static Direction positive(BlockState state) {
        return state.getValue(AXIS) == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
    }

    private boolean sameCurtain(BlockState state, BlockState there) {
        return there.is(this) && there.getValue(AXIS) == state.getValue(AXIS);
    }

    private BlockState joined(BlockState state, LevelReader level, BlockPos pos) {
        Direction along = positive(state);
        return state.setValue(POS_LINK, sameCurtain(state, level.getBlockState(pos.relative(along))))
                .setValue(NEG_LINK, sameCurtain(state, level.getBlockState(pos.relative(along.getOpposite()))))
                .setValue(UP, sameCurtain(state, level.getBlockState(pos.above())));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
        // A piece added to a curtain hangs the way the curtain hangs now.
        Direction along = positive(state);
        for (Direction side : List.of(Direction.UP, Direction.DOWN, along, along.getOpposite())) {
            BlockState there = level.getBlockState(pos.relative(side));
            if (sameCurtain(state, there)) {
                state = state.setValue(OPEN, there.getValue(OPEN));
                break;
            }
        }
        return joined(state, level, pos);
    }

    @Override
    protected BlockState onNeighbourShape(BlockState state, LevelReader level, BlockPos pos, Direction direction,
                                          BlockPos neighbourPos, BlockState neighbourState) {
        return joined(state, level, pos);
    }

    /** Opens or closes the whole curtain that hangs at {@code pos}. */
    public void setOpen(Level level, BlockPos pos, boolean open) {
        BlockState state = level.getBlockState(pos);
        Direction along = positive(state);
        List<FurnitureRules.Cell> cells = FurnitureRules.flood((a, u) -> {
            BlockPos there = pos.relative(along, a).above(u);
            return level.isLoaded(there) && sameCurtain(state, level.getBlockState(there));
        }, FurnitureRules.CURTAIN_CAP);
        for (FurnitureRules.Cell cell : cells) {
            BlockPos there = pos.relative(along, cell.along()).above(cell.up());
            level.setBlock(there, level.getBlockState(there).setValue(OPEN, open), Block.UPDATE_ALL);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!FurnitureUse.emptyHand(player)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            setOpen(level, pos, !state.getValue(OPEN));
            FurnitureUse.sound(level, pos, SoundEvents.BUNDLE_INSERT, state.getValue(OPEN) ? 0.9F : 1.1F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction along = rotation.rotate(positive(state));
        return turned(state, along);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return turned(state, mirror.mirror(positive(state)));
    }

    /** {@code state} with its positive end now pointing to {@code along}. */
    private static BlockState turned(BlockState state, Direction along) {
        boolean kept = along.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        return state.setValue(AXIS, along.getAxis())
                .setValue(POS_LINK, state.getValue(kept ? POS_LINK : NEG_LINK))
                .setValue(NEG_LINK, state.getValue(kept ? NEG_LINK : POS_LINK));
    }
}
