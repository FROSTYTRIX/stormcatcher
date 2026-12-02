package net.frostytrix.stormcatcher.network;

import net.frostytrix.stormcatcher.progression.LichtenbergMarks;
import net.frostytrix.stormcatcher.weather.CloudJump;
import net.frostytrix.stormcatcher.weather.Foreshadowing;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.Wind;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Custom packets. Bump {@link #PROTOCOL_VERSION} whenever a payload's wire format changes. */
public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "5";

    private ModNetwork() {
    }

    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar(PROTOCOL_VERSION)
                .playToServer(CloudJumpPayload.TYPE, CloudJumpPayload.STREAM_CODEC, ModNetwork::handleCloudJump)
                .playToClient(LichtenbergMarksPayload.TYPE, LichtenbergMarksPayload.STREAM_CODEC, ModNetwork::handleLichtenbergMarks)
                .playToClient(WindPayload.TYPE, WindPayload.STREAM_CODEC, ModNetwork::handleWind)
                .playToClient(StormTierPayload.TYPE, StormTierPayload.STREAM_CODEC, ModNetwork::handleStormTier)
                .playToClient(ForecastPayload.TYPE, ForecastPayload.STREAM_CODEC, ModNetwork::handleForecast);
    }

    private static void handleCloudJump(CloudJumpPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> CloudJump.serverJump(context.player()));
    }

    /** Runs on the client; it only touches common classes (the client player's level), never client-only ones. */
    private static void handleLichtenbergMarks(LichtenbergMarksPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> LichtenbergMarks.receive(context.player(), payload));
    }

    /** Runs on the client; the wind is a common class that keeps the client's copy. */
    private static void handleWind(WindPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> Wind.receive(payload));
    }

    /** Runs on the client; the storm front keeps the client's copy of the tier. */
    private static void handleStormTier(StormTierPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> StormFront.receive(payload));
    }

    /** Runs on the client; foreshadowing keeps the client's copy of the countdown. */
    private static void handleForecast(ForecastPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> Foreshadowing.receive(payload));
    }
}
