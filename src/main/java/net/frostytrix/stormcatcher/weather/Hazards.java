package net.frostytrix.stormcatcher.weather;

import net.minecraft.world.Difficulty;
import net.minecraft.world.level.Level;

/**
 * How hard the storm's own hazards hit players (lightning seeking their metal, hail): not at all on Peaceful, half as
 * often or as hard on Easy, as configured on Normal, and half again on Hard.
 */
public final class Hazards {
    private Hazards() {
    }

    public static float scale(Difficulty difficulty) {
        return switch (difficulty) {
            case PEACEFUL -> 0.0F;
            case EASY -> 0.5F;
            case NORMAL -> 1.0F;
            case HARD -> 1.5F;
        };
    }

    public static float scale(Level level) {
        return scale(level.getDifficulty());
    }
}
