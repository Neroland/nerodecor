package za.co.neroland.nerodecor.planner;

import java.util.EnumMap;
import java.util.Map;

/**
 * Counts what a builder found on its way through a room and says how to go on. A room is gone through again as long as
 * something was laid, because a torch may have waited for its wall. Pure.
 */
public final class BuildPass {

    /** What was found, or done, at one place of the room. */
    public enum Found {
        STANDS, LAID,
        /** A block of a mod that isn't installed, or one no plan may set: left out. */
        LEFT_OUT,
        /** The player doesn't carry what it takes. */
        SHORT,
        /** Somebody stands there. */
        OCCUPIED, BLOCKED, PROTECTED,
        /** It would not hold there. */
        NO_HOLD, NOT_LOADED;

        boolean open() {
            return ordinal() >= SHORT.ordinal();
        }
    }

    /** How to go on at the end of the room. */
    public enum Next {
        AGAIN, DONE, STOP
    }

    /** A room of 16 layers never needs as many; this ends a block that keeps falling off. */
    public static final int MOST = 64;

    private final Map<Found, Integer> counts = new EnumMap<>(Found.class);
    private int passes;
    private int total;

    public void found(Found what) {
        counts.merge(what, 1, Integer::sum);
        if (what == Found.LAID) {
            total++;
        }
    }

    public int count(Found what) {
        return counts.getOrDefault(what, 0);
    }

    /** Blocks laid in all passes. */
    public int laid() {
        return total;
    }

    /** The end of the room was reached. {@link #reason()} tells why it stops, until the next pass begins. */
    public Next end() {
        passes++;
        if (count(Found.LAID) > 0 && passes < MOST) {
            return Next.AGAIN;
        }
        return reason() == null ? Next.DONE : Next.STOP;
    }

    /** What keeps the room from being whole: the thing the player can do most about. Null when nothing does. */
    public Found reason() {
        for (Found what : Found.values()) {
            if (what.open() && count(what) > 0) {
                return what;
            }
        }
        return count(Found.LAID) > 0 && passes >= MOST ? Found.NO_HOLD : null;
    }

    public void again() {
        counts.clear();
    }
}
