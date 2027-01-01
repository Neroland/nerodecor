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

/** The corners marked with an empty Room Planner, and the world they are in. */
public record RoomMarks(String dimension, BlockPos first, Optional<BlockPos> second) {

    public static final Codec<RoomMarks> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("dimension").forGetter(RoomMarks::dimension),
            BlockPos.CODEC.fieldOf("first").forGetter(RoomMarks::first),
            BlockPos.CODEC.optionalFieldOf("second").forGetter(RoomMarks::second)).apply(i, RoomMarks::new));

    //? if >=1.20.5 {
    public static final StreamCodec<ByteBuf, RoomMarks> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, RoomMarks::dimension, BlockPos.STREAM_CODEC, RoomMarks::first,
            ByteBufCodecs.optional(BlockPos.STREAM_CODEC), RoomMarks::second, RoomMarks::new);
    //?}

    /** One more click: the first corner, then the second, then from the start again. */
    public static RoomMarks click(RoomMarks had, String dimension, BlockPos at) {
        return had == null || had.second().isPresent() || !had.dimension().equals(dimension)
                ? new RoomMarks(dimension, at, Optional.empty())
                : new RoomMarks(dimension, had.first(), Optional.of(at));
    }
}
