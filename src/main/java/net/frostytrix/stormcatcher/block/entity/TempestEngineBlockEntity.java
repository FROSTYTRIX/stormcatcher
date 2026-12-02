package net.frostytrix.stormcatcher.block.entity;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.TempestEngineBlock;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Tempest Engine's charge store ({@link #CAPACITY}). Every second it draws up to {@link #INTAKE} charge from touching
 * sources and Copper Cable. {@link #fire} spends its mode's cost to change the overworld's weather, then every engine on
 * the server rests for {@code tempestEngineCooldown} ticks.
 */
public class TempestEngineBlockEntity extends BlockEntity implements ChargeBuffer {
    public static final int CAPACITY = 128;
    public static final int INTAKE = 8;
    public static final int INTAKE_INTERVAL = 20;
    /** How long the weather it calls lasts, at least (5 minutes); vanilla takes over from there. */
    public static final int WEATHER_TICKS = 6000;
    private static final String TAG_CHARGE = "Charge";

    private int charge;

    public TempestEngineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TEMPEST_ENGINE.get(), pos, state);
    }

    /** What happened when the engine was asked to fire. */
    public enum Result {
        FIRED, DISABLED, NOT_OVERWORLD, NO_SKY, COOLING_DOWN, NO_CHARGE
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TempestEngineBlockEntity engine) {
        if (Math.floorMod(level.getGameTime() + pos.asLong(), INTAKE_INTERVAL) == 0 && engine.space() > 0) {
            engine.insertCharge(ChargeBuffer.drawFromNeighbours(level, pos, Math.min(INTAKE, engine.space()),
                    buffer -> !(buffer instanceof TempestEngineBlockEntity)));
        }
    }

    /** Spends {@code mode}'s cost to set the weather. */
    public Result fire(ServerLevel level, TempestEngineBlock.Mode mode) {
        if (!StormcatcherConfig.TEMPEST_ENGINE.get()) {
            return Result.DISABLED;
        }
        if (level.dimension() != Level.OVERWORLD) {
            return Result.NOT_OVERWORLD;
        }
        if (!level.canSeeSky(worldPosition.above())) {
            return Result.NO_SKY;
        }
        StormFront front = StormFront.get(level.getServer());
        if (level.getGameTime() < front.getEngineReadyAt()) {
            return Result.COOLING_DOWN;
        }
        if (charge < mode.cost()) {
            return Result.NO_CHARGE;
        }
        extractCharge(mode.cost());
        front.setEngineReadyAt(level.getGameTime() + StormcatcherConfig.TEMPEST_ENGINE_COOLDOWN.get());
        switch (mode) {
            case CLEAR -> {
                level.setWeatherParameters(WEATHER_TICKS, 0, false, false);
                front.setTier(StormTier.NONE);
            }
            case RAIN -> {
                level.setWeatherParameters(0, WEATHER_TICKS, true, false);
                front.setTier(StormTier.NONE);
            }
            default -> {
                level.setWeatherParameters(0, WEATHER_TICKS, true, true);
                front.setTier(mode.tier());
            }
        }
        Vec3 top = Vec3.atBottomCenterOf(worldPosition.above());
        LightningBolt flash = EntityType.LIGHTNING_BOLT.create(level);
        if (flash != null) {
            flash.moveTo(top);
            flash.setVisualOnly(true);
            flash.addTag(LightningEvents.COSMETIC_BOLT_TAG);
            level.addFreshEntity(flash);
        }
        StormArcs.burst(level, top, 80, 1.5);
        level.sendParticles(ParticleTypes.CLOUD, top.x, top.y + 1.0, top.z, 40, 0.6, 1.5, 0.6, 0.05);
        level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.5F, 0.6F);
        level.playSound(null, worldPosition, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, 1.5F, 0.5F);
        return Result.FIRED;
    }

    @Override
    public int getCharge() {
        return charge;
    }

    @Override
    public int getCapacity() {
        return CAPACITY;
    }

    /** It hoards charge for its work and gives none back. */
    @Override
    public boolean canSupply() {
        return false;
    }

    @Override
    public void setCharge(int value) {
        int clamped = Mth.clamp(value, 0, CAPACITY);
        if (clamped == charge) {
            return;
        }
        charge = clamped;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_CHARGE, charge);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge = Mth.clamp(tag.getInt(TAG_CHARGE), 0, CAPACITY);
    }
}
