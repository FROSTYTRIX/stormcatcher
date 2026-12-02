package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Custom statistics, listed under "General" in the statistics screen. A custom stat needs both a registry entry and a
 * {@link net.minecraft.stats.Stat} object with its formatter, created by {@link #createStats()} during common setup.
 */
public final class ModStats {
    public static final DeferredRegister<ResourceLocation> CUSTOM_STATS = DeferredRegister.create(Registries.CUSTOM_STAT, Stormcatcher.MOD_ID);

    /** Times a player was struck by lightning (once per bolt). */
    public static final DeferredHolder<ResourceLocation, ResourceLocation> STRUCK_BY_LIGHTNING = CUSTOM_STATS.register("struck_by_lightning",
            () -> Stormcatcher.id("struck_by_lightning"));

    private ModStats() {
    }

    public static void createStats() {
        Stats.CUSTOM.get(STRUCK_BY_LIGHTNING.get(), StatFormatter.DEFAULT);
    }
}
