package za.co.neroland.nerodecor.content.block.furniture;

import java.util.function.UnaryOperator;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A piece of furniture of two blocks, which are painted, switched and taken away together. */
public interface TwoPartBlock {

    /** Where the other half of the piece whose half {@code state} stands at {@code pos} belongs. */
    BlockPos otherPart(BlockState state, BlockPos pos);

    /** Whether the two states are the two different halves of one kind of piece. */
    boolean isPair(BlockState one, BlockState other);

    /** Whether this half is the one that drops the item. */
    boolean dropsItem(BlockState state);

    /** Changes both halves of the piece at {@code pos}. */
    static void change(Level level, BlockPos pos, UnaryOperator<BlockState> change) {
        BlockState state = level.getBlockState(pos);
        level.setBlock(pos, change.apply(state), Block.UPDATE_ALL);
        changeOther(level, pos, state, change);
    }

    /** Changes the half that belongs to {@code state} at {@code pos}, if there is one. */
    static void changeOther(Level level, BlockPos pos, BlockState state, UnaryOperator<BlockState> change) {
        if (state.getBlock() instanceof TwoPartBlock piece) {
            BlockPos at = piece.otherPart(state, pos);
            BlockState other = level.getBlockState(at);
            if (piece.isPair(state, other)) {
                level.setBlock(at, change.apply(other), Block.UPDATE_ALL);
            }
        }
    }

    /** In creative the half that would drop the item goes first, without a drop, as vanilla does with beds and doors. */
    static void brokenBy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level.isClientSide() || !player.isCreative() || !(state.getBlock() instanceof TwoPartBlock piece)
                || piece.dropsItem(state)) {
            return;
        }
        BlockPos at = piece.otherPart(state, pos);
        BlockState other = level.getBlockState(at);
        if (piece.isPair(state, other)) {
            level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            level.levelEvent(player, 2001, at, Block.getId(other));
        }
    }
}
