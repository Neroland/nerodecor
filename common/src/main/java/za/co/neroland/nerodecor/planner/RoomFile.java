package za.co.neroland.nerodecor.planner;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import za.co.neroland.nerolandcore.plan.Plan;
import za.co.neroland.nerolandcore.plan.PlanLimits;
import za.co.neroland.nerolandcore.plan.PlanResult;

/**
 * Reads a ready-made room from its data file. Pure and strict: a file that isn't right in every part is refused with a
 * sentence that says what is wrong, so a mistake is found by its author and not by a player.
 *
 * <p>Layers go from the bottom up, rows from north to south and characters from west to east. A space is an empty place.
 */
public final class RoomFile {

    private static final Set<String> FIELDS = Set.of("order", "name", "front", "key", "layers");
    private static final List<String> FRONTS = List.of("south", "west", "north", "east");

    /** What is wrong with a room file. */
    public static final class BadRoomException extends Exception {

        private static final long serialVersionUID = 1L;

        BadRoomException(String message) {
            super(message);
        }
    }

    /** A room as its file gives it: its place in the list, its name (most often a translation key) and its plan. */
    public record Room(int order, String name, Plan plan) {
    }

    private RoomFile() {
    }

    public static Room parse(JsonElement json, PlanLimits limits) throws BadRoomException {
        if (json == null || !json.isJsonObject()) {
            throw new BadRoomException("the file is not a JSON object");
        }
        JsonObject file = json.getAsJsonObject();
        for (String field : file.keySet()) {
            if (!FIELDS.contains(field)) {
                throw new BadRoomException("unknown field \"" + field + "\"");
            }
        }
        int order = order(file.get("order"));
        String name = text(file.get("name"), "name");
        if (name.isEmpty() || !name.equals(Plan.cleanName(name))) {
            throw new BadRoomException("\"name\" must be 1 to " + Plan.MAX_NAME + " printable characters");
        }
        int front = FRONTS.indexOf(text(file.get("front"), "front"));
        if (front < 0) {
            throw new BadRoomException("\"front\" must be one of " + FRONTS);
        }
        Plan plan = plan(key(file.get("key")), file.get("layers"), front, limits);
        return new Room(order, name, plan.withName(name));
    }

    private static int order(JsonElement json) throws BadRoomException {
        if (json == null) {
            return 1000;
        }
        try {
            return json.getAsInt();
        } catch (RuntimeException notANumber) {
            throw new BadRoomException("\"order\" must be a whole number");
        }
    }

    private static String text(JsonElement json, String field) throws BadRoomException {
        if (json == null || !json.isJsonPrimitive() || !json.getAsJsonPrimitive().isString()) {
            throw new BadRoomException("\"" + field + "\" must be a text");
        }
        return json.getAsString();
    }

    private static JsonObject key(JsonElement json) throws BadRoomException {
        if (json == null || !json.isJsonObject() || json.getAsJsonObject().size() == 0) {
            throw new BadRoomException("\"key\" must name at least one block");
        }
        JsonObject key = json.getAsJsonObject();
        for (Map.Entry<String, JsonElement> entry : key.entrySet()) {
            String sign = entry.getKey();
            if (sign.length() != 1 || " ".equals(sign)) {
                throw new BadRoomException("key \"" + sign + "\" must be one character and not a space");
            }
            if (text(entry.getValue(), "key " + sign).isEmpty()) {
                throw new BadRoomException("key \"" + sign + "\" names no block");
            }
        }
        return key;
    }

    private static Plan plan(JsonObject key, JsonElement json, int front, PlanLimits limits) throws BadRoomException {
        JsonArray layers = array(json, "layers");
        if (layers.size() > limits.height()) {
            throw new BadRoomException("more than " + limits.height() + " layers");
        }
        Plan.Builder builder = new Plan.Builder();
        Set<String> used = new HashSet<>();
        int rows = -1;
        int columns = -1;
        for (int y = 0; y < layers.size(); y++) {
            JsonArray layer = array(layers.get(y), "layer " + y);
            if (layer.size() > limits.width() || rows >= 0 && layer.size() != rows) {
                throw new BadRoomException("layer " + y + " has " + layer.size() + " rows; every layer needs the same, at "
                        + "most " + limits.width());
            }
            rows = layer.size();
            for (int z = 0; z < rows; z++) {
                String row = text(layer.get(z), "layer " + y + " row " + z);
                if (row.isEmpty() || row.length() > limits.width() || columns >= 0 && row.length() != columns) {
                    throw new BadRoomException("layer " + y + " row " + z + " has " + row.length()
                            + " characters; every row needs the same, 1 to " + limits.width());
                }
                columns = row.length();
                for (int x = 0; x < columns; x++) {
                    String sign = String.valueOf(row.charAt(x));
                    if (" ".equals(sign)) {
                        continue;
                    }
                    if (!key.has(sign)) {
                        throw new BadRoomException("layer " + y + " row " + z + " uses \"" + sign
                                + "\", which is not in the key");
                    }
                    used.add(sign);
                    builder.add(x, y, z, key.get(sign).getAsString());
                }
            }
        }
        for (String sign : key.keySet()) {
            if (!used.contains(sign)) {
                throw new BadRoomException("key \"" + sign + "\" is never used");
            }
        }
        PlanResult made = builder.build(front, limits);
        if (made.plan() == null) {
            throw new BadRoomException("the room does not fit a plan (" + made.problem() + ")");
        }
        return made.plan();
    }

    private static JsonArray array(JsonElement json, String field) throws BadRoomException {
        if (json == null || !json.isJsonArray() || json.getAsJsonArray().size() == 0) {
            throw new BadRoomException("\"" + field + "\" must be a list with something in it");
        }
        return json.getAsJsonArray();
    }
}
