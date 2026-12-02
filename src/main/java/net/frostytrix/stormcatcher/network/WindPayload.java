package net.frostytrix.stormcatcher.network;

import io.netty.buffer.ByteBuf;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: the world's wind (heading in yaw degrees, strength 0..1), for projectile drift and elytra. */
public record WindPayload(float angle, float strength) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<WindPayload> TYPE = new CustomPacketPayload.Type<>(Stormcatcher.id("wind"));
    public static final StreamCodec<ByteBuf, WindPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, WindPayload::angle,
            ByteBufCodecs.FLOAT, WindPayload::strength,
            WindPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
