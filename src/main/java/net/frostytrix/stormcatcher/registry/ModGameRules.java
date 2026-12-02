package net.frostytrix.stormcatcher.registry;

import net.minecraft.world.level.GameRules;
import org.jetbrains.annotations.Nullable;

/**
 * {@code /gamerule doStormFronts false}: every thunderstorm is a plain Thunderstorm (no Squalls, Supercells or Tempests,
 * so no hail and no extra lightning). Registered during common setup, before any world loads.
 */
public final class ModGameRules {
    @Nullable
    private static GameRules.Key<GameRules.BooleanValue> doStormFronts;

    private ModGameRules() {
    }

    public static void register() {
        if (doStormFronts == null) {
            doStormFronts = GameRules.register("doStormFronts", GameRules.Category.UPDATES, GameRules.BooleanValue.create(true));
        }
    }

    /** Whether storm tiers are rolled. True when the rule isn't registered (it always is in a running game). */
    public static boolean stormFronts(GameRules rules) {
        return doStormFronts == null || rules.getBoolean(doStormFronts);
    }

    @Nullable
    public static GameRules.Key<GameRules.BooleanValue> doStormFronts() {
        return doStormFronts;
    }
}
