package za.co.neroland.nerodecor.gametest;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.DeferredRegister;

import za.co.neroland.nerodecor.command.showroom.RoomGallery;
import za.co.neroland.nerodecor.command.showroom.Showroom;
import za.co.neroland.nerodecor.content.DecorColor;
import za.co.neroland.nerodecor.content.DecorProperties;
import za.co.neroland.nerodecor.planner.HeldRoom;
import za.co.neroland.nerodecor.planner.PlannerActions;
import za.co.neroland.nerodecor.planner.PlannerBuilder;
import za.co.neroland.nerodecor.planner.PlannerContent;
import za.co.neroland.nerodecor.planner.ReadyRooms;
import za.co.neroland.nerodecor.planner.RoomBlocks;
import za.co.neroland.nerodecor.planner.RoomMarks;
import za.co.neroland.nerodecor.planner.RoomSpot;
import za.co.neroland.nerodecor.registry.collections.FurnitureBlocks;
import za.co.neroland.nerolandcore.plan.Placement;
import za.co.neroland.nerolandcore.plan.Plan;

/** The Room Planner on a real server: saving, building, what it costs, what it leaves alone, and the shipped rooms. */
final class PlannerGameTests {

    /** One corner of the room that is saved, and of the place where it is built again. */
    private static final BlockPos FROM = new BlockPos(2, 1, 2);
    private static final BlockPos TO = new BlockPos(13, 1, 13);
    private static final int LONGEST = 4000;

    private PlannerGameTests() {
    }

    static void register(DeferredRegister<Consumer<GameTestHelper>> functions) {
        functions.register("planner_save_and_build", () -> PlannerGameTests::saveAndBuild);
        functions.register("planner_breaks_nothing", () -> PlannerGameTests::breaksNothing);
        functions.register("planner_goes_on", () -> PlannerGameTests::goesOn);
        functions.register("planner_repaints_for_free", () -> PlannerGameTests::repaints);
        functions.register("planner_furniture_only", () -> PlannerGameTests::furnitureOnly);
        functions.register("planner_shipped_rooms", () -> PlannerGameTests::shippedRooms);
        functions.register("planner_gallery", () -> PlannerGameTests::gallery);
    }

    // --- helpers -------------------------------------------------------------------------------------

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        player.getAbilities().instabuild = false;
        BlockPos at = helper.absolutePos(new BlockPos(12, 1, 12));
        player.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        player.getInventory().setItem(0, new ItemStack(PlannerContent.ROOM_PLANNER.get()));
        return player;
    }

    private static ItemStack planner(ServerPlayer player) {
        return player.getInventory().getItem(0);
    }

    private static Block redBed() {
        return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("red_bed"));
    }

    private static BlockState front(Block block, Direction facing) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }

    /** A room of 5 x 3 x 4: a floor, one wall, a wardrobe, a full chest and a red table. */
    private static void furnish(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 4; z++) {
                helper.setBlock(FROM.offset(x, 0, z), Blocks.STONE_BRICKS);
            }
            helper.setBlock(FROM.offset(x, 1, 0), Blocks.OAK_PLANKS);
            helper.setBlock(FROM.offset(x, 2, 0), Blocks.OAK_PLANKS);
        }
        Block wardrobe = FurnitureBlocks.WARDROBE.get();
        helper.setBlock(FROM.offset(0, 1, 1), front(wardrobe, Direction.SOUTH));
        helper.setBlock(FROM.offset(0, 2, 1), front(wardrobe, Direction.SOUTH)
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        helper.setBlock(FROM.offset(2, 1, 1), front(Blocks.CHEST, Direction.SOUTH));
        chest(helper, FROM.offset(2, 1, 1)).setItem(0, new ItemStack(Items.DIAMOND, 7));
        helper.setBlock(FROM.offset(4, 1, 2), FurnitureBlocks.DINING_TABLE.get().defaultBlockState()
                .setValue(DecorProperties.COLOR, DecorColor.RED));
    }

    private static HeldRoom save(GameTestHelper helper, ServerPlayer player, boolean furnitureOnly) {
        PlannerContent.MARKS.set(planner(player), new RoomMarks(RoomBlocks.here(helper.getLevel()),
                helper.absolutePos(FROM), Optional.of(helper.absolutePos(FROM.offset(4, 2, 3)))));
        helper.assertTrue(PlannerActions.save(player, planner(player), "Test room", furnitureOnly), "the room was not saved");
        HeldRoom room = HeldRoom.of(planner(player));
        helper.assertTrue(room != null, "the planner can't read its own room");
        return room;
    }

    private static Placement setDown(GameTestHelper helper, ServerPlayer player, HeldRoom room, BlockPos at, int turns) {
        BlockPos origin = helper.absolutePos(at);
        PlannerContent.SPOT.set(planner(player),
                new RoomSpot(RoomBlocks.here(helper.getLevel()), Optional.of(origin), turns));
        return Placement.at(room.plan(), origin.getX(), origin.getY(), origin.getZ(), turns);
    }

    private static void give(GameTestHelper helper, ServerPlayer player, Map<Item, Integer> items) {
        for (Map.Entry<Item, Integer> one : items.entrySet()) {
            int left = one.getValue();
            while (left > 0) {
                int some = Math.min(left, new ItemStack(one.getKey()).getMaxStackSize());
                helper.assertTrue(player.getInventory().add(new ItemStack(one.getKey(), some)), "the inventory is full");
                left -= some;
            }
        }
    }

    /** Builds until it ends, all in this tick. */
    private static void build(GameTestHelper helper, ServerPlayer player) {
        PlannerBuilder.start(player, planner(player));
        helper.assertTrue(PlannerBuilder.isBuilding(player), "the build did not start");
        for (int i = 0; i < LONGEST && PlannerBuilder.isBuilding(player); i++) {
            PlannerBuilder.tick(helper.getLevel().getServer());
        }
        helper.assertTrue(!PlannerBuilder.isBuilding(player), "the build never ended");
    }

    private static int missing(GameTestHelper helper, HeldRoom room, Placement place) {
        return RoomBlocks.needs(helper.getLevel(), room, place).values().stream().mapToInt(Integer::intValue).sum();
    }

    private static int carried(ServerPlayer player) {
        int count = 0;
        for (int i = 1; i < player.getInventory().getContainerSize(); i++) {
            count += player.getInventory().getItem(i).getCount();
        }
        return count;
    }

    private static void nothingDropped(GameTestHelper helper) {
        AABB all = new AABB(helper.absolutePos(BlockPos.ZERO)).expandTowards(23, 23, 23);
        List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, all);
        helper.assertTrue(items.isEmpty(), "items lie about: " + items);
    }

    // --- tests ---------------------------------------------------------------------------------------

    private static void saveAndBuild(GameTestHelper helper) {
        furnish(helper);
        ServerPlayer player = player(helper);
        HeldRoom room = save(helper, player, false);
        helper.assertValueEqual(room.plan().cells().size(), 33, "blocks saved");
        Map<Item, Integer> bill = RoomBlocks.needs(helper.getLevel(), room, null);
        helper.assertValueEqual(bill.get(Items.STONE_BRICKS), 20, "stone bricks");
        helper.assertValueEqual(bill.get(Items.OAK_PLANKS), 10, "planks");
        helper.assertValueEqual(bill.get(FurnitureBlocks.WARDROBE.get().asItem()), 1, "wardrobes");

        Placement place = setDown(helper, player, room, TO, 1);
        give(helper, player, bill);
        helper.assertValueEqual(carried(player), 33, "blocks to build with");
        build(helper, player);

        helper.assertValueEqual(missing(helper, room, place), 0, "blocks still missing");
        helper.assertValueEqual(carried(player), 0, "blocks left over");
        nothingDropped(helper);
        // A quarter turn: north goes east, so the wall is in the east and its furniture looks west.
        helper.assertValueEqual(place.width(), 4, "width");
        helper.assertBlockPresent(Blocks.OAK_PLANKS, TO.offset(3, 1, 0));
        helper.assertBlockProperty(TO.offset(2, 1, 0), BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        helper.assertBlockPresent(FurnitureBlocks.WARDROBE.get(), TO.offset(2, 2, 0));
        helper.assertBlockProperty(TO.offset(2, 2, 0), BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER);
        helper.assertBlockProperty(TO.offset(1, 1, 4), DecorProperties.COLOR, DecorColor.RED);
        // What is in the chest stays there, and only there.
        helper.assertTrue(chest(helper, TO.offset(2, 1, 2)).isEmpty(), "the contents were copied");
        helper.assertValueEqual(chest(helper, FROM.offset(2, 1, 1)).getItem(0).getCount(), 7, "diamonds in the old chest");
        helper.succeed();
    }

    private static Container chest(GameTestHelper helper, BlockPos at) {
        return (Container) helper.getLevel().getBlockEntity(helper.absolutePos(at));
    }

    private static void breaksNothing(GameTestHelper helper) {
        furnish(helper);
        ServerPlayer player = player(helper);
        HeldRoom room = save(helper, player, false);
        setDown(helper, player, room, TO, 0);
        BlockPos plank = TO.offset(1, 1, 0);
        BlockPos top = TO.offset(0, 2, 1);
        helper.setBlock(plank, Blocks.OBSIDIAN);
        // In the way of the wardrobe's upper half only.
        helper.setBlock(top, Blocks.BARREL);
        chest(helper, top).setItem(3, new ItemStack(Items.EMERALD, 5));
        helper.setBlock(TO.offset(3, 1, 2), Blocks.SHORT_GRASS);
        give(helper, player, RoomBlocks.needs(helper.getLevel(), room, null));
        build(helper, player);
        helper.assertBlockPresent(Blocks.OBSIDIAN, plank);
        helper.assertBlockPresent(Blocks.BARREL, top);
        helper.assertValueEqual(chest(helper, top).getItem(3).getCount(), 5, "emeralds");
        helper.assertBlockNotPresent(FurnitureBlocks.WARDROBE.get(), TO.offset(0, 1, 1));
        helper.assertBlockPresent(Blocks.CHEST, TO.offset(2, 1, 1));
        helper.assertValueEqual(carried(player), 2, "the plank and the wardrobe stay with the player");
        nothingDropped(helper);
        helper.succeed();
    }

    private static void goesOn(GameTestHelper helper) {
        furnish(helper);
        ServerPlayer player = player(helper);
        HeldRoom room = save(helper, player, false);
        Placement place = setDown(helper, player, room, TO, 2);
        give(helper, player, Map.of(Items.STONE_BRICKS, 12, Items.CHEST, 1));
        build(helper, player);
        helper.assertValueEqual(carried(player), 0, "blocks left over");
        helper.assertValueEqual(missing(helper, room, place), 20, "blocks still missing");
        give(helper, player, RoomBlocks.needs(helper.getLevel(), room, place));
        build(helper, player);
        helper.assertValueEqual(missing(helper, room, place), 0, "blocks still missing in the end");
        helper.assertValueEqual(carried(player), 0, "blocks left over in the end");
        // A finished room costs nothing more.
        build(helper, player);
        helper.assertValueEqual(missing(helper, room, place), 0, "blocks missing after a third time");
        nothingDropped(helper);
        helper.succeed();
    }

    private static void repaints(GameTestHelper helper) {
        furnish(helper);
        ServerPlayer player = player(helper);
        save(helper, player, false);
        HeldRoom room = HeldRoom.of(planner(player));
        // The same room again, over itself, after somebody painted the table.
        setDown(helper, player, room, FROM, 0);
        BlockPos table = FROM.offset(4, 1, 2);
        helper.setBlock(table, FurnitureBlocks.DINING_TABLE.get().defaultBlockState()
                .setValue(DecorProperties.COLOR, DecorColor.BLUE));
        helper.assertBlockProperty(table, DecorProperties.COLOR, DecorColor.BLUE);
        give(helper, player, Map.of(FurnitureBlocks.DINING_TABLE.get().asItem(), 1));
        build(helper, player);
        helper.assertBlockProperty(table, DecorProperties.COLOR, DecorColor.RED);
        helper.assertValueEqual(carried(player), 1, "the table in the inventory");
        helper.succeed();
    }

    private static void furnitureOnly(GameTestHelper helper) {
        furnish(helper);
        helper.setBlock(FROM.offset(2, 1, 3), redBed().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
                .setValue(BlockStateProperties.BED_PART, BedPart.FOOT));
        helper.setBlock(FROM.offset(1, 1, 3), redBed().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST)
                .setValue(BlockStateProperties.BED_PART, BedPart.HEAD));
        ServerPlayer player = player(helper);
        HeldRoom room = save(helper, player, true);
        Map<Item, Integer> bill = RoomBlocks.needs(helper.getLevel(), room, null);
        helper.assertTrue(bill.equals(Map.of(FurnitureBlocks.WARDROBE.get().asItem(), 1, Items.CHEST, 1,
                FurnitureBlocks.DINING_TABLE.get().asItem(), 1, redBed().asItem(), 1)), "saved " + bill);
        helper.succeed();
    }

    /** Every room the mod ships builds whole from its own bill, in all four directions, and nothing falls off. */
    private static void shippedRooms(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<ReadyRooms.ReadyRoom> rooms = ReadyRooms.all(level.getServer());
        helper.assertValueEqual(rooms.size(), 8, "ready-made rooms");
        int turns = 0;
        for (ReadyRooms.ReadyRoom ready : rooms) {
            ServerPlayer player = player(helper);
            String id = ready.id().toString();
            helper.assertTrue(PlannerActions.pick(player, planner(player), id), id + " was not taken");
            HeldRoom room = HeldRoom.of(planner(player));
            helper.assertTrue(room != null && room.leftOut() == 0,
                    id + " has blocks nobody can build: " + PlannerBuilder.missingBlocks(ready.plan()));
            BlockPos at = new BlockPos(4, 1, 4);
            Placement place = setDown(helper, player, room, at, turns++);
            give(helper, player, RoomBlocks.needs(level, room, null));
            build(helper, player);
            for (Plan.Cell cell : room.plan().cells()) {
                BlockPos pos = RoomBlocks.at(place, cell);
                helper.assertTrue(BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString()
                        .equals(room.plan().blocks().get(cell.block()).split("\\[")[0]),
                        id + " lacks " + room.plan().blocks().get(cell.block()) + " at " + cell);
            }
            helper.assertValueEqual(missing(helper, room, place), 0, id + ": blocks still missing");
            helper.assertValueEqual(carried(player), 0, id + ": blocks left over");
            nothingDropped(helper);
            for (BlockPos pos : BlockPos.betweenClosed(at, at.offset(place.width() - 1, place.height() - 1,
                    place.depth() - 1))) {
                level.setBlock(helper.absolutePos(pos), Blocks.AIR.defaultBlockState(), 2 | 16);
            }
        }
        helper.succeed();
    }

    /** {@code /nerodecor gallery rooms}: every room stands whole with its front to the path, and the box clears to air. */
    private static void gallery(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RoomGallery.Layout layout = RoomGallery.layout(level, helper.absolutePos(BlockPos.ZERO).offset(0, 4, 1536));
        helper.assertTrue(RoomGallery.fits(level, layout), "the rooms do not fit");
        helper.assertValueEqual(layout.rooms().size(), 8, "rooms in the row");
        RoomGallery.Result result = RoomGallery.build(level, layout);
        helper.assertTrue(result.errors().isEmpty(), String.join("; ", result.errors()));
        for (int i = 0; i < 8; i++) {
            Plan plan = layout.rooms().get(i).plan();
            Placement place = layout.places().get(i);
            helper.assertValueEqual(place.front(plan), 2, "the front looks north");
            List<BlockState> states = HeldRoom.statesOf(plan);
            for (Plan.Cell cell : plan.cells()) {
                BlockPos pos = RoomBlocks.at(place, cell);
                helper.assertTrue(level.getBlockState(pos).is(states.get(cell.block()).getBlock()),
                        plan.name() + " lacks " + plan.blocks().get(cell.block()));
                helper.assertTrue(pos.getX() > layout.min().getX() && pos.getX() < layout.max().getX()
                        && pos.getY() >= layout.min().getY() && pos.getY() < layout.max().getY()
                        && pos.getZ() > layout.min().getZ() && pos.getZ() < layout.max().getZ(), "outside the box");
            }
        }
        Showroom.clearBox(level, layout.min(), layout.max());
        for (BlockPos pos : BlockPos.betweenClosed(layout.min(), layout.max())) {
            helper.assertTrue(level.getBlockState(pos).isAir(), "clear left a block at " + pos.toShortString());
        }
        helper.succeed();
    }
}
