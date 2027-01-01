package za.co.neroland.nerodecor.planner;

import java.util.Optional;
import java.util.function.Consumer;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
//? if <1.21.2 {
/*import net.minecraft.world.InteractionResultHolder;
*///?}
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import za.co.neroland.nerolandcore.plan.Placement;
import za.co.neroland.nerolandcore.plan.Plan;

/**
 * The Room Planner: saves a room and builds it again somewhere else, from what the player carries.
 *
 * <p>Empty: two clicks on blocks mark a room, the next starts again. With a room: a click on a block sets the see-through
 * room down, the next builds it. Used in the air it opens its screen; sneaking, it forgets the marks or the spot.
 */
public class RoomPlannerItem extends Item {

    public RoomPlannerItem(Properties properties) {
        super(properties);
    }

    /** Wipes the room, the spot and the marks. */
    public static void forget(ItemStack stack) {
        PlannerContent.PLAN.remove(stack);
        PlannerContent.MARKS.remove(stack);
        PlannerContent.SPOT.remove(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getPlayer() instanceof ServerPlayer player) || !(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();
        if (!PlannerConfig.ENABLED.get()) {
            PlannerBuilder.tell(player, "off");
            return InteractionResult.FAIL;
        }
        if (PlannerContent.PLAN.get(stack) == null) {
            mark(player, level, stack, context.getClickedPos().immutable());
            return InteractionResult.SUCCESS;
        }
        HeldRoom room = HeldRoom.of(stack);
        if (room == null) {
            PlannerBuilder.tell(player, "unreadable");
            return InteractionResult.FAIL;
        }
        RoomSpot spot = PlannerContent.SPOT.getOrDefault(stack, RoomSpot.FOLLOWS);
        if (!spot.fixed(RoomBlocks.here(level))) {
            Placement place = RoomBlocks.follow(level, room.plan(), context.getClickedPos(), context.getClickedFace(),
                    context.getHorizontalDirection(), spot.origin().isPresent() ? 0 : spot.turns());
            PlannerContent.SPOT.set(stack, PlannerActions.spot(player, place));
            PlannerBuilder.tell(player, "set_down");
        } else if (player.isShiftKeyDown()) {
            lift(player, stack);
        } else {
            PlannerBuilder.start(player, stack);
        }
        return InteractionResult.SUCCESS;
    }

    private static void mark(ServerPlayer player, ServerLevel level, ItemStack stack, BlockPos pos) {
        if (!PlannerActions.mayCopy(player, level, pos)) {
            PlannerBuilder.tell(player, "protected");
            return;
        }
        RoomMarks marks = RoomMarks.click(PlannerContent.MARKS.get(stack), RoomBlocks.here(level), pos);
        PlannerContent.MARKS.set(stack, marks);
        if (marks.second().isEmpty()) {
            PlannerBuilder.tell(player, "first");
            return;
        }
        long x = Math.abs((long) pos.getX() - marks.first().getX()) + 1;
        long y = Math.abs((long) pos.getY() - marks.first().getY()) + 1;
        long z = Math.abs((long) pos.getZ() - marks.first().getZ()) + 1;
        PlannerBuilder.tell(player, "second", x, y, z);
    }

    private static void lift(ServerPlayer player, ItemStack stack) {
        PlannerBuilder.stop(player);
        PlannerContent.SPOT.set(stack, new RoomSpot("", Optional.empty(), 0));
        PlannerBuilder.tell(player, "lifted");
    }

    //? if >=1.21.2 {
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
    //?} else {
    /*@Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        useResult(level, player, hand);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    private InteractionResult useResult(Level level, Player player, InteractionHand hand) {
    *///?}
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            if (level.isClientSide()) {
                PlannerClientHook.open(hand);
            }
        } else if (player instanceof ServerPlayer server) {
            RoomSpot spot = PlannerContent.SPOT.get(stack);
            if (spot != null && spot.origin().isPresent()) {
                lift(server, stack);
            } else if (PlannerContent.MARKS.get(stack) != null) {
                PlannerContent.MARKS.remove(stack);
                PlannerBuilder.tell(server, "wiped");
            }
        }
        return InteractionResult.SUCCESS;
    }

    // --- looks ---------------------------------------------------------------------------------------

    //? if >=1.21.5 {
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
            net.minecraft.world.item.component.TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        lines(stack, tooltip);
    }
    //?} else {
    /*@Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, java.util.List<Component> tooltip,
            TooltipFlag flag) {
        lines(stack, tooltip::add);
    }
    *///?}

    private static void lines(ItemStack stack, Consumer<Component> tooltip) {
        HeldRoom room = HeldRoom.of(stack);
        if (room != null) {
            Plan plan = room.plan();
            tooltip.accept(RoomNames.show(plan).copy().withStyle(ChatFormatting.AQUA));
            tooltip.accept(grey(Component.translatable("tooltip.nerodecor.room_planner.size", plan.sizeX(), plan.sizeY(),
                    plan.sizeZ(), plan.cells().size())));
            tooltip.accept(grey(Component.translatable(PlannerContent.SPOT.getOrDefault(stack, RoomSpot.FOLLOWS).origin()
                    .isPresent() ? "tooltip.nerodecor.room_planner.set_down" : "tooltip.nerodecor.room_planner.room")));
        } else if (PlannerContent.PLAN.get(stack) != null) {
            tooltip.accept(grey(Component.translatable("message.nerodecor.room_planner.unreadable")));
        } else {
            tooltip.accept(grey(Component.translatable("tooltip.nerodecor.room_planner.empty")));
            tooltip.accept(grey(Component.translatable("tooltip.nerodecor.room_planner.screen")));
        }
    }

    private static Component grey(Component line) {
        return line.copy().withStyle(ChatFormatting.GRAY);
    }
}
