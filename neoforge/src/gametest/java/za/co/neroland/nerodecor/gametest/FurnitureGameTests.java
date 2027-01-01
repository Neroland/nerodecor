package za.co.neroland.nerodecor.gametest;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.registries.DeferredRegister;

import za.co.neroland.nerodecor.content.DecorColor;
import za.co.neroland.nerodecor.content.DecorProperties;
import za.co.neroland.nerodecor.content.block.furniture.CurtainBlock;
import za.co.neroland.nerodecor.content.block.furniture.FurnitureBlock;
import za.co.neroland.nerodecor.content.block.furniture.StorageBlock;
import za.co.neroland.nerodecor.registry.collections.FurnitureBlocks;
import za.co.neroland.nerodecor.registry.collections.LabGantryConduitsBlocks;

/** The furniture collections: joining, storage, two-part pieces, beds and the curtain. */
final class FurnitureGameTests {

    private static final Direction N = Direction.NORTH;
    private static final int MIDNIGHT = 18000;

    private FurnitureGameTests() {
    }

    static void register(DeferredRegister<Consumer<GameTestHelper>> functions) {
        functions.register("furniture_corners", () -> FurnitureGameTests::corners);
        functions.register("furniture_tables_join", () -> FurnitureGameTests::tablesJoin);
        functions.register("furniture_storage", () -> FurnitureGameTests::storage);
        functions.register("furniture_two_parts", () -> FurnitureGameTests::twoParts);
        functions.register("furniture_beds", () -> FurnitureGameTests::beds);
        functions.register("furniture_curtain", () -> FurnitureGameTests::curtain);
        functions.register("furniture_switches", () -> FurnitureGameTests::switches);
    }

    private static BlockState front(Block block, Direction facing) {
        return block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
    }

    /** Places a block on the floor below {@code at}, the way its item does. */
    private static void place(GameTestHelper helper, Player player, Block block, BlockPos at) {
        ItemStack stack = new ItemStack(block);
        BlockPos floor = helper.absolutePos(at.below());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var result = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(result.consumesAction(), block + " was not placed: " + result);
    }

    /** Uses the block at {@code at} with an empty hand. */
    private static void use(GameTestHelper helper, Player player, BlockPos at) {
        helper.useBlock(at, player);
    }

    /** An L of counters turns at its corner, and straightens when the run that made the corner goes. */
    private static void corners(GameTestHelper helper) {
        for (Block block : new Block[] {FurnitureBlocks.KITCHEN_COUNTER.get(), FurnitureBlocks.SOFA.get()}) {
            BlockPos corner = new BlockPos(5, 1, 5);
            helper.setBlock(corner, front(block, N));
            helper.assertBlockProperty(corner, FurnitureBlock.SHAPE, StairsShape.STRAIGHT);
            // A run along the east wall, seen from the room: its front looks west, its back is east.
            helper.setBlock(corner.west(), front(block, N));
            helper.setBlock(corner.north(), front(block, Direction.WEST));
            helper.assertBlockProperty(corner, FurnitureBlock.SHAPE, StairsShape.INNER_LEFT);
            helper.setBlock(corner.north(), Blocks.AIR);
            helper.setBlock(corner.west(), Blocks.AIR);
            helper.assertBlockProperty(corner, FurnitureBlock.SHAPE, StairsShape.STRAIGHT);
            // An island's corner: its fronts look north and west.
            helper.setBlock(corner.east(), front(block, N));
            helper.setBlock(corner.south(), front(block, Direction.WEST));
            helper.assertBlockProperty(corner, FurnitureBlock.SHAPE, StairsShape.OUTER_LEFT);
            helper.setBlock(corner.south(), Blocks.AIR);
            helper.setBlock(corner.east(), Blocks.AIR);
        }
        helper.succeed();
    }

    /** Tables and rugs side by side know it on both sides, whatever their paint. */
    private static void tablesJoin(GameTestHelper helper) {
        BlockPos at = new BlockPos(5, 2, 5);
        for (Block block : new Block[] {FurnitureBlocks.DINING_TABLE.get(), FurnitureBlocks.LOW_TABLE.get(),
                FurnitureBlocks.RUG.get()}) {
            helper.setBlock(at.below(), Blocks.STONE);
            helper.setBlock(at.east().below(), Blocks.STONE);
            helper.setBlock(at, block);
            helper.setBlock(at.east(), block.defaultBlockState().setValue(DecorProperties.COLOR, DecorColor.RED));
            helper.assertBlockProperty(at, BlockStateProperties.EAST, true);
            helper.assertBlockProperty(at, BlockStateProperties.WEST, false);
            helper.setBlock(at.east(), Blocks.AIR);
            helper.assertBlockProperty(at, BlockStateProperties.EAST, false);
        }
        helper.setBlock(at.below(), Blocks.AIR);
        helper.assertBlockPresent(Blocks.AIR, at);
        helper.succeed();
    }

    /** A hopper fills every piece (a tall one from above its upper half), a comparator reads it, and breaking drops all. */
    private static void storage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Block[] pieces = {FurnitureBlocks.WALL_CUPBOARD.get(), FurnitureBlocks.OVERHEAD_LOCKER.get(),
            FurnitureBlocks.CREW_FRIDGE.get(), FurnitureBlocks.WARDROBE.get()};
        for (int i = 0; i < pieces.length; i++) {
            BlockPos at = new BlockPos(2 + 5 * i, 2, 5);
            BlockPos top = at;
            helper.setBlock(at, pieces[i]);
            if (i >= 2) {
                top = at.above();
                helper.setBlock(top, pieces[i].defaultBlockState()
                        .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
                helper.assertTrue(level.getBlockEntity(helper.absolutePos(top)) == null, "the upper half keeps items");
            }
            helper.setBlock(top.above(), Blocks.HOPPER.defaultBlockState()
                    .setValue(HopperBlock.FACING, Direction.DOWN));
            Container hopper = (Container) level.getBlockEntity(helper.absolutePos(top.above()));
            hopper.setItem(0, new ItemStack(Items.APPLE, 3));
            Container inside = StorageBlock.storage(level, helper.absolutePos(top), helper.getBlockState(top));
            helper.assertTrue(inside != null, "no storage in piece " + i);
            helper.assertTrue(inside.getContainerSize() == (i < 2 ? 9 : 18), "wrong size of piece " + i);
            ItemStack named = new ItemStack(pieces[i]);
            named.set(DataComponents.CUSTOM_NAME, Component.literal("Spares"));
            ((BlockEntity) inside).applyComponentsFromItemStack(named);
            helper.assertTrue(level.getCapability(Capabilities.Item.BLOCK, helper.absolutePos(at), Direction.UP) != null,
                    "pipes find nothing in piece " + i);
        }
        helper.runAfterDelay(60, () -> {
            for (int i = 0; i < pieces.length; i++) {
                BlockPos at = new BlockPos(2 + 5 * i, 2, 5);
                BlockPos abs = helper.absolutePos(at);
                Container inside = StorageBlock.storage(level, abs, helper.getBlockState(at));
                helper.assertTrue(inside != null && inside.countItem(Items.APPLE) == 3, "the hopper did not fill " + i);
                BlockPos reader = i < 2 ? at : at.above();
                helper.assertTrue(helper.getBlockState(reader)
                        .getAnalogOutputSignal(level, helper.absolutePos(reader), Direction.NORTH) > 0,
                        "the comparator reads nothing at " + i);
                helper.setBlock(reader.above(), Blocks.AIR);
                level.destroyBlock(helper.absolutePos(reader), true);
                helper.assertBlockPresent(Blocks.AIR, at);
                helper.assertItemEntityCountIs(Items.APPLE, at, 2.5, 3);
                helper.assertItemEntityCountIs(pieces[i].asItem(), at, 2.5, 1);
                Item item = pieces[i].asItem();
                helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(2.5)).stream()
                        .anyMatch(e -> e.getItem().is(item)
                                && "Spares".equals(e.getItem().getHoverName().getString())), "lost its name: " + i);
            }
            helper.succeed();
        });
    }

    /** Whichever half goes, the other goes with it, and one item comes back. */
    private static void twoParts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Block[] pieces = {FurnitureBlocks.CREW_FRIDGE.get(), FurnitureBlocks.WARDROBE.get(),
            FurnitureBlocks.FLOOR_LAMP.get(), FurnitureBlocks.WASH_UNIT.get(), FurnitureBlocks.SHOWER.get(),
            FurnitureBlocks.BED.get(), LabGantryConduitsBlocks.CREW_BUNK.get()};
        for (int half = 0; half < 2; half++) {
            for (int i = 0; i < pieces.length; i++) {
                BlockPos at = new BlockPos(2 + 3 * i, 2, 4 + 10 * half);
                helper.setBlock(at.below(), Blocks.STONE);
                place(helper, player, pieces[i], at);
                helper.assertBlockPresent(pieces[i], at);
                BlockPos other = null;
                for (Direction side : Direction.values()) {
                    other = helper.getBlockState(at.relative(side)).is(pieces[i]) ? at.relative(side) : other;
                }
                helper.assertTrue(other != null, "piece " + i + " has no second half");
                level.destroyBlock(helper.absolutePos(half == 0 ? at : other), true);
                helper.assertBlockPresent(Blocks.AIR, at);
                helper.assertBlockPresent(Blocks.AIR, other);
                helper.assertItemEntityCountIs(pieces[i].asItem(), at, 1.6, 1);
            }
        }
        helper.succeed();
    }

    /** At night a player sleeps in the Bed and in the Crew Bunk, and both set the spawn point. */
    private static void beds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.dimensionType().defaultClock()
                .ifPresent(clock -> level.getServer().clockManager().setTotalTicks(clock, MIDNIGHT));
        for (int x = 1; x < 10; x++) {
            for (int z = 1; z < 10; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        Block[] beds = {FurnitureBlocks.BED.get(), LabGantryConduitsBlocks.CREW_BUNK.get()};
        BlockPos[] heads = new BlockPos[beds.length];
        for (int i = 0; i < beds.length; i++) {
            BlockPos foot = new BlockPos(3, 2, 3 + 3 * i);
            heads[i] = foot.east();
            BlockState state = front(beds[i], Direction.EAST);
            helper.setBlock(heads[i], state.setValue(BedBlock.PART, BedPart.HEAD));
            helper.setBlock(foot, state.setValue(BedBlock.PART, BedPart.FOOT));
        }
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        helper.runAfterDelay(2, () -> {
            try {
                for (BlockPos head : heads) {
                    BlockPos abs = helper.absolutePos(head);
                    player.snapTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 1.5, 0.0F, 0.0F);
                    use(helper, player, head.west());
                    helper.assertTrue(player.isSleeping(), "the player should sleep in " + helper.getBlockState(head));
                    helper.assertBlockProperty(head, BedBlock.OCCUPIED, true);
                    helper.assertTrue(player.getRespawnConfig() != null
                            && player.getRespawnConfig().respawnData().pos().equals(abs), "the spawn point did not move");
                    player.stopSleepInBed(true, true);
                    helper.assertBlockProperty(head, BedBlock.OCCUPIED, false);
                    var back = player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING);
                    helper.assertTrue(!back.missingRespawnBlock()
                            && back.position().distanceTo(Vec3.atCenterOf(abs)) < 4, "nobody could come back at the bed");
                }
            } finally {
                level.getServer().getPlayerList().remove(player);
            }
            helper.succeed();
        });
    }

    /** One use moves everything that hangs together, and nothing beyond a gap. */
    private static void curtain(GameTestHelper helper) {
        Block block = FurnitureBlocks.CURTAIN.get();
        for (int x = 2; x <= 6; x++) {
            for (int y = 1; y <= 2; y++) {
                if (x != 5) {
                    helper.setBlock(new BlockPos(x, y, 5), block);
                }
            }
        }
        BlockPos at = new BlockPos(3, 1, 5);
        helper.assertBlockProperty(at, CurtainBlock.POS_LINK, true);
        helper.assertBlockProperty(at, CurtainBlock.NEG_LINK, true);
        helper.assertBlockProperty(at, CurtainBlock.UP, true);
        use(helper, helper.makeMockPlayer(GameType.SURVIVAL), at);
        for (int x = 2; x <= 4; x++) {
            helper.assertBlockProperty(new BlockPos(x, 1, 5), CurtainBlock.OPEN, true);
            helper.assertBlockProperty(new BlockPos(x, 2, 5), CurtainBlock.OPEN, true);
        }
        helper.assertBlockProperty(new BlockPos(6, 1, 5), CurtainBlock.OPEN, false);
        helper.succeed();
    }

    /** Lamp, water and folding table: both halves go together, and a table with something on it stays up. */
    private static void switches(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos lamp = new BlockPos(3, 1, 3);
        helper.setBlock(lamp.below(), Blocks.STONE);
        place(helper, player, FurnitureBlocks.FLOOR_LAMP.get(), lamp);
        boolean lit = helper.getBlockState(lamp).getValue(BlockStateProperties.LIT);
        use(helper, player, lamp);
        helper.assertBlockProperty(lamp, BlockStateProperties.LIT, !lit);
        helper.assertBlockProperty(lamp.above(), BlockStateProperties.LIT, !lit);

        BlockPos table = new BlockPos(8, 1, 3);
        helper.setBlock(table, FurnitureBlocks.FOLDING_TABLE.get());
        use(helper, player, table);
        helper.assertBlockProperty(table, BlockStateProperties.OPEN, true);
        helper.setBlock(table.above(), FurnitureBlocks.TABLEWARE.get());
        use(helper, player, table);
        helper.assertBlockProperty(table, BlockStateProperties.OPEN, true);
        helper.setBlock(table.above(), Blocks.AIR);
        use(helper, player, table);
        helper.assertBlockProperty(table, BlockStateProperties.OPEN, false);

        BlockPos chair = new BlockPos(12, 1, 3);
        helper.setBlock(chair, FurnitureBlocks.DINING_CHAIR.get());
        use(helper, player, chair);
        helper.assertTrue(player.isPassenger(), "nobody sits on the chair");
        player.stopRiding();
        helper.succeed();
    }
}
