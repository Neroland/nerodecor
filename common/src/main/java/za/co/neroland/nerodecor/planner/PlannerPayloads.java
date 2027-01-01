package za.co.neroland.nerodecor.planner;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import za.co.neroland.nerodecor.NeroDecorCommon;
import za.co.neroland.nerolandcore.plan.Plan;
import za.co.neroland.nerolandcore.plan.PlanCode;

/**
 * The Room Planner's packets. They carry the sender's own wishes and, back to that player only, the list of ready-made
 * rooms, an answer and how far their build is. No player and no place is in any of them.
 */
public final class PlannerPayloads {

    private static final int MAX_ID = 256;
    private static final int MAX_ROOMS = 256;
    private static final int MAX_WORDS = 4;

    /** Where the packets to a client land. */
    public interface Client {
        void rooms(List<Entry> rooms);

        void said(boolean good, String key, List<String> words);

        void progress(boolean building, int done, int total);
    }

    private static volatile Client client = new Client() {
        @Override
        public void rooms(List<Entry> rooms) {
        }

        @Override
        public void said(boolean good, String key, List<String> words) {
        }

        @Override
        public void progress(boolean building, int done, int total) {
        }
    };

    private PlannerPayloads() {
    }

    public static void setClient(Client handler) {
        client = handler;
    }

    /** What the screen asks for. The order is sent: append only. */
    public enum Kind {
        /** The list of ready-made rooms. */
        LIST,
        /** Save the marked room; {@code text} is its name, {@code number} 1 for the furniture only. */
        SAVE,
        /** Take the ready-made room {@code text}. */
        PICK,
        /** Take the room in the share code {@code text}. */
        PASTE,
        TURN,
        /** Move the room one block; {@code number} is a 3D direction. */
        NUDGE,
        BUILD,
        STOP,
        /** Forget the room. */
        CLEAR
    }

    public record Action(Kind kind, boolean offHand, int number, String text) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(id("planner_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Action> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.kind().ordinal());
            buf.writeBoolean(p.offHand());
            buf.writeVarInt(p.number());
            buf.writeUtf(p.text(), PlanCode.LONGEST_TEXT);
        }, buf -> {
            int kind = buf.readVarInt();
            if (kind < 0 || kind >= Kind.values().length) {
                throw new IllegalArgumentException("unknown planner action");
            }
            return new Action(Kind.values()[kind], buf.readBoolean(), buf.readVarInt(),
                    buf.readUtf(PlanCode.LONGEST_TEXT));
        });

        @Override
        public Type<Action> type() {
            return TYPE;
        }
    }

    /** One line of the list of ready-made rooms. */
    public record Entry(String id, String name, int sizeX, int sizeY, int sizeZ, int blocks) {
    }

    public record Rooms(List<Entry> rooms) implements CustomPacketPayload {
        public static final Type<Rooms> TYPE = new Type<>(id("planner_rooms"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Rooms> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeVarInt(p.rooms().size());
            for (Entry room : p.rooms()) {
                buf.writeUtf(room.id(), MAX_ID);
                buf.writeUtf(room.name(), Plan.MAX_NAME);
                buf.writeVarInt(room.sizeX());
                buf.writeVarInt(room.sizeY());
                buf.writeVarInt(room.sizeZ());
                buf.writeVarInt(room.blocks());
            }
        }, buf -> {
            int size = count(buf.readVarInt(), MAX_ROOMS);
            List<Entry> rooms = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                rooms.add(new Entry(buf.readUtf(MAX_ID), buf.readUtf(Plan.MAX_NAME), buf.readVarInt(), buf.readVarInt(),
                        buf.readVarInt(), buf.readVarInt()));
            }
            return new Rooms(List.copyOf(rooms));
        });

        @Override
        public Type<Rooms> type() {
            return TYPE;
        }
    }

    /** The answer to something the screen asked for: a translation key and its words. */
    public record Said(boolean good, String key, List<String> words) implements CustomPacketPayload {
        public static final Type<Said> TYPE = new Type<>(id("planner_said"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Said> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeBoolean(p.good());
            buf.writeUtf(p.key(), MAX_ID);
            buf.writeVarInt(p.words().size());
            p.words().forEach(word -> buf.writeUtf(word, MAX_ID));
        }, buf -> {
            boolean good = buf.readBoolean();
            String key = buf.readUtf(MAX_ID);
            int size = count(buf.readVarInt(), MAX_WORDS);
            List<String> words = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                words.add(buf.readUtf(MAX_ID));
            }
            return new Said(good, key, List.copyOf(words));
        });

        @Override
        public Type<Said> type() {
            return TYPE;
        }
    }

    /** How far the player's own build is. */
    public record Progress(boolean building, int done, int total) implements CustomPacketPayload {
        public static final Type<Progress> TYPE = new Type<>(id("planner_progress"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Progress> STREAM_CODEC = StreamCodec.of((buf, p) -> {
            buf.writeBoolean(p.building());
            buf.writeVarInt(p.done());
            buf.writeVarInt(p.total());
        }, buf -> new Progress(buf.readBoolean(), buf.readVarInt(), buf.readVarInt()));

        @Override
        public Type<Progress> type() {
            return TYPE;
        }
    }

    public static void onRooms(Rooms packet) {
        client.rooms(packet.rooms());
    }

    public static void onSaid(Said packet) {
        client.said(packet.good(), packet.key(), packet.words());
    }

    public static void onProgress(Progress packet) {
        client.progress(packet.building(), packet.done(), packet.total());
    }

    private static int count(int size, int most) {
        if (size < 0 || size > most) {
            throw new IllegalArgumentException("list too long");
        }
        return size;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NeroDecorCommon.MOD_ID, path);
    }
}
