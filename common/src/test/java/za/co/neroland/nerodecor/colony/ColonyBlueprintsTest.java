package za.co.neroland.nerodecor.colony;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import za.co.neroland.nerodecor.content.DecorColor;

/**
 * The Promenade NeroDecor ships for NeroColonies under {@code data/nerodecor/nerocolonies/blueprints/}: three levels
 * of a Chroma-lit street that grows into a plaza. It is data only (NeroDecor never depends on NeroColonies), so this
 * test checks the contract NeroColonies applies when it loads it: only {@code nerodecor:}, {@code nerolandcore:} and
 * {@code nerocolonies:} blocks (or air), only those namespaces as materials, at least one material, never a Starter
 * Works, {@code upgrade_to} only inside {@code nerodecor}; plus what the generator promises: the {@code social} role
 * and the Lamplighter trade on every level, only blocks from the safe list (no block entity, nothing that records
 * anything, never a Chroma Hub), every property a value the block knows, more fittings per level, and a lower level's
 * fittings on the same plot cells in the levels above. {@code tools/gen_colony_blueprints.py --check} is the fuller
 * structural check (reachability, light, floating blocks). The building morale file beside the blueprints
 * ({@code data/nerodecor/nerocolonies/morale/promenade.json}) names every level once with a rising {@code bonus} of 1
 * to 10 morale points, the rules NeroColonies' {@code MoraleBonusRules} applies.
 */
class ColonyBlueprintsTest {

    private static final Set<String> ALLOWED = Set.of("nerodecor", "nerolandcore", "nerocolonies");
    private static final Set<String> AIR = Set.of("minecraft:air", "minecraft:cave_air", "minecraft:void_air");
    private static final List<String> LEVELS = List.of("promenade_1", "promenade_2", "promenade_3");
    /** The only NeroDecor blocks a colony builder may place: no block entity, nothing stored, nothing owned. */
    private static final Set<String> SAFE = Set.of("nerodecor:panel_starsteel", "nerodecor:hull_nero_alloy",
            "nerodecor:hull_starsteel", "nerodecor:station_tread_plate", "nerodecor:floor_tile",
            "nerodecor:chroma_cube", "nerodecor:light_pillar", "nerodecor:halo_ring", "nerodecor:planter",
            "nerodecor:lab_stool", "nerodecor:lab_bench");
    /** Fittings: placed once and kept by every higher level. */
    private static final Set<String> FITTINGS = Set.of("nerodecor:light_pillar", "nerodecor:halo_ring",
            "nerodecor:chroma_cube", "nerodecor:planter", "nerodecor:lab_stool", "nerodecor:lab_bench");
    /** NeroColonies' MoraleBonusRules.MAX_BONUS. */
    private static final int MAX_MORALE_BONUS = 10;
    /** Fittings per level (counted from the shipped files). */
    private static final int[] COUNTS = {26, 54, 115};

    private static Path resources() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        for (Path p = dir; p != null; p = p.getParent()) {
            Path candidate = p.resolve("common/src/main/resources");
            if (Files.isDirectory(candidate.resolve("data/nerodecor"))) {
                return candidate;
            }
        }
        throw new IllegalStateException("resources not found above " + dir);
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static Map<String, JsonObject> blueprints() throws IOException {
        Path folder = resources().resolve("data/nerodecor/nerocolonies/blueprints");
        Map<String, JsonObject> out = new TreeMap<>();
        List<Path> files;
        try (Stream<Path> list = Files.list(folder)) {
            files = new ArrayList<>(list.filter(p -> p.toString().endsWith(".json")).toList());
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            out.put(name.substring(0, name.length() - 5), read(file));
        }
        return out;
    }

    private static String blockId(String state) {
        int bracket = state.indexOf('[');
        String id = (bracket < 0 ? state : state.substring(0, bracket)).trim();
        return id.contains(":") ? id : "minecraft:" + id;
    }

    private static Map<String, String> properties(String state) {
        Map<String, String> out = new LinkedHashMap<>();
        int bracket = state.indexOf('[');
        if (bracket < 0) {
            return out;
        }
        for (String pair : state.substring(bracket + 1, state.length() - 1).split(",")) {
            int eq = pair.indexOf('=');
            out.put(pair.substring(0, eq).trim(), pair.substring(eq + 1).trim());
        }
        return out;
    }

    private static String namespace(String id) {
        return id.substring(0, id.indexOf(':'));
    }

    private static int width(JsonObject blueprint) {
        return blueprint.getAsJsonArray("layers").get(0).getAsJsonArray().get(0).getAsString().length();
    }

    private static int depth(JsonObject blueprint) {
        return blueprint.getAsJsonArray("layers").get(0).getAsJsonArray().size();
    }

    /** Every placed cell as "x,y,z" to its full state. */
    private static Map<String, String> grid(JsonObject blueprint) {
        JsonObject palette = blueprint.getAsJsonObject("palette");
        JsonArray layers = blueprint.getAsJsonArray("layers");
        Map<String, String> out = new HashMap<>();
        for (int y = 0; y < layers.size(); y++) {
            JsonArray rows = layers.get(y).getAsJsonArray();
            for (int z = 0; z < rows.size(); z++) {
                String row = rows.get(z).getAsString();
                for (int x = 0; x < row.length(); x++) {
                    String key = String.valueOf(row.charAt(x));
                    if (palette.has(key)) {
                        out.put(x + "," + y + "," + z, palette.get(key).getAsString());
                    }
                }
            }
        }
        return out;
    }

    /** Every fitted cell as "state@x,y,z" in plot cells: centred on X, flush with the plot's south edge. */
    private static Set<String> fittedCells(JsonObject blueprint, int plotWidth, int plotDepth) {
        int x0 = (plotWidth - width(blueprint)) / 2;
        int z0 = plotDepth - depth(blueprint);
        Set<String> out = new HashSet<>();
        for (Map.Entry<String, String> cell : grid(blueprint).entrySet()) {
            if (FITTINGS.contains(blockId(cell.getValue()))) {
                String[] c = cell.getKey().split(",");
                out.add(cell.getValue() + "@" + (Integer.parseInt(c[0]) + x0) + "," + c[1] + ","
                        + (Integer.parseInt(c[2]) + z0));
            }
        }
        return out;
    }

    private static int count(JsonObject blueprint, Set<String> blocks) {
        int n = 0;
        for (String state : grid(blueprint).values()) {
            if (blocks.contains(blockId(state))) {
                n++;
            }
        }
        return n;
    }

    /** The values each property may take: those named in the block's blockstate file, plus the code-only ones. */
    private static Map<String, Set<String>> knownProperties(String block) throws IOException {
        String path = block.substring(block.indexOf(':') + 1);
        Path file = resources().resolve("assets/nerodecor/blockstates/" + path + ".json");
        assertTrue(Files.exists(file), block + " has no blockstate file");
        JsonObject json = read(file);
        Map<String, Set<String>> out = new HashMap<>();
        if (json.has("variants")) {
            for (String key : json.getAsJsonObject("variants").keySet()) {
                for (String pair : key.split(",")) {
                    int eq = pair.indexOf('=');
                    if (eq > 0) {
                        out.computeIfAbsent(pair.substring(0, eq), k -> new TreeSet<>()).add(pair.substring(eq + 1));
                    }
                }
            }
        }
        if (json.has("multipart")) {
            for (JsonElement part : json.getAsJsonArray("multipart")) {
                JsonObject p = part.getAsJsonObject();
                if (p.has("when")) {
                    collectWhen(p.getAsJsonObject("when"), out);
                }
            }
        }
        // Properties the models do not branch on: the paint colour and the Chroma Cube's emitted light.
        if (Set.of("nerodecor:panel_starsteel", "nerodecor:hull_nero_alloy", "nerodecor:hull_starsteel",
                "nerodecor:chroma_cube").contains(block)) {
            Set<String> colours = new TreeSet<>();
            for (DecorColor colour : DecorColor.values()) {
                colours.add(colour.getSerializedName());
            }
            out.put("color", colours);
        }
        if ("nerodecor:chroma_cube".equals(block)) {
            Set<String> light = new TreeSet<>();
            for (int i = 0; i <= 15; i++) {
                light.add(Integer.toString(i));
            }
            out.put("light", light);
        }
        return out;
    }

    private static void collectWhen(JsonObject when, Map<String, Set<String>> out) {
        for (Map.Entry<String, JsonElement> entry : when.entrySet()) {
            if ("OR".equals(entry.getKey()) || "AND".equals(entry.getKey())) {
                for (JsonElement inner : entry.getValue().getAsJsonArray()) {
                    collectWhen(inner.getAsJsonObject(), out);
                }
            } else {
                for (String value : entry.getValue().getAsString().split("\\|")) {
                    out.computeIfAbsent(entry.getKey(), k -> new TreeSet<>()).add(value);
                }
            }
        }
    }

    @Test
    @DisplayName("three Promenade levels, each keeping NeroColonies' mod-building rules, social with a Lamplighter")
    void pure() throws IOException {
        Map<String, JsonObject> all = blueprints();
        assertEquals(new TreeSet<>(LEVELS), all.keySet());
        for (Map.Entry<String, JsonObject> entry : all.entrySet()) {
            String id = entry.getKey();
            JsonObject json = entry.getValue();
            String stage = json.get("stage").getAsString();
            assertFalse("founding".equals(stage), id + " is a Starter Works");
            assertEquals("civic", json.get("category").getAsString(), id + " category");
            JsonArray unlocks = json.getAsJsonArray("unlocks");
            assertEquals(1, unlocks.size(), id + " unlocks");
            assertEquals("nerocolonies:lamplighter", unlocks.get(0).getAsString(), id + " unlocks");
            JsonArray roles = json.getAsJsonArray("roles");
            assertEquals(1, roles.size(), id + " roles");
            assertEquals("social", roles.get(0).getAsString(), id + " roles");
            for (Map.Entry<String, JsonElement> palette : json.getAsJsonObject("palette").entrySet()) {
                assertEquals(1, palette.getKey().length(), id + " palette key " + palette.getKey());
                String state = palette.getValue().getAsString();
                String block = blockId(state);
                assertTrue(AIR.contains(block) || ALLOWED.contains(namespace(block)), id + " places " + block);
                if (AIR.contains(block)) {
                    continue;
                }
                assertTrue(SAFE.contains(block), id + " places " + block
                        + ": only blocks with no block entity and nothing stored are safe for a colony builder");
                String path = block.substring(block.indexOf(':') + 1);
                assertTrue(Files.exists(resources().resolve("assets/nerodecor/items/" + path + ".json")),
                        block + " has no item");
                Map<String, Set<String>> known = knownProperties(block);
                for (Map.Entry<String, String> property : properties(state).entrySet()) {
                    Set<String> values = known.get(property.getKey());
                    assertNotNull(values, id + ": " + block + " has no property " + property.getKey());
                    assertTrue(values.contains(property.getValue()),
                            id + ": " + block + " has no " + property.getKey() + "=" + property.getValue());
                }
            }
            JsonArray materials = json.getAsJsonArray("materials");
            assertTrue(materials != null && materials.size() > 0, id + " lists no materials");
            for (JsonElement material : materials) {
                JsonObject m = material.getAsJsonObject();
                assertTrue(m.has("item") && !m.has("tag"), id + " material " + m);
                String item = m.get("item").getAsString();
                assertTrue(ALLOWED.contains(namespace(item)), id + " material " + m);
                assertTrue(Files.exists(resources().resolve(
                        "assets/nerodecor/items/" + item.substring(item.indexOf(':') + 1) + ".json")), item);
                assertTrue(m.get("count").getAsInt() > 0, id + " material " + m);
            }
            int level = LEVELS.indexOf(id) + 1;
            assertEquals(level, json.get("level").getAsInt(), id + " level");
            if (level < LEVELS.size()) {
                assertEquals("nerodecor:" + LEVELS.get(level), json.get("upgrade_to").getAsString(), id);
            } else {
                assertFalse(json.has("upgrade_to"), id + " is the top level");
            }
        }
        Path data = resources().resolve("data/nerodecor/nerocolonies");
        for (String folder : List.of("tending", "crops", "export_sales", "wonders")) {
            assertFalse(Files.exists(data.resolve(folder)), "the Promenade ships no " + folder + " file");
        }
    }

    @Test
    @DisplayName("the building morale file names every Promenade level once, with a rising bonus of 1 to 10")
    void moraleFile() throws IOException {
        Path file = resources().resolve("data/nerodecor/nerocolonies/morale/promenade.json");
        assertTrue(Files.exists(file), "the Promenade ships no building morale file");
        Path folder = file.getParent();
        try (Stream<Path> list = Files.list(folder)) {
            assertEquals(List.of(file), list.toList(), "the morale folder holds only promenade.json");
        }
        JsonObject json = read(file);
        assertEquals(Set.of("buildings"), json.keySet(), "unknown fields in the building morale file");
        JsonArray buildings = json.getAsJsonArray("buildings");
        assertEquals(LEVELS.size(), buildings.size(), "one entry per level");
        int last = 0;
        for (int i = 0; i < buildings.size(); i++) {
            JsonObject entry = buildings.get(i).getAsJsonObject();
            assertEquals(Set.of("building", "bonus"), entry.keySet(), "entry " + i);
            assertEquals("nerodecor:" + LEVELS.get(i), entry.get("building").getAsString(), "entry " + i);
            assertTrue(entry.get("bonus").getAsJsonPrimitive().isNumber(), "entry " + i + " bonus");
            int bonus = entry.get("bonus").getAsInt();
            assertEquals(entry.get("bonus").getAsDouble(), bonus, "entry " + i + " bonus is a whole number");
            assertTrue(bonus >= 1 && bonus <= MAX_MORALE_BONUS, "entry " + i + " bonus must be 1 to "
                    + MAX_MORALE_BONUS);
            assertTrue(bonus > last, LEVELS.get(i) + "'s bonus does not rise");
            last = bonus;
        }
    }

    @Test
    @DisplayName("every level has a full floor, fits NeroColonies' default limits, never shrinks and has a name")
    void shapeAndNames() throws IOException {
        JsonObject lang = read(resources().resolve("assets/nerodecor/lang/en_us.json"));
        Map<String, JsonObject> all = blueprints();
        int width = 0;
        int depth = 0;
        int bill = 0;
        for (String id : LEVELS) {
            JsonObject json = all.get(id);
            assertNotNull(json, id);
            String name = json.get("name").getAsString();
            assertEquals("blueprint.nerodecor." + id, name);
            assertTrue(lang.has(name), "en_us has no " + name);
            JsonObject palette = json.getAsJsonObject("palette");
            JsonArray layers = json.getAsJsonArray("layers");
            assertTrue(layers.size() <= 40, id + " is " + layers.size() + " high");
            JsonArray floor = layers.get(0).getAsJsonArray();
            assertTrue(floor.size() <= 32, id + " is " + floor.size() + " deep");
            for (JsonElement row : floor) {
                String cells = row.getAsString();
                assertTrue(cells.length() <= 32, id + " is " + cells.length() + " wide");
                for (char c : cells.toCharArray()) {
                    String key = String.valueOf(c);
                    assertTrue(palette.has(key) && !AIR.contains(blockId(palette.get(key).getAsString())),
                            id + " has a hole in its floor");
                }
            }
            JsonArray front = layers.get(1).getAsJsonArray();
            String southRow = front.get(front.size() - 1).getAsString();
            boolean open = false;
            for (char c : southRow.toCharArray()) {
                String key = String.valueOf(c);
                open |= palette.has(key) && AIR.contains(blockId(palette.get(key).getAsString()));
            }
            assertTrue(open, id + " has no south entrance");
            assertTrue(width(json) >= width && depth(json) >= depth, id + " shrinks");
            width = width(json);
            depth = depth(json);
            int total = 0;
            for (JsonElement material : json.getAsJsonArray("materials")) {
                total += material.getAsJsonObject().get("count").getAsInt();
            }
            assertTrue(total > bill, id + "'s bill does not rise");
            bill = total;
        }
    }

    @Test
    @DisplayName("each level adds fittings and keeps the ones below in place")
    void fittingsGrowAndStay() throws IOException {
        Map<String, JsonObject> all = blueprints();
        JsonObject top = all.get(LEVELS.get(LEVELS.size() - 1));
        int plotWidth = width(top);
        int plotDepth = depth(top);
        for (int i = 0; i < LEVELS.size(); i++) {
            JsonObject level = all.get(LEVELS.get(i));
            String id = LEVELS.get(i);
            assertEquals(COUNTS[i], count(level, FITTINGS), id + " fittings");
            for (int j = i + 1; j < LEVELS.size(); j++) {
                Set<String> lower = fittedCells(level, plotWidth, plotDepth);
                Set<String> upper = fittedCells(all.get(LEVELS.get(j)), plotWidth, plotDepth);
                assertTrue(upper.containsAll(lower), id + "'s fittings move in " + LEVELS.get(j));
            }
        }
    }
}
