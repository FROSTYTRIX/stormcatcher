package net.frostytrix.stormcatcher.entity;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Shared behaviour of the storm's creatures (Storm Wisp, Spark, Ball Lightning): free, gravity-free flight; immunity to
 * falls and to Static Charge; healed and empowered by lightning; and, when the storm spawned them, they fade once it
 * passes.
 */
public abstract class StormSpirit extends Monster {
    private static final String TAG_STORM_BORN = "StormBorn";
    private static final int FADE_CHECK_INTERVAL = 20;
    private static final int FADE_ROLL = 8;

    /** True for spirits the storm itself made; only those dissolve when it ends. */
    private boolean stormBorn;

    protected StormSpirit(EntityType<? extends StormSpirit> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.setNoGravity(true);
    }

    /**
     * Natural spawns need an open sky, a thunderstorm of at least {@code minimumTier}, and a roll against that storm's
     * spawn factor. Spawners and eggs only need the usual checks.
     */
    protected static boolean checkStormSpawnRules(EntityType<? extends StormSpirit> type, ServerLevelAccessor level, MobSpawnType spawnType,
                                                  BlockPos pos, RandomSource random, StormTier minimumTier) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        boolean natural = spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION;
        if (natural) {
            StormTier tier = StormFront.tier(level.getLevel());
            if (!level.getLevel().isThundering() || !level.canSeeSky(pos) || !tier.atLeast(minimumTier)
                    || random.nextFloat() >= tier.spawnFactor()) {
                return false;
            }
        }
        return Mob.checkMobSpawnRules(type, level, spawnType, pos, random);
    }

    public void setStormBorn(boolean stormBorn) {
        this.stormBorn = stormBorn;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    @SuppressWarnings("deprecation") // Override-only API: NeoForge deprecates external calls, overriding is intended.
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                        @Nullable SpawnGroupData spawnGroupData) {
        if (spawnType == MobSpawnType.NATURAL) {
            this.stormBorn = true;
        }
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    /** Vex-style free flight: no gravity, no ground friction, gentle air drag. */
    @Override
    public void travel(Vec3 travelVector) {
        if (this.isControlledByLocalInstance()) {
            if (this.isInWater()) {
                this.moveRelative(0.02F, travelVector);
                this.move(MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale(0.8F));
            } else if (this.isInLava()) {
                this.moveRelative(0.02F, travelVector);
                this.move(MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale(0.5));
            } else {
                this.moveRelative(this.getSpeed(), travelVector);
                this.move(MoverType.SELF, this.getDeltaMovement());
                this.setDeltaMovement(this.getDeltaMovement().scale(0.91F));
            }
        }
        this.calculateEntityAnimation(false);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        Level level = this.level();
        if (level.isClientSide) {
            if (this.random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, this.getRandomX(0.6), this.getRandomY(), this.getRandomZ(0.6), 0.0, 0.0, 0.0);
            }
            return;
        }
        if (this.stormBorn && !level.isThundering() && !this.isPersistenceRequired()
                && this.tickCount % FADE_CHECK_INTERVAL == 0 && this.random.nextInt(FADE_ROLL) == 0
                && StormcatcherConfig.WISPS_FADE_AFTER_STORM.get()) {
            fade();
        }
    }

    /** Dissolves into sparks, leaving nothing behind. */
    protected void fade() {
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(0.5), this.getZ(), 24, 0.3, 0.3, 0.3, 0.15);
        }
        this.playSound(ModSounds.STORM_WISP_DEATH.get(), 0.6F, 1.4F);
        this.discard();
    }

    /** Health one hit of {@code lightning} gives back: all of it. */
    protected float lightningHealing(LightningBolt lightning) {
        return this.getMaxHealth();
    }

    /** Lightning feeds a storm spirit instead of hurting it. */
    @Override
    public void thunderHit(ServerLevel level, LightningBolt lightning) {
        this.heal(lightningHealing(lightning));
        this.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
        this.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1));
    }

    @Override
    @SuppressWarnings("deprecation") // Override-only API, like finalizeSpawn.
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(ModEffects.STATIC_CHARGE) && super.canBeAffected(effect);
    }

    /**
     * Monsters normally score bright positions as unusable, which also vetoes natural spawns in daylight. Storm spirits
     * are bound to the storm, not to darkness, so every position is equally fine.
     */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0.0F;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean onClimbable() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.STORM_WISP_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return ModSounds.STORM_WISP_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.STORM_WISP_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(TAG_STORM_BORN, this.stormBorn);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.stormBorn = tag.getBoolean(TAG_STORM_BORN);
    }
}
