package net.frostytrix.stormcatcher.entity;

import java.util.EnumSet;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A small, sullen storm cloud of the Wisp family (Thunderstorms and worse). It drifts {@link #HOVER_HEIGHT} blocks above
 * its target and rains on it. Every few seconds, when the target stands under open sky, it marks the spot where they
 * stand with a crackling column, and {@link #CHARGE_TICKS} ticks later lightning falls there: keep moving. Its bolts are
 * made by the cloud, so they count as artificial (no charge, no Lichtenberg Marks) and never heal it.
 */
public class Thunderhead extends StormSpirit {
    public static final int HOVER_HEIGHT = 6;
    public static final int CHARGE_TICKS = 40;
    public static final String OWN_BOLT_TAG = Stormcatcher.MOD_ID + ".thunderhead";
    private static final int MIN_STRIKE_INTERVAL = 100;
    private static final int MAX_STRIKE_INTERVAL = 160;
    private static final double STRIKE_RANGE = 24.0;

    private int strikeCooldown = MIN_STRIKE_INTERVAL;
    private int chargeTicks;
    @Nullable
    private Vec3 strikeSpot;

    public Thunderhead(EntityType<? extends Thunderhead> type, Level level) {
        super(type, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.FLYING_SPEED, 0.1)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    /** Thunderstorms, Supercells and Tempests (not Squalls). */
    public static boolean checkThunderheadSpawnRules(EntityType<Thunderhead> type, ServerLevelAccessor level, MobSpawnType spawnType,
                                                     BlockPos pos, RandomSource random) {
        return checkStormSpawnRules(type, level, spawnType, pos, random, StormTier.THUNDERSTORM);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new HoverAboveTargetGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 0.6));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            for (int i = 0; i < 2; i++) {
                this.level().addParticle(ParticleTypes.FALLING_WATER, this.getRandomX(0.7), this.getY(), this.getRandomZ(0.7), 0.0, 0.0, 0.0);
            }
        } else if (this.level() instanceof ServerLevel level) {
            updateStrike(level);
        }
    }

    /**
     * One tick of the strike cycle: count down, mark the target's spot, charge, then strike. Returns the bolt on the tick
     * lightning falls, otherwise null.
     */
    @Nullable
    public LightningBolt updateStrike(ServerLevel level) {
        if (strikeSpot != null) {
            chargeTicks++;
            if (chargeTicks % 4 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, strikeSpot.x, strikeSpot.y + 0.1, strikeSpot.z, 6, 0.25, 0.05, 0.25, 0.02);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, strikeSpot.x, strikeSpot.y + 1.5, strikeSpot.z, 4, 0.05, 1.2, 0.05, 0.0);
            }
            if (chargeTicks >= CHARGE_TICKS) {
                LightningBolt bolt = strike(level, strikeSpot);
                strikeSpot = null;
                chargeTicks = 0;
                strikeCooldown = MIN_STRIKE_INTERVAL + this.random.nextInt(MAX_STRIKE_INTERVAL - MIN_STRIKE_INTERVAL + 1);
                return bolt;
            }
            return null;
        }
        LivingEntity target = this.getTarget();
        if (strikeCooldown > 0) {
            strikeCooldown--;
            return null;
        }
        if (target != null && target.isAlive() && this.distanceTo(target) <= STRIKE_RANGE && level.canSeeSky(target.blockPosition())) {
            beginStrike(target.position());
        }
        return null;
    }

    /** Marks {@code spot}; lightning falls there {@link #CHARGE_TICKS} ticks later. */
    public void beginStrike(Vec3 spot) {
        this.strikeSpot = spot;
        this.chargeTicks = 0;
        this.playSound(ModSounds.STORM_WISP_SHOOT.get(), 1.2F, 0.5F);
    }

    @Nullable
    public Vec3 getStrikeSpot() {
        return strikeSpot;
    }

    private LightningBolt strike(ServerLevel level, Vec3 spot) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(spot);
            bolt.addTag(LightningEvents.ARTIFICIAL_BOLT_TAG);
            bolt.addTag(OWN_BOLT_TAG);
            level.addFreshEntity(bolt);
            level.playSound(null, spot.x, spot.y, spot.z, ModSounds.LIGHTNING_ARC.get(), SoundSource.HOSTILE, 1.0F, 0.6F);
        }
        return bolt;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.65F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F;
    }

    /** Other storms' lightning feeds it like any storm spirit; its own bolts don't. */
    @Override
    public void thunderHit(ServerLevel level, LightningBolt lightning) {
        if (!lightning.getTags().contains(OWN_BOLT_TAG)) {
            super.thunderHit(level, lightning);
        }
    }

    /** Keeps the cloud a few blocks above its target, re-aiming twice a second. */
    static class HoverAboveTargetGoal extends Goal {
        private final Thunderhead cloud;
        private int retarget;

        HoverAboveTargetGoal(Thunderhead cloud) {
            this.cloud = cloud;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = cloud.getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public void tick() {
            LivingEntity target = cloud.getTarget();
            if (target != null && --retarget <= 0) {
                retarget = 10;
                cloud.getMoveControl().setWantedPosition(target.getX(), target.getY() + HOVER_HEIGHT, target.getZ(), 1.0);
            }
        }
    }
}
