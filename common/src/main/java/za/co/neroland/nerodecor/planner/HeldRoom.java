package za.co.neroland.nerodecor.planner;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.plan.Plan;
import za.co.neroland.nerolandcore.plan.PlanBlocks;
import za.co.neroland.nerolandcore.plan.PlanLimits;

/**
 * The room on a Room Planner, read and ready to use. The last few are kept, because the same one is asked for every tick.
 *
 * @param states the plan's blocks; null for one that isn't installed or that the planner never sets
 */
public record HeldRoom(RoomPlan source, Plan plan, List<@Nullable BlockState> states) {

    private static final int KEPT = 8;
    private static final Map<RoomPlan, HeldRoom> READ = new LinkedHashMap<>(16, 0.75F, true) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<RoomPlan, HeldRoom> eldest) {
            return size() > KEPT;
        }
    };

    /** The room on {@code stack}; null for an empty planner or a room that can't be read. */
    public static @Nullable HeldRoom of(ItemStack stack) {
        RoomPlan data = stack.getItem() instanceof RoomPlannerItem ? PlannerContent.PLAN.get(stack) : null;
        return data == null ? null : of(data);
    }

    public static @Nullable HeldRoom of(RoomPlan data) {
        synchronized (READ) {
            HeldRoom had = READ.get(data);
            if (had == null) {
                Plan plan = za.co.neroland.nerolandcore.plan.PlanCode.unpack(data.data(), PlanLimits.ROOM).plan();
                if (plan == null) {
                    return null;
                }
                had = new HeldRoom(data, plan, statesOf(plan));
                READ.put(data, had);
            }
            return had;
        }
    }

    /** Forgets what was read: tags decide which blocks are allowed, and they may have changed. */
    public static void clear() {
        synchronized (READ) {
            READ.clear();
        }
    }

    /** {@link PlanBlocks#states} without the blocks the planner never sets. */
    public static List<@Nullable BlockState> statesOf(Plan plan) {
        List<@Nullable BlockState> states = new ArrayList<>(PlanBlocks.states(plan));
        states.replaceAll(state -> state != null && RoomBlocks.allowed(state) ? state : null);
        return states;
    }

    /** What a plan is on the item, or null if it is too much for one. */
    public static @Nullable RoomPlan pack(Plan plan, boolean readyMade) {
        byte[] data = za.co.neroland.nerolandcore.plan.PlanCode.pack(plan);
        return data.length > RoomPlan.MAX_BYTES ? null : new RoomPlan(data, readyMade);
    }

    /** How many places of the room are left out, because their block isn't here. */
    public int leftOut() {
        int count = 0;
        for (Plan.Cell cell : plan.cells()) {
            if (states.get(cell.block()) == null) {
                count++;
            }
        }
        return count;
    }
}
