package net.frostytrix.stormcatcher.block.entity;

import java.util.Comparator;
import java.util.List;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.TeslaCoilBlock;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Stores the Tesla Coil's energy, counted in zaps ({@link #ZAPS_PER_CHARGE} per storm charge), and fires it at the
 * two nearest monsters it can see every {@code teslaInterval} ticks.
 */
public class TeslaCoilBlockEntity extends BlockEntity {
    public static final int CAPACITY = 16;
    public static final int ZAPS_PER_CHARGE = 4;
    /** Monsters hit by one zap. */
    public static final int TARGETS = 2;
    private static final String TAG_ZAPS = "Zaps";

    private int zaps;
    private int cooldown;

    public TeslaCoilBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TESLA_COIL.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TeslaCoilBlockEntity coil) {
        if (!(level instanceof ServerLevel serverLevel) || --coil.cooldown > 0) {
            return;
        }
        boolean overcharged = isOvercharged(serverLevel, pos);
        int interval = StormcatcherConfig.TESLA_INTERVAL.get();
        coil.cooldown = overcharged ? Math.max(1, interval / 2) : interval;
        coil.refuel(serverLevel);
        if (!state.getValue(TeslaCoilBlock.POWERED)) {
            coil.fire(serverLevel, overcharged);
        }
    }

    /** Thunder overhead feeds the coil directly: its zaps are free and come twice as fast. */
    public static boolean isOvercharged(Level level, BlockPos pos) {
        return level.isThundering() && level.canSeeSky(pos.above());
    }

    /** One zap at the {@link #TARGETS} nearest visible monsters. Returns how many were hit. */
    public int fire(ServerLevel level, boolean overcharged) {
        if (!overcharged && zaps <= 0) {
            return 0;
        }
        List<LivingEntity> targets = findTargets(level, TARGETS);
        if (targets.isEmpty()) {
            return 0;
        }
        Vec3 tip = tip();
        float damage = StormcatcherConfig.TESLA_DAMAGE.get().floatValue();
        for (LivingEntity target : targets) {
            StormArcs.drawArc(level, tip, StormArcs.center(target));
            target.hurt(ModDamageTypes.staticShock(level), damage);
            if (target.isAlive()) {
                StormArcs.charge(level, target, null, StormArcs.STATIC_CHARGE_DURATION);
            }
        }
        level.playSound(null, worldPosition, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, 0.8F, 1.2F + level.getRandom().nextFloat() * 0.3F);
        if (!overcharged) {
            setZaps(zaps - 1);
        }
        return targets.size();
    }

    private List<LivingEntity> findTargets(ServerLevel level, int count) {
        double range = StormcatcherConfig.TESLA_RANGE.get();
        Vec3 tip = tip();
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(range),
                        entity -> entity instanceof Enemy && entity.isAlive() && entity.distanceToSqr(tip) <= range * range && canSee(level, tip, entity))
                .stream()
                .sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(tip)))
                .limit(count)
                .toList();
    }

    private boolean canSee(ServerLevel level, Vec3 tip, LivingEntity target) {
        ClipContext sight = new ClipContext(tip, StormArcs.center(target), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target);
        return level.clip(sight).getType() == HitResult.Type.MISS;
    }

    /** Tops the coil up from touching charge buffers (collectors, banks, generators), one charge per cycle. */
    private void refuel(ServerLevel level) {
        if (chargeSpace() > 0) {
            addCharge(ChargeBuffer.drawFromNeighbours(level, worldPosition, 1, buffer -> true));
        }
    }

    /** Just above the coil's head, so its own shape never blocks its line of sight. */
    public Vec3 tip() {
        return Vec3.atLowerCornerOf(worldPosition).add(0.5, 1.05, 0.5);
    }

    /** Whole storm charges that still fit. */
    public int chargeSpace() {
        return (CAPACITY * ZAPS_PER_CHARGE - zaps) / ZAPS_PER_CHARGE;
    }

    public void addCharge(int charge) {
        setZaps(zaps + charge * ZAPS_PER_CHARGE);
    }

    /** Stored energy, in storm charge (rounded up). */
    public int getCharge() {
        return Mth.positiveCeilDiv(zaps, ZAPS_PER_CHARGE);
    }

    public int getZaps() {
        return zaps;
    }

    public void setZaps(int value) {
        int clamped = Mth.clamp(value, 0, CAPACITY * ZAPS_PER_CHARGE);
        if (clamped != zaps) {
            zaps = clamped;
            setChanged();
            refreshChargedState();
        }
    }

    public int getComparatorSignal() {
        return zaps <= 0 ? 0 : Mth.clamp(1 + zaps * 14 / (CAPACITY * ZAPS_PER_CHARGE), 1, 15);
    }

    private void refreshChargedState() {
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = getBlockState();
        boolean charged = zaps > 0;
        if (state.hasProperty(TeslaCoilBlock.CHARGED) && state.getValue(TeslaCoilBlock.CHARGED) != charged) {
            level.setBlock(worldPosition, state.setValue(TeslaCoilBlock.CHARGED, charged), Block.UPDATE_CLIENTS);
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_ZAPS, zaps);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        zaps = Mth.clamp(tag.getInt(TAG_ZAPS), 0, CAPACITY * ZAPS_PER_CHARGE);
    }
}
