package za.co.neroland.nerodecor.content.block.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Kitchen Counter: joins round corners like stairs; an empty hand changes what is under the worktop. */
public class CounterBlock extends FurnitureBlock {

    public CounterBlock(Properties properties) {
        super(properties);
        bakeShapes();
    }

    @Override
    protected Property<?>[] stateProperties() {
        return painted(SHAPE, Looks.Counter.LOOK);
    }

    @Override
    protected VoxelShape north(BlockState state) {
        return Shapes.block();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!FurnitureUse.emptyHand(player)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, state.cycle(Looks.Counter.LOOK), Block.UPDATE_ALL);
            FurnitureUse.sound(level, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }
}
