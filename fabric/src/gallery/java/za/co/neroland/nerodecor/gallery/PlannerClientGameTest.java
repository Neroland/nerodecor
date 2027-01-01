package za.co.neroland.nerodecor.gallery;

import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import za.co.neroland.nerodecor.client.planner.PlannerClient;
import za.co.neroland.nerodecor.client.screen.chroma.RoomPlannerScreen;
import za.co.neroland.nerodecor.planner.HeldRoom;
import za.co.neroland.nerodecor.planner.PlannerContent;
import za.co.neroland.nerodecor.planner.RoomBlocks;
import za.co.neroland.nerodecor.planner.RoomMarks;
import za.co.neroland.nerodecor.planner.RoomRules;
import za.co.neroland.nerodecor.planner.RoomSpot;
import za.co.neroland.nerolandcore.plan.Placement;
import za.co.neroland.nerolandcore.plan.Plan;
import za.co.neroland.nerolandcore.plan.PlanBlocks;

/**
 * DEV ONLY: plays the Room Planner the way a player does, with the mouse and the keyboard alone, and fails on a wrong
 * outcome. Run it with {@code ./gradlew :fabric:26.4.1:testPlanner}. With {@code -Ppictures} it also writes the pictures of
 * the wiki page to {@code wiki/images/}; {@code -Ppictures=only} skips the playing.
 *
 * <p>The player is the gametest's placeholder dev account; the HUD is hidden in every picture but the screen's.
 */
@SuppressWarnings("UnstableApiUsage")
public final class PlannerClientGameTest implements FabricClientGameTest {

    private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    private static final int RIGHT = InputConstants.MOUSE_BUTTON_RIGHT;
    /** The height of feet on the flat test world. */
    private static final int Y = -60;
    private static final double EYES = 1.62;
    /** The north-west corner of the small room that is saved. */
    private static final BlockPos MODEL = new BlockPos(5, Y, 5);
    /** The places on the screen, from its own corner (see RoomPlannerScreen). */
    private static final int RIGHT_COLUMN = 242;
    private static final int TAB = 31;

    private ClientGameTestContext context;
    private TestInput input;
    private TestServerContext server;

    @Override
    public void runTest(ClientGameTestContext client) {
        if (!Boolean.getBoolean("neroland.planner.test")) {
            return; // another client game test run of this source set
        }
        String pictures = System.getProperty("neroland.planner.pictures", "");
        context = client;
        input = client.getInput();
        try (TestSingleplayerContext world = client.worldBuilder().adjustSettings(settings -> {
            settings.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE);
            settings.setAllowCommands(true);
        }).create()) {
            server = world.getServer();
            world.getConnection().waitForChunksRender();
            input.resizeWindow(1280, 720);
            client.runOnClient(mc -> {
                mc.options.guiScale().set(3);
                mc.options.bobView().set(false);
                mc.resizeGui();
            });
            command("gamerule send_command_feedback false");
            command("gamerule advance_time false");
            command("gamerule advance_weather false");
            command("gamerule spawn_mobs false");
            command("weather clear");
            command("time set noon");
            if (!"only".equals(pictures)) {
                play();
                System.out.println("[planner-test] every step passed");
            }
            if (!pictures.isEmpty()) {
                new PlannerPictures(this, world, Path.of(System.getProperty("neroland.planner.outDir"))).take();
            }
        }
    }

    // --- the play ------------------------------------------------------------------------------------

    private void play() {
        buildModel();
        command("gamemode survival @a");
        command("clear @a");
        command("give @a nerodecor:room_planner");

        // Marks: one corner and a change of mind, then both.
        stand(6.5, 4, MODEL);
        use();
        check("the first corner is marked", marks() != null && marks().first().equals(MODEL) && marks().second().isEmpty());
        look(6.5, Y + 40, 20);
        sneakUse();
        check("sneaking in the air forgets the marks", marks() == null);
        BlockPos top = MODEL.offset(2, 2, 2);
        stand(6.5, 4, MODEL);
        use();
        stand(7.7, 4, top);
        use();
        check("two corners are marked", marks() != null && marks().first().equals(MODEL)
                && marks().second().equals(Optional.of(top)));

        // Save it under a typed name.
        openScreen();
        click(100, 83);
        input.typeChars("Test Hut");
        context.waitTicks(2);
        picture("save");
        click(150, 132);
        await("the room is saved", mc -> room(mc) != null);
        Plan saved = room().plan();
        check("name " + saved.name(), "Test Hut".equals(saved.name()));
        check("13 blocks, not " + saved.cells().size(), saved.cells().size() == 13);
        check("3 x 3 x 3", saved.sizeX() == 3 && saved.sizeY() == 3 && saved.sizeZ() == 3);

        // Out as a code, off the planner, and back in.
        tab(2);
        context.runOnClient(mc -> mc.keyboardHandler.setClipboard(""));
        click(150, codeButton(true));
        String code = context.computeOnClient(mc -> mc.keyboardHandler.getClipboard());
        check("a share code is copied", code != null && code.startsWith("NP1-"));
        tab(3);
        click(RIGHT_COLUMN, 155);
        await("the planner is empty after Put away", mc -> held(mc).getItem() == PlannerContent.ROOM_PLANNER.get()
                && PlannerContent.PLAN.get(held(mc)) == null);
        tab(2);
        context.runOnClient(mc -> mc.keyboardHandler.setClipboard(code.substring(0, code.length() - 3)));
        click(150, codeButton(false));
        context.waitTicks(10);
        check("a damaged code is refused", room() == null);
        context.runOnClient(mc -> mc.keyboardHandler.setClipboard(code));
        click(150, codeButton(false));
        await("the code is read", mc -> room(mc) != null);
        check("the code holds the same room", room().plan().equals(saved));
        closeScreen();

        // It follows; a click sets it down ahead.
        check("the room follows first", spot().origin().isEmpty());
        BlockPos ground = new BlockPos(20, Y - 1, 8);
        stand(20.5, 5, ground);
        use();
        Placement ahead = Placement.ahead(saved, 20, Y, 8, Direction.SOUTH.get2DDataValue(), 0);
        check("the room is set down ahead", ahead.equals(place()));

        // Turn and nudge.
        openScreen();
        click(RIGHT_COLUMN, 51);
        Placement turned = RoomRules.turned(saved, ahead);
        awaitPlace("turned", turned);
        click(264, 69);
        awaitPlace("moved right", turned = turned.moved(-1, 0, 0));
        click(218, 69);
        awaitPlace("moved left", turned = turned.moved(1, 0, 0));
        click(218, 86);
        awaitPlace("moved away", turned = turned.moved(0, 0, 1));
        click(264, 103);
        awaitPlace("moved down", turned = turned.moved(0, -1, 0));
        click(218, 103);
        awaitPlace("moved up", turned = turned.moved(0, 1, 0));
        click(264, 86);
        awaitPlace("moved closer", turned = turned.moved(0, 0, -1));

        // Too little: it lays what there is and says so.
        command("give @a minecraft:oak_planks 9");
        command("give @a nerodecor:bed 1");
        context.waitTicks(15);
        click(RIGHT_COLUMN, 128);
        check("the screen closes on Build", context.computeOnClient(mc -> mc.gui.screen() == null));
        finishBuild();
        check("planks and bed are used up", count("minecraft:oak_planks") == 0 && count("nerodecor:bed") == 0);
        check("ten blocks stand, not " + standing(turned), standing(turned) == 10);

        // The rest: a plain chair, and more logs than it needs. A click on a block goes on.
        command("give @a minecraft:oak_log 5");
        command("give @a nerodecor:dining_chair 2");
        context.waitTicks(5);
        stand(20.5, 5, new BlockPos(20, Y - 1, 6));
        use();
        context.waitTicks(40); // three blocks are laid within a few ticks
        check("the building is done", !context.computeOnClient(mc -> PlannerClient.get().building()));
        check("everything stands, not " + standing(turned), standing(turned) == 13);
        check("two logs and a chair are used", count("minecraft:oak_log") == 3 && count("nerodecor:dining_chair") == 1);
        check("the colours and the turn are right", exact(turned));
        check("the planner still holds the room", room() != null && turned.equals(place()));

        // Sneak and click: it follows again, and a click sets it down elsewhere.
        stand(20.5, 5, new BlockPos(20, Y - 1, 6));
        sneakUse();
        await("the room follows again", mc -> spot(mc).origin().isEmpty());
        check("what was built stays", standing(turned) == 13);
        stand(28.5, 5, new BlockPos(28, Y - 1, 8));
        use();
        check("the room is set down elsewhere",
                Placement.ahead(saved, 28, Y, 8, Direction.SOUTH.get2DDataValue(), 0).equals(place()));

        // A ready-made room from the list.
        openScreen();
        click(RIGHT_COLUMN, 155);
        await("the planner is empty again", mc -> room(mc) == null);
        tab(1);
        await("the list has come", mc -> PlannerClient.get().rooms().size() == 8);
        click(80, 44 + 16 + 7);
        await("a ready-made room is picked", mc -> room(mc) != null);
        check("the second room of the list", room().source().readyMade()
                && room().plan().name().equals(PlannerClient.get().rooms().get(1).name()));
        click(RIGHT_COLUMN, 155);
        await("put away", mc -> room(mc) == null);
        closeScreen();
        check("nothing of ours was given or lost", count("minecraft:oak_log") == 3
                && count("nerodecor:dining_chair") == 1 && count("nerodecor:room_planner") == 1);
    }

    /** A floor of 9 planks, a red bed, a red chair and a post of two logs. */
    private void buildModel() {
        onServer(s -> {
            ServerLevel level = s.overworld();
            for (int x = 0; x < 3; x++) {
                for (int z = 0; z < 3; z++) {
                    set(level, MODEL.offset(x, 0, z), "minecraft:oak_planks");
                }
            }
            set(level, MODEL.offset(0, 1, 1), "nerodecor:bed[color=red,facing=south,part=foot]");
            set(level, MODEL.offset(1, 1, 0), "nerodecor:dining_chair[color=red,facing=south]");
            set(level, MODEL.offset(2, 1, 2), "minecraft:oak_log");
            set(level, MODEL.offset(2, 2, 2), "minecraft:oak_log");
            return null;
        });
        context.waitTicks(10);
    }

    private static void set(ServerLevel level, BlockPos pos, String text) {
        for (PlanBlocks.Part part : PlanBlocks.parts(PlanBlocks.state(text))) {
            level.setBlock(pos.offset(part.offset()), part.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    // --- what came of it -----------------------------------------------------------------------------

    void check(String what, boolean good) {
        if (!good) {
            picture("failed");
            throw new AssertionError("[planner-test] wrong: " + what);
        }
        System.out.println("[planner-test] ok: " + what);
    }

    private void await(String what, Predicate<Minecraft> good) {
        for (int i = 0; i < 100 && !context.computeOnClient(good::test); i++) {
            context.waitTick();
        }
        check(what, context.computeOnClient(good::test));
    }

    private void awaitPlace(String what, Placement wanted) {
        await(what, mc -> wanted.equals(place(mc)));
    }

    void finishBuild() {
        await("the building starts", mc -> PlannerClient.get().building());
        for (int i = 0; i < 2000 && context.computeOnClient(mc -> PlannerClient.get().building()); i++) {
            context.waitTick();
        }
        check("the building ends", !context.computeOnClient(mc -> PlannerClient.get().building()));
        context.waitTicks(5);
    }

    static ItemStack held(Minecraft mc) {
        return mc.player.getMainHandItem();
    }

    private static HeldRoom room(Minecraft mc) {
        return HeldRoom.of(held(mc));
    }

    HeldRoom room() {
        return context.computeOnClient(PlannerClientGameTest::room);
    }

    private RoomMarks marks() {
        return context.computeOnClient(mc -> PlannerContent.MARKS.get(held(mc)));
    }

    private static RoomSpot spot(Minecraft mc) {
        return PlannerContent.SPOT.getOrDefault(held(mc), RoomSpot.FOLLOWS);
    }

    private RoomSpot spot() {
        return context.computeOnClient(PlannerClientGameTest::spot);
    }

    private static Placement place(Minecraft mc) {
        HeldRoom room = room(mc);
        return room == null ? null : RoomBlocks.fixed(spot(mc), room.plan(), mc.level);
    }

    Placement place() {
        return context.computeOnClient(PlannerClientGameTest::place);
    }

    private int count(String id) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
        return onServer(s -> player(s).getInventory().countItem(item));
    }

    private int standing(Placement place) {
        HeldRoom room = room();
        return onServer(s -> {
            int found = 0;
            for (Plan.Cell cell : room.plan().cells()) {
                BlockState wanted = PlanBlocks.turned(room.states().get(cell.block()), place.turns());
                if (RoomBlocks.look(s.overworld(), RoomBlocks.at(place, cell), wanted) == RoomBlocks.Now.STANDS) {
                    found++;
                }
            }
            return found;
        });
    }

    /** Every block of the room in exactly the state of the plan, paint included. */
    private boolean exact(Placement place) {
        HeldRoom room = room();
        return onServer(s -> {
            for (Plan.Cell cell : room.plan().cells()) {
                BlockState wanted = PlanBlocks.turned(room.states().get(cell.block()), place.turns());
                for (PlanBlocks.Part part : PlanBlocks.parts(wanted)) {
                    BlockState there = s.overworld().getBlockState(RoomBlocks.at(place, cell).offset(part.offset()));
                    if (!there.equals(part.state())) {
                        System.out.println("[planner-test] " + there + " instead of " + part.state());
                        return false;
                    }
                }
            }
            return true;
        });
    }

    // --- hands ---------------------------------------------------------------------------------------

    static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().get(0);
    }

    <T> T onServer(Function<MinecraftServer, T> what) {
        return server.computeOnServer(what::apply);
    }

    void command(String line) {
        server.runCommand(line);
    }

    /** Stands on the ground at ({@code x}, {@code z}) and aims at the middle of {@code at} (of its top, in the ground); fails if that isn't hit. */
    void stand(double x, double z, BlockPos at) {
        Vec3 way = new Vec3(at.getX() + 0.5, at.getY() < Y ? Y : at.getY() + 0.5, at.getZ() + 0.5)
                .subtract(x, Y + EYES, z);
        face(x, z, way);
        context.waitTicks(8);
        check("aims at " + at.toShortString(), context.computeOnClient(mc -> mc.hitResult instanceof BlockHitResult hit
                && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK && hit.getBlockPos().equals(at)));
    }

    /** Turns to ({@code x}, {@code y}, {@code z}) without a step. */
    private void look(double x, double y, double z) {
        Vec3 feet = context.computeOnClient(mc -> mc.player.position());
        face(feet.x, feet.z, new Vec3(x, y, z).subtract(feet.x, Y + EYES, feet.z));
        context.waitTicks(8);
    }

    private void face(double x, double z, Vec3 way) {
        double yaw = Math.toDegrees(Math.atan2(-way.x, way.z));
        double pitch = -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z)));
        command(String.format(java.util.Locale.ROOT, "tp @a %.3f %d %.3f %.3f %.3f", x, Y, z, yaw, pitch));
    }

    void use() {
        input.pressMouse(RIGHT);
        context.waitTicks(8);
    }

    private void sneakUse() {
        input.holdKey(options -> options.keyShift);
        context.waitTicks(4);
        use();
        input.releaseKey(options -> options.keyShift);
        context.waitTicks(4);
    }

    void openScreen() {
        look(20, Y + 40, 20);
        use();
        await("the screen opens", mc -> mc.gui.screen() instanceof RoomPlannerScreen);
        context.waitTicks(4);
    }

    void closeScreen() {
        input.pressKey(InputConstants.KEY_ESCAPE);
        await("Escape closes the screen", mc -> mc.gui.screen() == null);
        context.waitTicks(6);
    }

    void tab(int number) {
        click(12 + number * 70 + 33, TAB);
        context.waitTicks(2);
    }

    /** The middle of the copy or the paste button: both stand below words that wrap. */
    private int codeButton(boolean copy) {
        int first = 48 + 11 * wraps("code.copy.note") + 3;
        return (copy ? first : first + 30 + 11 * wraps("code.paste.note") + 3) + 9;
    }

    private int wraps(String key) {
        return context.computeOnClient(mc -> {
            String rest = net.minecraft.network.chat.Component.translatable("gui.nerodecor.room_planner." + key).getString();
            int lines = 0;
            while (!rest.isEmpty() && lines < 3) {
                String part = mc.font.plainSubstrByWidth(rest, 276);
                if (part.length() < rest.length() && part.lastIndexOf(' ') > 0) {
                    part = part.substring(0, part.lastIndexOf(' '));
                }
                rest = rest.substring(part.length()).strip();
                lines++;
            }
            return lines;
        });
    }

    /** Clicks ({@code x}, {@code y}) of the planner's screen, counted from its corner. */
    void click(int x, int y) {
        double[] at = context.computeOnClient(mc -> {
            var window = mc.getWindow();
            double left = (window.getGuiScaledWidth() - 300) / 2;
            double top = Math.max(2, (window.getGuiScaledHeight() - 212) / 2);
            return new double[] {(left + x + 0.5) * window.getScreenWidth() / window.getGuiScaledWidth(),
                (top + y + 0.5) * window.getScreenHeight() / window.getGuiScaledHeight()};
        });
        input.setCursorPos(at[0], at[1]);
        context.waitTicks(2);
        input.pressMouse(LEFT);
        context.waitTicks(4);
    }

    /** A picture for whoever looks into a failure, in the run directory. */
    void picture(String name) {
        context.takeScreenshot(TestScreenshotOptions.of("planner_" + name).disableCounterPrefix());
    }

    ClientGameTestContext context() {
        return context;
    }
}
