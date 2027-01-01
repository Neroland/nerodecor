package za.co.neroland.nerodecor.planner;

import net.minecraft.network.chat.Component;

import za.co.neroland.nerolandcore.plan.Plan;

/** A room's name for the player. */
public final class RoomNames {

    private RoomNames() {
    }

    public static Component show(String name) {
        if (name.isEmpty()) {
            return Component.translatable("gui.nerodecor.room_planner.unnamed");
        }
        return RoomRules.isNameKey(name) ? Component.translatable(name) : Component.literal(name);
    }

    public static Component show(Plan plan) {
        return show(plan.name());
    }
}
