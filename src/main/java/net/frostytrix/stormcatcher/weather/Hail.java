package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.entity.Hailstone;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Supercells and Tempests hail. Around every player, hailstones fall from {@link #DROP_HEIGHT} blocks above the ground
 * (or above the player, if higher), wherever it rains. Roofs, trees and helmets all keep it off.
 */
public final class Hail {
    public static final int RADIUS = 12;
    public static final int DROP_HEIGHT = 24;

    private Hail() {
    }

    public static void tick(ServerLevel level, Player player, StormTier tier) {
        if (!StormcatcherConfig.HAIL.get() || !tier.atLeast(StormTier.SUPERCELL)) {
            return;
        }
        RandomSource random = level.getRandom();
        double perTick = StormcatcherConfig.HAIL_PER_SECOND.get() * (tier == StormTier.TEMPEST ? 2.0 : 1.0) / 20.0;
        int count = (int) perTick + (random.nextDouble() < perTick - Math.floor(perTick) ? 1 : 0);
        for (int i = 0; i < count; i++) {
            int x = player.getBlockX() + random.nextInt(RADIUS * 2 + 1) - RADIUS;
            int z = player.getBlockZ() + random.nextInt(RADIUS * 2 + 1) - RADIUS;
            drop(level, x, z, player.getBlockY(), random);
        }
    }

    /** Drops one hailstone over column ({@code x}, {@code z}) if it is raining there. Returns true if one fell. */
    public static boolean drop(ServerLevel level, int x, int z, int minimumY, RandomSource random) {
        BlockPos column = new BlockPos(x, 0, z);
        if (!level.isLoaded(column)) {
            return false;
        }
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        if (!level.isRainingAt(ground)) {
            return false;
        }
        double y = Math.max(ground.getY(), minimumY) + DROP_HEIGHT;
        return level.addFreshEntity(Hailstone.fall(level, x + random.nextDouble(), y, z + random.nextDouble(), random));
    }
}
