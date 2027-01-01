package za.co.neroland.nerodecor.content.block.furniture;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
//? if <26.2 {
/*import net.minecraft.world.level.block.entity.BlockEntity;
*///?}
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerodecor.content.DecorProperties;
import za.co.neroland.nerodecor.content.block.gantry.ModelShapes;

/**
 * A bed that is one: it is a vanilla {@link BedBlock}, so sleeping, skipping the night, the spawn point and exploding
 * where beds explode are all Minecraft's own. It has no block entity, because vanilla's only accepts vanilla beds and
 * only feeds their renderer; this one is drawn from its block model.
 */
public class DecorBedBlock extends BedBlock implements TwoPartBlock {

    private final Map<Direction, VoxelShape> heads = new EnumMap<>(Direction.class);
    private final Map<Direction, VoxelShape> feet = new EnumMap<>(Direction.class);

    /** @param head the head half for a bed whose head points north; {@code foot} likewise */
    public DecorBedBlock(Properties properties, VoxelShape head, VoxelShape foot) {
        super(DyeColor.WHITE, properties);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            heads.put(facing, ModelShapes.rotate(head, 0, ModelShapes.yRot(facing)).optimize());
            feet.put(facing, ModelShapes.rotate(foot, 0, ModelShapes.yRot(facing)).optimize());
        }
    }

    // From 26.2 a bed has no block entity at all, so there is nothing to turn off.
    //? if <26.2 {
    /*@Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return null;
    }
    *///?}

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(PART) == BedPart.HEAD ? heads : feet).get(state.getValue(FACING));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (FurnitureUse.holdsTool(player)) {
            return InteractionResult.PASS;
        }
        //? if >=1.20.5 {
        return super.useWithoutItem(state, level, pos, player, hit);
        //?} else {
        /*return super.use(state, level, pos, player, hand, hit);
        *///?}
    }

    @Override
    public BlockPos otherPart(BlockState state, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        return pos.relative(state.getValue(PART) == BedPart.FOOT ? facing : facing.getOpposite());
    }

    @Override
    public boolean isPair(BlockState one, BlockState other) {
        return other.is(one.getBlock()) && one.getValue(PART) != other.getValue(PART)
                && one.getValue(FACING) == other.getValue(FACING);
    }

    @Override
    public boolean dropsItem(BlockState state) {
        return state.getValue(PART) == BedPart.HEAD;
    }

    /** The Bed, whose blanket takes paint. */
    public static class Painted extends DecorBedBlock {

        public Painted(Properties properties, VoxelShape head, VoxelShape foot) {
            super(properties, head, foot);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(DecorProperties.COLOR);
        }
    }
}
