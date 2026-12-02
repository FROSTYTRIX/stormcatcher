package net.frostytrix.stormcatcher.entity;

import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A tiny, fast storm spirit that swarms in groups of three to five during real thunderstorms. Each touch zaps for a
 * little damage and one stack of Static Charge, so a swarm can push a target into an Overload.
 */
public class Spark extends StormSpirit {
    private static final int ZAP_DURATION = 80;

    public Spark(EntityType<? extends Spark> type, Level level) {
        super(type, level);
        this.xpReward = 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.FLYING_SPEED, 0.22)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    /** Thunderstorms and worse; squalls are too weak to throw off sparks. */
    public static boolean checkSparkSpawnRules(EntityType<Spark> type, ServerLevelAccessor level, MobSpawnType spawnType,
                                               BlockPos pos, RandomSource random) {
        return checkStormSpawnRules(type, level, spawnType, pos, random, StormTier.THUNDERSTORM);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** A melee touch zaps: normal attack damage plus one stack of Static Charge. */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living && living.isAlive() && this.level() instanceof ServerLevel level) {
            StormArcs.charge(level, living, this, ZAP_DURATION);
            StormArcs.drawArc(level, StormArcs.center(this), StormArcs.center(living));
            level.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.HOSTILE, 0.5F, 1.8F);
        }
        return hit;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.6F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.35F;
    }
}
