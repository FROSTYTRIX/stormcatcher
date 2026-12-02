package net.frostytrix.stormcatcher.entity;

import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.item.TempestMaulItem;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A Stormcaller Hammer or Tempest Maul thrown with Recall. The first thing it hits, creature or block, takes the blow
 * ({@link #HAMMER_DAMAGE}, or {@link #MAUL_DAMAGE} for the maul) and, if the weapon still holds charge, one charge calls
 * a bolt down onto that spot. Then it flies back to its thrower like a loyal trident and drops back into their
 * inventory. It never despawns while its thrower can catch it.
 */
public class ThrownStormHammer extends AbstractArrow {
    public static final float HAMMER_DAMAGE = 8.0F;
    public static final float MAUL_DAMAGE = 12.0F;
    /** How hard it pulls back toward its thrower, like Loyalty III. */
    public static final int RETURN_SPEED = 3;
    private static final EntityDataAccessor<ItemStack> DATA_ITEM = SynchedEntityData.defineId(ThrownStormHammer.class,
            EntityDataSerializers.ITEM_STACK);
    private static final String TAG_DEALT_DAMAGE = "DealtDamage";
    private static final String TAG_STRUCK = "Struck";

    private boolean dealtDamage;
    private boolean struck;
    private int returnTicks;

    public ThrownStormHammer(EntityType<? extends ThrownStormHammer> type, Level level) {
        super(type, level);
    }

    public ThrownStormHammer(Level level, LivingEntity thrower, ItemStack weapon) {
        super(ModEntities.STORM_HAMMER.get(), thrower, level, weapon, null);
        this.entityData.set(DATA_ITEM, weapon.copyWithCount(1));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ITEM, ItemStack.EMPTY);
    }

    /** The weapon as the client sees it, for rendering. */
    public ItemStack getDisplayItem() {
        ItemStack shown = this.entityData.get(DATA_ITEM);
        return shown.isEmpty() ? new ItemStack(ModItems.STORMCALLER_HAMMER.get()) : shown;
    }

    /** The weapon itself, with its charge and wear. */
    public ItemStack getWeapon() {
        return this.getPickupItemStackOrigin();
    }

    public boolean hasStruck() {
        return struck;
    }

    @Override
    public void tick() {
        if (this.inGroundTime > 4) {
            this.dealtDamage = true;
        }
        Entity owner = this.getOwner();
        if ((this.dealtDamage || this.isNoPhysics()) && owner != null) {
            if (!canReturnTo(owner)) {
                if (!this.level().isClientSide && this.pickup == AbstractArrow.Pickup.ALLOWED) {
                    this.spawnAtLocation(this.getPickupItem(), 0.1F);
                }
                this.discard();
            } else {
                this.setNoPhysics(true);
                Vec3 toOwner = owner.getEyePosition().subtract(this.position());
                this.setPosRaw(this.getX(), this.getY() + toOwner.y * 0.015 * RETURN_SPEED, this.getZ());
                if (this.level().isClientSide) {
                    this.yOld = this.getY();
                }
                this.setDeltaMovement(this.getDeltaMovement().scale(0.95).add(toOwner.normalize().scale(0.05 * RETURN_SPEED)));
                if (this.returnTicks == 0) {
                    this.playSound(SoundEvents.TRIDENT_RETURN, 10.0F, 0.8F);
                }
                this.returnTicks++;
            }
        }
        super.tick();
    }

    private static boolean canReturnTo(Entity owner) {
        return owner.isAlive() && !(owner instanceof ServerPlayer player && player.isSpectator());
    }

    @Nullable
    @Override
    protected EntityHitResult findHitEntity(Vec3 startVec, Vec3 endVec) {
        return this.dealtDamage ? null : super.findHitEntity(startVec, endVec);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        DamageSource source = this.damageSources().trident(this, owner == null ? this : owner);
        this.dealtDamage = true;
        float damage = getWeapon().getItem() instanceof TempestMaulItem ? MAUL_DAMAGE : HAMMER_DAMAGE;
        if (target.hurt(source, damage) && target instanceof LivingEntity living) {
            this.doKnockback(living, source);
            this.doPostHurtEffects(living);
        }
        callLightning(target.position());
        this.setDeltaMovement(this.getDeltaMovement().multiply(-0.01, -0.1, -0.01));
        this.playSound(SoundEvents.TRIDENT_HIT, 1.0F, 0.7F);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        callLightning(result.getLocation());
    }

    /** Spends one charge on a bolt at {@code where}, once per throw. Returns true if a bolt fell. */
    public boolean callLightning(Vec3 where) {
        if (this.struck || !(this.level() instanceof ServerLevel level)) {
            return false;
        }
        this.struck = true;
        if (StormCharge.extract(getWeapon(), 1) <= 0) {
            return false;
        }
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) {
            return false;
        }
        bolt.moveTo(where);
        bolt.setCause(this.getOwner() instanceof ServerPlayer thrower ? thrower : null);
        bolt.addTag(LightningEvents.ARTIFICIAL_BOLT_TAG);
        level.addFreshEntity(bolt);
        return true;
    }

    @Override
    protected boolean tryPickup(Player player) {
        return super.tryPickup(player) || this.isNoPhysics() && this.ownedBy(player) && player.getInventory().add(this.getPickupItem());
    }

    @Override
    public void playerTouch(Player player) {
        if (this.ownedBy(player) || this.getOwner() == null) {
            super.playerTouch(player);
        }
    }

    @Override
    public void tickDespawn() {
        if (this.pickup != AbstractArrow.Pickup.ALLOWED) {
            super.tickDespawn();
        }
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.STORMCALLER_HAMMER.get());
    }

    @Override
    public ItemStack getWeaponItem() {
        return this.getPickupItemStackOrigin();
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.MACE_SMASH_GROUND;
    }

    @Override
    protected float getWaterInertia() {
        return 0.99F;
    }

    @Override
    public boolean shouldRender(double x, double y, double z) {
        return true;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.dealtDamage = tag.getBoolean(TAG_DEALT_DAMAGE);
        this.struck = tag.getBoolean(TAG_STRUCK);
        this.entityData.set(DATA_ITEM, getWeapon().copyWithCount(1));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(TAG_DEALT_DAMAGE, this.dealtDamage);
        tag.putBoolean(TAG_STRUCK, this.struck);
    }
}
