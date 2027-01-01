package za.co.neroland.nerodecor.client.collections;

import java.util.List;

import net.minecraft.world.level.block.Block;

import za.co.neroland.nerodecor.client.ClientRenderRegistry;
import za.co.neroland.nerodecor.client.ClientRenderRegistry.Layer;
import za.co.neroland.nerodecor.registry.RegistrationProvider.RegistryEntry;
import za.co.neroland.nerodecor.registry.collections.FurnitureBlocks;

/** Client half of {@link FurnitureBlocks}: chunk layers of the pieces with see-through pixels. Client only. */
public final class FurnitureClient {

    private FurnitureClient() {
    }

    /** Called once from {@link ClientRenderRegistry#bootstrap()}. */
    public static void register() {
        for (RegistryEntry<Block> piece : List.of(FurnitureBlocks.GLASSWARE, FurnitureBlocks.MICROSCOPE,
                FurnitureBlocks.SHELF, FurnitureBlocks.FLOOR_LAMP, FurnitureBlocks.OVERHEAD_LOCKER,
                FurnitureBlocks.WASH_UNIT, FurnitureBlocks.SHOWER)) {
            ClientRenderRegistry.blockLayer(piece, Layer.CUTOUT);
        }
    }
}
