package net.frostytrix.stormcatcher.block.entity;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.VanDeGraaffGeneratorBlock;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Charge without a storm, paid for in sweat. Each crank (at most one every {@link #CRANK_INTERVAL} ticks) costs the
 * player {@link #CRANK_EXHAUSTION} exhaustion, and every {@code generatorCranksPerCharge} cranks rub up one storm charge
 * on the dome, which holds {@link #CAPACITY}. A starving player is too weak to turn the crank.
 */
public class VanDeGraaffBlockEntity extends BlockEntity implements ChargeBuffer {
    public static final int CAPACITY = 4;
    public static final int CRANK_INTERVAL = 4;
    public static final float CRANK_EXHAUSTION = 0.3F;
    private static final String TAG_CHARGE = "Charge";
    private static final String TAG_PROGRESS = "Progress";

    private int charge;
    private int progress;
    private long lastCrank = -CRANK_INTERVAL;

    public VanDeGraaffBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VAN_DE_GRAAFF_GENERATOR.get(), pos, state);
    }

    public enum CrankResult {
        /** Cranked too soon after the last turn: nothing happens. */
        TOO_SOON,
        /** The player has no food left to burn. */
        EXHAUSTED,
        /** The belt turned; the dome is still building charge. */
        TURNED,
        /** The belt turned and a full charge formed. */
        CHARGED,
        /** The dome is already full; the crank spins freely. */
        FULL
    }

    /** One turn of the crank at game time {@code now}. */
    public CrankResult crank(ServerLevel level, Player player, long now) {
        if (now - lastCrank < CRANK_INTERVAL) {
            return CrankResult.TOO_SOON;
        }
        if (charge >= CAPACITY) {
            return CrankResult.FULL;
        }
        if (!player.getAbilities().instabuild && player.getFoodData().getFoodLevel() <= 0) {
            return CrankResult.EXHAUSTED;
        }
        lastCrank = now;
        player.causeFoodExhaustion(CRANK_EXHAUSTION);
        level.playSound(null, worldPosition, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, 0.6F, 0.6F + level.getRandom().nextFloat() * 0.3F);
        progress++;
        setChanged();
        if (progress < StormcatcherConfig.GENERATOR_CRANKS_PER_CHARGE.get()) {
            return CrankResult.TURNED;
        }
        progress = 0;
        insertCharge(1);
        Vec3 dome = dome();
        StormArcs.burst(level, dome, 16, 0.3);
        StormArcs.drawArc(level, dome, player.getEyePosition().subtract(0.0, 0.4, 0.0));
        level.playSound(null, worldPosition, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, 0.7F, 1.6F);
        return CrankResult.CHARGED;
    }

    public Vec3 dome() {
        return Vec3.atLowerCornerOf(worldPosition).add(0.5, 0.8, 0.5);
    }

    /** Crank progress toward the next charge, 0..99. */
    public int progressPercent() {
        return progress * 100 / StormcatcherConfig.GENERATOR_CRANKS_PER_CHARGE.get();
    }

    @Override
    public int getCharge() {
        return charge;
    }

    @Override
    public int getCapacity() {
        return CAPACITY;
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
            BlockState state = getBlockState();
            if (state.hasProperty(VanDeGraaffGeneratorBlock.CHARGED) && state.getValue(VanDeGraaffGeneratorBlock.CHARGED) != (charge > 0)) {
                level.setBlock(worldPosition, state.setValue(VanDeGraaffGeneratorBlock.CHARGED, charge > 0), Block.UPDATE_ALL);
            }
            level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_CHARGE, charge);
        tag.putInt(TAG_PROGRESS, progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge = Mth.clamp(tag.getInt(TAG_CHARGE), 0, CAPACITY);
        progress = Math.max(0, tag.getInt(TAG_PROGRESS));
    }
}
