package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.entity.CloudWhale;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Cloud Whales don't come from the usual spawning (it never looks that high), so this brings them: every
 * {@link #CHECK_INTERVAL} ticks, for each overworld player near the clouds, a {@link #CHANCE} chance to spawn one in the
 * Cloud Layer {@link #MIN_DISTANCE}-{@link #MAX_DISTANCE} blocks away, unless {@link #MAX_NEARBY} already swim within
 * {@link #CROWD_RADIUS} blocks. Players under the open sky far below have a {@link #GROUND_CHANCE} chance. The whale
 * passes over the player, swims on and is gone once it is {@link CloudWhale#DESPAWN_RANGE} blocks away.
 */
public final class CloudWhales {
    public static final int CHECK_INTERVAL = 600;
    public static final float CHANCE = 0.25F;
    public static final float GROUND_CHANCE = 0.1F;
    public static final int MIN_DISTANCE = 64;
    public static final int MAX_DISTANCE = 112;
    public static final int MAX_NEARBY = 2;
    public static final double CROWD_RADIUS = 160.0;
    /** Players above this are up near the clouds. */
    private static final int NEAR_CLOUDS = CloudWhale.MIN_ALTITUDE - 40;
    /** How far to either side of the player a whale may be headed, in degrees. */
    private static final float SPREAD = 25.0F;

    private CloudWhales() {
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD
                || level.getGameTime() % CHECK_INTERVAL != 0) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && level.getRandom().nextFloat() < chance(level, player.blockPosition())) {
                trySpawnNear(level, player.blockPosition());
            }
        }
    }

    private static float chance(ServerLevel level, BlockPos pos) {
        if (pos.getY() > NEAR_CLOUDS) {
            return CHANCE;
        }
        return level.canSeeSky(pos) ? GROUND_CHANCE : 0.0F;
    }

    /**
     * Spawns a whale in the Cloud Layer somewhere around {@code center}, if there's room, headed to pass overhead. Returns
     * it, or null.
     */
    @Nullable
    public static CloudWhale trySpawnNear(ServerLevel level, BlockPos center) {
        AABB crowd = new AABB(center).inflate(CROWD_RADIUS, level.getHeight(), CROWD_RADIUS);
        if (level.getEntitiesOfClass(CloudWhale.class, crowd).size() >= MAX_NEARBY) {
            return null;
        }
        RandomSource random = level.getRandom();
        double angle = random.nextDouble() * Math.PI * 2.0;
        int distance = MIN_DISTANCE + random.nextInt(MAX_DISTANCE - MIN_DISTANCE + 1);
        BlockPos spot = new BlockPos(center.getX() + (int) (Math.cos(angle) * distance),
                CloudWhale.MIN_ALTITUDE + 6 + random.nextInt(CloudWhale.MAX_ALTITUDE - CloudWhale.MIN_ALTITUDE - 12),
                center.getZ() + (int) (Math.sin(angle) * distance));
        CloudWhale whale = level.isPositionEntityTicking(spot) ? spawnAt(level, spot) : null;
        if (whale != null) {
            float toCenter = -((float) Mth.atan2(center.getX() - spot.getX(), center.getZ() - spot.getZ())) * Mth.RAD_TO_DEG;
            whale.setYRot(toCenter + (random.nextFloat() * 2.0F - 1.0F) * SPREAD);
        }
        return whale;
    }

    /** A whale at {@code spot}, if the chunk is loaded and the air there is clear. */
    @Nullable
    public static CloudWhale spawnAt(ServerLevel level, BlockPos spot) {
        if (!level.isLoaded(spot)
                || !level.noCollision(ModEntities.CLOUD_WHALE.get().getSpawnAABB(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5))) {
            return null;
        }
        CloudWhale whale = ModEntities.CLOUD_WHALE.get().create(level);
        if (whale == null) {
            return null;
        }
        whale.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        EventHooks.finalizeMobSpawn(whale, level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
        level.addFreshEntity(whale);
        return whale;
    }
}
