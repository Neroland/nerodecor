package za.co.neroland.nerodecor.content.block.furniture;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.StairsShape;

/**
 * The sums behind furniture that joins up, without a world, so a plain unit test can check them: corner shapes of
 * counters and sofas, table legs, and how far a joined curtain reaches.
 */
public final class FurnitureRules {

    /** The most curtain pieces that open and close together. */
    public static final int CURTAIN_CAP = 256;

    /** A cell of a curtain's own plane. */
    public record Cell(int along, int up) {
    }

    /** Whether a cell of the plane belongs to the curtain. */
    @FunctionalInterface
    public interface Plane {
        boolean has(int along, int up);
    }

    private FurnitureRules() {
    }

    /**
     * The corner shape of a piece whose back is on {@code back}, by the rule of vanilla stairs (the back is their tall
     * side).
     *
     * @param backs the back direction of the same kind of piece on a side, or null when there is none
     */
    public static StairsShape corner(Direction back, Function<Direction, Direction> backs) {
        Direction behind = backs.apply(back);
        if (behind != null && behind.getAxis() != back.getAxis() && backs.apply(behind.getOpposite()) != back) {
            return behind == back.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
        }
        Direction front = backs.apply(back.getOpposite());
        if (front != null && front.getAxis() != back.getAxis() && backs.apply(front) != back) {
            return front == back.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
        }
        return StairsShape.STRAIGHT;
    }

    /** The same corner seen in a mirror. */
    public static StairsShape mirrored(StairsShape shape) {
        return switch (shape) {
            case INNER_LEFT -> StairsShape.INNER_RIGHT;
            case INNER_RIGHT -> StairsShape.INNER_LEFT;
            case OUTER_LEFT -> StairsShape.OUTER_RIGHT;
            case OUTER_RIGHT -> StairsShape.OUTER_LEFT;
            case STRAIGHT -> StairsShape.STRAIGHT;
        };
    }

    /** A table keeps the leg of a corner only when it is joined on neither side there. */
    public static boolean leg(boolean joinedOneSide, boolean joinedOtherSide) {
        return !joinedOneSide && !joinedOtherSide;
    }

    /** A sofa runs on into a neighbour that faces the same way or stands round the corner, never into a back-to-back one. */
    public static boolean sofaJoins(Direction own, Direction neighbour) {
        return neighbour != own.getOpposite();
    }

    /** Every cell joined to (0, 0) in the curtain's plane, itself included, nearest first and at most {@code cap}. */
    public static List<Cell> flood(Plane plane, int cap) {
        List<Cell> out = new ArrayList<>();
        Set<Cell> seen = new HashSet<>();
        ArrayDeque<Cell> open = new ArrayDeque<>();
        Cell start = new Cell(0, 0);
        seen.add(start);
        open.add(start);
        while (!open.isEmpty() && out.size() < cap) {
            Cell cell = open.poll();
            if (!plane.has(cell.along(), cell.up())) {
                continue;
            }
            out.add(cell);
            for (Cell next : List.of(new Cell(cell.along() + 1, cell.up()), new Cell(cell.along() - 1, cell.up()),
                    new Cell(cell.along(), cell.up() + 1), new Cell(cell.along(), cell.up() - 1))) {
                if (seen.add(next)) {
                    open.add(next);
                }
            }
        }
        return out;
    }
}
