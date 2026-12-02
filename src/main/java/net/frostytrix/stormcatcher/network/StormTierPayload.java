package net.frostytrix.stormcatcher.network;

import io.netty.buffer.ByteBuf;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: the current storm's tier (its ordinal), for the Conductor Helmet's strike-risk display. */
public record StormTierPayload(int tier) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<StormTierPayload> TYPE = new CustomPacketPayload.Type<>(Stormcatcher.id("storm_tier"));
    public static final StreamCodec<ByteBuf, StormTierPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StormTierPayload::tier,
            StormTierPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
