package net.frostytrix.stormcatcher.network;

import io.netty.buffer.ByteBuf;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: how many Lichtenberg Marks the entity with this network id carries, for the skin overlay. */
public record LichtenbergMarksPayload(int entityId, int marks) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<LichtenbergMarksPayload> TYPE = new CustomPacketPayload.Type<>(Stormcatcher.id("lichtenberg_marks"));
    public static final StreamCodec<ByteBuf, LichtenbergMarksPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, LichtenbergMarksPayload::entityId,
            ByteBufCodecs.VAR_INT, LichtenbergMarksPayload::marks,
            LichtenbergMarksPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
