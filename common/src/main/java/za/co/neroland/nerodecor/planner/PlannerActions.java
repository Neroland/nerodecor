package za.co.neroland.nerodecor.planner;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerodecor.chroma.net.ChromaNet;
import za.co.neroland.nerodecor.chroma.server.TokenBucket;
import za.co.neroland.nerolandcore.plan.Placement;
import za.co.neroland.nerolandcore.plan.Plan;
import za.co.neroland.nerolandcore.plan.PlanBlocks;
import za.co.neroland.nerolandcore.plan.PlanCode;
import za.co.neroland.nerolandcore.plan.PlanLimits;
import za.co.neroland.nerolandcore.plan.PlanResult;
import za.co.neroland.nerolandcore.protection.ClaimChecks;

/** What the Room Planner's screen asks the server for. Everything is checked here again; the client decides nothing. */
public final class PlannerActions {

    /** Requests a player may make in a second; reading a share code counts for several. */
    private static final int REQUESTS = 20;
    private static final int CODE_COST = 10;
    private static final long SECOND = 1_000_000_000L;

    /** Gone with the player's entity, so there is nothing to clean up. */
    private static final Map<ServerPlayer, TokenBucket> BUCKETS = new WeakHashMap<>();

    private PlannerActions() {
    }

    public static void handle(PlannerPayloads.Action action, ServerPlayer player) {
        int cost = action.kind() == PlannerPayloads.Kind.PASTE || action.kind() == PlannerPayloads.Kind.SAVE
                ? CODE_COST : 1;
        long now = System.nanoTime();
        if (!BUCKETS.computeIfAbsent(player, who -> new TokenBucket(REQUESTS, SECOND, now)).tryTake(cost, now)) {
            return;
        }
        ItemStack stack = player.getItemInHand(action.offHand() ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!(stack.getItem() instanceof RoomPlannerItem) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (!PlannerConfig.ENABLED.get()) {
            answer(player, false, "message.nerodecor.room_planner.off");
            return;
        }
        switch (action.kind()) {
            case LIST -> list(player);
            case SAVE -> save(player, stack, action.text(), action.number() == 1);
            case PICK -> pick(player, stack, action.text());
            case PASTE -> paste(player, stack, action.text());
            case TURN -> turn(player, stack);
            case NUDGE -> nudge(player, stack, action.number());
            case BUILD -> PlannerBuilder.start(player, stack);
            case STOP -> PlannerBuilder.stop(player);
            case CLEAR -> {
                PlannerBuilder.stop(player);
                RoomPlannerItem.forget(stack);
                answer(player, true, "message.nerodecor.room_planner.forgotten");
            }
        }
    }

    private static void list(ServerPlayer player) {
        List<PlannerPayloads.Entry> rooms = new ArrayList<>();
        PlanLimits limits = PlannerConfig.limits();
        for (ReadyRooms.ReadyRoom room : ReadyRooms.all(server(player))) {
            Plan plan = room.plan();
            if (limits.fits(plan.sizeX(), plan.sizeY(), plan.sizeZ())) {
                rooms.add(new PlannerPayloads.Entry(room.id().toString(), plan.name(), plan.sizeX(), plan.sizeY(),
                        plan.sizeZ(), plan.cells().size()));
            }
        }
        send(player, new PlannerPayloads.Rooms(rooms));
    }

    /** Saves the marked place onto the planner. Returns whether it holds a room now. */
    public static boolean save(ServerPlayer player, ItemStack stack, String name, boolean furnitureOnly) {
        ServerLevel level = (ServerLevel) player.level();
        RoomMarks marks = PlannerContent.MARKS.get(stack);
        if (marks == null || marks.second().isEmpty() || !marks.dimension().equals(RoomBlocks.here(level))) {
            answer(player, false, "message.nerodecor.room_planner.no_marks");
            return false;
        }
        BlockPos first = marks.first();
        BlockPos second = marks.second().get();
        if (!mayCopy(player, level, first) || !mayCopy(player, level, second)) {
            answer(player, false, "message.nerodecor.room_planner.protected");
            return false;
        }
        PlanResult seen = PlanBlocks.capture(level, first, second, player.getDirection().getOpposite().get2DDataValue(),
                PlannerConfig.limits(),
                state -> RoomBlocks.allowed(state) && (!furnitureOnly || RoomBlocks.isFurniture(state)));
        if (!write(player, stack, seen, Plan.cleanName(name), false)) {
            return false;
        }
        int blocks = seen.plan().cells().size();
        if (!furnitureOnly && seen.leftOut() > 0) {
            answer(player, true, "message.nerodecor.room_planner.saved_without", String.valueOf(blocks),
                    String.valueOf(seen.leftOut()));
        } else {
            answer(player, true, "message.nerodecor.room_planner.saved", String.valueOf(blocks));
        }
        return true;
    }

    static boolean mayCopy(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return level.mayInteract(player, pos) && ClaimChecks.mayInteract(player, level, pos);
    }

    /** Puts a ready-made room on the planner. Returns whether it holds it now. */
    public static boolean pick(ServerPlayer player, ItemStack stack, String id) {
        ReadyRooms.ReadyRoom room = ReadyRooms.get(server(player), id);
        if (room == null) {
            answer(player, false, "message.nerodecor.room_planner.gone");
            return false;
        }
        Plan plan = room.plan();
        if (!PlannerConfig.limits().fits(plan.sizeX(), plan.sizeY(), plan.sizeZ())) {
            answer(player, false, "message.nerodecor.room_planner.too_large", String.valueOf(PlannerConfig.MAX_SIDE.get()));
            return false;
        }
        if (!write(player, stack, PlanResult.of(plan, 0), plan.name(), true)) {
            return false;
        }
        answer(player, true, "message.nerodecor.room_planner.ready");
        return true;
    }

    /** Puts the room in a share code on the planner. Returns whether it holds it now. */
    public static boolean paste(ServerPlayer player, ItemStack stack, String code) {
        PlanResult read = code.length() > PlanCode.LONGEST_TEXT ? PlanResult.none(
                za.co.neroland.nerolandcore.plan.PlanProblem.TOO_LARGE)
                : PlanCode.decode(code.strip(), PlannerConfig.limits());
        if (!write(player, stack, read, read.plan() == null ? "" : read.plan().name(), false)) {
            return false;
        }
        answer(player, true, "message.nerodecor.room_planner.ready");
        return true;
    }

    private static boolean write(ServerPlayer player, ItemStack stack, PlanResult made, String name, boolean readyMade) {
        if (made.plan() == null) {
            answer(player, false, made.problem() == null ? "plan.nerolandcore.problem.empty" : made.problem().langKey());
            return false;
        }
        // What other mods noted on a shared plan isn't ours to keep.
        RoomPlan data = HeldRoom.pack(made.plan().withName(name).withExtra(Map.of()), readyMade);
        if (data == null) {
            answer(player, false, "plan.nerolandcore.problem.too_many_kinds");
            return false;
        }
        PlannerBuilder.stop(player);
        PlannerContent.PLAN.set(stack, data);
        PlannerContent.MARKS.remove(stack);
        PlannerContent.SPOT.remove(stack);
        return true;
    }

    private static void turn(ServerPlayer player, ItemStack stack) {
        HeldRoom room = HeldRoom.of(stack);
        if (room == null) {
            return;
        }
        PlannerBuilder.stop(player);
        RoomSpot spot = PlannerContent.SPOT.getOrDefault(stack, RoomSpot.FOLLOWS);
        Placement place = RoomBlocks.fixed(spot, room.plan(), player.level());
        PlannerContent.SPOT.set(stack, place == null ? new RoomSpot("", Optional.empty(), spot.turns() + 1)
                : spot(player, RoomRules.turned(room.plan(), place)));
    }

    private static void nudge(ServerPlayer player, ItemStack stack, int direction) {
        HeldRoom room = HeldRoom.of(stack);
        Placement place = room == null ? null
                : RoomBlocks.fixed(PlannerContent.SPOT.get(stack), room.plan(), player.level());
        if (place == null || direction < 0 || direction > 5) {
            answer(player, false, "message.nerodecor.room_planner.not_set_down");
            return;
        }
        Direction way = Direction.from3DDataValue(direction);
        Placement moved = place.moved(way.getStepX(), way.getStepY(), way.getStepZ());
        if (!RoomRules.near(moved, player.getX(), player.getY(), player.getZ(), RoomRules.REACH)) {
            answer(player, false, "message.nerodecor.room_planner.too_far", String.valueOf(RoomRules.REACH));
            return;
        }
        PlannerBuilder.stop(player);
        PlannerContent.SPOT.set(stack, spot(player, moved));
    }

    static RoomSpot spot(ServerPlayer player, Placement place) {
        return new RoomSpot(RoomBlocks.here(player.level()),
                Optional.of(new BlockPos(place.originX(), place.originY(), place.originZ())), place.turns());
    }

    private static net.minecraft.server.MinecraftServer server(ServerPlayer player) {
        return ((ServerLevel) player.level()).getServer();
    }

    private static void answer(ServerPlayer player, boolean good, String key, String... words) {
        send(player, new PlannerPayloads.Said(good, key, List.of(words)));
    }

    private static void send(ServerPlayer player,
            @Nullable CustomPacketPayload packet) {
        if (player.connection != null && packet != null) {
            ChromaNet.sendToPlayer(player, packet);
        }
    }
}
