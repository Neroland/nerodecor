package za.co.neroland.nerodecor.neoforge;

import net.neoforged.bus.api.IEventBus;
//? if >=1.20.3 {
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
//? if >=1.21.9 {
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
//?} else {
/*import net.neoforged.neoforge.items.wrapper.InvWrapper;
*///?}

import za.co.neroland.nerodecor.registry.collections.FurnitureBlocks;
//?}

/**
 * Offers the slots of the storage furniture to pipes as NeoForge's item capability. Before 1.20.3 NeoForge did that for
 * every vanilla container itself, and Forge and Fabric still do.
 */
final class NeoForgeFurnitureStorage {

    private NeoForgeFurnitureStorage() {
    }

    static void register(IEventBus modEventBus) {
        //? if >=1.20.3 {
        modEventBus.addListener((RegisterCapabilitiesEvent event) ->
                //? if >=1.21.9 {
                event.registerBlockEntity(Capabilities.Item.BLOCK, FurnitureBlocks.STORAGE_BE.get(),
                        (be, side) -> VanillaContainerWrapper.of(be)));
                //?} else {
                /*event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FurnitureBlocks.STORAGE_BE.get(),
                        (be, side) -> new InvWrapper(be)));
                *///?}
        //?}
    }
}
