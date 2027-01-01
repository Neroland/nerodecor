package za.co.neroland.nerodecor.planner;

import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
//? if <26.4 {
/*import net.minecraft.world.level.block.SoundType;
*///?}
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerodecor.chroma.net.ChromaNet;
import za.co.neroland.nerodecor.chroma.server.ChromaGuard;
import za.co.neroland.nerodecor.progression.DecorMilestones;
import za.co.neroland.nerolandcore.plan.Placement;
import za.co.neroland.nerolandcore.plan.Plan;
import za.co.neroland.nerolandcore.plan.PlanBlocks;
import za.co.neroland.nerolandcore.protection.ClaimChecks;

/**
 * Builds rooms on the server, a few blocks a tick, from what the player carries. Only air, grass and the like is ever
 * replaced, protection is asked for every block, and no chunk is loaded.
 *
 * <p>Who builds is known only while they build: in memory, gone when they leave, die, go away or put the planner away.
 */
public final class PlannerBuilder {

    private static final Map<ServerPlayer, Build> BUILDS = new IdentityHashMap<>();
    /** How long a build waits for somebody to step aside, in ticks. */
    private static final int PATIENCE = 100;

    private static final class Build {
        final ServerLevel level;
        final HeldRoom room;
        final RoomSpot spot;
        final Placement place;
        final List<@Nullable BlockState> states;
        final BuildPass pass = new BuildPass();
        int next;
        double credit;
        int age;
        int waited;

        Build(ServerLevel level, HeldRoom room, RoomSpot spot, Placement place) {
            this.level = level;
            this.room = room;
            this.spot = spot;
            this.place = place;
            this.states = HeldRoom.statesOf(room.plan()).stream()
                    .map(state -> state == null ? null : PlanBlocks.turned(state, place.turns())).collect(java.util.stream.Collectors.toList());
        }
    }

    private PlannerBuilder() {
    }

    public static boolean isBuilding(ServerPlayer player) {
        return BUILDS.containsKey(player);
    }

    /** Starts or goes on building the room that is set down with {@code planner}. */
    public static void start(ServerPlayer player, ItemStack planner) {
        ServerLevel level = (ServerLevel) player.level();
        HeldRoom room = HeldRoom.of(planner);
        RoomSpot spot = PlannerContent.SPOT.get(planner);
        Placement place = room == null ? null : RoomBlocks.fixed(spot, room.plan(), level);
        if (room == null || place == null) {
            tell(player, "not_set_down");
            return;
        }
        if (!PlannerConfig.limits().fits(room.plan().sizeX(), room.plan().sizeY(), room.plan().sizeZ())) {
            tell(player, "too_large", PlannerConfig.MAX_SIDE.get());
            return;
        }
        if (!RoomRules.near(place, player.getX(), player.getY(), player.getZ(), RoomRules.REACH)) {
            tell(player, "too_far", RoomRules.REACH);
            return;
        }
        if (isBuilding(player)) {
            return;
        }
        Build build = new Build(level, room, spot, place);
        BUILDS.put(player, build);
        tell(player, "building", RoomNames.show(room.plan()));
        List<String> missing = missingBlocks(room.plan());
        if (!missing.isEmpty()) {
            say(player, Component.translatable("message.nerodecor.room_planner.left_out", room.leftOut(),
                    String.join(", ", missing.subList(0, Math.min(4, missing.size())))
                            + (missing.size() > 4 ? ", ..." : "")));
        }
        progress(player, build, true);
    }

    /** The ids of the blocks that stay out of the room, most often of a mod that isn't installed. */
    public static List<String> missingBlocks(Plan plan) {
        TreeSet<String> ids = new TreeSet<>();
        List<@Nullable BlockState> states = HeldRoom.statesOf(plan);
        for (int i = 0; i < states.size(); i++) {
            if (states.get(i) == null) {
                String text = plan.blocks().get(i);
                int cut = text.indexOf('[');
                ids.add(cut < 0 ? text : text.substring(0, cut));
            }
        }
        return List.copyOf(ids);
    }

    /** Ends the player's build without a word. */
    public static void stop(ServerPlayer player) {
        Build build = BUILDS.remove(player);
        if (build != null) {
            progress(player, build, false);
        }
    }

    /** Once a tick on every server. */
    public static void tick(MinecraftServer server) {
        if (BUILDS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<ServerPlayer, Build>> all = BUILDS.entrySet().iterator();
        while (all.hasNext()) {
            Map.Entry<ServerPlayer, Build> entry = all.next();
            ServerPlayer player = entry.getKey();
            Build build = entry.getValue();
            if (build.level.getServer() != server || player.isRemoved() || !player.isAlive()
                    || player.level() != build.level) {
                all.remove();
                continue;
            }
            if (!goesOn(player, build)) {
                all.remove();
                progress(player, build, false);
            }
        }
    }

    private static boolean goesOn(ServerPlayer player, Build build) {
        if (build.age++ % 10 == 0) {
            if (!PlannerConfig.ENABLED.get() || player.isSpectator() || !carries(player, build)) {
                return false;
            }
            if (!RoomRules.near(build.place, player.getX(), player.getY(), player.getZ(), RoomRules.REACH)) {
                tell(player, "too_far", RoomRules.REACH);
                return false;
            }
            if (build.age > 1) {
                progress(player, build, true);
            }
        }
        if (build.waited > 0 && build.age % 10 != 0) {
            return true;
        }
        build.credit = RoomRules.credit(build.credit, PlannerConfig.SPEED.get());
        List<Plan.Cell> cells = build.room.plan().cells();
        for (int looks = 0; looks < RoomRules.LOOKS && build.credit >= 1; looks++) {
            if (build.next >= cells.size()) {
                BuildPass.Next next = build.pass.end();
                if (next == BuildPass.Next.DONE) {
                    done(player, build);
                    return false;
                }
                if (next == BuildPass.Next.STOP) {
                    BuildPass.Found reason = build.pass.reason();
                    if (reason != BuildPass.Found.OCCUPIED || ++build.waited * 10 > PATIENCE) {
                        stopped(player, build, reason);
                        return false;
                    }
                }
                build.pass.again();
                build.next = 0;
                if (next == BuildPass.Next.STOP) {
                    return true;
                }
            }
            Plan.Cell cell = cells.get(build.next++);
            BuildPass.Found found = cell(player, build, RoomBlocks.at(build.place, cell), build.states.get(cell.block()));
            build.pass.found(found);
            if (found == BuildPass.Found.LAID) {
                build.credit--;
                build.waited = 0;
            }
        }
        return true;
    }

    /** Whether the player still has the planner with this very room, set down at this very spot. */
    private static boolean carries(ServerPlayer player, Build build) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof RoomPlannerItem && build.room.source().equals(PlannerContent.PLAN.get(stack))
                    && build.spot.equals(PlannerContent.SPOT.get(stack))) {
                return true;
            }
        }
        return false;
    }

    // --- one place -----------------------------------------------------------------------------------

    private static boolean mayBuild(ServerPlayer player, ServerLevel level, BlockPos pos) {
        return ChromaGuard.mayEdit(player, level, pos, level.getBlockState(pos))
                && ClaimChecks.mayInteract(player, level, pos);
    }

    private static BuildPass.Found cell(ServerPlayer player, Build build, BlockPos pos, @Nullable BlockState wanted) {
        ServerLevel level = build.level;
        if (wanted == null) {
            return BuildPass.Found.LEFT_OUT;
        }
        List<PlanBlocks.Part> parts = PlanBlocks.parts(wanted);
        for (PlanBlocks.Part part : parts) {
            //? if >=1.21.2 {
            if (!level.isInsideBuildHeight(pos.offset(part.offset()).getY())) {
            //?} else {
            /*if (level.isOutsideBuildHeight(pos.offset(part.offset()))) {
            *///?}
                return BuildPass.Found.BLOCKED;
            }
        }
        switch (RoomBlocks.look(level, pos, wanted)) {
            case NOT_LOADED -> {
                return BuildPass.Found.NOT_LOADED;
            }
            case BLOCKED -> {
                return BuildPass.Found.BLOCKED;
            }
            case STANDS -> {
                repaint(player, level, pos, parts);
                return BuildPass.Found.STANDS;
            }
            default -> {
            }
        }
        for (PlanBlocks.Part part : parts) {
            if (!mayBuild(player, level, pos.offset(part.offset()))) {
                return BuildPass.Found.PROTECTED;
            }
        }
        return lay(player, level, pos, wanted, parts);
    }

    /** Paint and the other looks of a block that stands already are free. */
    private static void repaint(ServerPlayer player, ServerLevel level, BlockPos pos, List<PlanBlocks.Part> parts) {
        for (PlanBlocks.Part part : parts) {
            BlockPos at = pos.offset(part.offset());
            BlockState there = level.getBlockState(at);
            BlockState looks = PlanBlocks.looksOf(there, part.state());
            if (looks != there && mayBuild(player, level, at)) {
                level.setBlock(at, looks, Block.UPDATE_ALL);
            }
        }
    }

    private static BuildPass.Found lay(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState wanted,
            List<PlanBlocks.Part> parts) {
        Item item = wanted.getBlock().asItem();
        int count = PlanBlocks.count(wanted);
        boolean free = player.getAbilities().instabuild;
        if (!free && RoomBlocks.has(player.getInventory(), item) < count) {
            return BuildPass.Found.SHORT;
        }
        BlockState state = parts.size() > 1 ? wanted : Block.updateFromNeighbourShapes(wanted, level, pos);
        if (state.isAir() || !state.canSurvive(level, pos)) {
            return BuildPass.Found.NO_HOLD;
        }
        for (PlanBlocks.Part part : parts) {
            if (RoomBlocks.occupied(level, pos.offset(part.offset()), part.state())) {
                return BuildPass.Found.OCCUPIED;
            }
        }
        if (!level.setBlock(pos, wet(level, pos, state), Block.UPDATE_ALL)) {
            return BuildPass.Found.NO_HOLD;
        }
        if (!free) {
            RoomBlocks.take(player.getInventory(), item, count);
        }
        BlockState laid = level.getBlockState(pos);
        if (laid.is(wanted.getBlock())) {
            laid.getBlock().setPlacedBy(level, pos, laid, player, new ItemStack(item));
        }
        for (PlanBlocks.Part part : parts) {
            BlockPos at = pos.offset(part.offset());
            BlockState there = level.getBlockState(at);
            if (there.is(part.state().getBlock())) {
                BlockState looks = PlanBlocks.looksOf(there, part.state());
                if (looks != there) {
                    level.setBlock(at, looks, Block.UPDATE_ALL);
                }
            } else if (at != pos && level.getBlockState(pos).is(wanted.getBlock()) && there.canBeReplaced()) {
                level.setBlock(at, wet(level, at, part.state()), Block.UPDATE_ALL);
            }
        }
        //? if >=26.4 {
        var sounds = wanted.getSounds(level);
        sounds.placeSound().ifPresent(sound -> level.playSound(null, pos, sound, SoundSource.BLOCKS,
                (sounds.volume() + 1.0F) / 2.0F, sounds.pitch() * 0.8F));
        //?} else {
        /*SoundType sound = wanted.getSoundType();
        level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F,
                sound.getPitch() * 0.8F);
        *///?}
        return BuildPass.Found.LAID;
    }

    private static BlockState wet(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.hasProperty(BlockStateProperties.WATERLOGGED)) {
            return state;
        }
        FluidState fluid = level.getFluidState(pos);
        return state.setValue(BlockStateProperties.WATERLOGGED, fluid.is(Fluids.WATER) && fluid.isSource());
    }

    // --- words ---------------------------------------------------------------------------------------

    private static void done(ServerPlayer player, Build build) {
        say(player, Component.translatable("message.nerodecor.room_planner.done", RoomNames.show(build.room.plan())));
        // A room that stood there already isn't one they built.
        if (build.pass.laid() > 0) {
            DecorMilestones.roomFinished(player, build.room.source().readyMade());
        }
    }

    private static void stopped(ServerPlayer player, Build build, BuildPass.@Nullable Found reason) {
        if (reason == BuildPass.Found.SHORT) {
            say(player, Component.translatable("message.nerodecor.room_planner.short", lacks(player, build)));
            return;
        }
        String key = switch (reason == null ? BuildPass.Found.NO_HOLD : reason) {
            case OCCUPIED -> "occupied";
            case BLOCKED -> "blocked";
            case PROTECTED -> "protected";
            case NOT_LOADED -> "not_loaded";
            default -> "no_hold";
        };
        say(player, Component.translatable("message.nerodecor.room_planner.stopped." + key,
                reason == null ? 1 : Math.max(1, build.pass.count(reason))));
    }

    /** The first few things that are missing, with how many. */
    private static Component lacks(ServerPlayer player, Build build) {
        MutableComponent text = Component.empty();
        int shown = 0;
        int more = 0;
        for (Map.Entry<Item, Integer> need : RoomBlocks.needs(build.level, build.room, build.place).entrySet()) {
            int lack = need.getValue() - RoomBlocks.has(player.getInventory(), need.getKey());
            if (lack <= 0) {
                continue;
            }
            if (shown == 4) {
                more++;
                continue;
            }
            text.append(shown++ == 0 ? "" : ", ").append(lack + " ")
                    .append(new ItemStack(need.getKey()).getHoverName());
        }
        return more == 0 ? text : Component.translatable("message.nerodecor.room_planner.and_more", text, more);
    }

    private static void progress(ServerPlayer player, Build build, boolean building) {
        int total = build.room.plan().cells().size();
        int done = 0;
        for (Plan.Cell cell : build.room.plan().cells()) {
            RoomBlocks.Now now = RoomBlocks.look(build.level, RoomBlocks.at(build.place, cell),
                    build.states.get(cell.block()));
            if (now == RoomBlocks.Now.STANDS) {
                done++;
            } else if (now == RoomBlocks.Now.LEFT_OUT) {
                total--;
            }
        }
        send(player, new PlannerPayloads.Progress(building, done, total));
    }

    private static void send(ServerPlayer player,
            CustomPacketPayload packet) {
        if (player.connection != null) {
            ChromaNet.sendToPlayer(player, packet);
        }
    }

    /** A line above the hotbar. */
    public static void tell(ServerPlayer player, String key, Object... words) {
        if (player.connection != null) {
            player.sendSystemMessage(Component.translatable("message.nerodecor.room_planner." + key, words), true);
        }
    }

    /** A line in the chat, for what a player has to be able to read twice. */
    private static void say(ServerPlayer player, Component line) {
        if (player.connection != null) {
            player.sendSystemMessage(line, false);
        }
    }
}
