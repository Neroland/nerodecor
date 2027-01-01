package za.co.neroland.nerodecor.command.showroom;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import za.co.neroland.nerodecor.NeroDecorCommon;
import za.co.neroland.nerodecor.planner.HeldRoom;
import za.co.neroland.nerodecor.planner.ReadyRooms;
import za.co.neroland.nerodecor.planner.RoomBlocks;
import za.co.neroland.nerolandcore.plan.Placement;
import za.co.neroland.nerolandcore.plan.Plan;
import za.co.neroland.nerolandcore.plan.PlanBlocks;

/**
 * NeroDecor's ready-made rooms, built whole in a row running east, each with its front to a path on the north side and a
 * sign with its name. Nobody owns anything in it and nothing is saved.
 */
public final class RoomGallery {

    private static final int PLACE = 2 | 16;
    private static final int PATH = 4;
    private static final int GAP = 2;

    /** Where everything goes: both corners of the box, and a place for each room. */
    public record Layout(BlockPos min, BlockPos max, List<ReadyRooms.ReadyRoom> rooms, List<Placement> places) {
    }

    public record Result(int placed, List<String> errors) {
    }

    private RoomGallery() {
    }

    /** Lays the rooms out from {@code at}, the corner of the path in the north-west; {@code at} is where feet would be. */
    public static Layout layout(ServerLevel level, BlockPos at) {
        List<ReadyRooms.ReadyRoom> rooms = new ArrayList<>();
        List<Placement> places = new ArrayList<>();
        int x = at.getX() + 1;
        int depth = 1;
        int height = 3;
        for (ReadyRooms.ReadyRoom room : ReadyRooms.all(level.getServer())) {
            if (!NeroDecorCommon.MOD_ID.equals(room.id().getNamespace())) {
                continue;
            }
            Plan plan = room.plan();
            // The room's own floor lies level with the path.
            Placement place = Placement.at(plan, x, at.getY() - 1, at.getZ() + PATH, 2 - plan.front());
            rooms.add(room);
            places.add(place);
            x += place.width() + GAP;
            depth = Math.max(depth, place.depth());
            height = Math.max(height, place.height());
        }
        return new Layout(at.below(), new BlockPos(x - GAP + 1, at.getY() + height + 1, at.getZ() + PATH + depth),
                rooms, places);
    }

    public static boolean fits(ServerLevel level, Layout layout) {
        return !level.isOutsideBuildHeight(layout.min()) && !level.isOutsideBuildHeight(layout.max());
    }

    /** Clears the box and builds every room. */
    public static Result build(ServerLevel level, Layout layout) {
        Showroom.clearBox(level, layout.min(), layout.max());
        List<String> errors = new ArrayList<>();
        int placed = 0;
        var index = Showroom.index();
        BlockState path = net.minecraft.world.level.block.Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(layout.min(), new BlockPos(layout.max().getX(), layout.min().getY(),
                layout.max().getZ()))) {
            level.setBlock(pos, path, PLACE);
            placed++;
        }
        for (int i = 0; i < layout.rooms().size(); i++) {
            ReadyRooms.ReadyRoom room = layout.rooms().get(i);
            Placement place = layout.places().get(i);
            placed += room(level, room, place, errors);
            BlockPos label = new BlockPos(place.originX(), layout.min().getY() + 1, place.originZ() - 2);
            for (String spec : List.of("holo_plinth", "holo_sign[facing=north]")) {
                Showroom.Spec block = Showroom.parse(spec, index, errors, "room label");
                if (block != null) {
                    level.setBlock(label, block.state(), PLACE);
                    placed++;
                }
                label = label.above();
            }
            Plan plan = room.plan();
            Showroom.sign(level, label.below(), words(room.id().getPath()),
                    plan.sizeX() + " x " + plan.sizeY() + " x " + plan.sizeZ(), errors);
        }
        return new Result(placed, errors);
    }

    private static int room(ServerLevel level, ReadyRooms.ReadyRoom room, Placement place, List<String> errors) {
        for (String missing : PlanBlocks.missing(room.plan())) {
            errors.add(room.id() + ": no block " + missing);
        }
        List<BlockState> states = HeldRoom.statesOf(room.plan());
        List<BlockPos> single = new ArrayList<>();
        int placed = 0;
        for (Plan.Cell cell : room.plan().cells()) {
            BlockState state = states.get(cell.block());
            if (state == null) {
                continue;
            }
            BlockPos pos = RoomBlocks.at(place, cell);
            List<PlanBlocks.Part> parts = PlanBlocks.parts(PlanBlocks.turned(state, place.turns()));
            for (PlanBlocks.Part part : parts) {
                level.setBlock(pos.offset(part.offset()), part.state(), PLACE);
                placed++;
            }
            if (parts.size() == 1) {
                single.add(pos);
            }
        }
        // Fences, panes and the like join up once everything stands.
        for (BlockPos pos : single) {
            BlockState state = level.getBlockState(pos);
            BlockState joined = Block.updateFromNeighbourShapes(state, level, pos);
            if (joined != state && !joined.isAir()) {
                level.setBlock(pos, joined, PLACE);
            }
        }
        return placed;
    }

    /** {@code mess_room} as "MESS ROOM". */
    private static String words(String id) {
        return id.substring(id.lastIndexOf('/') + 1).replace('_', ' ').toUpperCase(Locale.ROOT);
    }
}
