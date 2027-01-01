package za.co.neroland.nerodecor.registry.collections;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
//? if <26.4 {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.entity.BlockEntityType;
//? if >=26.4 {
import net.minecraft.world.level.block.sounds.BlockSoundSets;
//?}
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerodecor.content.block.furniture.BedsideTableBlock;
import za.co.neroland.nerodecor.content.block.furniture.CounterBlock;
import za.co.neroland.nerodecor.content.block.furniture.CurtainBlock;
import za.co.neroland.nerodecor.content.block.furniture.DecorBedBlock;
import za.co.neroland.nerodecor.content.block.furniture.FloorLampBlock;
import za.co.neroland.nerodecor.content.block.furniture.FoldingTableBlock;
import za.co.neroland.nerodecor.content.block.furniture.FurnitureStorageBlockEntity;
import za.co.neroland.nerodecor.content.block.furniture.JoinedTableBlock;
import za.co.neroland.nerodecor.content.block.furniture.LookBlock;
import za.co.neroland.nerodecor.content.block.furniture.MicroscopeBlock;
import za.co.neroland.nerodecor.content.block.furniture.SeatBlock;
import za.co.neroland.nerodecor.content.block.furniture.TallStorageBlock;
import za.co.neroland.nerodecor.content.block.furniture.ToiletBlock;
import za.co.neroland.nerodecor.content.block.furniture.WallStorageBlock;
import za.co.neroland.nerodecor.content.block.furniture.WaterFixtureBlock;
import za.co.neroland.nerodecor.content.block.gantry.ModelShapes;
import za.co.neroland.nerodecor.registry.RegistrationProvider.RegistryEntry;
import za.co.neroland.nerolandcore.registry.BlockEntityTypeCompat;

/**
 * The furniture_home and furniture_cabin collections (resources from the modules of the same names under
 * {@code tools/nerodecor_collections/}) and the one block entity type of every piece that keeps items. Render layers:
 * {@link za.co.neroland.nerodecor.client.collections.FurnitureClient}.
 */
public final class FurnitureBlocks {

    // 26.3 renamed PushReaction (DESTROY -> POPPED).
    //? if >=26.3 {
    private static final PushReaction POPS = PushReaction.POPPED;
    //?} else {
    /*private static final PushReaction POPS = PushReaction.DESTROY;
    *///?}

    private static final VoxelShape BED_HEAD = ModelShapes.or(
            ModelShapes.box(0, 0, 0, 16, 9, 16),
            ModelShapes.box(0, 9, 0, 16, 15, 2));
    private static final VoxelShape BED_FOOT = ModelShapes.box(0, 0, 0, 16, 9, 16);

    // --- furniture_home --------------------------------------------------------------------------------------------
    public static final RegistryEntry<Block> KITCHEN_COUNTER = CollectionRegistries.block("kitchen_counter",
            key -> new CounterBlock(wood(key)));
    public static final RegistryEntry<Block> WALL_CUPBOARD = CollectionRegistries.block("wall_cupboard",
            key -> new WallStorageBlock.Cupboard(wood(key)));
    public static final RegistryEntry<Block> CREW_FRIDGE = CollectionRegistries.block("crew_fridge",
            key -> new TallStorageBlock.Fridge(metal(key).pushReaction(POPS).lightLevel(TallStorageBlock.Fridge::light)));
    public static final RegistryEntry<Block> DINING_TABLE = CollectionRegistries.block("dining_table",
            key -> new JoinedTableBlock(wood(key), 14, 16));
    public static final RegistryEntry<Block> DINING_CHAIR = CollectionRegistries.block("dining_chair",
            key -> new SeatBlock.Chair(wood(key)));
    public static final RegistryEntry<Block> TABLEWARE = CollectionRegistries.block("tableware",
            key -> new LookBlock.Tableware(glass(key).strength(0.3F).pushReaction(POPS)));
    public static final RegistryEntry<Block> BED = CollectionRegistries.block("bed",
            key -> new DecorBedBlock.Painted(cloth(key).pushReaction(POPS), BED_HEAD, BED_FOOT));
    public static final RegistryEntry<Block> BEDSIDE_TABLE = CollectionRegistries.block("bedside_table",
            key -> new BedsideTableBlock(wood(key)));
    public static final RegistryEntry<Block> WARDROBE = CollectionRegistries.block("wardrobe",
            key -> new TallStorageBlock.Wardrobe(wood(key).pushReaction(POPS)));
    public static final RegistryEntry<Block> RUG = CollectionRegistries.block("rug",
            key -> new JoinedTableBlock(cloth(key).strength(0.2F).pushReaction(POPS), 0, 1));

    // --- furniture_cabin -------------------------------------------------------------------------------------------
    public static final RegistryEntry<Block> CURTAIN = CollectionRegistries.block("curtain",
            key -> new CurtainBlock(cloth(key).strength(0.3F)));
    public static final RegistryEntry<Block> SOFA = CollectionRegistries.block("sofa",
            key -> new SeatBlock.Sofa(cloth(key)));
    public static final RegistryEntry<Block> LOW_TABLE = CollectionRegistries.block("low_table",
            key -> new JoinedTableBlock(wood(key), 5, 7));
    public static final RegistryEntry<Block> SHELF = CollectionRegistries.block("shelf",
            key -> new LookBlock.Shelf(wood(key)));
    public static final RegistryEntry<Block> FLOOR_LAMP = CollectionRegistries.block("floor_lamp",
            key -> new FloorLampBlock(metal(key).pushReaction(POPS).lightLevel(FloorLampBlock::light)));
    public static final RegistryEntry<Block> PICTURE = CollectionRegistries.block("picture",
            key -> new LookBlock.Picture(wood(key).strength(0.5F)));
    public static final RegistryEntry<Block> MICROSCOPE = CollectionRegistries.block("microscope",
            key -> new MicroscopeBlock(metal(key).strength(0.5F).pushReaction(POPS)));
    public static final RegistryEntry<Block> GLASSWARE = CollectionRegistries.block("glassware",
            key -> new LookBlock.Glassware(glass(key).strength(0.3F).pushReaction(POPS)
                    .lightLevel(LookBlock.Glassware::light)));
    public static final RegistryEntry<Block> WHITEBOARD = CollectionRegistries.block("whiteboard",
            key -> new LookBlock.Whiteboard(metal(key).strength(0.5F)));
    public static final RegistryEntry<Block> FOLDING_TABLE = CollectionRegistries.block("folding_table",
            key -> new FoldingTableBlock(metal(key)));
    public static final RegistryEntry<Block> OVERHEAD_LOCKER = CollectionRegistries.block("overhead_locker",
            key -> new WallStorageBlock.Locker(metal(key)));
    public static final RegistryEntry<Block> WASH_UNIT = CollectionRegistries.block("wash_unit",
            key -> new WaterFixtureBlock.WashUnit(metal(key).pushReaction(POPS)));
    public static final RegistryEntry<Block> SHOWER = CollectionRegistries.block("shower",
            key -> new WaterFixtureBlock.Shower(glass(key).pushReaction(POPS)));
    public static final RegistryEntry<Block> TOILET = CollectionRegistries.block("toilet",
            key -> new ToiletBlock(metal(key)));

    /** What a wall cupboard, overhead locker, crew fridge and wardrobe keep their items in. */
    public static final RegistryEntry<BlockEntityType<FurnitureStorageBlockEntity>> STORAGE_BE = registerStorage();

    private FurnitureBlocks() {
    }

    /** Loads this class, which registers everything above. */
    public static void init() {
        // The static fields do the work.
    }

    private static RegistryEntry<BlockEntityType<FurnitureStorageBlockEntity>> registerStorage() {
        return CollectionRegistries.BLOCK_ENTITIES.register("furniture_storage", key -> BlockEntityTypeCompat.create(
                (pos, state) -> new FurnitureStorageBlockEntity(FurnitureBlocks.STORAGE_BE.get(), pos, state),
                WALL_CUPBOARD.get(), OVERHEAD_LOCKER.get(), CREW_FRIDGE.get(), WARDROBE.get()));
    }

    /** Furniture breaks by hand, lets light past and is no ground for mobs to appear on. */
    private static BlockBehaviour.Properties furniture(ResourceKey<Block> key, MapColor colour) {
        return BlockBehaviour.Properties.of().setId(key).mapColor(colour).strength(1.5F, 3.0F).noOcclusion()
                .isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false)
                .isSuffocating((s, l, p) -> false);
    }

    private static BlockBehaviour.Properties metal(ResourceKey<Block> key) {
        //? if >=26.4 {
        return furniture(key, MapColor.METAL).sound(BlockSoundSets.METAL);
        //?} else {
        /*return furniture(key, MapColor.METAL).sound(SoundType.METAL);
        *///?}
    }

    private static BlockBehaviour.Properties wood(ResourceKey<Block> key) {
        //? if >=26.4 {
        return furniture(key, MapColor.WOOD).sound(BlockSoundSets.WOOD);
        //?} else {
        /*return furniture(key, MapColor.WOOD).sound(SoundType.WOOD);
        *///?}
    }

    private static BlockBehaviour.Properties glass(ResourceKey<Block> key) {
        //? if >=26.4 {
        return furniture(key, MapColor.NONE).sound(BlockSoundSets.GLASS);
        //?} else {
        /*return furniture(key, MapColor.NONE).sound(SoundType.GLASS);
        *///?}
    }

    private static BlockBehaviour.Properties cloth(ResourceKey<Block> key) {
        //? if >=26.4 {
        return furniture(key, MapColor.WOOL).sound(BlockSoundSets.WOOL);
        //?} else {
        /*return furniture(key, MapColor.WOOL).sound(SoundType.WOOL);
        *///?}
    }
}
