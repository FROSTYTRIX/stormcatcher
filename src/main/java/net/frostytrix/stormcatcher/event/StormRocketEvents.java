package net.frostytrix.stormcatcher.event;

import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

/**
 * Storm Rockets call lightning where they burst. A rocket bursting removes itself from the level (removal reason
 * "discarded"), which is what this hook watches for. Rockets boosting an elytra flight burst on the flyer, so they are
 * left alone.
 */
public final class StormRocketEvents {
    /** A rocket this close to its owner, who is gliding, is an elytra boost. */
    private static final double BOOST_DISTANCE = 4.0;

    private StormRocketEvents() {
    }

    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof FireworkRocketEntity rocket && event.getLevel() instanceof ServerLevel level
                && rocket.getRemovalReason() == Entity.RemovalReason.DISCARDED && isStormRocket(rocket) && !isElytraBoost(rocket)) {
            strike(level, rocket);
        }
    }

    public static boolean isStormRocket(FireworkRocketEntity rocket) {
        return rocket.getItem().has(ModDataComponents.STORM_ROCKET.get());
    }

    private static boolean isElytraBoost(FireworkRocketEntity rocket) {
        return rocket.getOwner() instanceof LivingEntity owner && owner.isFallFlying()
                && rocket.distanceToSqr(owner) < BOOST_DISTANCE * BOOST_DISTANCE;
    }

    /** An artificial bolt at the burst, credited to the player who fired it. */
    public static LightningBolt strike(ServerLevel level, FireworkRocketEntity rocket) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(rocket.position());
            bolt.addTag(LightningEvents.ARTIFICIAL_BOLT_TAG);
            bolt.setCause(rocket.getOwner() instanceof ServerPlayer player ? player : null);
            level.addFreshEntity(bolt);
        }
        return bolt;
    }
}
