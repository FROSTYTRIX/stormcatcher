package net.frostytrix.stormcatcher.network;

import io.netty.buffer.ByteBuf;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: "I just used my Cloud in a Bottle jump". It carries no data; the server re-checks everything. */
public record CloudJumpPayload() implements CustomPacketPayload {
    public static final CloudJumpPayload INSTANCE = new CloudJumpPayload();
    public static final CustomPacketPayload.Type<CloudJumpPayload> TYPE = new CustomPacketPayload.Type<>(Stormcatcher.id("cloud_jump"));
    public static final StreamCodec<ByteBuf, CloudJumpPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
