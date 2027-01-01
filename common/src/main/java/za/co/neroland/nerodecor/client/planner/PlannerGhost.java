package za.co.neroland.nerodecor.client.planner;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerodecor.planner.HeldRoom;
import za.co.neroland.nerodecor.planner.PlannerConfig;
import za.co.neroland.nerodecor.planner.PlannerContent;
import za.co.neroland.nerodecor.planner.RoomBlocks;
import za.co.neroland.nerodecor.planner.RoomMarks;
import za.co.neroland.nerodecor.planner.RoomPlannerItem;
import za.co.neroland.nerodecor.planner.RoomRules;
import za.co.neroland.nerodecor.planner.RoomSpot;
import za.co.neroland.nerolandcore.client.mesh.QuadMesh;
import za.co.neroland.nerolandcore.plan.Placement;
import za.co.neroland.nerolandcore.plan.Plan;
import za.co.neroland.nerolandcore.plan.PlanBlocks;

/**
 * What the player's own Room Planner shows in the world: the marked box, or the room as a see-through picture. Worked out
 * here from the item and the blocks around, once a tick; the server sends nothing for it.
 */
public final class PlannerGhost {

    private static final float GAP = 0.03F;
    private static final int EDGE = 0xC022E8FF;
    private static final int EDGE_OPEN = 0xC0FFC75C;
    private static final int EDGE_BAD = 0xD0FF4030;
    private static final int BLOCKED = 0x90FF4030;
    /** How often a room that stays where it is looks at the blocks again, in ticks. */
    private static final int LOOK_AGAIN = 10;

    private static QuadMesh mesh = QuadMesh.EMPTY;
    private static BlockPos origin = BlockPos.ZERO;
    /** What the mesh was made from. */
    private static @Nullable Object shown;
    private static RoomBlocks.Now[] cells = new RoomBlocks.Now[0];
    private static long nextLook;
    private static @Nullable Level world;

    /** A marked box as it is drawn. */
    private record Box(BlockPos low, BlockPos high, int colour) {
    }

    /** A room as it is drawn. */
    private record Picture(HeldRoom room, Placement place) {
    }

    private PlannerGhost() {
    }

    static QuadMesh mesh() {
        return mesh;
    }

    static BlockPos origin() {
        return origin;
    }

    /** Once a client tick. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != world) {
            world = mc.level;
            clear();
            PlannerClient.get().reset();
        }
        Player player = mc.player;
        ItemStack stack = player == null ? ItemStack.EMPTY : held(player);
        if (world == null || player == null || stack.isEmpty() || player.isSpectator()) {
            clear();
            return;
        }
        BlockHitResult hit = mc.hitResult instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK ? block
                : null;
        if (PlannerContent.PLAN.get(stack) == null) {
            marks(world, PlannerContent.MARKS.get(stack), hit);
            return;
        }
        HeldRoom room = HeldRoom.of(stack);
        Placement place = room == null ? null : place(world, player, room, stack, hit);
        if (place == null || !RoomRules.near(place, player.getX(), player.getY(), player.getZ(), RoomRules.LOOKS)) {
            clear();
        } else {
            room(world, room, place);
        }
    }

    /** The planner in the player's hands, or nothing. */
    private static ItemStack held(Player player) {
        if (player.getMainHandItem().getItem() instanceof RoomPlannerItem) {
            return player.getMainHandItem();
        }
        return player.getOffhandItem().getItem() instanceof RoomPlannerItem ? player.getOffhandItem() : ItemStack.EMPTY;
    }

    private static @Nullable Placement place(Level level, Player player, HeldRoom room, ItemStack stack,
            @Nullable BlockHitResult hit) {
        RoomSpot spot = PlannerContent.SPOT.getOrDefault(stack, RoomSpot.FOLLOWS);
        Placement fixed = RoomBlocks.fixed(spot, room.plan(), level);
        if (fixed != null || hit == null) {
            return fixed;
        }
        return RoomBlocks.follow(level, room.plan(), hit.getBlockPos(), hit.getDirection(), player.getDirection(),
                spot.origin().isPresent() ? 0 : spot.turns());
    }

    private static void clear() {
        mesh = QuadMesh.EMPTY;
        shown = null;
    }

    // --- the marks -----------------------------------------------------------------------------------

    private static void marks(Level level, @Nullable RoomMarks marks, @Nullable BlockHitResult hit) {
        if (marks == null || !marks.dimension().equals(RoomBlocks.here(level))) {
            clear();
            return;
        }
        BlockPos first = marks.first();
        Optional<BlockPos> second = marks.second();
        BlockPos other = second.orElse(hit == null ? first : hit.getBlockPos());
        BlockPos low = new BlockPos(Math.min(first.getX(), other.getX()), Math.min(first.getY(), other.getY()),
                Math.min(first.getZ(), other.getZ()));
        BlockPos high = new BlockPos(Math.max(first.getX(), other.getX()), Math.max(first.getY(), other.getY()),
                Math.max(first.getZ(), other.getZ()));
        int x = high.getX() - low.getX() + 1;
        int y = high.getY() - low.getY() + 1;
        int z = high.getZ() - low.getZ() + 1;
        Box box = new Box(low, high,
                !PlannerConfig.limits().fits(x, y, z) ? EDGE_BAD : second.isPresent() ? EDGE : EDGE_OPEN);
        if (!box.equals(shown)) {
            shown = box;
            origin = low;
            mesh = QuadMesh.builder(12 * 6).edges(-GAP, -GAP, -GAP, x + GAP, y + GAP, z + GAP, 0.05F, box.colour()).build();
        }
    }

    // --- the room ------------------------------------------------------------------------------------

    private static void room(Level level, HeldRoom room, Placement place) {
        Picture picture = new Picture(room, place);
        boolean other = !picture.equals(shown);
        long now = level.getGameTime();
        if (!other && now < nextLook && nextLook - now <= LOOK_AGAIN) {
            return;
        }
        nextLook = now + (PlannerClient.get().building() ? 3 : LOOK_AGAIN);
        List<Plan.Cell> list = room.plan().cells();
        RoomBlocks.Now[] seen = new RoomBlocks.Now[list.size()];
        BlockState[] states = new BlockState[room.states().size()];
        for (int i = 0; i < states.length; i++) {
            BlockState state = room.states().get(i);
            states[i] = state == null ? null : PlanBlocks.turned(state, place.turns());
        }
        for (int i = 0; i < seen.length; i++) {
            seen[i] = RoomBlocks.look(level, RoomBlocks.at(place, list.get(i)), states[list.get(i).block()]);
        }
        if (other || !Arrays.equals(seen, cells)) {
            shown = picture;
            cells = seen;
            origin = new BlockPos(place.originX(), place.originY(), place.originZ());
            mesh = build(level, place, list, states, seen);
        }
    }

    private static QuadMesh build(Level level, Placement place, List<Plan.Cell> list, BlockState[] states,
            RoomBlocks.Now[] seen) {
        Set<BlockPos> free = new HashSet<>();
        for (int i = 0; i < seen.length; i++) {
            if (seen[i] == RoomBlocks.Now.FREE) {
                free.add(RoomBlocks.at(place, list.get(i)));
            }
        }
        QuadMesh.Builder out = QuadMesh.builder(seen.length * 6 + 12 * 6);
        for (int i = 0; i < seen.length; i++) {
            boolean blocked = seen[i] == RoomBlocks.Now.BLOCKED;
            if (!blocked && seen[i] != RoomBlocks.Now.FREE) {
                continue;
            }
            BlockPos at = RoomBlocks.at(place, list.get(i));
            float x = at.getX() - place.originX();
            float y = at.getY() - place.originY();
            float z = at.getZ() - place.originZ();
            // A red box goes just around what stands in the way, so that it can be seen.
            float gap = blocked ? -GAP : GAP;
            int faces = blocked ? QuadMesh.ALL_FACES : (free.contains(at.below()) ? 0 : QuadMesh.DOWN)
                    | (free.contains(at.above()) ? 0 : QuadMesh.UP) | (free.contains(at.north()) ? 0 : QuadMesh.NORTH)
                    | (free.contains(at.south()) ? 0 : QuadMesh.SOUTH) | (free.contains(at.west()) ? 0 : QuadMesh.WEST)
                    | (free.contains(at.east()) ? 0 : QuadMesh.EAST);
            out.box(x + gap, y + gap, z + gap, x + 1 - gap, y + 1 - gap, z + 1 - gap, faces, blocked ? BLOCKED
                    : 0x70000000 | RoomBlocks.colour(level, at, states[list.get(i).block()]) & 0xFFFFFF);
        }
        out.edges(0, 0, 0, place.width(), place.height(), place.depth(), 0.04F, EDGE);
        return out.build();
    }
}
