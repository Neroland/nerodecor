package za.co.neroland.nerodecor.planner;

import java.nio.ByteBuffer;
import java.util.Arrays;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;

//? if >=1.20.5 {
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
//?}

/**
 * The room a Room Planner holds: a packed Core plan (blocks and a name; never a player, a place or a date), and whether it
 * came from the list of ready-made rooms.
 */
public record RoomPlan(byte[] data, boolean readyMade) {

    /** No room within the limits comes near this; a larger one is refused. */
    public static final int MAX_BYTES = 24 * 1024;

    private static final Codec<byte[]> BYTES = Codec.BYTE_BUFFER.comapFlatMap(buffer -> {
        if (buffer.remaining() > MAX_BYTES) {
            return DataResult.error(() -> "room plan too large");
        }
        byte[] bytes = new byte[buffer.remaining()];
        buffer.get(bytes);
        return DataResult.success(bytes);
    }, ByteBuffer::wrap);

    public static final Codec<RoomPlan> CODEC = RecordCodecBuilder.create(i -> i.group(
            BYTES.fieldOf("plan").forGetter(RoomPlan::data),
            Codec.BOOL.optionalFieldOf("ready_made", false).forGetter(RoomPlan::readyMade)).apply(i, RoomPlan::new));

    //? if >=1.20.5 {
    public static final StreamCodec<ByteBuf, RoomPlan> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.byteArray(MAX_BYTES), RoomPlan::data, ByteBufCodecs.BOOL, RoomPlan::readyMade, RoomPlan::new);
    //?}

    public RoomPlan {
        data = data.clone();
    }

    @Override
    public byte[] data() {
        return data.clone();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RoomPlan other && other.readyMade == readyMade && Arrays.equals(other.data, data);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(data) * 2 + (readyMade ? 1 : 0);
    }

    @Override
    public String toString() {
        return "RoomPlan[" + data.length + " bytes]";
    }
}
