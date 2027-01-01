package za.co.neroland.nerodecor.planner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import za.co.neroland.nerolandcore.plan.Plan;
import za.co.neroland.nerolandcore.plan.PlanCode;
import za.co.neroland.nerolandcore.plan.PlanLimits;

class RoomFileTest {

    /** The shipped rooms in the order of the list. */
    private static final List<String> SHIPPED = List.of("galley", "mess_room", "bedroom", "lounge", "crew_cabin",
            "captains_cabin", "lab", "washroom");
    private static final String GOOD = """
            {"order": 5, "name": "Den", "front": "west", "key": {"A": "minecraft:stone", "B": "minecraft:chest[facing=north]"},
             "layers": [["AAA", "AAA"], ["A B", "   "]]}""";

    private static RoomFile.Room parse(String json) throws RoomFile.BadRoomException {
        return RoomFile.parse(JsonParser.parseString(json), PlanLimits.ROOM);
    }

    private static void refused(String json) {
        assertThrows(RoomFile.BadRoomException.class, () -> parse(json), json);
    }

    private static JsonElement read(String path) throws IOException {
        try (InputStream in = RoomFileTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path + " is missing");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    @Test
    void readsLayersFromTheBottomAndRowsFromTheNorth() throws RoomFile.BadRoomException {
        RoomFile.Room room = parse(GOOD);
        assertEquals(5, room.order());
        Plan plan = room.plan();
        assertEquals("Den", plan.name());
        assertEquals(1, plan.front());
        assertEquals(List.of(3, 2, 2), List.of(plan.sizeX(), plan.sizeY(), plan.sizeZ()));
        assertEquals(8, plan.cells().size());
        Plan.Cell chest = plan.cells().stream().filter(c -> plan.blocks().get(c.block()).contains("chest")).findFirst()
                .orElseThrow();
        assertEquals(List.of(2, 1, 0), List.of(chest.x(), chest.y(), chest.z()));
    }

    @Test
    void refusesWhatIsWrong() {
        refused("[]");
        refused("{}");
        refused(GOOD.replace("\"order\"", "\"ordre\""));
        refused(GOOD.replace("west", "up"));
        refused(GOOD.replace("\"Den\"", "\"\""));
        refused(GOOD.replace("Den", "D".repeat(33)));
        refused(GOOD.replace("\"A B\"", "\"A C\""));
        refused(GOOD.replace("\"A B\"", "\"A  B\""));
        refused(GOOD.replace("\"A B\"", "\"A  \""));
        refused(GOOD.replace("[\"A B\", \"   \"]", "[\"A B\"]"));
        refused(GOOD.replace("\"B\":", "\"BB\":"));
        refused(GOOD.replace("\"B\":", "\" \":"));
        refused(GOOD.replace("\"AAA\"", "7"));
        refused(GOOD.replaceAll("\\[\\[.*]]", "[]"));
    }

    @Test
    void refusesWhatIsTooLarge() {
        String row = "A".repeat(33);
        refused("{\"name\":\"x\",\"key\":{\"A\":\"minecraft:stone\"},\"layers\":[[\"" + row + "\"]]}");
        refused("{\"name\":\"x\",\"key\":{\"A\":\"minecraft:stone\"},\"layers\":["
                + "[\"A\"],".repeat(16) + "[\"A\"]]}");
    }

    @Test
    void everyShippedRoomIsReadAndNamed() throws Exception {
        JsonObject lang = read("/assets/nerodecor/lang/en_us.json").getAsJsonObject();
        int before = Integer.MIN_VALUE;
        for (String id : SHIPPED) {
            RoomFile.Room room = RoomFile.parse(read("/data/nerodecor/nerodecor/rooms/" + id + ".json"), PlanLimits.ROOM);
            assertTrue(room.order() > before, id + " is out of order");
            before = room.order();
            assertEquals("room.nerodecor." + id, room.plan().name());
            assertTrue(lang.has(room.plan().name()), room.plan().name() + " has no text");
            // A share code of it can be read again, and a player can paste it.
            String code = PlanCode.encode(room.plan());
            assertTrue(code.length() <= PlanCode.LONGEST_TEXT, id + " makes a code of " + code.length());
            assertEquals(room.plan(), PlanCode.decode(code, PlanLimits.ROOM).plan(), id);
        }
    }
}
