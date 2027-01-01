package za.co.neroland.nerodecor.content.block.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerodecor.content.block.gantry.ModelShapes;

/**
 * Floor Lamp: a pole with the lamp on top. Either half switches it. Only the upper half glows, so a Chroma Hub controls
 * that one ({@link #lamp}).
 */
public class FloorLampBlock extends TallFurnitureBlock {

    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private static final VoxelShape POLE = ModelShapes.or(
            ModelShapes.box(4, 0, 4, 12, 1, 12),
            ModelShapes.box(7, 1, 7, 9, 16, 9));
    private static final VoxelShape LAMP = ModelShapes.or(
            ModelShapes.box(7, 0, 7, 9, 6, 9),
            ModelShapes.box(4, 5, 4, 12, 15, 12));

    public FloorLampBlock(Properties properties) {
        super(properties);
        bakeShapes();
    }

    /** The light of a state. */
    public static int light(BlockState state) {
        return state.getValue(LIT) && !lower(state) ? 14 : 0;
    }

    /** Whether {@code state} is the pole, which has nothing a Chroma Hub could colour. */
    public static boolean isPole(BlockState state) {
        return state.getBlock() instanceof FloorLampBlock && lower(state);
    }

    /** The block a Chroma Hub means at {@code pos}: the lamp for the pole below it, else {@code pos} itself. */
    public static BlockPos lamp(LevelReader level, BlockPos pos) {
        return isPole(level.getBlockState(pos)) ? pos.above() : pos;
    }

    @Override
    protected boolean hasFront() {
        return false;
    }

    @Override
    protected Property<?>[] stateProperties() {
        return painted(HALF, LIT);
    }

    @Override
    protected VoxelShape north(BlockState state) {
        return lower(state) ? POLE : LAMP;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!FurnitureUse.emptyHand(player)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            boolean lit = !state.getValue(LIT);
            TwoPartBlock.change(level, pos, s -> s.setValue(LIT, lit));
            FurnitureUse.sound(level, pos, SoundEvents.LEVER_CLICK, lit ? 1.2F : 1.0F);
        }
        return InteractionResult.SUCCESS;
    }
}
