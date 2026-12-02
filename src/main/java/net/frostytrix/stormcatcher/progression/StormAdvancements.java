package net.frostytrix.stormcatcher.progression;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.registry.ModStats;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;

/**
 * Challenge advancements that no vanilla trigger can detect. Each one's only criterion is {@code minecraft:impossible}
 * named {@link #CRITERION}, granted from code here.
 */
public final class StormAdvancements {
    public static final String CRITERION = "granted";
    /** Struck by lightning this many times (counted by {@link ModStats#STRUCK_BY_LIGHTNING}). */
    public static final int LIGHTNING_ROD_STRIKES = 100;

    public static final String LIGHTNING_ROD = "lightning_rod";
    public static final String EYE_OF_THE_TEMPEST = "eye_of_the_tempest";
    public static final String FERN_SCARRED = "fern_scarred";
    public static final String POND_ELECTROCUTED = "pond_electrocuted";
    public static final String SUPERCELL_SURVIVOR = "supercell_survivor";
    public static final String WEATHER_MAKER = "weather_maker";
    public static final String LIGHTNING_EXPRESS = "lightning_express";
    public static final String STORM_CALLER = "storm_caller";
    public static final String STORM_ARRAY = "storm_array";
    /** Creatures one Static Charge must shock through the water at once for "Electrocuted a Whole Pond". */
    public static final int POND_SIZE = 5;

    private StormAdvancements() {
    }

    /** Grants {@code stormcatcher:<name>} to {@code player} (only real server players can earn advancements). */
    public static void award(Player player, String name) {
        if (player instanceof ServerPlayer serverPlayer) {
            AdvancementHolder advancement = serverPlayer.server.getAdvancements().get(Stormcatcher.id(name));
            if (advancement != null) {
                serverPlayer.getAdvancements().award(advancement, CRITERION);
            }
        }
    }

    /** Counts a lightning strike on {@code player}, and grants "Lightning Rod" at {@link #LIGHTNING_ROD_STRIKES}. */
    public static void onStruck(Player player) {
        player.awardStat(ModStats.STRUCK_BY_LIGHTNING.get());
        if (player instanceof ServerPlayer serverPlayer
                && serverPlayer.getStats().getValue(Stats.CUSTOM.get(ModStats.STRUCK_BY_LIGHTNING.get())) >= LIGHTNING_ROD_STRIKES) {
            award(serverPlayer, LIGHTNING_ROD);
        }
    }
}
