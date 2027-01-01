package za.co.neroland.nerodecor.planner;

import net.minecraft.world.item.Item;

//? if >=1.20.5 {
import net.minecraft.core.component.DataComponentType;
//?}

import za.co.neroland.nerodecor.NeroDecorCommon;
import za.co.neroland.nerodecor.registry.ModDataComponents;
import za.co.neroland.nerodecor.registry.ModItems;
import za.co.neroland.nerodecor.registry.RegistrationProvider.RegistryEntry;
import za.co.neroland.nerolandcore.plan.PlanProperties;

/** The Room Planner's item and what is kept on it. */
public final class PlannerContent {

    //? if >=1.20.5 {
    public static final ModDataComponents.StackData<RoomPlan> PLAN = new ModDataComponents.StackData<>(
            ModDataComponents.COMPONENTS.register("room_plan", key -> DataComponentType.<RoomPlan>builder()
                    .persistent(RoomPlan.CODEC).networkSynchronized(RoomPlan.STREAM_CODEC).build()));
    public static final ModDataComponents.StackData<RoomMarks> MARKS = new ModDataComponents.StackData<>(
            ModDataComponents.COMPONENTS.register("room_marks", key -> DataComponentType.<RoomMarks>builder()
                    .persistent(RoomMarks.CODEC).networkSynchronized(RoomMarks.STREAM_CODEC).build()));
    public static final ModDataComponents.StackData<RoomSpot> SPOT = new ModDataComponents.StackData<>(
            ModDataComponents.COMPONENTS.register("room_spot", key -> DataComponentType.<RoomSpot>builder()
                    .persistent(RoomSpot.CODEC).networkSynchronized(RoomSpot.STREAM_CODEC).build()));
    //?} else {
    /*public static final ModDataComponents.StackData<RoomPlan> PLAN =
            new ModDataComponents.StackData<>("nerodecor:room_plan", RoomPlan.CODEC);
    public static final ModDataComponents.StackData<RoomMarks> MARKS =
            new ModDataComponents.StackData<>("nerodecor:room_marks", RoomMarks.CODEC);
    public static final ModDataComponents.StackData<RoomSpot> SPOT =
            new ModDataComponents.StackData<>("nerodecor:room_spot", RoomSpot.CODEC);
    *///?}

    /** Looks a player changes for free with an empty hand or the paint gun; a plan keeps them and never charges for them. */
    private static final String[] LOOKS = {"color", "look", "symbol", "world", "glyph", "number", "plant", "vertical",
        "direction", "opaque"};

    public static RegistryEntry<Item> ROOM_PLANNER;

    private PlannerContent() {
    }

    public static void initItems() {
        ROOM_PLANNER = ModItems.ITEMS.register("room_planner",
                key -> new RoomPlannerItem(new Item.Properties().setId(key).stacksTo(1)));
    }

    /** Tells Core which properties of our blocks are looks. */
    public static void init() {
        PlanProperties.keep(NeroDecorCommon.MOD_ID, LOOKS);
    }
}
