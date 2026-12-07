package net.frostytrix.stormcatcher.compat.jade;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.block.AeolianTurbineBlock;
import net.frostytrix.stormcatcher.block.ArcFurnaceBlock;
import net.frostytrix.stormcatcher.block.BoltBeaconBlock;
import net.frostytrix.stormcatcher.block.CapacitorBankBlock;
import net.frostytrix.stormcatcher.block.CopperCableBlock;
import net.frostytrix.stormcatcher.block.ElectrifiedCauldronBlock;
import net.frostytrix.stormcatcher.block.ElectroFishingSnareBlock;
import net.frostytrix.stormcatcher.block.IonizedCapacitorBlock;
import net.frostytrix.stormcatcher.block.LeydenJarBlock;
import net.frostytrix.stormcatcher.block.LightningDetectorBlock;
import net.frostytrix.stormcatcher.block.StormAnvilBlock;
import net.frostytrix.stormcatcher.block.StormArray;
import net.frostytrix.stormcatcher.block.StormBarometerBlock;
import net.frostytrix.stormcatcher.block.StormCollectorBlock;
import net.frostytrix.stormcatcher.block.StormTilledSoilBlock;
import net.frostytrix.stormcatcher.block.TempestEngineBlock;
import net.frostytrix.stormcatcher.block.TeslaCoilBlock;
import net.frostytrix.stormcatcher.block.TeslaReceiverBlock;
import net.frostytrix.stormcatcher.block.TeslaTowerBlock;
import net.frostytrix.stormcatcher.block.TreadmillBlock;
import net.frostytrix.stormcatcher.block.VanDeGraaffGeneratorBlock;
import net.frostytrix.stormcatcher.block.WeatherVaneBlock;
import net.frostytrix.stormcatcher.block.entity.AeolianTurbineBlockEntity;
import net.frostytrix.stormcatcher.block.entity.ArcFurnaceBlockEntity;
import net.frostytrix.stormcatcher.block.entity.BoltBeaconBlockEntity;
import net.frostytrix.stormcatcher.block.entity.CapacitorBankBlockEntity;
import net.frostytrix.stormcatcher.block.entity.ChargeBuffer;
import net.frostytrix.stormcatcher.block.entity.ChargeNetwork;
import net.frostytrix.stormcatcher.block.entity.ElectroFishingSnareBlockEntity;
import net.frostytrix.stormcatcher.block.entity.IonizedCapacitorBlockEntity;
import net.frostytrix.stormcatcher.block.entity.LeydenJarBlockEntity;
import net.frostytrix.stormcatcher.block.entity.StormAnvilBlockEntity;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TempestEngineBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TeslaCoilBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TeslaReceiverBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TeslaTowerBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TreadmillBlockEntity;
import net.frostytrix.stormcatcher.block.entity.VanDeGraaffBlockEntity;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.Wind;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringUtil;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Optional Jade integration. Jade discovers this class through {@link WailaPlugin}; nothing else references it.
 * Charge and the Tempest Engine's rest come from the server; the rest (barometer, detector, soil, cables, vane, anvil,
 * cauldron) is read from what the client already knows.
 */
@WailaPlugin
public class StormcatcherJadePlugin implements IWailaPlugin {
    private static final ResourceLocation COLLECTOR = Stormcatcher.id("storm_collector");
    private static final ResourceLocation BAROMETER = Stormcatcher.id("storm_barometer");
    private static final ResourceLocation DETECTOR = Stormcatcher.id("lightning_detector");
    private static final ResourceLocation TESLA_COIL = Stormcatcher.id("tesla_coil");
    private static final ResourceLocation CHARGE_BUFFER = Stormcatcher.id("charge_buffer");
    private static final ResourceLocation SOIL = Stormcatcher.id("storm_tilled_soil");
    private static final ResourceLocation CABLE = Stormcatcher.id("copper_cable");
    private static final ResourceLocation VANE = Stormcatcher.id("weather_vane");
    private static final ResourceLocation ANVIL = Stormcatcher.id("storm_anvil");
    private static final ResourceLocation CAULDRON = Stormcatcher.id("electrified_cauldron");
    private static final ResourceLocation ENGINE = Stormcatcher.id("tempest_engine");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(CollectorProvider.INSTANCE, StormCollectorBlockEntity.class);
        registration.registerBlockDataProvider(TeslaCoilProvider.INSTANCE, TeslaCoilBlockEntity.class);
        registration.registerBlockDataProvider(BufferProvider.INSTANCE, CapacitorBankBlockEntity.class);
        registration.registerBlockDataProvider(BufferProvider.INSTANCE, VanDeGraaffBlockEntity.class);
        registration.registerBlockDataProvider(BufferProvider.INSTANCE, ElectroFishingSnareBlockEntity.class);
        registration.registerBlockDataProvider(BufferProvider.INSTANCE, ArcFurnaceBlockEntity.class);
        registration.registerBlockDataProvider(BufferProvider.INSTANCE, AeolianTurbineBlockEntity.class);
        registration.registerBlockDataProvider(BufferProvider.INSTANCE, LeydenJarBlockEntity.class);
        registration.registerBlockDataProvider(BufferProvider.INSTANCE, TempestEngineBlockEntity.class);
        registration.registerBlockDataProvider(BufferProvider.INSTANCE, TreadmillBlockEntity.class);
        registration.registerBlockDataProvider(BufferProvider.INSTANCE, BoltBeaconBlockEntity.class);
        registration.registerBlockDataProvider(BufferProvider.INSTANCE, TeslaTowerBlockEntity.class);
        registration.registerBlockDataProvider(BufferProvider.INSTANCE, TeslaReceiverBlockEntity.class);
        registration.registerBlockDataProvider(BufferProvider.INSTANCE, IonizedCapacitorBlockEntity.class);
        registration.registerBlockDataProvider(EngineProvider.INSTANCE, TempestEngineBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(CollectorProvider.INSTANCE, StormCollectorBlock.class);
        registration.registerBlockComponent(BarometerProvider.INSTANCE, StormBarometerBlock.class);
        registration.registerBlockComponent(DetectorProvider.INSTANCE, LightningDetectorBlock.class);
        registration.registerBlockComponent(TeslaCoilProvider.INSTANCE, TeslaCoilBlock.class);
        registration.registerBlockComponent(BufferProvider.INSTANCE, CapacitorBankBlock.class);
        registration.registerBlockComponent(BufferProvider.INSTANCE, VanDeGraaffGeneratorBlock.class);
        registration.registerBlockComponent(BufferProvider.INSTANCE, ElectroFishingSnareBlock.class);
        registration.registerBlockComponent(BufferProvider.INSTANCE, ArcFurnaceBlock.class);
        registration.registerBlockComponent(BufferProvider.INSTANCE, AeolianTurbineBlock.class);
        registration.registerBlockComponent(BufferProvider.INSTANCE, LeydenJarBlock.class);
        registration.registerBlockComponent(BufferProvider.INSTANCE, TempestEngineBlock.class);
        registration.registerBlockComponent(BufferProvider.INSTANCE, TreadmillBlock.class);
        registration.registerBlockComponent(BufferProvider.INSTANCE, BoltBeaconBlock.class);
        registration.registerBlockComponent(BufferProvider.INSTANCE, TeslaTowerBlock.class);
        registration.registerBlockComponent(BufferProvider.INSTANCE, TeslaReceiverBlock.class);
        registration.registerBlockComponent(BufferProvider.INSTANCE, IonizedCapacitorBlock.class);
        registration.registerBlockComponent(EngineProvider.INSTANCE, TempestEngineBlock.class);
        registration.registerBlockComponent(SoilProvider.INSTANCE, StormTilledSoilBlock.class);
        registration.registerBlockComponent(CableProvider.INSTANCE, CopperCableBlock.class);
        registration.registerBlockComponent(VaneProvider.INSTANCE, WeatherVaneBlock.class);
        registration.registerBlockComponent(AnvilProvider.INSTANCE, StormAnvilBlock.class);
        registration.registerBlockComponent(CauldronProvider.INSTANCE, ElectrifiedCauldronBlock.class);
    }

    enum CollectorProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        private static final String CHARGE = "stormcatcher_charge";
        private static final String CAPACITY = "stormcatcher_capacity";

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof StormCollectorBlockEntity collector) {
                data.putInt(CHARGE, collector.getCharge());
                data.putInt(CAPACITY, collector.getCapacity());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.contains(CAPACITY)) {
                tooltip.add(Component.translatable("jade.stormcatcher.charge", data.getInt(CHARGE), data.getInt(CAPACITY))
                        .withStyle(ChatFormatting.AQUA));
            }
            if (StormArray.isComplete(accessor.getLevel(), accessor.getPosition())) {
                tooltip.add(Component.translatable("jade.stormcatcher.storm_array").withStyle(ChatFormatting.GOLD));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return COLLECTOR;
        }
    }

    enum BarometerProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            String weather = accessor.getBlockState().getValue(StormBarometerBlock.WEATHER).getSerializedName();
            tooltip.add(Component.translatable("jade.stormcatcher.reading", Component.translatable("weather.stormcatcher." + weather)));
        }

        @Override
        public ResourceLocation getUid() {
            return BAROMETER;
        }
    }

    enum DetectorProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            int power = accessor.getBlockState().getValue(LightningDetectorBlock.POWER);
            tooltip.add(Component.translatable("jade.stormcatcher.signal", power)
                    .withStyle(power > 0 ? ChatFormatting.YELLOW : ChatFormatting.GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return DETECTOR;
        }
    }

    /** The coil's stored charge (in storm charge, rounded up) and whether redstone has switched it off. */
    enum TeslaCoilProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        private static final String CHARGE = "stormcatcher_tesla_charge";

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof TeslaCoilBlockEntity coil) {
                data.putInt(CHARGE, coil.getCharge());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.contains(CHARGE)) {
                tooltip.add(Component.translatable("jade.stormcatcher.charge", data.getInt(CHARGE), TeslaCoilBlockEntity.CAPACITY)
                        .withStyle(ChatFormatting.AQUA));
            }
            if (accessor.getBlockState().getValue(TeslaCoilBlock.POWERED)) {
                tooltip.add(Component.translatable("jade.stormcatcher.switched_off").withStyle(ChatFormatting.RED));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return TESLA_COIL;
        }
    }

    /**
     * Charge of the simple charge buffers: Capacitor Banks (and whether redstone locks them), Van de Graaff Generators,
     * snares, Arc Furnaces, Aeolian Turbines, Leyden Jar blocks, Tempest Engines, Treadmills, Bolt Beacons, Tesla Towers and
     * Receivers, and Ionized Capacitors.
     */
    enum BufferProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        private static final String CHARGE = "stormcatcher_buffer_charge";
        private static final String CAPACITY = "stormcatcher_buffer_capacity";
        private static final String WALKED = "stormcatcher_treadmill_walked";
        private static final String CRANKED = "stormcatcher_generator_cranked";

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof ChargeBuffer buffer) {
                data.putInt(CHARGE, buffer.getCharge());
                data.putInt(CAPACITY, buffer.getCapacity());
            }
            if (accessor.getBlockEntity() instanceof TreadmillBlockEntity treadmill && treadmill.getCharge() < treadmill.getCapacity()) {
                data.putInt(WALKED, treadmill.progressPercent());
            }
            if (accessor.getBlockEntity() instanceof VanDeGraaffBlockEntity generator && generator.getCharge() < generator.getCapacity()) {
                data.putInt(CRANKED, generator.progressPercent());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data.contains(CAPACITY)) {
                tooltip.add(Component.translatable("jade.stormcatcher.charge", data.getInt(CHARGE), data.getInt(CAPACITY))
                        .withStyle(ChatFormatting.AQUA));
            }
            if (data.contains(WALKED)) {
                tooltip.add(Component.translatable("jade.stormcatcher.treadmill_walked", data.getInt(WALKED)).withStyle(ChatFormatting.GRAY));
            }
            if (data.contains(CRANKED)) {
                tooltip.add(Component.translatable("jade.stormcatcher.generator_cranked", data.getInt(CRANKED)).withStyle(ChatFormatting.GRAY));
            }
            if (accessor.getBlockState().hasProperty(CapacitorBankBlock.POWERED) && accessor.getBlockState().getValue(CapacitorBankBlock.POWERED)) {
                tooltip.add(Component.translatable("jade.stormcatcher.locked").withStyle(ChatFormatting.RED));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return CHARGE_BUFFER;
        }
    }

    /** What a Tempest Engine is set to call, and how long the sky still needs before any engine can fire again. */
    enum EngineProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        private static final String REST = "stormcatcher_engine_rest";

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getLevel() instanceof ServerLevel level) {
                long rest = StormFront.get(level.getServer()).getEngineReadyAt() - level.getGameTime();
                data.putInt(REST, (int) Math.clamp(rest, 0L, Integer.MAX_VALUE));
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            TempestEngineBlock.Mode mode = accessor.getBlockState().getValue(TempestEngineBlock.MODE);
            tooltip.add(Component.translatable("jade.stormcatcher.engine_mode", mode.displayName(), mode.cost()));
            CompoundTag data = accessor.getServerData();
            if (data.contains(REST)) {
                int rest = data.getInt(REST);
                tooltip.add(rest > 0
                        ? Component.translatable("jade.stormcatcher.engine_resting",
                                StringUtil.formatTickDuration(rest, accessor.getLevel().tickRateManager().tickrate())).withStyle(ChatFormatting.RED)
                        : Component.translatable("jade.stormcatcher.engine_ready").withStyle(ChatFormatting.GREEN));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return ENGINE;
        }
    }

    /** How many growth spurts lightning left in Storm-Tilled Soil. */
    enum SoilProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            tooltip.add(Component.translatable("jade.stormcatcher.nitrogen",
                    accessor.getBlockState().getValue(StormTilledSoilBlock.NITROGEN), StormTilledSoilBlock.MAX_NITROGEN)
                    .withStyle(ChatFormatting.GREEN));
        }

        @Override
        public ResourceLocation getUid() {
            return SOIL;
        }
    }

    /** A cable's own copper, and the share of charge the whole line it belongs to loses. */
    enum CableProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            BlockState state = accessor.getBlockState();
            MutableComponent copper = Component.translatable("jade.stormcatcher.copper." + state.getValue(CopperCableBlock.OXIDATION));
            if (state.getValue(CopperCableBlock.WAXED)) {
                copper = Component.translatable("jade.stormcatcher.waxed", copper);
            }
            tooltip.add(copper.withStyle(ChatFormatting.GRAY));
            int loss = Math.round(ChargeNetwork.lineLoss(accessor.getLevel(), accessor.getPosition()) * 100.0F);
            tooltip.add(Component.translatable("jade.stormcatcher.line_loss", loss)
                    .withStyle(loss == 0 ? ChatFormatting.GREEN : loss < 50 ? ChatFormatting.YELLOW : ChatFormatting.RED));
        }

        @Override
        public ResourceLocation getUid() {
            return CABLE;
        }
    }

    /** The vane's reading, as using it gives: still air under a roof, otherwise the wind's direction and strength. */
    enum VaneProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (accessor.getBlockState().getValue(WeatherVaneBlock.POWER) == 0) {
                tooltip.add(Component.translatable("block.stormcatcher.weather_vane.still").withStyle(ChatFormatting.GRAY));
                return;
            }
            Wind.State wind = Wind.current(accessor.getLevel());
            tooltip.add(Component.translatable("block.stormcatcher.weather_vane.reading", wind.directionName(), Math.round(wind.strength() * 100.0F))
                    .withStyle(ChatFormatting.AQUA));
        }

        @Override
        public ResourceLocation getUid() {
            return VANE;
        }
    }

    /** The gear on a Storm Anvil, and when to strike it. */
    enum AnvilProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!(accessor.getBlockEntity() instanceof StormAnvilBlockEntity anvil) || anvil.getItem().isEmpty()) {
                return;
            }
            tooltip.add(Component.translatable("jade.stormcatcher.holds", anvil.getItem().getHoverName()));
            if (accessor.getBlockState().getValue(StormAnvilBlock.GLOWING)) {
                tooltip.add(Component.translatable("jade.stormcatcher.strike_now").withStyle(ChatFormatting.YELLOW));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return ANVIL;
        }
    }

    /** How many more items an Electrified Cauldron can charge. */
    enum CauldronProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            tooltip.add(Component.translatable("jade.stormcatcher.dips", accessor.getBlockState().getValue(LayeredCauldronBlock.LEVEL))
                    .withStyle(ChatFormatting.AQUA));
        }

        @Override
        public ResourceLocation getUid() {
            return CAULDRON;
        }
    }
}
