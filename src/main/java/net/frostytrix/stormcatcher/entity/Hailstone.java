package net.frostytrix.stormcatcher.entity;

import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.weather.Hazards;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A chunk of ice, either falling from a Supercell (ownerless) or thrown by hand. Each one stings for
 * {@link #DAMAGE}; storm hail glances off any helmet instead, chipping it. Storm hail that lands sometimes leaves a
 * Hailstone item behind, which melts away within a minute.
 */
public class Hailstone extends ThrowableItemProjectile {
    public static final float DAMAGE = 1.0F;
    public static final float DROP_CHANCE = 0.12F;
    private static final double FALL_SPEED = -0.6;
    private static final double DRIFT = 0.05;
    private static final byte SHATTER_EVENT = 3;

    public Hailstone(EntityType<? extends Hailstone> type, Level level) {
        super(type, level);
    }

    public Hailstone(Level level, LivingEntity shooter) {
        super(ModEntities.HAILSTONE.get(), shooter, level);
    }

    public Hailstone(Level level, double x, double y, double z) {
        super(ModEntities.HAILSTONE.get(), x, y, z, level);
    }

    /** Storm hail: no owner, dropping almost straight down with a little drift. */
    public static Hailstone fall(Level level, double x, double y, double z, RandomSource random) {
        Hailstone stone = new Hailstone(level, x, y, z);
        stone.setDeltaMovement((random.nextDouble() - 0.5) * 2.0 * DRIFT, FALL_SPEED, (random.nextDouble() - 0.5) * 2.0 * DRIFT);
        return stone;
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.HAILSTONE.get();
    }

    public boolean isStormHail() {
        return this.getOwner() == null;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SHATTER_EVENT) {
            ItemParticleOption particle = new ItemParticleOption(ParticleTypes.ITEM, this.getItem());
            for (int i = 0; i < 6; i++) {
                this.level().addParticle(particle, this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!this.level().isClientSide && result.getEntity() instanceof LivingEntity target) {
            pelt(target);
        }
    }

    /**
     * Hurts {@code target}, unless this is storm hail and a helmet takes the blow. Storm hail hits as hard as the
     * difficulty says ({@link Hazards}): not at all on Peaceful. Returns true if it was hurt.
     */
    public boolean pelt(LivingEntity target) {
        float damage = isStormHail() ? DAMAGE * Hazards.scale(this.level()) : DAMAGE;
        if (damage <= 0.0F) {
            return false;
        }
        ItemStack helmet = target.getItemBySlot(EquipmentSlot.HEAD);
        if (isStormHail() && !helmet.isEmpty()) {
            if (helmet.isDamageableItem()) {
                helmet.hurtAndBreak(1, target, EquipmentSlot.HEAD);
            }
            this.level().playSound(null, target.getX(), target.getEyeY(), target.getZ(), SoundEvents.GLASS_HIT, SoundSource.WEATHER, 0.6F, 1.8F);
            return false;
        }
        return target.hurt(ModDamageTypes.hail(this.level(), this, this.getOwner()), damage);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level().isClientSide) {
            return;
        }
        this.level().broadcastEntityEvent(this, SHATTER_EVENT);
        if (result.getType() == HitResult.Type.BLOCK) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GLASS_HIT, SoundSource.WEATHER, 0.25F, 1.7F);
            if (isStormHail() && this.random.nextFloat() < DROP_CHANCE) {
                ItemEntity drop = new ItemEntity(this.level(), this.getX(), this.getY() + 0.1, this.getZ(), new ItemStack(ModItems.HAILSTONE.get()));
                drop.setDefaultPickUpDelay();
                this.level().addFreshEntity(drop);
            }
        }
        this.discard();
    }
}
