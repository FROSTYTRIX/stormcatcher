package net.frostytrix.stormcatcher.event;

import net.frostytrix.stormcatcher.entity.ArcEel;
import net.frostytrix.stormcatcher.entity.ArcWraith;
import net.frostytrix.stormcatcher.entity.BallLightning;
import net.frostytrix.stormcatcher.entity.CloudWhale;
import net.frostytrix.stormcatcher.entity.Glasscrab;
import net.frostytrix.stormcatcher.entity.Spark;
import net.frostytrix.stormcatcher.entity.StaticMite;
import net.frostytrix.stormcatcher.entity.StormWisp;
import net.frostytrix.stormcatcher.entity.TempestElemental;
import net.frostytrix.stormcatcher.entity.Thunderhead;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModGameRules;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModStats;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** Mod-bus lifecycle handlers, registered explicitly from the mod constructor. */
public final class ModBusEvents {
    private ModBusEvents() {
    }

    public static void onCommonSetup(FMLCommonSetupEvent event) {
        // The dispenser registry is a plain map, so it must be touched on the main thread.
        event.enqueueWork(() -> {
            DispenserBlock.registerProjectileBehavior(ModItems.BOTTLED_LIGHTNING.get());
            DispenserBlock.registerProjectileBehavior(ModItems.THUNDER_CHARGE.get());
            DispenserBlock.registerProjectileBehavior(ModItems.HAILSTONE.get());
            DispenserBlock.registerProjectileBehavior(ModItems.CONDUCTIVE_ARROW.get());
            ModStats.createStats();
            ModGameRules.register();
            WoodEvents.registerFlammability();
        });
    }

    public static void onEntityAttributeCreation(EntityAttributeCreationEvent event) {
        event.put(ModEntities.STORM_WISP.get(), StormWisp.createAttributes().build());
        event.put(ModEntities.SPARK.get(), Spark.createAttributes().build());
        event.put(ModEntities.BALL_LIGHTNING.get(), BallLightning.createAttributes().build());
        event.put(ModEntities.ARC_WRAITH.get(), ArcWraith.createAttributes().build());
        event.put(ModEntities.THUNDERHEAD.get(), Thunderhead.createAttributes().build());
        event.put(ModEntities.STATIC_MITE.get(), StaticMite.createAttributes().build());
        event.put(ModEntities.GLASSCRAB.get(), Glasscrab.createAttributes().build());
        event.put(ModEntities.ARC_EEL.get(), ArcEel.createAttributes().build());
        event.put(ModEntities.TEMPEST_ELEMENTAL.get(), TempestElemental.createAttributes().build());
        event.put(ModEntities.CLOUD_WHALE.get(), CloudWhale.createAttributes().build());
    }

    public static void onRegisterSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(ModEntities.STORM_WISP.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                StormWisp::checkStormWispSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.SPARK.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Spark::checkSparkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.ARC_WRAITH.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                ArcWraith::checkArcWraithSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.THUNDERHEAD.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Thunderhead::checkThunderheadSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.GLASSCRAB.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Glasscrab::checkGlasscrabSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ModEntities.ARC_EEL.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR,
                ArcEel::checkArcEelSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    public static void onBuildCreativeModeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(ModItems.STORM_WISP_SPAWN_EGG.get());
            event.accept(ModItems.SPARK_SPAWN_EGG.get());
            event.accept(ModItems.BALL_LIGHTNING_SPAWN_EGG.get());
            event.accept(ModItems.ARC_WRAITH_SPAWN_EGG.get());
            event.accept(ModItems.THUNDERHEAD_SPAWN_EGG.get());
            event.accept(ModItems.STATIC_MITE_SPAWN_EGG.get());
            event.accept(ModItems.GLASSCRAB_SPAWN_EGG.get());
            event.accept(ModItems.ARC_EEL_SPAWN_EGG.get());
            event.accept(ModItems.TEMPEST_ELEMENTAL_SPAWN_EGG.get());
            event.accept(ModItems.CLOUD_WHALE_SPAWN_EGG.get());
        }
    }

    /**
     * The Storm Transformer offers NeoForge Energy on every side; the Arc Furnace takes and gives items like a furnace; the
     * Rain Condenser can be drained of water on every side.
     */
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.STORM_TRANSFORMER.get(),
                (transformer, side) -> transformer.getEnergyStorage());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlockEntities.ARC_FURNACE.get(),
                (furnace, side) -> furnace.getItemHandler(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.RAIN_CONDENSER.get(),
                (condenser, side) -> condenser.getFluidHandler());
    }
}
