package za.co.neroland.nerodecor.content.block.furniture;

import java.util.stream.IntStream;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
//? if >=1.21.9 {
import net.minecraft.world.entity.ContainerUser;
//?}
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
//? if >=1.21.6 {
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
//?}

/**
 * The items in a wall cupboard, overhead locker, crew fridge or wardrobe, shown in vanilla's chest screen of one or two
 * rows. The doors ({@code open}) stand open while somebody looks inside. It keeps items and a name given at an anvil,
 * nothing about players.
 */
public class FurnitureStorageBlockEntity extends RandomizableContainerBlockEntity implements WorldlyContainer {

    private final int slots;
    private final int[] everySlot;
    private NonNullList<ItemStack> items;

    private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState state) {
            doors(level, pos, state, true);
        }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState state) {
            doors(level, pos, state, false);
        }

        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int before, int now) {
            // The doors only care about the first and the last one.
        }

        @Override
        public boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof ChestMenu menu
                    && menu.getContainer() == FurnitureStorageBlockEntity.this;
        }
    };

    public FurnitureStorageBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.slots = state.getBlock() instanceof StorageBlock piece ? piece.storageSlots() : 9;
        this.everySlot = IntStream.range(0, slots).toArray();
        this.items = NonNullList.withSize(slots, ItemStack.EMPTY);
    }

    private static void doors(Level level, BlockPos pos, BlockState state, boolean open) {
        if (state.hasProperty(BlockStateProperties.OPEN)) {
            TwoPartBlock.change(level, pos, s -> s.setValue(BlockStateProperties.OPEN, open));
            FurnitureUse.sound(level, pos, open ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE, 1.1F);
        }
    }

    @Override
    public int getContainerSize() {
        return slots;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return slots > 9 ? new ChestMenu(MenuType.GENERIC_9x2, id, inventory, this, 2)
                : new ChestMenu(MenuType.GENERIC_9x1, id, inventory, this, 1);
    }

    /** The upper half of a tall piece answers comparators too. */
    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null && getBlockState().getBlock() instanceof TwoPartBlock piece) {
            level.updateNeighbourForOutputSignal(piece.otherPart(getBlockState(), worldPosition),
                    getBlockState().getBlock());
        }
    }

    // --- hoppers and pipes: every slot from every side ------------------------------------------------------------

    @Override
    public int[] getSlotsForFace(Direction side) {
        return everySlot;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }

    // --- who looks inside (a count, never who) --------------------------------------------------------------------

    //? if >=1.21.9 {
    @Override
    public void startOpen(ContainerUser user) {
        if (!remove && !user.getLivingEntity().isSpectator()) {
            openers.incrementOpeners(user.getLivingEntity(), getLevel(), getBlockPos(), getBlockState(),
                    user.getContainerInteractionRange());
        }
    }

    @Override
    public void stopOpen(ContainerUser user) {
        if (!remove && !user.getLivingEntity().isSpectator()) {
            openers.decrementOpeners(user.getLivingEntity(), getLevel(), getBlockPos(), getBlockState());
        }
    }
    //?} else {
    /*@Override
    public void startOpen(Player player) {
        if (!remove && !player.isSpectator()) {
            openers.incrementOpeners(player, getLevel(), getBlockPos(), getBlockState());
        }
    }

    @Override
    public void stopOpen(Player player) {
        if (!remove && !player.isSpectator()) {
            openers.decrementOpeners(player, getLevel(), getBlockPos(), getBlockState());
        }
    }
    *///?}

    /** Called from the block's scheduled tick: closes the doors after somebody who left without closing the screen. */
    void recheckOpen() {
        if (!remove) {
            openers.recheckOpeners(getLevel(), getBlockPos(), getBlockState());
        }
    }

    // --- saving -----------------------------------------------------------------------------------------------------

    //? if >=1.21.6 {
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(slots, ItemStack.EMPTY);
        if (!tryLoadLootTable(input)) {
            ContainerHelper.loadAllItems(input, items);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!trySaveLootTable(output)) {
            ContainerHelper.saveAllItems(output, items);
        }
    }
    //?} else if >=1.20.5 {
    /*@Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(slots, ItemStack.EMPTY);
        if (!tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, items, registries);
        }
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, items, registries);
        }
    }
    *///?} else {
    /*@Override
    public void load(net.minecraft.nbt.CompoundTag tag) {
        super.load(tag);
        items = NonNullList.withSize(slots, ItemStack.EMPTY);
        if (!tryLoadLootTable(tag)) {
            ContainerHelper.loadAllItems(tag, items);
        }
    }

    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag) {
        super.saveAdditional(tag);
        if (!trySaveLootTable(tag)) {
            ContainerHelper.saveAllItems(tag, items);
        }
    }
    *///?}
}
