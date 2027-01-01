package za.co.neroland.nerodecor.content.block.furniture;

import java.util.List;

import net.minecraft.core.BlockPos;
//? if >=1.21.9 {
import net.minecraft.core.Direction;
//?}
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerodecor.content.block.gantry.ModelShapes;

/** Two-block furniture with eighteen slots, all in the lower half: Crew Fridge and Wardrobe. */
public abstract class TallStorageBlock extends TallFurnitureBlock implements StorageBlock {

    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    protected TallStorageBlock(Properties properties) {
        super(properties);
        bakeShapes();
    }

    @Override
    public int storageSlots() {
        return 18;
    }

    @Override
    public BlockPos storagePos(BlockState state, BlockPos pos) {
        return lower(state) ? pos : pos.below();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return StorageBlock.open(state, level, pos, player);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        StorageBlock.placed(level, pos, stack);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return StorageBlock.named(super.getDrops(state, params), params, this);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        FurnitureStorageBlockEntity be = StorageBlock.storage(level, pos, state);
        if (be != null) {
            be.recheckOpen();
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    //? if >=1.21.9 {
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return StorageBlock.signal(level, pos, state);
    }
    //?} else {
    /*@Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return StorageBlock.signal(level, pos, state);
    }
    *///?}

    //? if >=1.21.5 {
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
        Containers.updateNeighboursAfterDestroy(state, level, pos);
    }
    //?} else {
    /*@Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FurnitureStorageBlockEntity be) {
            Containers.dropContents(level, pos, be);
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
    *///?}

    /** Crew Fridge: lit inside while its door is open. */
    public static class Fridge extends TallStorageBlock {

        private static final VoxelShape SHAPE = ModelShapes.box(0, 0, 1, 16, 16, 16);

        public Fridge(Properties properties) {
            super(properties);
        }

        /** The light of a state: the lamp inside. */
        public static int light(BlockState state) {
            return state.getValue(OPEN) ? 7 : 0;
        }

        @Override
        protected Property<?>[] stateProperties() {
            return painted(HALF, OPEN);
        }

        @Override
        protected VoxelShape north(BlockState state) {
            return SHAPE;
        }
    }

    /** Wardrobe: wardrobes side by side run together. */
    public static class Wardrobe extends TallStorageBlock {

        private static final VoxelShape SHAPE = ModelShapes.box(0, 0, 1, 16, 16, 16);

        public Wardrobe(Properties properties) {
            super(properties);
        }

        @Override
        protected Property<?>[] stateProperties() {
            return painted(HALF, OPEN, LEFT, RIGHT);
        }

        @Override
        protected VoxelShape north(BlockState state) {
            return SHAPE;
        }
    }
}
