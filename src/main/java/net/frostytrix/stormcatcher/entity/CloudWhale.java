package net.frostytrix.stormcatcher.entity;

import java.util.EnumSet;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * A peaceful leviathan of the Cloud Layer. It drifts slowly between {@link #MIN_ALTITUDE} and {@link #MAX_ALTITUDE},
 * trailing rain, and in a thunderstorm its wake now and then sends natural lightning to the ground far below. Shear its
 * back for {@link #MIN_NIMBUS}-{@link #MAX_NIMBUS} Nimbus; the cloud regrows in {@link #REGROW_TICKS} ticks.
 */
public class CloudWhale extends FlyingMob {
    public static final int MIN_ALTITUDE = 190;
    public static final int MAX_ALTITUDE = 230;
    public static final int MIN_NIMBUS = 2;
    public static final int MAX_NIMBUS = 4;
    public static final int REGROW_TICKS = 6000;
    /** One in this many ticks, in a thunderstorm, the whale's wake sends a bolt down. */
    public static final int WAKE_STRIKE_CHANCE = 600;
    private static final EntityDataAccessor<Boolean> SHEARED = SynchedEntityData.defineId(CloudWhale.class, EntityDataSerializers.BOOLEAN);
    private static final String TAG_REGROW = "Regrow";

    private int regrow;

    public CloudWhale(EntityType<? extends CloudWhale> type, Level level) {
        super(type, level);
        this.moveControl = new WhaleMoveControl(this);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.FOLLOW_RANGE, 64.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHEARED, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(5, new DriftGoal(this));
    }

    public boolean isSheared() {
        return this.entityData.get(SHEARED);
    }

    public void setSheared(boolean sheared) {
        this.entityData.set(SHEARED, sheared);
        this.regrow = sheared ? REGROW_TICKS : 0;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            for (int i = 0; i < 3; i++) {
                this.level().addParticle(ParticleTypes.FALLING_WATER, this.getRandomX(1.2), this.getY(), this.getRandomZ(1.2), 0.0, 0.0, 0.0);
            }
            return;
        }
        if (isSheared() && --regrow <= 0) {
            setSheared(false);
        }
        if (this.level() instanceof ServerLevel level && level.isThundering() && this.random.nextInt(WAKE_STRIKE_CHANCE) == 0) {
            wakeStrike(level);
        }
    }

    /** A natural bolt on the ground below the whale. Returns it, or null if nothing below was loaded. */
    public LightningBolt wakeStrike(ServerLevel level) {
        BlockPos column = this.blockPosition().offset(this.random.nextInt(9) - 4, 0, this.random.nextInt(9) - 4);
        if (!level.isLoaded(column)) {
            return null;
        }
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        if (ground.getY() >= this.getBlockY()) {
            return null;
        }
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(Vec3.atBottomCenterOf(ground));
            level.addFreshEntity(bolt);
        }
        return bolt;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.canPerformAction(ItemAbilities.SHEARS_HARVEST) || isSheared()) {
            return InteractionResult.PASS;
        }
        if (this.level() instanceof ServerLevel level) {
            shear(level);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    /** Takes nimbus off the whale's back. Returns how much fell. */
    public int shear(ServerLevel level) {
        int count = MIN_NIMBUS + this.random.nextInt(MAX_NIMBUS - MIN_NIMBUS + 1);
        for (int i = 0; i < count; i++) {
            this.spawnAtLocation(new ItemStack(ModItems.NIMBUS.get()), 1.5F);
        }
        setSheared(true);
        level.playSound(null, this, SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 1.0F, 0.6F);
        return count;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ELDER_GUARDIAN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ELDER_GUARDIAN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ELDER_GUARDIAN_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.4F + this.random.nextFloat() * 0.1F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TAG_REGROW, isSheared() ? regrow : 0);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int remaining = tag.getInt(TAG_REGROW);
        this.entityData.set(SHEARED, remaining > 0);
        this.regrow = remaining;
    }

    /** Glides toward its wanted point, turning its body to face the way it swims. */
    static class WhaleMoveControl extends MoveControl {
        private static final double ACCELERATION = 0.008;

        WhaleMoveControl(CloudWhale whale) {
            super(whale);
        }

        @Override
        public void tick() {
            if (this.operation != MoveControl.Operation.MOVE_TO) {
                return;
            }
            Vec3 toTarget = new Vec3(this.wantedX - this.mob.getX(), this.wantedY - this.mob.getY(), this.wantedZ - this.mob.getZ());
            double distance = toTarget.length();
            if (distance < 2.0) {
                this.operation = MoveControl.Operation.WAIT;
                this.mob.setDeltaMovement(this.mob.getDeltaMovement().scale(0.5));
                return;
            }
            this.mob.setDeltaMovement(this.mob.getDeltaMovement().add(toTarget.scale(ACCELERATION / distance)));
            Vec3 motion = this.mob.getDeltaMovement();
            float yaw = -((float) Mth.atan2(motion.x, motion.z)) * Mth.RAD_TO_DEG;
            this.mob.setYRot(yaw);
            this.mob.yBodyRot = yaw;
        }
    }

    /** Picks a new point in the cloud band now and then and drifts there. */
    static class DriftGoal extends Goal {
        private static final int RANGE = 24;
        private final CloudWhale whale;

        DriftGoal(CloudWhale whale) {
            this.whale = whale;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            MoveControl control = whale.getMoveControl();
            return !control.hasWanted() || whale.getRandom().nextInt(80) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            RandomSource random = whale.getRandom();
            double x = whale.getX() + (random.nextDouble() * 2.0 - 1.0) * RANGE;
            double y = Mth.clamp(whale.getY() + (random.nextDouble() * 2.0 - 1.0) * 4.0, MIN_ALTITUDE, MAX_ALTITUDE);
            double z = whale.getZ() + (random.nextDouble() * 2.0 - 1.0) * RANGE;
            whale.getMoveControl().setWantedPosition(x, y, z, 1.0);
        }
    }
}
