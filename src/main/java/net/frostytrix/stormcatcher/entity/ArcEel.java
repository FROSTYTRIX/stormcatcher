package net.frostytrix.stormcatcher.entity;

import java.util.List;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * An eel that rides storms into the oceans: it only surfaces while it thunders. Every {@link #PULSE_INTERVAL} ticks it
 * electrifies the water around it, Static Charging everything swimming within {@link #PULSE_RADIUS} blocks that isn't a
 * fish (and Static Charge spreads through water). Strike it in melee from the water and it shocks you back. It can be
 * caught in a bucket. Electricity is its element: no shock or arc hurts it and Static Charge never takes hold. Only real
 * lightning does it harm.
 */
public class ArcEel extends AbstractFish {
    public static final int PULSE_INTERVAL = 40;
    public static final double PULSE_RADIUS = 4.0;

    public ArcEel(EntityType<? extends ArcEel> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 8.0);
    }

    /** Ocean surface water, and only during a thunderstorm (spawn eggs and buckets work any time). */
    public static boolean checkArcEelSpawnRules(EntityType<ArcEel> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
                                                RandomSource random) {
        return WaterAnimal.checkSurfaceWaterAnimalSpawnRules(type, level, spawnType, pos, random)
                && (spawnType != MobSpawnType.NATURAL || level.getLevelData().isThundering());
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(ModItems.ARC_EEL_BUCKET.get());
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.SALMON_FLOP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.SALMON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SALMON_DEATH;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel level && this.tickCount % PULSE_INTERVAL == 0 && this.isInWater()) {
            pulse(level);
        }
    }

    /** Electrifies the water around the eel. Returns how many creatures it charged. */
    public int pulse(ServerLevel level) {
        Vec3 center = StormArcs.center(this);
        List<LivingEntity> swimmers = level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(PULSE_RADIUS),
                entity -> entity != this && entity.isAlive() && entity.isInWater() && !(entity instanceof AbstractFish) && !entity.isSpectator());
        for (LivingEntity swimmer : swimmers) {
            StormArcs.drawArc(level, center, StormArcs.center(swimmer));
            StormArcs.charge(level, swimmer, this, StormArcs.STATIC_CHARGE_DURATION);
        }
        if (!swimmers.isEmpty()) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.NEUTRAL, 0.7F, 1.3F);
        }
        return swimmers.size();
    }

    /** Shocks and arcs ({@code #stormcatcher:is_static}) pass through it harmlessly; lightning bolts still hurt. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(ModTags.IS_STATIC) || super.isInvulnerableTo(source);
    }

    @Override
    @SuppressWarnings("deprecation") // Override-only API, like finalizeSpawn.
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(ModEffects.STATIC_CHARGE) && super.canBeAffected(effect);
    }

    /** Whoever strikes it by hand while in the water takes a shock. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && this.level() instanceof ServerLevel level && StormArcs.isMeleeHit(source)
                && source.getEntity() instanceof LivingEntity attacker && attacker.isInWater()) {
            StormArcs.drawArc(level, StormArcs.center(this), StormArcs.center(attacker));
            StormArcs.charge(level, attacker, this, StormArcs.STATIC_CHARGE_DURATION);
        }
        return hurt;
    }
}
