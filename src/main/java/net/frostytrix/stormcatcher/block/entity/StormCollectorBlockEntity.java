package net.frostytrix.stormcatcher.block.entity;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.StormArray;
import net.frostytrix.stormcatcher.block.StormCollectorBlock;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.weather.DryStorms;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class StormCollectorBlockEntity extends BlockEntity implements ChargeBuffer {
    private static final String TAG_CHARGE = "Charge";

    private int charge;

    public StormCollectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STORM_COLLECTOR.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StormCollectorBlockEntity collector) {
        if (!(level instanceof ServerLevel serverLevel) || collector.charge >= collector.getCapacity()) {
            return;
        }
        // Open sky, and rain on it; dry land has no rain to gather, but its thunderstorms count.
        if (!DryStorms.reaches(serverLevel, pos.above())) {
            return;
        }

        RandomSource random = serverLevel.getRandom();
        int rate = collector.isArray() ? StormArray.RATE_FACTOR : 1;
        if (serverLevel.isThundering()) {
            if (random.nextInt(Math.max(1, StormFront.tier(serverLevel).scaledChance(StormcatcherConfig.COLLECTOR_STRIKE_CHANCE.get()) / rate)) == 0) {
                collector.callDownLightning(serverLevel);
            }
        } else if (serverLevel.isRainingAt(pos.above())
                && random.nextInt(Math.max(1, StormcatcherConfig.COLLECTOR_RAIN_CHANCE.get() / rate)) == 0) {
            collector.addCharge(1);
            StormArcs.burst(serverLevel, collector.coreCenter(), 6, 0.15);
            serverLevel.playSound(null, pos, ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.BLOCKS, 0.4F, 1.6F);
        }
    }

    /** Draws a harmless, purely visual bolt onto the collector and banks its charge. */
    private void callDownLightning(ServerLevel level) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(Vec3.atBottomCenterOf(worldPosition.above()));
            bolt.setVisualOnly(true);
            bolt.addTag(LightningEvents.COSMETIC_BOLT_TAG);
            level.addFreshEntity(bolt);
        }
        receiveStrike(level);
    }

    /** Called for every lightning strike that lands on or near this collector. */
    public void receiveStrike(ServerLevel level) {
        addCharge(StormcatcherConfig.COLLECTOR_CHARGE_PER_STRIKE.get());
        StormArcs.burst(level, coreCenter(), 24, 0.4);
        level.playSound(null, worldPosition, ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    @Override
    public int getCharge() {
        return charge;
    }

    /** Doubled inside a complete {@link StormArray}. */
    @Override
    public int getCapacity() {
        return StormcatcherConfig.COLLECTOR_CAPACITY.get() * (isArray() ? StormArray.CAPACITY_FACTOR : 1);
    }

    public boolean isArray() {
        return level != null && StormArray.isComplete(level, worldPosition);
    }

    public void addCharge(int amount) {
        setCharge(charge + amount);
    }

    public void removeCharge(int amount) {
        setCharge(charge - amount);
    }

    @Override
    public void setCharge(int value) {
        int clamped = Mth.clamp(value, 0, getCapacity());
        if (clamped == charge) {
            return;
        }
        charge = clamped;
        setChanged();
        refreshLevelState();
    }

    /** Pushes the stored charge to the block state (model, light) and to clients (renderer, interaction checks). */
    public void refreshLevelState() {
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(StormCollectorBlock.LEVEL)) {
            return;
        }
        int displayLevel = computeDisplayLevel();
        if (state.getValue(StormCollectorBlock.LEVEL) != displayLevel) {
            level.setBlock(worldPosition, state.setValue(StormCollectorBlock.LEVEL, displayLevel), Block.UPDATE_ALL);
        } else {
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private int computeDisplayLevel() {
        if (charge <= 0) {
            return 0;
        }
        return Mth.clamp(Math.round(charge * 4.0F / getCapacity()), 1, 4);
    }

    public int getComparatorSignal() {
        if (charge <= 0) {
            return 0;
        }
        return Mth.clamp(1 + Math.round(charge * 14.0F / getCapacity()), 1, 15);
    }

    public Vec3 coreCenter() {
        return Vec3.atLowerCornerOf(worldPosition).add(0.5, 0.7, 0.5);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_CHARGE, charge);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge = Math.max(0, tag.getInt(TAG_CHARGE));
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);
        charge = Math.max(0, componentInput.getOrDefault(ModDataComponents.STORM_CHARGE.get(), 0));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (charge > 0) {
            components.set(ModDataComponents.STORM_CHARGE.get(), charge);
        }
    }

    @Override
    @SuppressWarnings("deprecation") // Still the vanilla hook for stripping component-backed data from saved item NBT.
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove(TAG_CHARGE);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
