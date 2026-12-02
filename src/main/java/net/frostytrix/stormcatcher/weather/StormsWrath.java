package net.frostytrix.stormcatcher.weather;

import java.util.Map;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.entity.ArcWraith;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/**
 * Greed has a cost. During a Supercell or Tempest, once a minute per player, the storm weighs the Storm Collectors within
 * {@link #RADIUS} blocks (a collector in a Storm Array weighs double). At {@code wrathThreshold} or more it may lash out
 * ({@link #CHANCE}): two Arc Wraiths descend on the middle of the cluster, and in a Tempest a Tempest Elemental leads
 * them. Each player is spared for {@link #COOLDOWN} ticks afterwards.
 */
public final class StormsWrath {
    public static final int RADIUS = 32;
    public static final int CHECK_INTERVAL = 1200;
    public static final float CHANCE = 0.25F;
    public static final int COOLDOWN = 12000;
    private static final int SPAWN_HEIGHT = 6;

    private static final Map<Player, Long> SPARED_UNTIL = new WeakHashMap<>();

    private StormsWrath() {
    }

    /** The weight of the collectors around {@code center} and their middle, from the loaded chunks nearby. */
    public record Cluster(int weight, Vec3 center) {
    }

    public static Cluster weigh(ServerLevel level, BlockPos center) {
        int weight = 0;
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        int chunkRadius = (RADIUS >> 4) + 1;
        int originX = center.getX() >> 4;
        int originZ = center.getZ() >> 4;
        for (int cx = originX - chunkRadius; cx <= originX + chunkRadius; cx++) {
            for (int cz = originZ - chunkRadius; cz <= originZ + chunkRadius; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                    if (blockEntity instanceof StormCollectorBlockEntity collector
                            && collector.getBlockPos().distSqr(center) <= (double) RADIUS * RADIUS) {
                        int share = collector.isArray() ? 2 : 1;
                        weight += share;
                        x += collector.getBlockPos().getX() * share;
                        y += collector.getBlockPos().getY() * share;
                        z += collector.getBlockPos().getZ() * share;
                    }
                }
            }
        }
        return new Cluster(weight, weight == 0 ? Vec3.atCenterOf(center) : new Vec3(x / weight + 0.5, y / weight, z / weight + 0.5));
    }

    public static void tick(ServerLevel level, Player player, StormTier tier) {
        if (!StormcatcherConfig.STORMS_WRATH.get() || !tier.atLeast(StormTier.SUPERCELL) || player.tickCount % CHECK_INTERVAL != 0
                || level.getGameTime() < SPARED_UNTIL.getOrDefault(player, 0L)) {
            return;
        }
        Cluster cluster = weigh(level, player.blockPosition());
        if (cluster.weight() >= StormcatcherConfig.WRATH_THRESHOLD.get() && level.getRandom().nextFloat() < CHANCE) {
            unleash(level, player, cluster.center(), 2, tier == StormTier.TEMPEST);
        }
    }

    /** Sends {@code count} Arc Wraiths down on {@code center} and warns {@code player}. Returns how many came. */
    public static int unleash(ServerLevel level, Player player, Vec3 center, int count) {
        return unleash(level, player, center, count, false);
    }

    /** Like {@link #unleash(ServerLevel, Player, Vec3, int)}; with {@code elemental}, a Tempest Elemental leads them. */
    public static int unleash(ServerLevel level, Player player, Vec3 center, int count, boolean elemental) {
        int spawned = 0;
        int total = count + (elemental ? 1 : 0);
        for (int i = 0; i < total; i++) {
            ArcWraith wraith = elemental && i == 0
                    ? ModEntities.TEMPEST_ELEMENTAL.get().create(level)
                    : ModEntities.ARC_WRAITH.get().create(level);
            if (wraith == null) {
                continue;
            }
            double angle = i * Math.PI * 2.0 / total;
            wraith.moveTo(center.x + Math.cos(angle) * 2.0, center.y + SPAWN_HEIGHT, center.z + Math.sin(angle) * 2.0,
                    level.getRandom().nextFloat() * 360.0F, 0.0F);
            wraith.setStormBorn(true);
            if (level.addFreshEntity(wraith)) {
                spawned++;
            }
        }
        SPARED_UNTIL.put(player, level.getGameTime() + COOLDOWN);
        player.displayClientMessage(Component.translatable("weather.stormcatcher.storms_wrath").withStyle(ChatFormatting.DARK_PURPLE), true);
        level.playSound(null, center.x, center.y, center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 4.0F, 0.5F);
        return spawned;
    }
}
