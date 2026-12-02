package net.frostytrix.stormcatcher.entity;

import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A thrown Bottled Lightning. Shatters on impact and calls a real lightning bolt down on the spot. */
public class ThrownBottledLightning extends ThrowableItemProjectile {
    private static final int SHATTER_COLOR = 0x9FE8FF;

    public ThrownBottledLightning(EntityType<? extends ThrownBottledLightning> type, Level level) {
        super(type, level);
    }

    public ThrownBottledLightning(Level level, LivingEntity shooter) {
        super(ModEntities.BOTTLED_LIGHTNING.get(), shooter, level);
    }

    public ThrownBottledLightning(Level level, double x, double y, double z) {
        super(ModEntities.BOTTLED_LIGHTNING.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.BOTTLED_LIGHTNING.get();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.05;
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 strike = result instanceof EntityHitResult entityHit ? entityHit.getEntity().position() : result.getLocation();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(strike);
            if (this.getOwner() instanceof ServerPlayer player) {
                bolt.setCause(player);
            }
            bolt.addTag(LightningEvents.ARTIFICIAL_BOLT_TAG);
            level.addFreshEntity(bolt);
        }
        level.levelEvent(LevelEvent.PARTICLES_SPELL_POTION_SPLASH, this.blockPosition(), SHATTER_COLOR);
        this.discard();
    }
}
