package net.frostytrix.stormcatcher.weather;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/**
 * How violent the current thunderstorm is. Rolled once when a storm begins and kept until it ends.
 * {@link #NONE} means "no storm yet rolled" and behaves like an ordinary thunderstorm, so code that reads the tier
 * in the tick between thunder starting and the roll still sees sane values.
 */
public enum StormTier implements StringRepresentable {
    NONE("none", 0, 1.0F, 0.7F, 0, 3),
    SQUALL("squall", 30, 0.5F, 0.35F, 0, 4),
    THUNDERSTORM("thunderstorm", 45, 1.0F, 0.7F, 0, 3),
    SUPERCELL("supercell", 20, 2.0F, 1.0F, 600, 2),
    TEMPEST("tempest", 5, 3.0F, 1.0F, 200, 1);

    public static final Codec<StormTier> CODEC = StringRepresentable.fromEnum(StormTier::values);
    public static final StreamCodec<ByteBuf, StormTier> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(
            ordinal -> values()[Math.floorMod(ordinal, values().length)], StormTier::ordinal);

    private final String name;
    private final int weight;
    private final float strikeMultiplier;
    private final float spawnFactor;
    private final int extraStrikeInterval;
    private final int pressure;

    StormTier(String name, int weight, float strikeMultiplier, float spawnFactor, int extraStrikeInterval, int pressure) {
        this.name = name;
        this.weight = weight;
        this.strikeMultiplier = strikeMultiplier;
        this.spawnFactor = spawnFactor;
        this.extraStrikeInterval = extraStrikeInterval;
        this.pressure = pressure;
    }

    /** How much more often storm-driven things happen: collector strikes, kite strikes, conductive strikes, hammer charging. */
    public float strikeMultiplier() {
        return strikeMultiplier;
    }

    /** Chance (0..1) that a natural storm-spirit spawn attempt is allowed through. */
    public float spawnFactor() {
        return spawnFactor;
    }

    /** Average ticks between extra lightning strikes around each player; 0 for none. */
    public int extraStrikeInterval() {
        return extraStrikeInterval;
    }

    /** Barometric pressure (0..15) a barometer reads while this storm is overhead. */
    public int pressure() {
        return pressure;
    }

    public boolean atLeast(StormTier other) {
        return ordinal() >= other.ordinal();
    }

    /** A "1 in N ticks" base chance, sped up by this tier. */
    public int scaledChance(int oneIn) {
        return Math.max(1, Math.round(oneIn / strikeMultiplier));
    }

    public Component displayName() {
        return Component.translatable("storm_tier.stormcatcher." + name);
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** Weighted roll over the real tiers (never {@link #NONE}). */
    public static StormTier roll(RandomSource random) {
        int total = Arrays.stream(values()).mapToInt(tier -> tier.weight).sum();
        int pick = random.nextInt(total);
        for (StormTier tier : values()) {
            pick -= tier.weight;
            if (pick < 0) {
                return tier;
            }
        }
        return THUNDERSTORM;
    }

    public static Optional<StormTier> byName(String name) {
        return Arrays.stream(values()).filter(tier -> tier.name.equals(name)).findFirst();
    }
}
