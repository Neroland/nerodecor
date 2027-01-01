package za.co.neroland.nerodecor.gallery;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerodecor.NeroDecorCommon;
import za.co.neroland.nerodecor.command.showroom.RoomGallery;
import za.co.neroland.nerodecor.planner.PlannerActions;
import za.co.neroland.nerodecor.planner.ReadyRooms;
import za.co.neroland.nerolandcore.plan.Placement;
import za.co.neroland.nerolandcore.plan.Plan;

/** DEV ONLY: the pictures of the wiki page Room-Planner, 1280x720. See {@link PlannerClientGameTest}. */
@SuppressWarnings("UnstableApiUsage")
final class PlannerPictures {

    private static final int GROUND = -61;
    /** Where every room stands for its picture: the north-west corner of its floor. */
    private static final BlockPos PLOT = new BlockPos(100, GROUND, 100);

    /** How far the camera stands to the east of the middle, where that shows more. */
    private static final Map<String, Double> ASIDE = Map.of("washroom", 1.2, "crew_cabin", 0.2);

    private final PlannerClientGameTest test;
    private final TestSingleplayerContext world;
    private final ClientGameTestContext context;
    private final Path out;

    PlannerPictures(PlannerClientGameTest test, TestSingleplayerContext world, Path out) {
        this.test = test;
        this.world = world;
        this.context = test.context();
        this.out = out;
    }

    void take() {
        test.command("gamemode creative @a");
        test.command("clear @a");
        test.command("tp @a 104 -58 118");
        chunks();
        garden();
        context.runOnClient(mc -> {
            mc.options.fov().set(60);
            mc.options.renderDistance().set(8);
            mc.gui.hud.toggle(); // hides the HUD, hand and chat
        });
        rooms();
        ghost();
    }

    // --- the place -----------------------------------------------------------------------------------

    /** Trees behind the rooms, flowers and a pond. */
    private void garden() {
        int[][] trees = {{92, 92}, {97, 88}, {104, 90}, {110, 88}, {115, 93}, {88, 99}, {119, 101}, {101, 82}, {108, 80}, {94, 80},
            {116, 82}, {86, 106}, {122, 109}};
        String[] kinds = {"oak", "birch", "fancy_oak"};
        for (int i = 0; i < trees.length; i++) {
            try {
                test.command("place feature minecraft:" + kinds[i % 3] + " " + trees[i][0] + " -60 " + trees[i][1]);
            } catch (RuntimeException | AssertionError e) {
                System.out.println("[planner-test] no tree at " + trees[i][0] + ", " + trees[i][1]);
            }
        }
        test.onServer(s -> {
            ServerLevel level = s.overworld();
            BlockState[] plants = {Blocks.SHORT_GRASS.defaultBlockState(), Blocks.SHORT_GRASS.defaultBlockState(),
                Blocks.DANDELION.defaultBlockState(), Blocks.SHORT_GRASS.defaultBlockState(),
                Blocks.CORNFLOWER.defaultBlockState(), Blocks.OXEYE_DAISY.defaultBlockState()};
            java.util.Random random = new java.util.Random(19);
            for (int i = 0; i < 420; i++) {
                BlockPos at = new BlockPos(80 + random.nextInt(48), GROUND + 1, 78 + random.nextInt(50));
                boolean plot = at.getX() > 97 && at.getX() < 111 && at.getZ() > 97 && at.getZ() < 122;
                if (!plot && level.getBlockState(at).isAir()) {
                    level.setBlock(at, plants[random.nextInt(plants.length)], Block.UPDATE_CLIENTS);
                }
            }
            return null;
        });
        context.waitTicks(20);
    }

    // --- the eight rooms ------------------------------------------------------------------------------

    private void rooms() {
        List<String> ids = test.onServer(s -> {
            List<String> all = new ArrayList<>();
            for (ReadyRooms.ReadyRoom room : ReadyRooms.all(s)) {
                if (room.id().getNamespace().equals(NeroDecorCommon.MOD_ID)) {
                    all.add(room.id().getPath());
                }
            }
            return all;
        });
        for (String id : ids) {
            Plan plan = test.onServer(s -> build(s.overworld(), id));
            // The front is taken away, so the picture shows the whole room with all its furniture.
            double width = plan.sizeX();
            double back = id.equals("crew_cabin") ? 1.5 : Math.max(width * 0.5 - 1.1, 2.6);
            double aside = ASIDE.getOrDefault(id, 0.0);
            Vec3 eye = new Vec3(PLOT.getX() + width / 2 + aside, GROUND + 3.0, PLOT.getZ() + plan.sizeZ() - 1 + back);
            shoot(id, eye, (float) (180 - aside * 9), 9);
            test.onServer(s -> {
                clear(s.overworld());
                return null;
            });
        }
    }

    private Plan build(ServerLevel level, String id) {
        ReadyRooms.ReadyRoom room = ReadyRooms.get(level.getServer(), NeroDecorCommon.MOD_ID + ":" + id);
        Plan plan = room.plan();
        Placement place = Placement.at(plan, PLOT.getX(), PLOT.getY(), PLOT.getZ(), 0);
        RoomGallery.Result built = RoomGallery.build(level, new RoomGallery.Layout(PLOT,
                PLOT.offset(plan.sizeX() - 1, plan.sizeY(), plan.sizeZ() - 1), List.of(room), List.of(place)));
        test.check(id + " is built: " + built.errors(), built.errors().isEmpty());
        // The name sign of the gallery row isn't part of the room.
        for (int y = 1; y <= 2; y++) {
            level.setBlock(PLOT.offset(0, y, -2), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        int front = plan.sizeZ() - 1;
        for (int y = plan.sizeY() - 1; y >= 1; y--) {
            for (int x = 0; x < plan.sizeX(); x++) {
                open(level, PLOT.offset(x, y, front));
                BlockPos inside = PLOT.offset(x, y, front - 1);
                BlockState hung = level.getBlockState(inside);
                if (x > 0 && x < plan.sizeX() - 1 && y > 1 && y < plan.sizeY() - 1 && hung.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                        && hung.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.NORTH) {
                    open(level, inside); // what hung on the front wall
                }
            }
        }
        return plan;
    }

    private static void open(ServerLevel level, BlockPos at) {
        level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static void clear(ServerLevel level) {
        for (BlockPos at : BlockPos.betweenClosed(PLOT.offset(-1, 0, -2), PLOT.offset(10, 6, 10))) {
            level.setBlock(at, (at.getY() == GROUND ? Blocks.GRASS_BLOCK : Blocks.AIR).defaultBlockState(),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    // --- the planner at work ----------------------------------------------------------------------------

    private void ghost() {
        test.command("give @a nerodecor:room_planner");
        context.waitTicks(5);
        test.check("the galley is on the planner", test.onServer(s -> PlannerActions.pick(PlannerClientGameTest.player(s),
                PlannerClientGameTest.player(s).getMainHandItem(), "nerodecor:galley")));
        // Facing north, with the front to the player, as a click on the ground sets it down.
        test.command("gamemode survival @a");
        context.waitTicks(5);
        test.stand(103.5, 109, new BlockPos(103, GROUND, 106));
        test.use();
        // Enough for the floor, the lower walls and some of the furniture.
        for (Map.Entry<String, Integer> item : Map.of("minecraft:polished_diorite", 21, "minecraft:polished_andesite", 21,
                "minecraft:light_blue_terracotta", 15, "minecraft:white_concrete", 9, "nerodecor:kitchen_counter", 4,
                "nerodecor:crew_fridge", 1, "nerodecor:panel_nero_alloy", 5, "nerodecor:dining_table", 2,
                "nerodecor:viewport_frame", 2, "nerodecor:tableware", 1).entrySet()) {
            test.command("give @a " + item.getKey() + " " + item.getValue());
        }
        context.waitTicks(5);
        test.use();
        test.finishBuild();
        test.command("gamemode creative @a");
        shoot("planner-ghost", new Vec3(98.6, GROUND + 4.9, 111.3), -142, 17);

        test.command("give @a minecraft:white_concrete 30");
        test.command("give @a nerodecor:kitchen_counter 3");
        test.command("give @a nerodecor:light_strip 3");
        test.command("give @a nerodecor:rug 2");
        test.command("gamemode survival @a");
        context.waitTicks(5);
        test.command("tp @a 103.5 -60 111 180 0");
        context.waitTicks(10);
        test.openScreen();
        context.runOnClient(mc -> mc.player.setXRot(0));
        context.getInput().setCursorPos(4, 4);
        context.waitTicks(20);
        save("planner-screen");
        test.closeScreen();
    }

    private void shoot(String name, Vec3 eye, float yaw, float pitch) {
        Vec3 feet = eye.subtract(0, 1.62, 0);
        for (int i = 0; i < 45; i++) {
            context.runOnClient(mc -> {
                mc.player.getAbilities().flying = true;
                mc.player.snapTo(feet.x, feet.y, feet.z, yaw, pitch);
                mc.player.setDeltaMovement(Vec3.ZERO);
            });
            context.waitTick();
        }
        chunks();
        save(name);
    }

    private void chunks() {
        try {
            world.getConnection().waitForChunksRender(200);
        } catch (AssertionError late) {
            // Chunks at the edge of the view may never be drawn; the place itself is.
            context.waitTicks(20);
        }
    }

    private void save(String name) {
        context.takeScreenshot(TestScreenshotOptions.of("room-" + name).disableCounterPrefix().withSize(1280, 720)
                .withDestinationDir(out));
    }
}
