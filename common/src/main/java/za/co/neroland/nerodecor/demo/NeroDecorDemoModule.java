package za.co.neroland.nerodecor.demo;

//? if >=26.3 {
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerolandcore.demo.DemoBuildContext;
import za.co.neroland.nerolandcore.demo.DemoFootprint;
import za.co.neroland.nerolandcore.demo.DemoModule;
import za.co.neroland.nerolandcore.demo.DemoRegistry;

import za.co.neroland.nerodecor.NeroDecorCommon;
import za.co.neroland.nerodecor.command.showroom.Showroom;
import za.co.neroland.nerodecor.command.showroom.ShowroomScene;
import za.co.neroland.nerodecor.command.showroom.ShowroomScenes;

// NeroDecor's exhibit in a Neroland Core Nero Mods Demo world: six open-topped rooms facing the path through the
// middle of the plot. North: the Chroma room, whose hub anyone may open, the command bridge and the galley. South: the
// airlock, the colour wall and the crew quarters. All but the colour wall are bays of /nerodecor gallery. Fixed offsets only, and nothing about the player is
// read or stored: the hub belongs to a made-up exhibit id.
public final class NeroDecorDemoModule implements DemoModule {

    private static final DemoFootprint FOOTPRINT = DemoFootprint.of(45, 27);

    private static final int WEST = 1;
    private static final int EAST = 16;
    private static final int HOME = 31;
    // The first row of each room: back wall of the north pair, open front of the south pair.
    private static final int NORTH = 1;
    private static final int SOUTH = 16;

    public static void register() {
        try {
            DemoRegistry.register(new NeroDecorDemoModule());
        } catch (RuntimeException | LinkageError e) {
            NeroDecorCommon.LOGGER.warn("[NeroDecor] demo module not registered: {}", e.getClass().getSimpleName());
        }
    }

    @Override
    public String modId() {
        return NeroDecorCommon.MOD_ID;
    }

    @Override
    public Component displayName() {
        return Component.translatable("demo.nerodecor.name");
    }

    @Override
    public Identifier icon() {
        return Identifier.fromNamespaceAndPath(NeroDecorCommon.MOD_ID, "textures/block/chroma_core/chroma_hub_top.png");
    }

    @Override
    public DemoFootprint footprint() {
        return FOOTPRINT;
    }

    @Override
    public List<Component> guide() {
        return List.of(Component.translatable("demo.nerodecor.guide.1"),
                Component.translatable("demo.nerodecor.guide.2"),
                Component.translatable("demo.nerodecor.guide.3"));
    }

    @Override
    public void build(DemoBuildContext ctx) {
        surround(ctx);
        room(ctx, "chroma", ShowroomScenes.CHROMA_CORRIDOR, WEST, NORTH, true);
        room(ctx, "bridge", ShowroomScenes.COMMAND_BRIDGE, EAST, NORTH, true);
        room(ctx, "galley", ShowroomScenes.GALLEY, HOME, NORTH, true);
        room(ctx, "airlock", ShowroomScenes.AIRLOCK, WEST, SOUTH, false);
        room(ctx, "colours", ShowroomScenes.PALETTE, EAST, SOUTH, false);
        room(ctx, "quarters", ShowroomScenes.CREW_QUARTERS, HOME, SOUTH, false);
    }

    // The plot floor around the path in the mod's own plating, and a lit gate at both ends of the path.
    private static void surround(DemoBuildContext ctx) {
        BlockState plating = block("station_plating");
        BlockState edge = block("station_tread_plate");
        int path = FOOTPRINT.sizeZ() / 2;
        for (int x = 0; x < FOOTPRINT.sizeX(); x++) {
            for (int z = 0; z < FOOTPRINT.sizeZ(); z++) {
                int off = Math.abs(z - path);
                if (off > 1) {
                    ctx.set(ctx.at(x, 0, z), off == 2 ? edge : plating);
                }
            }
        }
        for (int x : new int[] {0, FOOTPRINT.sizeX() - 1}) {
            pillar(ctx, x, path - 2);
            pillar(ctx, x, path + 2);
        }
    }

    private static void pillar(DemoBuildContext ctx, int x, int z) {
        for (int y = 1; y <= 5; y++) {
            ctx.set(ctx.at(x, y, z), block("light_pillar"));
        }
        for (int y = 1; y <= 5; y++) { // join the segments into one tube
            BlockPos pos = ctx.at(x, y, z);
            ctx.set(pos, Block.updateFromNeighbourShapes(ctx.level().getBlockState(pos), ctx.level(), pos));
        }
    }

    private static BlockState block(String path) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(NeroDecorCommon.MOD_ID, path))
                .defaultBlockState();
    }

    // One room, its open side toward the path, with its sign just inside the opening above head height.
    private static void room(DemoBuildContext ctx, String stop, ShowroomScene scene, int x, int z, boolean north) {
        for (String problem : Showroom.buildExhibit(ctx.level(), ctx.at(x, 1, z), scene, north)) {
            NeroDecorCommon.LOGGER.warn("[NeroDecor] demo room {}: {}", stop, problem);
        }
        int front = north ? z + Showroom.BAY_D - 1 : z + 1;
        ctx.guide(ctx.at(x + 1 + Showroom.BAY_W / 2, 5, front), List.of(
                Component.translatable("demo.nerodecor." + stop + ".title"),
                Component.translatable("demo.nerodecor." + stop + ".try")));
    }
}
//?}
