package za.co.neroland.nerodecor.content.block.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerodecor.content.block.gantry.ModelShapes;

/** Wash Unit and Shower: an empty hand turns the water on or off, and it stops by itself after half a minute. */
public abstract class WaterFixtureBlock extends TallFurnitureBlock {

    public static final BooleanProperty RUNNING = BooleanProperty.create("running");

    /** How long the water runs, in ticks. */
    public static final int RUN_TICKS = 600;

    protected WaterFixtureBlock(Properties properties) {
        super(properties);
        bakeShapes();
    }

    @Override
    protected Property<?>[] stateProperties() {
        return painted(HALF, RUNNING);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!FurnitureUse.emptyHand(player)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            boolean running = !state.getValue(RUNNING);
            TwoPartBlock.change(level, pos, s -> s.setValue(RUNNING, running));
            FurnitureUse.sound(level, pos, SoundEvents.LEVER_CLICK, running ? 1.4F : 1.2F);
            if (running) {
                level.scheduleTick(lower(state) ? pos : pos.below(), this, RUN_TICKS);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(RUNNING)) {
            TwoPartBlock.change(level, pos, s -> s.setValue(RUNNING, false));
            FurnitureUse.sound(level, pos, SoundEvents.LEVER_CLICK, 1.2F);
        }
    }

    /** A drop at a place given as for a piece that faces north, in pixels. */
    static void drop(Level level, BlockPos pos, BlockState state, double x, double y, double z) {
        double dx = x / 16.0;
        double dz = z / 16.0;
        for (int i = ModelShapes.yRot(facing(state)) / 90; i > 0; i--) {
            double turned = 1.0 - dz;
            dz = dx;
            dx = turned;
        }
        level.addParticle(ParticleTypes.FALLING_WATER, pos.getX() + dx, pos.getY() + y / 16.0, pos.getZ() + dz,
                0.0, 0.0, 0.0);
    }

    static void waterSound(Level level, BlockPos pos, RandomSource random, float volume) {
        if (random.nextInt(6) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.WATER_AMBIENT,
                    SoundSource.BLOCKS, volume, 1.2F + random.nextFloat() * 0.3F, false);
        }
    }

    /** Wash Unit: a basin with a mirror and the tap above it. */
    public static class WashUnit extends WaterFixtureBlock {

        private static final VoxelShape BASIN = ModelShapes.box(1, 0, 3, 15, 14, 16);
        private static final VoxelShape MIRROR = ModelShapes.box(1, 0, 13, 15, 16, 16);

        public WashUnit(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape north(BlockState state) {
            return lower(state) ? BASIN : MIRROR;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(RUNNING) && !lower(state)) {
                drop(level, pos, state, 7.5 + random.nextDouble(), 1.0, 10.0);
                waterSound(level, pos, random, 0.15F);
            }
        }
    }

    /** Shower: a stall with glass sides, open at the front. */
    public static class Shower extends WaterFixtureBlock {

        private static final VoxelShape WALLS = ModelShapes.or(
                ModelShapes.box(0, 0, 15, 16, 16, 16),
                ModelShapes.box(0, 0, 0, 1, 16, 15),
                ModelShapes.box(15, 0, 0, 16, 16, 15));
        private static final VoxelShape LOWER = ModelShapes.or(WALLS, ModelShapes.box(0, 0, 0, 16, 1, 16));
        private static final VoxelShape UPPER = ModelShapes.or(WALLS, ModelShapes.box(0, 15, 0, 16, 16, 16));

        public Shower(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape north(BlockState state) {
            return lower(state) ? LOWER : UPPER;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.getValue(RUNNING) && !lower(state)) {
                for (int i = 0; i < 4; i++) {
                    drop(level, pos, state, 5 + random.nextDouble() * 6, 12.0, 6 + random.nextDouble() * 6);
                }
                waterSound(level, pos, random, 0.35F);
            }
        }
    }
}
