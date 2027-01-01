package za.co.neroland.nerodecor.planner;

import java.util.regex.Pattern;

import za.co.neroland.nerolandcore.plan.Placement;
import za.co.neroland.nerolandcore.plan.Plan;

/** The Room Planner's rules as plain sums and decisions, without a world. */
public final class RoomRules {

    /** How far a player may be from the room's box while it is built, in blocks. */
    public static final int REACH = 32;
    /** Cells one builder looks at in a tick. */
    public static final int LOOKS = 64;

    private static final Pattern KEY = Pattern.compile("room\\.[a-z0-9_.-]+");

    private RoomRules() {
    }

    /** Whether ({@code x}, {@code y}, {@code z}) is within {@code reach} blocks of the room's box. */
    public static boolean near(Placement at, double x, double y, double z, double reach) {
        double dx = outside(x, at.originX(), at.originX() + at.width());
        double dy = outside(y, at.originY(), at.originY() + at.height());
        double dz = outside(z, at.originZ(), at.originZ() + at.depth());
        return dx * dx + dy * dy + dz * dz <= reach * reach;
    }

    private static double outside(double value, double low, double high) {
        return value < low ? low - value : Math.max(0, value - high);
    }

    /**
     * Whether "Furniture only" keeps a block. What the pack calls furniture always stays and what it calls a part of the
     * shell always goes, as do doors, glass and panes; after that a block with something inside stays and a full cube goes.
     */
    public static boolean furniture(boolean taggedFurniture, boolean taggedShell, boolean opening, boolean hasContents,
            boolean fullCube) {
        if (taggedFurniture) {
            return true;
        }
        if (taggedShell || opening) {
            return false;
        }
        return hasContents || !fullCube;
    }

    /** The blocks a builder may lay now: a little more each tick, and never saved up for more than a moment. */
    public static double credit(double had, int blocksPerSecond) {
        double each = blocksPerSecond / 20.0;
        return Math.min(had + each, Math.max(1.0, each) + each);
    }

    /** The same room a quarter turn further, about its own middle. */
    public static Placement turned(Plan plan, Placement at) {
        Placement next = Placement.at(plan, 0, at.originY(), 0, at.turns() + 1);
        boolean back = (at.turns() & 1) == 1;
        return next.moved(at.originX() + half(at.width() - next.width(), back), 0,
                at.originZ() + half(at.depth() - next.depth(), back));
    }

    /** Rounded the other way on the way back, so a room that is turned round and round stays in its place. */
    private static int half(int difference, boolean back) {
        return back ? -Math.floorDiv(-difference, 2) : Math.floorDiv(difference, 2);
    }

    /** Whether a room's name is a translation key (a ready-made room's) and not a text somebody typed. */
    public static boolean isNameKey(String name) {
        return KEY.matcher(name).matches();
    }
}
