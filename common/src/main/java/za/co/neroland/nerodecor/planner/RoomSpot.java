package za.co.neroland.nerodecor.planner;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

//? if >=1.20.5 {
import io.netty.buffer.ByteBuf;
//?}
import net.minecraft.core.BlockPos;
//? if >=1.20.5 {
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
//?}

/**
 * Where a room is to stand.
 *
 * @param dimension the world it is set down in, or empty
 * @param origin    its lowest corner once set down; empty while it follows the player
 * @param turns     quarter turns: of the room once set down, or added to the player's view while it follows
 */
public record RoomSpot(String dimension, Optional<BlockPos> origin, int turns) {

    public static final RoomSpot FOLLOWS = new RoomSpot("", Optional.empty(), 0);

    public static final Codec<RoomSpot> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("dimension", "").forGetter(RoomSpot::dimension),
            BlockPos.CODEC.optionalFieldOf("origin").forGetter(RoomSpot::origin),
            Codec.INT.optionalFieldOf("turns", 0).forGetter(RoomSpot::turns)).apply(i, RoomSpot::new));

    //? if >=1.20.5 {
    public static final StreamCodec<ByteBuf, RoomSpot> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, RoomSpot::dimension,
            ByteBufCodecs.optional(BlockPos.STREAM_CODEC), RoomSpot::origin,
            ByteBufCodecs.VAR_INT, RoomSpot::turns, RoomSpot::new);
    //?}

    public RoomSpot {
        turns = Math.floorMod(turns, 4);
    }

    /** Whether the room is set down in the world {@code here}. */
    public boolean fixed(String here) {
        return origin.isPresent() && dimension.equals(here);
    }
}
