package za.co.neroland.nerodecor.content.block.furniture;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import za.co.neroland.nerodecor.content.item.ChromaLinkerItem;
import za.co.neroland.nerodecor.content.item.PaintGunItem;

/** What every piece of furniture asks before it answers a use. */
final class FurnitureUse {

    private FurnitureUse() {
    }

    /** Furniture is switched with an empty hand, so a held item can still be placed on it or used on it. */
    static boolean emptyHand(Player player) {
        return player.getMainHandItem().isEmpty();
    }

    /** A held Paint Gun or Chroma Linker works on the block instead of opening it. */
    static boolean holdsTool(Player player) {
        Item held = player.getMainHandItem().getItem();
        return held instanceof PaintGunItem || held instanceof ChromaLinkerItem;
    }

    static void sound(Level level, BlockPos pos, SoundEvent sound, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.6F, pitch);
    }
}
