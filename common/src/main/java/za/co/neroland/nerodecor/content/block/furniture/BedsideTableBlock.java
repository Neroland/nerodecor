package za.co.neroland.nerodecor.content.block.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerodecor.content.block.gantry.ModelShapes;

/** Bedside Table with a drawer that opens for show. */
public class BedsideTableBlock extends FurnitureBlock {

    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private static final VoxelShape SHAPE = ModelShapes.box(1, 0, 2, 15, 16, 16);

    public BedsideTableBlock(Properties properties) {
        super(properties);
        bakeShapes();
    }

    @Override
    protected Property<?>[] stateProperties() {
        return painted(OPEN);
    }

    @Override
    protected VoxelShape north(BlockState state) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!FurnitureUse.emptyHand(player)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            boolean open = !state.getValue(OPEN);
            level.setBlock(pos, state.setValue(OPEN, open), Block.UPDATE_ALL);
            FurnitureUse.sound(level, pos, open ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE, 1.3F);
        }
        return InteractionResult.SUCCESS;
    }
}
