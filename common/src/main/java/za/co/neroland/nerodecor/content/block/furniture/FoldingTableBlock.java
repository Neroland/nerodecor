package za.co.neroland.nerodecor.content.block.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import za.co.neroland.nerodecor.content.block.gantry.ModelShapes;

/**
 * Folding Table: folds down from the wall at its back. It stays down while anything stands on it, and up while somebody
 * is in the way.
 */
public class FoldingTableBlock extends FurnitureBlock {

    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    private static final VoxelShape UNFOLDED = ModelShapes.or(
            ModelShapes.box(0, 14, 0, 16, 16, 16),
            ModelShapes.box(0, 0, 14, 16, 14, 16));
    private static final VoxelShape FOLDED = ModelShapes.box(0, 0, 13.4, 16, 16, 16);

    public FoldingTableBlock(Properties properties) {
        super(properties);
        bakeShapes();
    }

    @Override
    protected Property<?>[] stateProperties() {
        return painted(OPEN);
    }

    @Override
    protected VoxelShape north(BlockState state) {
        return state.getValue(OPEN) ? UNFOLDED : FOLDED;
    }

    /** Whether the table at {@code pos} can be folded or unfolded now. */
    public static boolean canMove(Level level, BlockPos pos, boolean open) {
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        if (open) {
            return level.getBlockState(pos.above()).isAir()
                    && level.getEntities((Entity) null, new AABB(x, y + 1, z, x + 1, y + 1.1, z + 1)).isEmpty();
        }
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(x, y, z, x + 1, y + 1, z + 1)).isEmpty();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!FurnitureUse.emptyHand(player)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            boolean open = state.getValue(OPEN);
            if (canMove(level, pos, open)) {
                level.setBlock(pos, state.setValue(OPEN, !open), Block.UPDATE_ALL);
                FurnitureUse.sound(level, pos,
                        open ? SoundEvents.IRON_TRAPDOOR_CLOSE : SoundEvents.IRON_TRAPDOOR_OPEN, 1.1F);
            } else {
                FurnitureUse.sound(level, pos, SoundEvents.LEVER_CLICK, 0.6F);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
