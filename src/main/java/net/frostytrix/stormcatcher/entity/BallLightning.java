package net.frostytrix.stormcatcher.entity;

import java.util.List;
import java.util.UUID;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A slow, short-lived orb left behind by Supercell and Tempest strikes. It ignores anyone without metal and drifts toward
 * whoever is wearing or holding conductive gear, or toward iron golems. On contact, or when struck in melee, it
 * detonates in a burst of static. Shoot it instead: killed at range, it pops harmlessly and drops Static Essence.
 * <p>
 * A glass bottle used on a wild orb catches it as Ball Lightning in a Jar. Released from the jar, it is
 * {@linkplain #isReleased() tame}: for {@link #RELEASED_LIFETIME} ticks it hunts monsters only, and its burst spares
 * players and their pets.
 */
public class BallLightning extends StormSpirit {
    private static final int MAX_LIFETIME = 1200;
    public static final int RELEASED_LIFETIME = 200;
    private static final double BURST_RADIUS = 3.0;
    private static final float BURST_DAMAGE = 6.0F;
    private static final int BURST_STATIC_DURATION = 120;
    private static final String TAG_RELEASED = "Released";
    private static final String TAG_OWNER = "Owner";

    private boolean released;
    @Nullable
    private UUID ownerId;

    public BallLightning(EntityType<? extends BallLightning> type, Level level) {
        super(type, level);
        this.xpReward = 3;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.FLYING_SPEED, 0.08)
                .add(Attributes.MOVEMENT_SPEED, 0.12)
                .add(Attributes.ATTACK_DAMAGE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 0.6));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                player -> !isReleased() && ConductiveStrikes.conductivity(player) > 0));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, 10, true, false, golem -> !isReleased()));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Mob.class, 5, false, false,
                mob -> isReleased() && mob instanceof Enemy && !(mob instanceof StormSpirit)));
    }

    /**
     * Releases a tame orb from a jar at {@code pos}, drifting along {@code motion}, on behalf of {@code owner}.
     * Returns null if the entity could not be created.
     */
    @Nullable
    public static BallLightning release(ServerLevel level, Player owner, Vec3 pos, Vec3 motion) {
        BallLightning ball = ModEntities.BALL_LIGHTNING.get().create(level);
        if (ball == null) {
            return null;
        }
        ball.moveTo(pos.x, pos.y, pos.z, owner.getYRot(), 0.0F);
        ball.setDeltaMovement(motion);
        ball.released = true;
        ball.ownerId = owner.getUUID();
        level.addFreshEntity(ball);
        return ball;
    }

    public boolean isReleased() {
        return released;
    }

    @Nullable
    public UUID getOwnerId() {
        return ownerId;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (released && this.tickCount > RELEASED_LIFETIME) {
            detonate();
        } else if (this.tickCount > MAX_LIFETIME) {
            fade();
        }
    }

    /** It hums as it drifts, so it never sneaks up on anyone. */
    @Override
    protected SoundEvent getAmbientSound() {
        return ModSounds.BALL_LIGHTNING_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 20;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.LIGHTNING_ARC.get();
    }

    @Override
    protected float getSoundVolume() {
        return 1.0F;
    }

    /** A glass bottle catches a wild orb. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (released || !stack.is(Items.GLASS_BOTTLE)) {
            return super.mobInteract(player, hand);
        }
        if (!this.level().isClientSide) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ModItems.BALL_LIGHTNING_JAR.get())));
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.PLAYERS, 1.0F, 1.4F);
            this.discard();
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    /** Reaching its target means touching it. */
    @Override
    public boolean doHurtTarget(Entity target) {
        detonate();
        return true;
    }

    /** Melee contact sets it off; projectiles and everything else simply wound it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && this.isAlive() && source.getDirectEntity() instanceof LivingEntity
                && !source.is(DamageTypeTags.IS_PROJECTILE)) {
            detonate();
            return true;
        }
        return super.hurt(source, amount);
    }

    /**
     * Bursts: damages and Static Charges every non-spirit within reach (a released orb only what its owner would fight),
     * then vanishes without loot.
     */
    public void detonate() {
        if (!(this.level() instanceof ServerLevel level) || this.isRemoved()) {
            return;
        }
        Vec3 center = this.position().add(0.0, this.getBbHeight() * 0.5, 0.0);
        Player owner = ownerId == null ? null : level.getPlayerByUUID(ownerId);
        List<LivingEntity> caught = level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(BURST_RADIUS),
                entity -> entity != this && entity.isAlive() && !(entity instanceof StormSpirit) && !entity.isSpectator() && canHarm(entity, owner));
        for (LivingEntity entity : caught) {
            StormArcs.drawArc(level, center, StormArcs.center(entity));
            entity.hurt(ModDamageTypes.staticArc(level, this, owner != null ? owner : this), BURST_DAMAGE);
            if (entity.isAlive()) {
                StormArcs.charge(level, entity, this, BURST_STATIC_DURATION);
            }
        }
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
        StormArcs.burst(level, center, 60, 0.8);
        level.playSound(null, center.x, center.y, center.z, ModSounds.LIGHTNING_ARC.get(), SoundSource.HOSTILE, 2.0F, 0.6F);
        this.discard();
    }

    private boolean canHarm(LivingEntity entity, @Nullable Player owner) {
        if (!released) {
            return true;
        }
        if (entity instanceof Player) {
            return false;
        }
        return owner != null ? StormArcs.isHostileTo(entity, owner) : entity instanceof Enemy;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(TAG_RELEASED, released);
        if (ownerId != null) {
            tag.putUUID(TAG_OWNER, ownerId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        released = tag.getBoolean(TAG_RELEASED);
        ownerId = tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : null;
    }
}
