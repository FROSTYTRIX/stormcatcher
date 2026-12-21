package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.block.entity.AeolianTurbineBlockEntity;
import net.frostytrix.stormcatcher.block.entity.ArcFurnaceBlockEntity;
import net.frostytrix.stormcatcher.block.entity.BoltBeaconBlockEntity;
import net.frostytrix.stormcatcher.block.entity.CapacitorBankBlockEntity;
import net.frostytrix.stormcatcher.block.entity.ElectroFishingSnareBlockEntity;
import net.frostytrix.stormcatcher.block.entity.IonizedCapacitorBlockEntity;
import net.frostytrix.stormcatcher.block.entity.LeydenJarBlockEntity;
import net.frostytrix.stormcatcher.block.entity.RainCondenserBlockEntity;
import net.frostytrix.stormcatcher.block.entity.StormAnvilBlockEntity;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.block.entity.StormTransformerBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TempestEngineBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TeslaCoilBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TeslaReceiverBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TeslaTowerBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TreadmillBlockEntity;
import net.frostytrix.stormcatcher.block.entity.VanDeGraaffBlockEntity;
import net.frostytrix.stormcatcher.block.entity.WeatherVaneBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Stormcatcher.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StormCollectorBlockEntity>> STORM_COLLECTOR =
            BLOCK_ENTITY_TYPES.register("storm_collector",
                    () -> BlockEntityType.Builder.of(StormCollectorBlockEntity::new, ModBlocks.STORM_COLLECTOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TeslaCoilBlockEntity>> TESLA_COIL =
            BLOCK_ENTITY_TYPES.register("tesla_coil",
                    () -> BlockEntityType.Builder.of(TeslaCoilBlockEntity::new, ModBlocks.TESLA_COIL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CapacitorBankBlockEntity>> CAPACITOR_BANK =
            BLOCK_ENTITY_TYPES.register("capacitor_bank",
                    () -> BlockEntityType.Builder.of(CapacitorBankBlockEntity::new, ModBlocks.CAPACITOR_BANK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VanDeGraaffBlockEntity>> VAN_DE_GRAAFF_GENERATOR =
            BLOCK_ENTITY_TYPES.register("van_de_graaff_generator",
                    () -> BlockEntityType.Builder.of(VanDeGraaffBlockEntity::new, ModBlocks.VAN_DE_GRAAFF_GENERATOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ElectroFishingSnareBlockEntity>> ELECTRO_FISHING_SNARE =
            BLOCK_ENTITY_TYPES.register("electro_fishing_snare",
                    () -> BlockEntityType.Builder.of(ElectroFishingSnareBlockEntity::new, ModBlocks.ELECTRO_FISHING_SNARE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StormTransformerBlockEntity>> STORM_TRANSFORMER =
            BLOCK_ENTITY_TYPES.register("storm_transformer",
                    () -> BlockEntityType.Builder.of(StormTransformerBlockEntity::new, ModBlocks.STORM_TRANSFORMER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArcFurnaceBlockEntity>> ARC_FURNACE =
            BLOCK_ENTITY_TYPES.register("arc_furnace",
                    () -> BlockEntityType.Builder.of(ArcFurnaceBlockEntity::new, ModBlocks.ARC_FURNACE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StormAnvilBlockEntity>> STORM_ANVIL =
            BLOCK_ENTITY_TYPES.register("storm_anvil",
                    () -> BlockEntityType.Builder.of(StormAnvilBlockEntity::new, ModBlocks.STORM_ANVIL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AeolianTurbineBlockEntity>> AEOLIAN_TURBINE =
            BLOCK_ENTITY_TYPES.register("aeolian_turbine",
                    () -> BlockEntityType.Builder.of(AeolianTurbineBlockEntity::new, ModBlocks.AEOLIAN_TURBINE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LeydenJarBlockEntity>> LEYDEN_JAR =
            BLOCK_ENTITY_TYPES.register("leyden_jar",
                    () -> BlockEntityType.Builder.of(LeydenJarBlockEntity::new, ModBlocks.LEYDEN_JAR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RainCondenserBlockEntity>> RAIN_CONDENSER =
            BLOCK_ENTITY_TYPES.register("rain_condenser",
                    () -> BlockEntityType.Builder.of(RainCondenserBlockEntity::new, ModBlocks.RAIN_CONDENSER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TempestEngineBlockEntity>> TEMPEST_ENGINE =
            BLOCK_ENTITY_TYPES.register("tempest_engine",
                    () -> BlockEntityType.Builder.of(TempestEngineBlockEntity::new, ModBlocks.TEMPEST_ENGINE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TreadmillBlockEntity>> TREADMILL =
            BLOCK_ENTITY_TYPES.register("treadmill",
                    () -> BlockEntityType.Builder.of(TreadmillBlockEntity::new, ModBlocks.TREADMILL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BoltBeaconBlockEntity>> BOLT_BEACON =
            BLOCK_ENTITY_TYPES.register("bolt_beacon",
                    () -> BlockEntityType.Builder.of(BoltBeaconBlockEntity::new, ModBlocks.BOLT_BEACON.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IonizedCapacitorBlockEntity>> IONIZED_CAPACITOR =
            BLOCK_ENTITY_TYPES.register("ionized_capacitor",
                    () -> BlockEntityType.Builder.of(IonizedCapacitorBlockEntity::new, ModBlocks.IONIZED_CAPACITOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TeslaTowerBlockEntity>> TESLA_TOWER =
            BLOCK_ENTITY_TYPES.register("tesla_tower",
                    () -> BlockEntityType.Builder.of(TeslaTowerBlockEntity::new, ModBlocks.TESLA_TOWER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TeslaReceiverBlockEntity>> TESLA_RECEIVER =
            BLOCK_ENTITY_TYPES.register("tesla_receiver",
                    () -> BlockEntityType.Builder.of(TeslaReceiverBlockEntity::new, ModBlocks.TESLA_RECEIVER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WeatherVaneBlockEntity>> WEATHER_VANE =
            BLOCK_ENTITY_TYPES.register("weather_vane",
                    () -> BlockEntityType.Builder.of(WeatherVaneBlockEntity::new, ModBlocks.WEATHER_VANE.get()).build(null));

    private ModBlockEntities() {
    }
}
