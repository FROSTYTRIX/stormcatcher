package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Thunderstorms are full of rising air: gliding on elytra through storm rain lifts you by {@link #LIFT} per tick, up to a
 * climb of {@link #MAX_CLIMB}. Player movement is simulated by the player's own client, so this runs there, on the
 * local player only, from weather the client already knows. Metal-clad flyers are still lightning's favourite target.
 */
public final class Updrafts {
    public static final double LIFT = 0.035;
    public static final double MAX_CLIMB = 0.5;

    private Updrafts() {
    }

    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player.level().isClientSide && player.isLocalPlayer() && StormcatcherConfig.ELYTRA_UPDRAFTS.get()) {
            lift(player.level(), player);
        }
    }

    /** Applies one tick of updraft to {@code player} if it is gliding in storm rain. Returns true if it did. */
    public static boolean lift(Level level, Player player) {
        if (!player.isFallFlying() || !level.isThundering() || !DryStorms.reaches(level, player.blockPosition())) {
            return false;
        }
        Vec3 motion = player.getDeltaMovement();
        if (motion.y >= MAX_CLIMB) {
            return false;
        }
        player.setDeltaMovement(motion.x, Math.min(MAX_CLIMB, motion.y + LIFT), motion.z);
        return true;
    }
}
