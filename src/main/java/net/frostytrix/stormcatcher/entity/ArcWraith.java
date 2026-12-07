package net.frostytrix.stormcatcher.entity;

import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/**
 * The elite of the Wisp family, born only in Supercells and Tempests. Instead of throwing bolts it lashes its target
 * with an instant arc that then forks to up to {@link #CHAIN_JUMPS} more creatures standing nearby, so crowding together
 * (or bringing pets) is a bad idea.
 */
public class ArcWraith extends StormSpirit implements RangedAttackMob {
    public static final float ARC_DAMAGE = 5.0F;
    public static final float CHAIN_DAMAGE = 3.0F;
    public static final int CHAIN_JUMPS = 2;
    public static final double CHAIN_RANGE = 5.0;
    private static final float ATTACK_RANGE = 16.0F;

    public ArcWraith(EntityType<? extends ArcWraith> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.FLYING_SPEED, 0.12)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    /** Supercells and Tempests only. */
    public static boolean checkArcWraithSpawnRules(EntityType<ArcWraith> type, ServerLevelAccessor level, MobSpawnType spawnType,
                                                   BlockPos pos, RandomSource random) {
        return checkStormSpawnRules(type, level, spawnType, pos, random, StormTier.SUPERCELL);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new RangedAttackGoal(this, 1.0, 50, 70, ATTACK_RANGE));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 0.8));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.75F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        if (this.level() instanceof ServerLevel level) {
            lash(level, target);
        }
    }

    /** Arcs into {@code target}, then forks. Returns how many creatures the arc reached, the target included. */
    public int lash(ServerLevel level, LivingEntity target) {
        StormArcs.drawArc(level, StormArcs.center(this), StormArcs.center(target));
        target.hurt(ModDamageTypes.staticArc(level, this, this), ARC_DAMAGE);
        if (target.isAlive()) {
            StormArcs.charge(level, target, this, StormArcs.STATIC_CHARGE_DURATION);
        }
        level.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.HOSTILE, 1.0F, 0.7F);

        Set<LivingEntity> struck = new HashSet<>();
        struck.add(target);
        LivingEntity current = target;
        for (int jump = 0; jump < CHAIN_JUMPS; jump++) {
            LivingEntity next = nextInChain(level, current, struck);
            if (next == null) {
                break;
            }
            StormArcs.drawArc(level, StormArcs.center(current), StormArcs.center(next));
            next.hurt(ModDamageTypes.staticArc(level, this, this), CHAIN_DAMAGE);
            if (next.isAlive()) {
                StormArcs.charge(level, next, this, StormArcs.STATIC_CHARGE_DURATION);
            }
            struck.add(next);
            current = next;
        }
        return struck.size();
    }

    @Nullable
    private LivingEntity nextInChain(ServerLevel level, LivingEntity from, Set<LivingEntity> struck) {
        return level.getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(CHAIN_RANGE),
                        candidate -> !struck.contains(candidate) && canChainTo(candidate) && candidate.distanceTo(from) <= CHAIN_RANGE)
                .stream()
                .min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(from)))
                .orElse(null);
    }

    /** Anything alive that isn't storm-born itself, a decoration or a player outside survival. */
    public static boolean canChainTo(LivingEntity candidate) {
        if (!candidate.isAlive() || candidate instanceof StormSpirit || candidate instanceof ArmorStand) {
            return false;
        }
        return !(candidate instanceof Player player) || (!player.isCreative() && !player.isSpectator());
    }
}
