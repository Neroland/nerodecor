package za.co.neroland.nerodecor.client.screen.chroma;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerodecor.client.planner.PlannerClient;
import za.co.neroland.nerodecor.planner.HeldRoom;
import za.co.neroland.nerodecor.planner.PlannerConfig;
import za.co.neroland.nerodecor.planner.PlannerContent;
import za.co.neroland.nerodecor.planner.PlannerPayloads;
import za.co.neroland.nerodecor.planner.PlannerPayloads.Kind;
import za.co.neroland.nerodecor.planner.RoomBlocks;
import za.co.neroland.nerodecor.planner.RoomMarks;
import za.co.neroland.nerodecor.planner.RoomNames;
import za.co.neroland.nerodecor.planner.RoomPlannerItem;
import za.co.neroland.nerodecor.planner.RoomRules;
import za.co.neroland.nerolandcore.plan.Placement;
import za.co.neroland.nerolandcore.plan.Plan;
import za.co.neroland.nerolandcore.plan.PlanCode;
import za.co.neroland.nerolandcore.plan.PlanLimits;
import za.co.neroland.nerolandcore.plan.PlanResult;

/**
 * The Room Planner's screen: save a marked room, take a ready-made one, copy or paste a share code, and the room the
 * planner holds. It only asks; the server checks and does everything. Client only.
 */
public final class RoomPlannerScreen extends HubScreenBase {

    private static final int WIDTH = 300;
    private static final int HEIGHT = 212;
    private static final int ROW = 16;
    private static final int TOP = 44;

    private enum Page {
        SAVE, ROOMS, CODE, ROOM
    }

    /** One line of the list of materials. */
    private record Material(String name, int has, int needs) {
    }

    private final InteractionHand hand;
    private Page page;
    private int x0;
    private int y0;
    private int scroll;
    private String name = "";
    private boolean furnitureOnly;
    private @Nullable EditBox nameBox;
    private List<Material> materials = List.of();
    private boolean complete;
    private int wait;
    /** The room that was on the planner last tick, to notice a new one. */
    private @Nullable HeldRoom had;

    private RoomPlannerScreen(InteractionHand hand) {
        super(Component.translatable("gui.nerodecor.room_planner.title"));
        this.hand = hand;
        had = held();
        page = had != null ? Page.ROOM : marks() != null ? Page.SAVE : Page.ROOMS;
    }

    /** Opens it for the planner in {@code hand}. */
    public static void open(InteractionHand hand) {
        if (Minecraft.getInstance().player == null) {
            return;
        }
        PlannerClient.get().say(true, null);
        ChromaHubClient.show(new RoomPlannerScreen(hand));
        PlannerClient.send(Kind.LIST, hand == InteractionHand.OFF_HAND, 0, "");
    }

    // --- what the planner holds ----------------------------------------------------------------------

    private ItemStack stack() {
        var player = Minecraft.getInstance().player;
        return player == null ? ItemStack.EMPTY : player.getItemInHand(hand);
    }

    private @Nullable HeldRoom held() {
        return HeldRoom.of(stack());
    }

    /** Both corners in this world, or null. */
    private @Nullable RoomMarks marks() {
        RoomMarks marks = stack().getItem() instanceof RoomPlannerItem ? PlannerContent.MARKS.get(stack()) : null;
        var level = Minecraft.getInstance().level;
        return marks != null && level != null && marks.second().isPresent()
                && marks.dimension().equals(RoomBlocks.here(level)) ? marks : null;
    }

    private @Nullable Placement place(HeldRoom room) {
        var level = Minecraft.getInstance().level;
        return level == null ? null : RoomBlocks.fixed(PlannerContent.SPOT.get(stack()), room.plan(), level);
    }

    private void send(Kind kind, int number, String text) {
        PlannerClient.send(kind, hand == InteractionHand.OFF_HAND, number, text);
    }

    // --- life ----------------------------------------------------------------------------------------

    @Override
    protected void init() {
        super.init();
        x0 = (width - WIDTH) / 2;
        y0 = Math.max(2, (height - HEIGHT) / 2);
        nameBox = null;
        if (page == Page.SAVE && held() == null && marks() != null) {
            nameBox = box(x0 + 12, y0 + TOP + 32, WIDTH - 24, Plan.MAX_NAME, name, tr("name"));
            nameBox.setResponder(value -> name = value);
        }
        count();
    }

    private void show(Page next) {
        page = next;
        scroll = 0;
        rebuildWidgets();
    }

    @Override
    public void tick() {
        super.tick();
        if (!(stack().getItem() instanceof RoomPlannerItem)) {
            onClose();
            return;
        }
        HeldRoom now = held();
        if ((now == null) != (had == null) || now != null && had != null && !now.source().equals(had.source())) {
            had = now;
            show(now == null ? Page.ROOMS : Page.ROOM);
        }
        if (--wait <= 0) {
            count();
        }
    }

    private void count() {
        wait = 10;
        HeldRoom room = held();
        var mc = Minecraft.getInstance();
        if (page != Page.ROOM || room == null || mc.player == null || mc.level == null) {
            materials = List.of();
            return;
        }
        Placement place = place(room);
        List<Material> lacking = new ArrayList<>();
        List<Material> ready = new ArrayList<>();
        for (Map.Entry<Item, Integer> need : RoomBlocks.needs(mc.level, room, place).entrySet()) {
            int has = RoomBlocks.has(mc.player.getInventory(), need.getKey());
            (has < need.getValue() ? lacking : ready).add(new Material(
                    new ItemStack(need.getKey()).getHoverName().getString(), has, need.getValue()));
        }
        lacking.addAll(ready);
        materials = lacking;
        complete = place != null && lacking.isEmpty();
    }

    // --- drawing -------------------------------------------------------------------------------------

    private static String tr(String key, Object... args) {
        return Component.translatable("gui.nerodecor.room_planner." + key, args).getString();
    }

    @Override
    protected void drawPanel(GuiGraphicsExtractor g, int mx, int my, float partialTick) {
        glowPanel(g, x0, y0, WIDTH, HEIGHT, HubTheme.CYAN_DIM, HubTheme.PANEL);
        brackets(g, x0 + 3, y0 + 3, WIDTH - 6, HEIGHT - 6, 8, HubTheme.CYAN);
        text(g, title.getString(), x0 + 12, y0 + 9, HubTheme.CYAN);
        HeldRoom room = held();
        int w = (WIDTH - 24 - 9) / 4;
        for (Page one : Page.values()) {
            button(g, x0 + 12 + one.ordinal() * (w + 3), y0 + 22, w, 16,
                    tr("page." + one.name().toLowerCase(java.util.Locale.ROOT)), one != Page.ROOM || room != null,
                    one == page, mx, my, null, () -> show(one));
        }
        switch (page) {
            case SAVE -> drawSave(g, mx, my, room);
            case ROOMS -> drawRooms(g, mx, my);
            case CODE -> drawCode(g, mx, my, room);
            case ROOM -> {
                if (room != null) {
                    drawRoom(g, mx, my, room);
                }
            }
        }
        Component said = PlannerClient.get().said();
        String line = hoverHint != null ? hoverHint : said == null ? "" : said.getString();
        int colour = hoverHint != null ? HubTheme.SUBTLE : PlannerClient.get().good() ? HubTheme.OK : HubTheme.BAD;
        lines(g, line, x0 + 12, y0 + HEIGHT - 26, WIDTH - 24, 2, colour);
    }

    /** Words over at most {@code most} lines; returns the y below them. */
    private int lines(GuiGraphicsExtractor g, String words, int x, int y, int w, int most, int colour) {
        String rest = words.strip();
        for (int line = 1; line <= most && !rest.isEmpty(); line++) {
            String part = font.plainSubstrByWidth(rest, w);
            if (part.length() < rest.length()) {
                if (line == most) {
                    part = fit(rest, w);
                } else if (part.lastIndexOf(' ') > 0) {
                    part = part.substring(0, part.lastIndexOf(' '));
                }
            }
            text(g, part, x, y, colour);
            rest = rest.substring(Math.min(rest.length(), part.length())).strip();
            y += 11;
        }
        return y;
    }

    private void drawSave(GuiGraphicsExtractor g, int mx, int my, @Nullable HeldRoom room) {
        int x = x0 + 12;
        int y = y0 + TOP + 4;
        RoomMarks marks = marks();
        if (room != null || marks == null) {
            lines(g, tr(room != null ? "save.holds" : "save.mark"), x, y, WIDTH - 24, 5, HubTheme.TEXT);
            return;
        }
        BlockPos a = marks.first();
        BlockPos b = marks.second().orElse(a);
        int sizeX = Math.abs(a.getX() - b.getX()) + 1;
        int sizeY = Math.abs(a.getY() - b.getY()) + 1;
        int sizeZ = Math.abs(a.getZ() - b.getZ()) + 1;
        PlanLimits limits = PlannerConfig.limits();
        boolean fits = limits.fits(sizeX, sizeY, sizeZ);
        text(g, tr("save.size", sizeX, sizeY, sizeZ), x, y, fits ? HubTheme.TEXT : HubTheme.BAD);
        if (!fits) {
            text(g, fit(tr("save.too_large", limits.width(), limits.height()), WIDTH - 24), x, y + 12, HubTheme.BAD);
        }
        if (nameBox != null) {
            well(g, x, y0 + TOP + 32, WIDTH - 24, 14, nameBox.isFocused());
        }
        y = y0 + TOP + 54;
        int half = (WIDTH - 24 - 4) / 2;
        button(g, x, y, half, 18, tr("save.whole"), true, !furnitureOnly, mx, my, tr("save.whole.hint"),
                () -> furnitureOnly = false);
        button(g, x + half + 4, y, half, 18, tr("save.furniture"), true, furnitureOnly, mx, my,
                tr("save.furniture.hint"), () -> furnitureOnly = true);
        accentButton(g, x, y + 24, WIDTH - 24, 20, tr("save.do"), fits, mx, my, null,
                () -> send(Kind.SAVE, furnitureOnly ? 1 : 0, name.strip()));
        lines(g, tr("save.note"), x, y + 50, WIDTH - 24, 3, HubTheme.SUBTLE);
    }

    private int rows() {
        return (HEIGHT - TOP - 30) / ROW;
    }

    private void drawRooms(GuiGraphicsExtractor g, int mx, int my) {
        List<PlannerPayloads.Entry> rooms = PlannerClient.get().rooms();
        int x = x0 + 12;
        int y = y0 + TOP;
        if (rooms.isEmpty()) {
            text(g, tr("rooms.none"), x, y + 4, HubTheme.SUBTLE);
            return;
        }
        scroll = Math.max(0, Math.min(scroll, rooms.size() - rows()));
        for (int i = 0; i < rows() && scroll + i < rooms.size(); i++) {
            PlannerPayloads.Entry room = rooms.get(scroll + i);
            int at = y + i * ROW;
            boolean hot = region(x, at, WIDTH - 28, ROW - 1, true, mx, my, tr("rooms.hint"),
                    () -> send(Kind.PICK, 0, room.id()));
            g.fill(x, at, x + WIDTH - 28, at + ROW - 1, hot ? HubTheme.ROW_HOVER : HubTheme.ROW);
            String size = tr("rooms.size", room.sizeX(), room.sizeY(), room.sizeZ(), room.blocks());
            textRight(g, size, x + WIDTH - 32, at + 4, HubTheme.SUBTLE);
            text(g, fit(RoomNames.show(room.name()).getString(), WIDTH - 44 - font.width(size)), x + 4, at + 4,
                    hot ? 0xFFFFFFFF : HubTheme.TEXT);
        }
        bar(g, rooms.size(), rows(), y, rows() * ROW);
    }

    /** A thin scroll bar at the right edge. */
    private void bar(GuiGraphicsExtractor g, int all, int shown, int y, int h) {
        if (all > shown) {
            int x = x0 + WIDTH - 13;
            int size = Math.max(8, h * shown / all);
            int at = y + (h - size) * scroll / (all - shown);
            g.fill(x, y, x + 2, y + h, HubTheme.LINE);
            g.fill(x, at, x + 2, at + size, HubTheme.CYAN_DIM);
        }
    }

    private void drawCode(GuiGraphicsExtractor g, int mx, int my, @Nullable HeldRoom room) {
        int x = x0 + 12;
        int y = lines(g, tr("code.copy.note"), x, y0 + TOP + 4, WIDTH - 24, 3, HubTheme.TEXT) + 3;
        button(g, x, y, WIDTH - 24, 18, tr("code.copy"), room != null, false, mx, my, null, () -> copy(room));
        y = lines(g, tr("code.paste.note"), x, y + 30, WIDTH - 24, 3, HubTheme.TEXT) + 3;
        button(g, x, y, WIDTH - 24, 18, tr("code.paste"), true, false, mx, my, null, this::paste);
    }

    private void copy(@Nullable HeldRoom room) {
        String code = room == null ? null : PlanCode.encode(room.plan());
        if (code == null) {
            PlannerClient.get().say(false, Component.translatable("gui.nerodecor.room_planner.code.too_long"));
            return;
        }
        minecraft.keyboardHandler.setClipboard(code);
        PlannerClient.get().say(true, Component.translatable("gui.nerodecor.room_planner.code.copied"));
    }

    /** Reads the code here first, so that a bad one is never sent; the server reads it again. */
    private void paste() {
        String code = Optional.ofNullable(minecraft.keyboardHandler.getClipboard()).orElse("").strip();
        PlanResult read = code.length() > PlanCode.LONGEST_TEXT ? null : PlanCode.decode(code, PlannerConfig.limits());
        if (read == null) {
            PlannerClient.get().say(false, Component.translatable("gui.nerodecor.room_planner.code.too_long"));
        } else if (read.problem() != null) {
            PlannerClient.get().say(false, Component.translatable(read.problem().langKey()));
        } else {
            send(Kind.PASTE, 0, code);
        }
    }

    private void drawRoom(GuiGraphicsExtractor g, int mx, int my, HeldRoom room) {
        Plan plan = room.plan();
        Placement place = place(room);
        PlannerClient client = PlannerClient.get();
        int x = x0 + 12;
        int y = y0 + TOP;
        int side = 92;
        int listWidth = WIDTH - 24 - side - 8;
        text(g, fit(RoomNames.show(plan).getString(), listWidth), x, y, 0xFFFFFFFF);
        text(g, fit(tr("rooms.size", plan.sizeX(), plan.sizeY(), plan.sizeZ(), plan.cells().size()), listWidth), x, y + 11,
                HubTheme.SUBTLE);

        int listY = y + 36;
        int shown = (HEIGHT - TOP - 36 - 30) / 11;
        boolean free = minecraft.player != null && minecraft.player.getAbilities().instabuild;
        text(g, fit(tr(free ? "room.free" : "room.needs"), listWidth), x, y + 24, HubTheme.CYAN);
        scroll = Math.max(0, Math.min(scroll, materials.size() - shown));
        if (materials.isEmpty()) {
            text(g, fit(tr(complete ? "room.complete" : "room.nothing"), listWidth), x, listY, HubTheme.OK);
        }
        for (int i = 0; i < shown && scroll + i < materials.size(); i++) {
            Material one = materials.get(scroll + i);
            String count = tr("room.count", Math.min(one.has(), 9999), one.needs());
            int colour = free || one.has() >= one.needs() ? HubTheme.OK : HubTheme.WARN;
            textRight(g, count, x + listWidth, listY + i * 11, colour);
            text(g, fit(one.name(), listWidth - font.width(count) - 6), x, listY + i * 11, HubTheme.TEXT);
        }

        int right = x + WIDTH - 24 - side;
        boolean fixed = place != null;
        button(g, right, y, side, 15, tr("room.turn"), true, false, mx, my, tr("room.turn.hint"),
                () -> send(Kind.TURN, 0, ""));
        String hint = fixed ? tr("room.nudge.hint") : tr("room.nudge.follow");
        Direction looks = minecraft.player == null ? Direction.SOUTH : minecraft.player.getDirection();
        int half = (side - 3) / 2;
        nudge(g, right, y + 18, half, "left", looks.getCounterClockWise(), fixed, mx, my, hint);
        nudge(g, right + half + 3, y + 18, half, "right", looks.getClockWise(), fixed, mx, my, hint);
        nudge(g, right, y + 35, half, "away", looks, fixed, mx, my, hint);
        nudge(g, right + half + 3, y + 35, half, "closer", looks.getOpposite(), fixed, mx, my, hint);
        nudge(g, right, y + 52, half, "up", Direction.UP, fixed, mx, my, hint);
        nudge(g, right + half + 3, y + 52, half, "down", Direction.DOWN, fixed, mx, my, hint);
        if (client.building()) {
            accentButton(g, right, y + 74, side, 20, tr("room.stop"), true, mx, my, null, () -> send(Kind.STOP, 0, ""));
            int total = Math.max(1, client.total());
            g.fill(right, y + 97, right + side, y + 100, HubTheme.LINE);
            g.fill(right, y + 97, right + side * Math.min(client.done(), total) / total, y + 100, HubTheme.CYAN);
        } else {
            boolean near = fixed && minecraft.player != null && RoomRules.near(place, minecraft.player.getX(),
                    minecraft.player.getY(), minecraft.player.getZ(), RoomRules.REACH);
            accentButton(g, right, y + 74, side, 20, tr("room.build"), near, mx, my,
                    tr(near ? "room.build.hint" : fixed ? "room.build.far" : "room.build.follow"), () -> {
                        send(Kind.BUILD, 0, "");
                        onClose();
                    });
        }
        button(g, right, y + 104, side, 15, tr("room.clear"), true, false, mx, my, tr("room.clear.hint"),
                () -> send(Kind.CLEAR, 0, ""));
    }

    private void nudge(GuiGraphicsExtractor g, int x, int y, int w, String key, Direction way, boolean enabled, int mx,
            int my, String hint) {
        button(g, x, y, w, 15, tr("room." + key), enabled, false, mx, my, hint,
                () -> send(Kind.NUDGE, way.get3DDataValue(), ""));
    }

    @Override
    protected boolean onScroll(double mx, double my, double amount) {
        if (page != Page.ROOMS && page != Page.ROOM || amount == 0) {
            return false;
        }
        scroll -= amount > 0 ? 1 : -1;
        return true;
    }
}
