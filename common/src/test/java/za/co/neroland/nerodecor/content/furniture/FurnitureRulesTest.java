package za.co.neroland.nerodecor.content.furniture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.StairsShape;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerodecor.content.block.furniture.FurnitureRules;
import za.co.neroland.nerodecor.content.block.furniture.FurnitureRules.Cell;

class FurnitureRulesTest {

    /** The shape of a piece that faces north (its back is south) among neighbours, given by side and back. */
    private static StairsShape shape(Map<Direction, Direction> backs) {
        return FurnitureRules.corner(Direction.SOUTH, backs::get);
    }

    @Test
    void aloneOrInARowIsStraight() {
        assertEquals(StairsShape.STRAIGHT, shape(Map.of()));
        assertEquals(StairsShape.STRAIGHT,
                shape(Map.of(Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.SOUTH)));
        assertEquals(StairsShape.STRAIGHT, shape(Map.of(Direction.NORTH, Direction.NORTH)));
    }

    @Test
    void inFrontMakesAnInnerCorner() {
        // Left of a north-facing piece is east: a run along the east wall gives the inner left corner.
        assertEquals(StairsShape.INNER_LEFT, shape(Map.of(Direction.NORTH, Direction.EAST)));
        assertEquals(StairsShape.INNER_RIGHT, shape(Map.of(Direction.NORTH, Direction.WEST)));
    }

    @Test
    void behindMakesAnOuterCorner() {
        assertEquals(StairsShape.OUTER_LEFT, shape(Map.of(Direction.SOUTH, Direction.EAST)));
        assertEquals(StairsShape.OUTER_RIGHT, shape(Map.of(Direction.SOUTH, Direction.WEST)));
    }

    @Test
    void aRunThatGoesOnDoesNotTurn() {
        // The row goes on to the side the corner would close, so it stays straight, as stairs do.
        assertEquals(StairsShape.STRAIGHT,
                shape(Map.of(Direction.NORTH, Direction.EAST, Direction.EAST, Direction.SOUTH)));
    }

    @Test
    void mirrorSwapsSides() {
        for (StairsShape s : StairsShape.values()) {
            assertEquals(s, FurnitureRules.mirrored(FurnitureRules.mirrored(s)));
            assertEquals(s == StairsShape.STRAIGHT, FurnitureRules.mirrored(s) == s);
        }
    }

    @Test
    void tableKeepsALegOnlyAtFreeCorners() {
        assertTrue(FurnitureRules.leg(false, false));
        assertFalse(FurnitureRules.leg(true, false));
        assertFalse(FurnitureRules.leg(false, true));
        assertFalse(FurnitureRules.leg(true, true));
    }

    @Test
    void sofaJoinsAllButBackToBack() {
        assertTrue(FurnitureRules.sofaJoins(Direction.NORTH, Direction.NORTH));
        assertTrue(FurnitureRules.sofaJoins(Direction.NORTH, Direction.EAST));
        assertFalse(FurnitureRules.sofaJoins(Direction.NORTH, Direction.SOUTH));
    }

    @Test
    void curtainTakesWhatHangsTogether() {
        // Three wide and two high, with a second curtain one gap further on.
        Set<Cell> hung = new HashSet<>();
        for (int a = -1; a <= 1; a++) {
            hung.add(new Cell(a, 0));
            hung.add(new Cell(a, 1));
        }
        hung.add(new Cell(3, 0));
        List<Cell> found = FurnitureRules.flood((a, u) -> hung.contains(new Cell(a, u)), FurnitureRules.CURTAIN_CAP);
        assertEquals(6, found.size());
        assertEquals(new Cell(0, 0), found.get(0));
        assertFalse(found.contains(new Cell(3, 0)));
    }

    @Test
    void curtainStopsAtItsCap() {
        List<Cell> found = FurnitureRules.flood((a, u) -> true, FurnitureRules.CURTAIN_CAP);
        assertEquals(FurnitureRules.CURTAIN_CAP, found.size());
        assertEquals(found.size(), new HashSet<>(found).size());
        assertTrue(FurnitureRules.flood((a, u) -> false, 10).isEmpty());
    }
}
