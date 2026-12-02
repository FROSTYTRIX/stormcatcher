package net.frostytrix.stormcatcher.weather;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What the {@link Wind} pushes. Arrows, tridents and thrown items in flight under open sky drift downwind by
 * {@link #DRIFT} per tick at full strength, and so do elytra flyers ({@link #GLIDE}): a tailwind carries you, a headwind
 * slows you. Both sides apply the same push from the same wind, so flight paths stay in step; a player's own flight is
 * simulated by their client only.
 */
public final class WindEffects {
    public static final double DRIFT = 0.004;
    public static final double GLIDE = 0.012;
    private static final double MOVED = 1.0E-4;

    private WindEffects() {
    }

    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if ((entity instanceof AbstractArrow || entity instanceof ThrowableProjectile)
                && entity.position().distanceToSqr(entity.xo, entity.yo, entity.zo) > MOVED) {
            drift((Projectile) entity, Wind.current(entity.level()));
        }
    }

    /** One tick of drift for a projectile in flight. Returns false when it is sheltered, in water or the air is calm. */
    public static boolean drift(Projectile projectile, Wind.State wind) {
        if (wind.strength() <= 0.0F || projectile.isInWater() || !exposed(projectile.level(), projectile.blockPosition())) {
            return false;
        }
        projectile.setDeltaMovement(projectile.getDeltaMovement().add(wind.push().scale(DRIFT)));
        return true;
    }

    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player.level().isClientSide && player.isLocalPlayer()) {
            glide(player, Wind.current(player.level()));
        }
    }

    /** One tick of wind on a gliding player. Returns false when they aren't gliding in the open. */
    public static boolean glide(Player player, Wind.State wind) {
        if (!player.isFallFlying() || wind.strength() <= 0.0F || !exposed(player.level(), BlockPos.containing(player.getEyePosition()))) {
            return false;
        }
        Vec3 push = wind.push().scale(GLIDE);
        player.setDeltaMovement(player.getDeltaMovement().add(push));
        return true;
    }

    private static boolean exposed(Level level, BlockPos pos) {
        return level.canSeeSky(pos);
    }
}
