package za.co.neroland.nerodecor.content.block.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerodecor.content.block.gantry.ModelShapes;

/** Small furniture with several looks: an empty hand shows the next one. */
public abstract class LookBlock extends FurnitureBlock {

    protected LookBlock(Properties properties) {
        super(properties);
        bakeShapes();
    }

    /** The property that holds the look. */
    protected abstract Property<?> look();

    /** Whether the piece stands on the block below and falls off without it. */
    protected boolean stands() {
        return false;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !stands() || Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState onNeighbourShape(BlockState state, LevelReader level, BlockPos pos, Direction direction,
                                          BlockPos neighbourPos, BlockState neighbourState) {
        if (direction == Direction.DOWN && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.onNeighbourShape(state, level, pos, direction, neighbourPos, neighbourState);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!FurnitureUse.emptyHand(player)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, state.cycle(look()), Block.UPDATE_ALL);
            FurnitureUse.sound(level, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    /** Tableware: plates, mugs, a place setting or a bowl of fruit on the block below. */
    public static class Tableware extends LookBlock {

        private static final VoxelShape SHAPE = ModelShapes.box(1, 0, 2, 15, 4, 14);

        public Tableware(Properties properties) {
            super(properties);
        }

        @Override
        protected Property<?> look() {
            return Looks.Tableware.LOOK;
        }

        @Override
        protected Property<?>[] stateProperties() {
            return new Property<?>[] {Looks.Tableware.LOOK};
        }

        @Override
        protected boolean stands() {
            return true;
        }

        @Override
        protected VoxelShape north(BlockState state) {
            return SHAPE;
        }
    }

    /** Glassware: flasks, test tubes, a burner or samples on the block below. Only the burner gives light. */
    public static class Glassware extends LookBlock {

        private static final VoxelShape SHAPE = ModelShapes.box(1, 0, 2, 15, 9, 14);

        public Glassware(Properties properties) {
            super(properties);
        }

        /** The light of a state. */
        public static int light(BlockState state) {
            return state.getValue(Looks.Glassware.LOOK) == Looks.Glassware.BURNER ? 5 : 0;
        }

        @Override
        protected Property<?> look() {
            return Looks.Glassware.LOOK;
        }

        @Override
        protected Property<?>[] stateProperties() {
            return new Property<?>[] {Looks.Glassware.LOOK};
        }

        @Override
        protected boolean stands() {
            return true;
        }

        @Override
        protected VoxelShape north(BlockState state) {
            return SHAPE;
        }
    }

    /** Shelf on the wall at its back. */
    public static class Shelf extends LookBlock {

        private static final VoxelShape SHAPE = ModelShapes.box(0, 0.5, 9, 16, 15.5, 16);

        public Shelf(Properties properties) {
            super(properties);
        }

        @Override
        protected Property<?> look() {
            return Looks.Shelf.LOOK;
        }

        @Override
        protected Property<?>[] stateProperties() {
            return painted(Looks.Shelf.LOOK);
        }

        @Override
        protected VoxelShape north(BlockState state) {
            return SHAPE;
        }
    }

    /** Picture on the wall at its back; the paint goes on the frame. */
    public static class Picture extends LookBlock {

        private static final VoxelShape SHAPE = ModelShapes.box(0, 0, 15, 16, 16, 16);

        public Picture(Properties properties) {
            super(properties);
        }

        @Override
        protected Property<?> look() {
            return Looks.Picture.LOOK;
        }

        @Override
        protected Property<?>[] stateProperties() {
            return painted(Looks.Picture.LOOK);
        }

        @Override
        protected VoxelShape north(BlockState state) {
            return SHAPE;
        }
    }

    /** Whiteboard on the wall at its back; boards side by side run together. */
    public static class Whiteboard extends LookBlock {

        private static final VoxelShape SHAPE = ModelShapes.box(0, 1, 13.75, 16, 16, 16);

        public Whiteboard(Properties properties) {
            super(properties);
        }

        @Override
        protected Property<?> look() {
            return Looks.Whiteboard.LOOK;
        }

        @Override
        protected Property<?>[] stateProperties() {
            return new Property<?>[] {LEFT, RIGHT, Looks.Whiteboard.LOOK};
        }

        @Override
        protected VoxelShape north(BlockState state) {
            return SHAPE;
        }
    }
}
