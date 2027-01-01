package za.co.neroland.nerodecor.planner;

import java.util.function.Consumer;

import net.minecraft.world.InteractionHand;

/** How the item opens its screen without naming a client class. Set by the client's start-up; does nothing on a server. */
public final class PlannerClientHook {

    private static volatile Consumer<InteractionHand> opener = hand -> { };

    private PlannerClientHook() {
    }

    public static void install(Consumer<InteractionHand> open) {
        opener = open;
    }

    static void open(InteractionHand hand) {
        opener.accept(hand);
    }
}
