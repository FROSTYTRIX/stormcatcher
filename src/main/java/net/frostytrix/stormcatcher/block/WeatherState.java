package net.frostytrix.stormcatcher.block;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;

/** What a Storm Barometer reads, and the redstone power it emits for it. */
public enum WeatherState implements StringRepresentable {
    CLEAR("clear", 0),
    RAIN("rain", 7),
    THUNDER("thunder", 15);

    private final String name;
    private final int signal;

    WeatherState(String name, int signal) {
        this.name = name;
        this.signal = signal;
    }

    public int signal() {
        return signal;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** Dimensions without a weather cycle (no skylight, or a ceiling like the Nether) always read clear. */
    public static WeatherState of(Level level) {
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) {
            return CLEAR;
        }
        if (level.isThundering()) {
            return THUNDER;
        }
        return level.isRaining() ? RAIN : CLEAR;
    }
}
