package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.entity.CloudWhale;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Cloud Whales don't come from the usual spawning (it never looks that high), so this brings them: every
 * {@link #CHECK_INTERVAL} ticks, for each overworld player, a {@link #CHANCE} chance to spawn one in the Cloud Layer
 * {@link #MIN_DISTANCE}-{@link #MAX_DISTANCE} blocks away, unless {@link #MAX_NEARBY} already swim within
 * {@link #CROWD_RADIUS} blocks. They wander off and despawn like other creatures when no one is near.
 */
public final class CloudWhales {
    public static final int CHECK_INTERVAL = 600;
    public static final float CHANCE = 0.25F;
    public static final int MIN_DISTANCE = 48;
    public static final int MAX_DISTANCE = 96;
    public static final int MAX_NEARBY = 2;
    public static final double CROWD_RADIUS = 160.0;

    private CloudWhales() {
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD
                || level.getGameTime() % CHECK_INTERVAL != 0) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && level.getRandom().nextFloat() < CHANCE) {
                trySpawnNear(level, player.blockPosition());
            }
        }
    }

    /** Spawns a whale in the Cloud Layer somewhere around {@code center}, if there's room. Returns it, or null. */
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
        return spawnAt(level, spot);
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
