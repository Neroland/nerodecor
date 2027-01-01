package za.co.neroland.nerodecor.client.planner;

import java.util.List;

import net.minecraft.network.chat.Component;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerodecor.chroma.net.ChromaNet;
import za.co.neroland.nerodecor.client.screen.chroma.RoomPlannerScreen;
import za.co.neroland.nerodecor.planner.PlannerClientHook;
import za.co.neroland.nerodecor.planner.PlannerPayloads;

/** What the server told this client about the Room Planner. Memory only; the screen reads it. */
public final class PlannerClient implements PlannerPayloads.Client {

    private static final PlannerClient INSTANCE = new PlannerClient();

    private List<PlannerPayloads.Entry> rooms = List.of();
    private @Nullable Component said;
    private boolean good;
    private boolean building;
    private int done;
    private int total;

    private PlannerClient() {
    }

    public static void init() {
        PlannerPayloads.setClient(INSTANCE);
        PlannerClientHook.install(RoomPlannerScreen::open);
    }

    public static PlannerClient get() {
        return INSTANCE;
    }

    public static void send(PlannerPayloads.Kind kind, boolean offHand, int number, String text) {
        ChromaNet.sendToServer(new PlannerPayloads.Action(kind, offHand, number, text));
    }

    @Override
    public void rooms(List<PlannerPayloads.Entry> list) {
        rooms = list;
    }

    @Override
    public void said(boolean isGood, String key, List<String> words) {
        say(isGood, Component.translatable(key, words.toArray()));
    }

    @Override
    public void progress(boolean isBuilding, int isDone, int of) {
        building = isBuilding;
        done = isDone;
        total = of;
    }

    public void say(boolean isGood, @Nullable Component line) {
        good = isGood;
        said = line;
    }

    /** A new world: nothing of the last one holds. */
    void reset() {
        rooms = List.of();
        said = null;
        progress(false, 0, 0);
    }

    public List<PlannerPayloads.Entry> rooms() {
        return rooms;
    }

    public @Nullable Component said() {
        return said;
    }

    public boolean good() {
        return good;
    }

    public boolean building() {
        return building;
    }

    public int done() {
        return done;
    }

    public int total() {
        return total;
    }
}
