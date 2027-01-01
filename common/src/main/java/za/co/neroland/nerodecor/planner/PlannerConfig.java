package za.co.neroland.nerodecor.planner;

import za.co.neroland.nerodecor.config.NeroDecorConfig;
import za.co.neroland.nerolandcore.config.ConfigValue;
import za.co.neroland.nerolandcore.plan.PlanLimits;

/** The {@code planner.*} keys of NeroDecor's settings. The server decides them all. */
public final class PlannerConfig {

    public static final ConfigValue<Boolean> ENABLED = NeroDecorConfig.SCHEMA.bool(
            "planner.enabled", true, true,
            "Let players save and build rooms with the Room Planner.");
    public static final ConfigValue<Integer> MAX_SIDE = NeroDecorConfig.SCHEMA.intRange(
            "planner.maxRoomSide", PlanLimits.ROOM.width(), 4, PlanLimits.ROOM.width(), true,
            "Longest side of a room, in blocks. A room is at most 16 blocks high and has at most 1024 blocks.");
    public static final ConfigValue<Integer> SPEED = NeroDecorConfig.SCHEMA.intRange(
            "planner.blocksPerSecond", 10, 1, 40, true,
            "Blocks a Room Planner sets in one second.");

    private PlannerConfig() {
    }

    /** Loads the class, so its keys join the schema before it is registered. */
    public static void bootstrap() {
    }

    public static PlanLimits limits() {
        return new PlanLimits(MAX_SIDE.get(), PlanLimits.ROOM.height(), PlanLimits.ROOM.blocks());
    }
}
