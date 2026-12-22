package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Thunderstorms over dry land ({@code #stormcatcher:dry_storms}: deserts, badlands and savannas). No rain reaches the
 * ground there, and vanilla only lets lightning fall where it rains, so these biomes get bolts of their own. Lightning
 * Rods catch them as they catch vanilla's.
 */
public final class DryStorms {
    /** Average ticks between bolts around each player in a plain Thunderstorm. */
    public static final int STRIKE_INTERVAL = 600;
    private static final int STRIKE_RANGE = 64;
    private static final int ROD_RANGE = 128;

    private DryStorms() {
    }

    /** Whether the weather reaches {@code pos}: rain falls on it, or it lies under the open sky of dry land while it rains elsewhere. */
    public static boolean reaches(Level level, BlockPos pos) {
        return level.isRainingAt(pos) || level.isRaining() && isDry(level, pos) && level.canSeeSky(pos)
                && level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos).getY() <= pos.getY();
    }

    public static boolean isDry(Level level, BlockPos pos) {
        return StormcatcherConfig.DRY_STORMS.get() && level.getBiome(pos).is(ModTags.DRY_STORMS);
    }

    /** Runs for every player on every tick of a thunderstorm. */
    public static void tick(ServerLevel level, ServerPlayer player, StormTier tier) {
        RandomSource random = level.getRandom();
        if (random.nextInt(tier.scaledChance(STRIKE_INTERVAL)) != 0) {
            return;
        }
        BlockPos column = player.blockPosition().offset(random.nextInt(STRIKE_RANGE * 2 + 1) - STRIKE_RANGE, 0,
                random.nextInt(STRIKE_RANGE * 2 + 1) - STRIKE_RANGE);
        if (level.isLoaded(column)) {
            strike(level, column);
        }
    }

    /** One natural bolt on the ground at {@code column}, or on a Lightning Rod near it. Returns false where it isn't dry land. */
    public static boolean strike(ServerLevel level, BlockPos column) {
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        if (!isDry(level, ground) || level.isRainingAt(ground)) {
            return false;
        }
        BlockPos target = level.getPoiManager().findClosest(type -> type.is(PoiTypes.LIGHTNING_ROD),
                rod -> rod.getY() == level.getHeight(Heightmap.Types.WORLD_SURFACE, rod.getX(), rod.getZ()) - 1,
                ground, ROD_RANGE, PoiManager.Occupancy.ANY).map(BlockPos::above).orElse(ground);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) {
            return false;
        }
        bolt.moveTo(Vec3.atBottomCenterOf(target));
        level.addFreshEntity(bolt);
        return true;
    }
}
