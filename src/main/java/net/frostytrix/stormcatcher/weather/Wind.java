package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.network.WindPayload;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The wind, one for the whole world (saved with the overworld, like the weather). It has a heading, in the same degrees
 * as an entity's yaw (0 blows toward the south, 90 toward the west), which is also the compass bearing it blows from
 * (0 = from the north, 90 = from the east), and a strength from 0 to 1. Every five to ten minutes, and whenever the
 * weather changes, it picks a new heading and strength (calm in fair weather, strong in storms, a gale in a Tempest) and
 * eases toward them. Only levels with an open sky have wind; the server sends it to clients every two seconds.
 */
public class Wind extends SavedData {
    private static final String NAME = "stormcatcher_wind";
    private static final SavedData.Factory<Wind> FACTORY = new SavedData.Factory<>(Wind::new, Wind::load);
    /** Degrees per tick the heading turns toward its target. */
    private static final float TURN_PER_TICK = 0.05F;
    /** Strength per tick the wind rises or falls toward its target. */
    private static final float GUST_PER_TICK = 0.0005F;
    private static final int MIN_SHIFT = 6000;
    private static final int EXTRA_SHIFT = 6000;
    public static final int SYNC_INTERVAL = 40;
    public static final State CALM = new State(0.0F, 0.0F);

    private float angle;
    private float strength = 0.15F;
    private float targetAngle;
    private float targetStrength = 0.15F;
    private long nextShift;
    private boolean wasRaining;
    private boolean wasThundering;

    /** The client's copy, from the last {@link WindPayload}. Only read for client levels. */
    private static volatile State clientState = CALM;

    /** A heading in yaw degrees and a strength from 0 to 1. */
    public record State(float angle, float strength) {
        /** Unit vector the wind blows along, scaled by its strength (horizontal). */
        public Vec3 push() {
            float radians = angle * Mth.DEG_TO_RAD;
            return new Vec3(-Mth.sin(radians) * strength, 0.0, Mth.cos(radians) * strength);
        }

        /** The direction it blows from, on a 16-point compass (0 = north, 4 = east, 8 = south, 12 = west). */
        public int compass16() {
            return Math.floorMod(Math.round(angle / 22.5F), 16);
        }

        /** The direction it blows from, on an 8-point compass (0 = north, 2 = east, 4 = south, 6 = west). */
        public int compass8() {
            return Math.floorMod(Math.round(angle / 45.0F), 8);
        }

        public Component directionName() {
            return Component.translatable("wind.stormcatcher.from." + DIRECTIONS[compass8()]);
        }
    }

    private static final String[] DIRECTIONS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};

    public static Wind get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    /** Whether {@code level} has weather to make wind: an open sky, and wind switched on. */
    public static boolean blows(Level level) {
        return StormcatcherConfig.WIND.get() && level.dimensionType().hasSkyLight() && !level.dimensionType().hasCeiling();
    }

    /** The wind over {@code level} right now, on either side. */
    public static State current(Level level) {
        if (!blows(level)) {
            return CALM;
        }
        if (level instanceof ServerLevel serverLevel) {
            Wind wind = get(serverLevel.getServer());
            return new State(wind.angle, wind.strength);
        }
        return clientState;
    }

    /** Client side: stores what the server sent. */
    public static void receive(WindPayload payload) {
        clientState = new State(payload.angle(), Mth.clamp(payload.strength(), 0.0F, 1.0F));
    }

    /** Runs every overworld tick: new heading and strength now and then, eased toward. */
    public void tick(ServerLevel level) {
        long now = level.getGameTime();
        boolean raining = level.getLevelData().isRaining();
        boolean thundering = raining && level.getLevelData().isThundering();
        if (now >= nextShift || raining != wasRaining || thundering != wasThundering) {
            shift(level.getRandom(), raining, thundering, StormFront.tier(level));
            nextShift = now + MIN_SHIFT + level.getRandom().nextInt(EXTRA_SHIFT);
            wasRaining = raining;
            wasThundering = thundering;
            setDirty();
        }
        float turn = Mth.wrapDegrees(targetAngle - angle);
        if (turn != 0.0F || strength != targetStrength) {
            angle = Mth.positiveModulo(angle + Mth.clamp(turn, -TURN_PER_TICK, TURN_PER_TICK), 360.0F);
            strength = Mth.approach(strength, targetStrength, GUST_PER_TICK);
            setDirty();
        }
        if (now % SYNC_INTERVAL == 0) {
            PacketDistributor.sendToAllPlayers(payload());
        }
    }

    private void shift(RandomSource random, boolean raining, boolean thundering, StormTier tier) {
        float swing = thundering ? 120.0F : 90.0F;
        targetAngle = Mth.positiveModulo(angle + (random.nextFloat() * 2.0F - 1.0F) * swing, 360.0F);
        float low;
        float high;
        if (thundering) {
            switch (tier) {
                case TEMPEST -> {
                    low = 0.95F;
                    high = 1.0F;
                }
                case SUPERCELL -> {
                    low = 0.8F;
                    high = 1.0F;
                }
                case SQUALL -> {
                    low = 0.5F;
                    high = 0.75F;
                }
                default -> {
                    low = 0.6F;
                    high = 0.85F;
                }
            }
        } else if (raining) {
            low = 0.35F;
            high = 0.65F;
        } else {
            low = 0.05F;
            high = 0.4F;
        }
        targetStrength = low + random.nextFloat() * (high - low);
    }

    /** Sets the wind at once (heading in degrees, strength 0..1) and holds it for a while. Tells every client. */
    public void set(ServerLevel level, float newAngle, float newStrength) {
        angle = targetAngle = Mth.positiveModulo(newAngle, 360.0F);
        strength = targetStrength = Mth.clamp(newStrength, 0.0F, 1.0F);
        nextShift = level.getGameTime() + MIN_SHIFT;
        setDirty();
        PacketDistributor.sendToAllPlayers(payload());
    }

    public WindPayload payload() {
        return new WindPayload(angle, strength);
    }

    /** A player joining gets the wind straight away. */
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, get(player.server).payload());
        }
    }

    private static Wind load(CompoundTag tag, HolderLookup.Provider registries) {
        Wind wind = new Wind();
        wind.angle = tag.getFloat("Angle");
        wind.strength = tag.getFloat("Strength");
        wind.targetAngle = tag.getFloat("TargetAngle");
        wind.targetStrength = tag.getFloat("TargetStrength");
        wind.nextShift = tag.getLong("NextShift");
        wind.wasRaining = tag.getBoolean("WasRaining");
        wind.wasThundering = tag.getBoolean("WasThundering");
        return wind;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putFloat("Angle", angle);
        tag.putFloat("Strength", strength);
        tag.putFloat("TargetAngle", targetAngle);
        tag.putFloat("TargetStrength", targetStrength);
        tag.putLong("NextShift", nextShift);
        tag.putBoolean("WasRaining", wasRaining);
        tag.putBoolean("WasThundering", wasThundering);
        return tag;
    }
}
