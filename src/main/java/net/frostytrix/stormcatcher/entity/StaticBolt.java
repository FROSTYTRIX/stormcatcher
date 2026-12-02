package net.frostytrix.stormcatcher.entity;

import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A gravity-free ball of static fired by Storm Wisps; it passes through every storm spirit. Rendered as a full-bright Static Essence. */
public class StaticBolt extends ThrowableItemProjectile {
    private static final int MAX_LIFETIME = 60;
    private static final float DAMAGE = 4.0F;
    private static final int STATIC_CHARGE_DURATION = 120;

    public StaticBolt(EntityType<? extends StaticBolt> type, Level level) {
        super(type, level);
    }

    public StaticBolt(Level level, LivingEntity shooter) {
        super(ModEntities.STATIC_BOLT.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.STATIC_ESSENCE.get();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                    this.getX() + (this.random.nextDouble() - 0.5) * 0.2,
                    this.getY() + 0.15 + (this.random.nextDouble() - 0.5) * 0.2,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 0.2,
                    0.0, 0.0, 0.0);
        } else if (this.tickCount > MAX_LIFETIME) {
            this.discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(target instanceof StormSpirit);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity owner = this.getOwner();
        Entity target = result.getEntity();
        if (target.hurt(ModDamageTypes.staticArc(this.level(), this, owner), DAMAGE) && target instanceof LivingEntity living
                && living.isAlive() && this.level() instanceof ServerLevel serverLevel) {
            StormArcs.charge(serverLevel, living, owner, STATIC_CHARGE_DURATION);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level() instanceof ServerLevel serverLevel) {
            StormArcs.burst(serverLevel, this.position(), 12, 0.2);
            this.discard();
        }
    }
}
