package net.frostytrix.stormcatcher.network;

import io.netty.buffer.ByteBuf;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: ticks until the next thunderstorm (0 when none is coming soon), for the gathering gloom. */
public record ForecastPayload(int ticksUntilStorm) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ForecastPayload> TYPE = new CustomPacketPayload.Type<>(Stormcatcher.id("forecast"));
    public static final StreamCodec<ByteBuf, ForecastPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ForecastPayload::ticksUntilStorm,
            ForecastPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
