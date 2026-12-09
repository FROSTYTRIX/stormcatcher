package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.network.ForecastPayload;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Storms announce themselves. In the last {@link #HORIZON} ticks before a thunderstorm, players in the overworld hear
 * thunder rolling in from far away, more often and from closer as the storm nears. Nothing is struck: it is only sound,
 * sent to each player on their own (and delayed by distance on clients with {@code thunderDelay} on). Clients also get
 * the countdown every {@link #SYNC_INTERVAL} ticks, and at once when they join, and let the daylight gloom over, up to
 * {@link #MAX_GLOOM} darker.
 */
public final class Foreshadowing {
    /** How long before a storm the rumbling starts (three minutes). */
    public static final int HORIZON = 3600;
    private static final int MIN_INTERVAL = 160;
    private static final double NEAR_DISTANCE = 96.0;
    private static final double FAR_DISTANCE = 256.0;
    private static final float VOLUME = 24.0F;
    public static final int SYNC_INTERVAL = 100;
    /** How much darker the fog and horizon get just before the storm breaks. */
    public static final float MAX_GLOOM = 0.35F;

    /** The client's copy of the countdown, from the last {@link ForecastPayload}; 0 when no storm is near. */
    private static volatile int clientTicksUntilStorm;

    private Foreshadowing() {
    }

    /**
     * Ticks until rain and thunder are both on, from the world's weather timers; 0 if a storm is already raging, -1 if
     * none is coming (clear-weather lock, or the rain or thunder ends before the other starts).
     */
    public static int ticksUntilStorm(boolean raining, boolean thundering, int rainTime, int thunderTime, int clearWeatherTime) {
        if (raining && thundering) {
            return 0;
        }
        if (clearWeatherTime > 0) {
            return -1;
        }
        if (raining) {
            return thunderTime < rainTime ? thunderTime : -1;
        }
        if (thundering) {
            return rainTime < thunderTime ? rainTime : -1;
        }
        return Math.max(rainTime, thunderTime);
    }

    public static int ticksUntilStorm(ServerLevel level) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE)) {
            return -1;
        }
        ServerLevelData weather = level.getServer().getWorldData().overworldData();
        return ticksUntilStorm(weather.isRaining(), weather.isThundering(), weather.getRainTime(), weather.getThunderTime(),
                weather.getClearWeatherTime());
    }

    /** How much the light dims (0..{@link #MAX_GLOOM}) with {@code ticksUntilStorm} left; 0 outside the horizon. */
    public static float gloom(int ticksUntilStorm) {
        if (ticksUntilStorm <= 0 || ticksUntilStorm > HORIZON) {
            return 0.0F;
        }
        return MAX_GLOOM * (1.0F - ticksUntilStorm / (float) HORIZON);
    }

    /** The countdown players are told of: {@link #ticksUntilStorm(ServerLevel)}, or -1 while foreshadowing is off. */
    public static int countdown(ServerLevel overworld) {
        return StormcatcherConfig.FORESHADOWING.get() ? ticksUntilStorm(overworld) : -1;
    }

    /** What clients get of a countdown: the ticks left inside the {@link #HORIZON}, 0 otherwise. */
    public static int sent(int ticksUntilStorm) {
        return ticksUntilStorm > 0 && ticksUntilStorm <= HORIZON ? ticksUntilStorm : 0;
    }

    /** Tells every player in the overworld how near the storm is (0 when it isn't within the horizon). */
    public static void sync(ServerLevel level, int ticksUntilStorm) {
        ForecastPayload payload = new ForecastPayload(sent(ticksUntilStorm));
        for (ServerPlayer player : level.players()) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    /**
     * Brings one client up to date without waiting for the next sync: on joining, so no gloom carries over from a world
     * left a moment ago, and on respawning or changing dimension, as only players in the overworld get the regular sync.
     */
    public static void sendTo(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new ForecastPayload(sent(countdown(player.server.overworld()))));
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sendTo(player);
        }
    }

    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sendTo(player);
        }
    }

    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sendTo(player);
        }
    }

    /** Client side: stores the countdown the server sent. */
    public static void receive(ForecastPayload payload) {
        clientTicksUntilStorm = payload.ticksUntilStorm();
    }

    public static int clientTicksUntilStorm() {
        return clientTicksUntilStorm;
    }

    /** Average ticks between two rumbles: from about 30 seconds three minutes out down to 8 seconds at the last moment. */
    public static int interval(int ticksUntilStorm) {
        return MIN_INTERVAL + ticksUntilStorm / 8;
    }

    public static void tick(ServerLevel level, ServerPlayer player, int ticksUntilStorm) {
        RandomSource random = level.getRandom();
        if (ticksUntilStorm <= 0 || ticksUntilStorm > HORIZON || random.nextInt(interval(ticksUntilStorm)) != 0) {
            return;
        }
        double nearness = ticksUntilStorm / (double) HORIZON;
        double distance = NEAR_DISTANCE + (FAR_DISTANCE - NEAR_DISTANCE) * nearness + random.nextDouble() * 32.0;
        double angle = random.nextDouble() * Math.PI * 2.0;
        player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.LIGHTNING_BOLT_THUNDER), SoundSource.WEATHER,
                player.getX() + Math.cos(angle) * distance, player.getY() + 32.0, player.getZ() + Math.sin(angle) * distance,
                VOLUME, 0.5F + random.nextFloat() * 0.2F, random.nextLong()));
    }
}
