package za.co.neroland.nerodecor.planner;

import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonParser;

import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerodecor.NeroDecorCommon;
import za.co.neroland.nerolandcore.plan.Plan;
import za.co.neroland.nerolandcore.plan.PlanLimits;

/** The ready-made rooms of every data pack, read when they are first asked for and again after a reload. */
public final class ReadyRooms {

    private static final String FOLDER = "nerodecor/rooms";
    private static final int MOST = 256;

    /** A ready-made room; {@code id} without the folder, such as {@code nerodecor:galley}. */
    public record ReadyRoom(Identifier id, int order, Plan plan) {
    }

    private record Loaded(ResourceManager from, List<ReadyRoom> rooms) {
    }

    private static volatile @Nullable Loaded loaded;

    private ReadyRooms() {
    }

    /** Every room, in the order its files ask for. Server thread. */
    public static List<ReadyRoom> all(MinecraftServer server) {
        ResourceManager now = server.getResourceManager();
        Loaded had = loaded;
        if (had == null || had.from() != now) {
            HeldRoom.clear();
            had = new Loaded(now, read(now));
            loaded = had;
        }
        return had.rooms();
    }

    public static @Nullable ReadyRoom get(MinecraftServer server, String id) {
        for (ReadyRoom room : all(server)) {
            if (room.id().toString().equals(id)) {
                return room;
            }
        }
        return null;
    }

    private static List<ReadyRoom> read(ResourceManager resources) {
        List<ReadyRoom> rooms = new ArrayList<>();
        for (Map.Entry<Identifier, Resource> file : resources
                .listResources(FOLDER, id -> id.getPath().endsWith(".json")).entrySet()) {
            String path = file.getKey().getPath();
            try (BufferedReader reader = file.getValue().openAsReader()) {
                RoomFile.Room room = RoomFile.parse(JsonParser.parseReader(reader), PlanLimits.ROOM);
                rooms.add(new ReadyRoom(Identifier.fromNamespaceAndPath(file.getKey().getNamespace(),
                        path.substring(FOLDER.length() + 1, path.length() - ".json".length())), room.order(),
                        room.plan()));
            } catch (Exception bad) {
                NeroDecorCommon.LOGGER.warn("[NeroDecor] The room file {} was left out: {}", file.getKey(),
                        bad.getMessage());
            }
        }
        rooms.sort(Comparator.comparingInt(ReadyRoom::order).thenComparing(room -> room.id().toString()));
        return rooms.size() > MOST ? List.copyOf(rooms.subList(0, MOST)) : List.copyOf(rooms);
    }
}
