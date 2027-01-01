package za.co.neroland.nerodecor.planner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import net.minecraft.core.BlockPos;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.plan.Placement;
import za.co.neroland.nerolandcore.plan.Plan;
import za.co.neroland.nerolandcore.plan.PlanLimits;

class RoomRulesTest {

    private static Plan plan(int x, int z) {
        return new Plan.Builder().add(0, 0, 0, "minecraft:stone").add(x - 1, 0, z - 1, "minecraft:stone")
                .build(0, PlanLimits.ROOM).plan();
    }

    @Test
    void nearIsMeasuredToTheBoxOfTheRoom() {
        Placement at = Placement.at(plan(5, 3), 10, 0, 10, 0);
        assertTrue(RoomRules.near(at, 12, 0.5, 11, 0), "inside");
        assertTrue(RoomRules.near(at, 47, 0, 11, RoomRules.REACH));
        assertFalse(RoomRules.near(at, 47.1, 0, 11, RoomRules.REACH));
        assertFalse(RoomRules.near(at, 40, 0, 40, RoomRules.REACH));
        assertFalse(RoomRules.near(at, Double.NaN, 0, 11, RoomRules.REACH), "a broken position is not near");
    }

    @Test
    void furnitureIsWhatStandsInARoom() {
        assertTrue(RoomRules.furniture(true, true, true, false, true), "the furniture tag wins");
        assertFalse(RoomRules.furniture(false, true, false, true, false), "the shell tag comes next");
        assertFalse(RoomRules.furniture(false, false, true, false, false), "a door is part of the room");
        assertTrue(RoomRules.furniture(false, false, false, true, true), "a barrel");
        assertTrue(RoomRules.furniture(false, false, false, false, false), "a flower pot");
        assertFalse(RoomRules.furniture(false, false, false, false, true), "a wall");
    }

    @Test
    void theBuilderKeepsItsSpeed() {
        for (int speed : new int[] {1, 10, 20, 40}) {
            double credit = 0;
            int laid = 0;
            for (int tick = 0; tick < 200; tick++) {
                credit = RoomRules.credit(credit, speed);
                while (credit >= 1) {
                    credit--;
                    laid++;
                }
            }
            assertEquals(speed * 10, laid, 1, "blocks in ten seconds at " + speed);
        }
        double idle = 0;
        for (int tick = 0; tick < 1000; tick++) {
            idle = RoomRules.credit(idle, 40);
        }
        assertTrue(idle <= 4, "waiting saves up no more than a moment");
    }

    @Test
    void turningFourTimesEndsWhereItBegan() {
        for (Plan plan : new Plan[] {plan(5, 3), plan(5, 4), plan(1, 1), plan(2, 9)}) {
            Placement start = Placement.at(plan, -7, 64, 12, 0);
            Placement now = start;
            for (int i = 1; i <= 4; i++) {
                now = RoomRules.turned(plan, now);
                assertEquals(i & 3, now.turns());
                assertEquals(64, now.originY());
                assertTrue(Math.abs(now.originX() - start.originX()) <= 5, "it stays where it is");
            }
            assertEquals(start, now);
        }
    }

    @Test
    void onlyOurKindOfKeyIsTranslated() {
        assertTrue(RoomRules.isNameKey("room.nerodecor.galley"));
        assertFalse(RoomRules.isNameKey("My room"));
        assertFalse(RoomRules.isNameKey("key.attack"));
        assertFalse(RoomRules.isNameKey("room."));
    }

    @Test
    void aThirdClickStartsAgain() {
        BlockPos a = new BlockPos(1, 2, 3);
        BlockPos b = new BlockPos(4, 5, 6);
        RoomMarks one = RoomMarks.click(null, "overworld", a);
        assertEquals(new RoomMarks("overworld", a, Optional.empty()), one);
        RoomMarks two = RoomMarks.click(one, "overworld", b);
        assertEquals(new RoomMarks("overworld", a, Optional.of(b)), two);
        assertEquals(new RoomMarks("overworld", b, Optional.empty()), RoomMarks.click(two, "overworld", b));
        assertEquals(new RoomMarks("nether", b, Optional.empty()), RoomMarks.click(one, "nether", b), "another world");
    }

    @Test
    void aBuildGoesRoundUntilNothingChanges() {
        BuildPass pass = new BuildPass();
        pass.found(BuildPass.Found.LAID);
        pass.found(BuildPass.Found.NO_HOLD);
        assertEquals(BuildPass.Next.AGAIN, pass.end(), "what had no hold may have one now");
        pass.again();
        pass.found(BuildPass.Found.STANDS);
        pass.found(BuildPass.Found.LAID);
        assertEquals(BuildPass.Next.AGAIN, pass.end());
        pass.again();
        pass.found(BuildPass.Found.STANDS);
        pass.found(BuildPass.Found.LEFT_OUT);
        assertEquals(BuildPass.Next.DONE, pass.end());
        assertNull(pass.reason());
        assertEquals(2, pass.laid());
    }

    @Test
    void itTellsWhatThePlayerCanDoMostAbout() {
        BuildPass pass = new BuildPass();
        pass.found(BuildPass.Found.NO_HOLD);
        pass.found(BuildPass.Found.BLOCKED);
        pass.found(BuildPass.Found.SHORT);
        pass.found(BuildPass.Found.SHORT);
        assertEquals(BuildPass.Next.STOP, pass.end());
        assertEquals(BuildPass.Found.SHORT, pass.reason());
        assertEquals(2, pass.count(BuildPass.Found.SHORT));
    }

    @Test
    void aBlockThatKeepsFallingOffEndsTheBuild() {
        BuildPass pass = new BuildPass();
        int passes = 0;
        BuildPass.Next next;
        do {
            pass.again();
            pass.found(BuildPass.Found.LAID);
            next = pass.end();
            passes++;
        } while (next == BuildPass.Next.AGAIN);
        assertEquals(BuildPass.MOST, passes);
        assertEquals(BuildPass.Next.STOP, next);
        assertEquals(BuildPass.Found.NO_HOLD, pass.reason());
    }
}
