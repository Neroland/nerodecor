package za.co.neroland.nerodecor.content.block.furniture;

import java.util.List;

import net.minecraft.core.BlockPos;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
//?}
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import za.co.neroland.nerodecor.registry.collections.FurnitureBlocks;

/**
 * Furniture that keeps items. The items live in the {@link FurnitureStorageBlockEntity} of one block, the lower half of
 * a tall piece; the other half passes everything on, hoppers and comparators included.
 */
public interface StorageBlock extends EntityBlock, WorldlyContainerHolder {

    /** How many slots a piece has: 9 or 18. */
    int storageSlots();

    /** The block that holds the items of the piece whose block {@code state} stands at {@code pos}. */
    BlockPos storagePos(BlockState state, BlockPos pos);

    /** The storage of the piece at {@code pos}, or null. */
    static FurnitureStorageBlockEntity storage(BlockGetter level, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof StorageBlock piece
                && level.getBlockEntity(piece.storagePos(state, pos)) instanceof FurnitureStorageBlockEntity be ? be : null;
    }

    @Override
    default BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return storagePos(state, pos).equals(pos)
                ? new FurnitureStorageBlockEntity(FurnitureBlocks.STORAGE_BE.get(), pos, state) : null;
    }

    @Override
    default WorldlyContainer getContainer(BlockState state, LevelAccessor level, BlockPos pos) {
        return storage(level, pos, state);
    }

    /** Opens vanilla's chest screen over the items. */
    static InteractionResult open(BlockState state, Level level, BlockPos pos, Player player) {
        if (FurnitureUse.holdsTool(player)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            FurnitureStorageBlockEntity be = storage(level, pos, state);
            if (be != null) {
                player.openMenu(be);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** What a comparator beside any block of the piece reads. */
    static int signal(Level level, BlockPos pos, BlockState state) {
        return AbstractContainerMenu.getRedstoneSignalFromContainer(storage(level, pos, state));
    }

    /** Puts the name a piece was given at an anvil back on its item when it is broken. */
    static List<ItemStack> named(List<ItemStack> drops, LootParams.Builder params, Block piece) {
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof FurnitureStorageBlockEntity be
                && be.hasCustomName()) {
            for (ItemStack drop : drops) {
                if (drop.is(piece.asItem())) {
                    //? if >=1.20.5 {
                    drop.set(DataComponents.CUSTOM_NAME, be.getCustomName());
                    //?} else {
                    /*drop.setHoverName(be.getCustomName());
                    *///?}
                }
            }
        }
        return drops;
    }

    /** Below 1.20.5 the name of the placed item is carried over by hand; later Minecraft does it. */
    static void placed(Level level, BlockPos pos, ItemStack stack) {
        //? if <1.20.5 {
        /*if (stack.hasCustomHoverName() && level.getBlockEntity(pos) instanceof FurnitureStorageBlockEntity be) {
            be.setCustomName(stack.getHoverName());
        }
        *///?}
    }
}
