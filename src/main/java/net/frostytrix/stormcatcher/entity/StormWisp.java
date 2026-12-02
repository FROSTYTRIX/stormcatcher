package net.frostytrix.stormcatcher.entity;

import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** A crackling knot of storm energy that keeps its distance and pelts players with {@link StaticBolt}s. */
public class StormWisp extends StormSpirit implements RangedAttackMob {
    public StormWisp(EntityType<? extends StormWisp> type, Level level) {
        super(type, level);
        this.xpReward = 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.FLYING_SPEED, 0.14)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    /** Any thunderstorm. */
    public static boolean checkStormWispSpawnRules(EntityType<StormWisp> type, ServerLevelAccessor level, MobSpawnType spawnType,
                                                   BlockPos pos, RandomSource random) {
        return checkStormSpawnRules(type, level, spawnType, pos, random, StormTier.SQUALL);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new RangedAttackGoal(this, 1.0, 30, 50, 14.0F));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        StaticBolt bolt = new StaticBolt(this.level(), this);
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.5) - bolt.getY();
        double dz = target.getZ() - this.getZ();
        float inaccuracy = 10.0F - this.level().getDifficulty().getId() * 3.0F;
        bolt.shoot(dx, dy, dz, 1.1F, inaccuracy);
        this.playSound(ModSounds.STORM_WISP_SHOOT.get(), 1.0F, 0.9F + this.getRandom().nextFloat() * 0.3F);
        this.level().addFreshEntity(bolt);
    }
}
