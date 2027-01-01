package za.co.neroland.nerodecor.content.block.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerodecor.content.block.gantry.ModelShapes;
import za.co.neroland.nerodecor.content.entity.SeatEntity;

/** Furniture to sit on with an empty hand. */
public abstract class SeatBlock extends FurnitureBlock {

    private final double seatY;

    protected SeatBlock(Properties properties, int seatPixels) {
        super(properties);
        this.seatY = seatPixels / 16.0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!FurnitureUse.emptyHand(player)) {
            return InteractionResult.PASS;
        }
        return sit(level, pos, player);
    }

    /** Sits the player down, unless somebody already sits here. */
    protected final InteractionResult sit(Level level, BlockPos pos, Player player) {
        return SeatEntity.sit(level, pos, player, seatY) ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    /** Dining Chair. */
    public static class Chair extends SeatBlock {

        private static final VoxelShape SHAPE = ModelShapes.or(
                ModelShapes.box(2, 0, 2, 14, 8, 14),
                ModelShapes.box(2, 8, 12, 14, 16, 14));

        public Chair(Properties properties) {
            super(properties, 8);
            bakeShapes();
        }

        @Override
        protected Property<?>[] stateProperties() {
            return painted();
        }

        @Override
        protected VoxelShape north(BlockState state) {
            return SHAPE;
        }
    }

    /** Sofa: joins side by side and round corners, with armrests only at its ends. */
    public static class Sofa extends SeatBlock {

        private static final VoxelShape SEAT = ModelShapes.box(0, 0, 0, 16, 7, 16);
        private static final VoxelShape BACK = ModelShapes.box(0, 7, 12, 16, 15, 16);
        private static final VoxelShape SIDE_BACK = ModelShapes.box(12, 7, 0, 16, 15, 12);
        private static final VoxelShape CORNER_BACK = ModelShapes.box(12, 7, 12, 16, 15, 16);
        private static final VoxelShape ARM = ModelShapes.box(13, 7, 0, 16, 11, 12);

        public Sofa(Properties properties) {
            super(properties, 7);
            bakeShapes();
        }

        @Override
        protected Property<?>[] stateProperties() {
            return painted(SHAPE, LEFT, RIGHT);
        }

        @Override
        protected boolean joinsSideways(BlockState state, BlockState there) {
            return FurnitureRules.sofaJoins(facing(state), facing(there));
        }

        /** A part along the west side. */
        private static VoxelShape west(double y1, double y2, double z1, double z2, double width) {
            return ModelShapes.box(0, y1, z1, width, y2, z2);
        }

        @Override
        protected VoxelShape north(BlockState state) {
            return switch (state.getValue(SHAPE)) {
                case INNER_LEFT -> ModelShapes.or(SEAT, BACK, SIDE_BACK);
                case INNER_RIGHT -> ModelShapes.or(SEAT, BACK, west(7, 15, 0, 12, 4));
                case OUTER_LEFT -> ModelShapes.or(SEAT, CORNER_BACK);
                case OUTER_RIGHT -> ModelShapes.or(SEAT, west(7, 15, 12, 16, 4));
                case STRAIGHT -> {
                    VoxelShape out = ModelShapes.or(SEAT, BACK);
                    if (!state.getValue(LEFT)) {
                        out = ModelShapes.or(out, ARM);
                    }
                    if (!state.getValue(RIGHT)) {
                        out = ModelShapes.or(out, west(7, 11, 0, 12, 3));
                    }
                    yield out;
                }
            };
        }
    }
}
