package net.frostytrix.stormcatcher.compat.jade;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.block.AeolianTurbineBlock;
import net.frostytrix.stormcatcher.block.ArcFurnaceBlock;
import net.frostytrix.stormcatcher.block.BoltBeaconBlock;
import net.frostytrix.stormcatcher.block.CapacitorBankBlock;
import net.frostytrix.stormcatcher.block.ElectroFishingSnareBlock;
import net.frostytrix.stormcatcher.block.IonizedCapacitorBlock;
import net.frostytrix.stormcatcher.block.LeydenJarBlock;
import net.frostytrix.stormcatcher.block.LightningDetectorBlock;
import net.frostytrix.stormcatcher.block.StormBarometerBlock;
import net.frostytrix.stormcatcher.block.StormCollectorBlock;
import net.frostytrix.stormcatcher.block.TempestEngineBlock;
import net.frostytrix.stormcatcher.block.TeslaCoilBlock;
import net.frostytrix.stormcatcher.block.TeslaReceiverBlock;
import net.frostytrix.stormcatcher.block.TeslaTowerBlock;
import net.frostytrix.stormcatcher.block.TreadmillBlock;
import net.frostytrix.stormcatcher.block.VanDeGraaffGeneratorBlock;
import net.frostytrix.stormcatcher.block.entity.AeolianTurbineBlockEntity;
import net.frostytrix.stormcatcher.block.entity.ArcFurnaceBlockEntity;
import net.frostytrix.stormcatcher.block.entity.BoltBeaconBlockEntity;
import net.frostytrix.stormcatcher.block.entity.CapacitorBankBlockEntity;
import net.frostytrix.stormcatcher.block.entity.ChargeBuffer;
import net.frostytrix.stormcatcher.block.entity.ElectroFishingSnareBlockEntity;
import net.frostytrix.stormcatcher.block.entity.IonizedCapacitorBlockEntity;
import net.frostytrix.stormcatcher.block.entity.LeydenJarBlockEntity;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TempestEngineBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TeslaCoilBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TeslaReceiverBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TeslaTowerBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TreadmillBlockEntity;
import net.frostytrix.stormcatcher.block.entity.VanDeGraaffBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
 * The collector's charge and capacity come from the server (capacity is a server config value); the barometer and
 * detector are read straight from their synced block states.
 */
@WailaPlugin
public class StormcatcherJadePlugin implements IWailaPlugin {
    private static final ResourceLocation COLLECTOR = Stormcatcher.id("storm_collector");
    private static final ResourceLocation BAROMETER = Stormcatcher.id("storm_barometer");
    private static final ResourceLocation DETECTOR = Stormcatcher.id("lightning_detector");
    private static final ResourceLocation TESLA_COIL = Stormcatcher.id("tesla_coil");
    private static final ResourceLocation CHARGE_BUFFER = Stormcatcher.id("charge_buffer");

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

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof ChargeBuffer buffer) {
                data.putInt(CHARGE, buffer.getCharge());
                data.putInt(CAPACITY, buffer.getCapacity());
            }
            if (accessor.getBlockEntity() instanceof TreadmillBlockEntity treadmill && treadmill.getCharge() < treadmill.getCapacity()) {
                data.putInt(WALKED, treadmill.progressPercent());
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
            if (accessor.getBlockState().hasProperty(CapacitorBankBlock.POWERED) && accessor.getBlockState().getValue(CapacitorBankBlock.POWERED)) {
                tooltip.add(Component.translatable("jade.stormcatcher.locked").withStyle(ChatFormatting.RED));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return CHARGE_BUFFER;
        }
    }
}
