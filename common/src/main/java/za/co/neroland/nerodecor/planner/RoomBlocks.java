package za.co.neroland.nerodecor.planner;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerodecor.NeroDecorCommon;
import za.co.neroland.nerodecor.content.block.bulkhead.AnimatedDoorBlock;
import za.co.neroland.nerodecor.content.block.bulkhead.BlastDoorBlock;
import za.co.neroland.nerodecor.registry.ModDataComponents;
import za.co.neroland.nerolandcore.plan.Placement;
import za.co.neroland.nerolandcore.plan.Plan;
import za.co.neroland.nerolandcore.plan.PlanBlocks;

/** What the Room Planner asks of blocks, items and the world. Used on both sides; never loads a chunk. */
public final class RoomBlocks {

    /** Parts of a room, not of its furniture: "Furniture only" leaves them out. */
    public static final TagKey<Block> SHELL = tag("room_shell");
    /** Always furniture, whatever it looks like. */
    public static final TagKey<Block> FURNITURE = tag("room_furniture");

    /** How a place of the room is now. */
    public enum Now {
        FREE, STANDS, BLOCKED, LEFT_OUT, NOT_LOADED
    }

    private RoomBlocks() {
    }

    private static TagKey<Block> tag(String path) {
        return TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(NeroDecorCommon.MOD_ID, path));
    }

    /** Blocks the planner saves and sets. A blast door is nine blocks from one item, which a plan can't say. */
    public static boolean allowed(BlockState state) {
        return !(state.getBlock() instanceof BlastDoorBlock);
    }

    /** Whether "Furniture only" keeps this block. */
    public static boolean isFurniture(BlockState state) {
        Block block = state.getBlock();
        return RoomRules.furniture(state.is(FURNITURE), state.is(SHELL),
                block instanceof DoorBlock || block instanceof IronBarsBlock || block instanceof AnimatedDoorBlock,
                state.hasBlockEntity(), state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }

    // --- places --------------------------------------------------------------------------------------

    /** The world this is, as the item names it. */
    public static String here(Level level) {
        return level.dimension().identifier().toString();
    }

    /** Where a room goes that follows a player who points at the side {@code face} of {@code pos}. */
    public static Placement follow(Level level, Plan plan, BlockPos pos, Direction face, Direction looks, int extra) {
        BlockPos at = level.getBlockState(pos).canBeReplaced() ? pos : pos.relative(face);
        return Placement.ahead(plan, at.getX(), at.getY(), at.getZ(), looks.get2DDataValue(), extra);
    }

    /** Where the room on a planner stands in this world; null while it isn't set down here. */
    public static @Nullable Placement fixed(@Nullable RoomSpot spot, Plan plan, Level level) {
        if (spot == null || !spot.fixed(here(level))) {
            return null;
        }
        BlockPos at = spot.origin().orElseThrow();
        return Placement.at(plan, at.getX(), at.getY(), at.getZ(), spot.turns());
    }

    public static BlockPos at(Placement place, Plan.Cell cell) {
        return new BlockPos(place.worldX(cell.x(), cell.z()), place.worldY(cell.y()), place.worldZ(cell.x(), cell.z()));
    }

    // --- cells ---------------------------------------------------------------------------------------

    /** How the place at {@code pos} is, for the block {@code wanted} (already turned). */
    public static Now look(Level level, BlockPos pos, @Nullable BlockState wanted) {
        if (wanted == null) {
            return Now.LEFT_OUT;
        }
        boolean stands = true;
        boolean free = true;
        for (PlanBlocks.Part part : PlanBlocks.parts(wanted)) {
            BlockPos at = pos.offset(part.offset());
            if (!level.isLoaded(at)) {
                return Now.NOT_LOADED;
            }
            BlockState there = level.getBlockState(at);
            stands &= PlanBlocks.stands(there, part.state());
            free &= there.canBeReplaced();
        }
        return stands ? Now.STANDS : free ? Now.FREE : Now.BLOCKED;
    }

    // --- materials -----------------------------------------------------------------------------------

    /** What is still to be laid, in building order. {@code place} null counts the whole room. */
    public static Map<Item, Integer> needs(Level level, HeldRoom room, @Nullable Placement place) {
        Map<Item, Integer> out = new LinkedHashMap<>();
        for (Plan.Cell cell : room.plan().cells()) {
            BlockState state = room.states().get(cell.block());
            if (state == null || place != null
                    && look(level, at(place, cell), PlanBlocks.turned(state, place.turns())) == Now.STANDS) {
                continue;
            }
            out.merge(state.getBlock().asItem(), PlanBlocks.count(state), Integer::sum);
        }
        return out;
    }

    /**
     * Whether a stack is nothing but its block. A named chest, a full shulker box or a Chroma Hub that remembers its blocks
     * is never used up; paint on the item doesn't matter.
     */
    public static boolean plain(ItemStack stack) {
        //? if >=1.20.5 {
        if (stack.getComponentsPatch().isEmpty()) {
            return true;
        }
        ItemStack bare = stack.copy();
        ModDataComponents.COLOR.remove(bare);
        return bare.getComponentsPatch().isEmpty();
        //?} else {
        /*if (!stack.hasTag()) {
            return true;
        }
        ItemStack bare = stack.copy();
        ModDataComponents.COLOR.remove(bare);
        return !bare.hasTag() || bare.getTag().isEmpty();
        *///?}
    }

    /** How many of {@code item} the inventory has to give. */
    public static int has(Inventory inventory, Item item) {
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item) && plain(stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    /** Takes {@code count} of {@code item}; ask {@link #has} first. */
    public static void take(Inventory inventory, Item item, int count) {
        int left = count;
        for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item) && plain(stack)) {
                int some = Math.min(left, stack.getCount());
                inventory.removeItem(i, some);
                left -= some;
            }
        }
        inventory.setChanged();
    }

    /** Whether somebody or something stands where {@code state} would go. */
    public static boolean occupied(Level level, BlockPos pos, BlockState state) {
        return !level.isUnobstructed(state, pos, net.minecraft.world.phys.shapes.CollisionContext.empty());
    }

    /** The colour a block has on a map, for the see-through picture of a room. */
    public static int colour(BlockGetter level, BlockPos pos, BlockState state) {
        int colour = state.getMapColor(level, pos).col;
        return colour == 0 ? 0xB0C4D8 : colour;
    }
}
