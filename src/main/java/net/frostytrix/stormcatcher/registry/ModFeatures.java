package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.worldgen.GlassedDunesFeature;
import net.frostytrix.stormcatcher.worldgen.NimbusCloudFeature;
import net.frostytrix.stormcatcher.worldgen.StormChaserCacheFeature;
import net.frostytrix.stormcatcher.worldgen.StormRelicsFeature;
import net.frostytrix.stormcatcher.worldgen.StormscarFeature;
import net.frostytrix.stormcatcher.worldgen.StruckTreeFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** World generation features that need code; their configured and placed features are JSON in {@code worldgen/}. */
public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, Stormcatcher.MOD_ID);

    public static final DeferredHolder<Feature<?>, NimbusCloudFeature> NIMBUS_CLOUD = FEATURES.register("nimbus_cloud",
            () -> new NimbusCloudFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, StormChaserCacheFeature> STORM_CHASER_CACHE = FEATURES.register("storm_chaser_cache",
            () -> new StormChaserCacheFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, StormRelicsFeature> STORM_RELICS = FEATURES.register("storm_relics",
            () -> new StormRelicsFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, GlassedDunesFeature> GLASSED_DUNES = FEATURES.register("glassed_dunes",
            () -> new GlassedDunesFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, StormscarFeature> STORMSCAR = FEATURES.register("stormscar",
            () -> new StormscarFeature(NoneFeatureConfiguration.CODEC));

    public static final DeferredHolder<Feature<?>, StruckTreeFeature> STRUCK_TREE = FEATURES.register("struck_tree",
            () -> new StruckTreeFeature(NoneFeatureConfiguration.CODEC));

    private ModFeatures() {
    }
}
