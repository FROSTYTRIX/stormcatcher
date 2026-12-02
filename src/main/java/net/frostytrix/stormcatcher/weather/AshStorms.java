package net.frostytrix.stormcatcher.weather;

import java.util.Map;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Dry lightning in the Nether. Every so often (every {@link #MIN_GAP}-{@link #MAX_GAP} ticks) an ash storm rolls over the
 * basalt deltas for {@link #MIN_LENGTH}-{@link #MAX_LENGTH} ticks; meanwhile natural bolts fall around every player
 * standing in a basalt delta, about one every {@link #STRIKE_CHANCE} ticks. There is no rain in the Nether, so these
 * strikes (charging nearby Storm Collectors, interceptable by Grounding Rods) are its only storm charge. The state is
 * kept in memory: a restart simply starts a fresh countdown.
 */
public final class AshStorms {
    public static final int MIN_GAP = 6000;
    public static final int MAX_GAP = 12000;
    public static final int MIN_LENGTH = 1200;
    public static final int MAX_LENGTH = 2400;
    public static final int STRIKE_CHANCE = 100;
    private static final int STRIKE_RANGE = 24;
    private static final int SURFACE_SEARCH = 12;

    private static final Map<ServerLevel, int[]> STATES = new WeakHashMap<>();

    private AshStorms() {
    }

    /** [remaining storm ticks, ticks until the next storm]. */
    private static int[] state(ServerLevel level) {
        return STATES.computeIfAbsent(level, key -> new int[] {0, MIN_GAP + key.getRandom().nextInt(MAX_GAP - MIN_GAP + 1)});
    }

    public static boolean isRaging(ServerLevel level) {
        return state(level)[0] > 0;
    }

    /** Starts (or extends) an ash storm lasting {@code ticks}. */
    public static void start(ServerLevel level, int ticks) {
        int[] state = state(level);
        state[0] = Math.max(state[0], ticks);
        Component message = Component.translatable("weather.stormcatcher.ash_storm.start").withStyle(ChatFormatting.GOLD);
        for (ServerPlayer player : level.players()) {
            if (inDeltas(level, player.blockPosition())) {
                player.displayClientMessage(message, true);
            }
        }
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.NETHER || !StormcatcherConfig.ASH_STORMS.get()) {
            return;
        }
        RandomSource random = level.getRandom();
        int[] state = state(level);
        if (state[0] > 0) {
            if (--state[0] == 0) {
                state[1] = MIN_GAP + random.nextInt(MAX_GAP - MIN_GAP + 1);
            }
            for (ServerPlayer player : level.players()) {
                if (random.nextInt(STRIKE_CHANCE) == 0 && inDeltas(level, player.blockPosition())) {
                    strikeNear(level, player.blockPosition(), random);
                }
            }
        } else if (--state[1] <= 0) {
            start(level, MIN_LENGTH + random.nextInt(MAX_LENGTH - MIN_LENGTH + 1));
        }
    }

    public static boolean inDeltas(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).is(Biomes.BASALT_DELTAS);
    }

    /** A natural bolt on solid ground somewhere around {@code center}. Returns null if no open ground was found. */
    @Nullable
    public static LightningBolt strikeNear(ServerLevel level, BlockPos center, RandomSource random) {
        BlockPos column = center.offset(random.nextInt(STRIKE_RANGE * 2 + 1) - STRIKE_RANGE, 0, random.nextInt(STRIKE_RANGE * 2 + 1) - STRIKE_RANGE);
        BlockPos ground = findGround(level, column);
        if (ground == null) {
            return null;
        }
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(Vec3.atBottomCenterOf(ground));
            level.addFreshEntity(bolt);
        }
        return bolt;
    }

    /** The first air block standing on a sturdy floor, searching down from a little above {@code column}. */
    @Nullable
    private static BlockPos findGround(ServerLevel level, BlockPos column) {
        BlockPos.MutableBlockPos cursor = column.above(SURFACE_SEARCH).mutable();
        for (int i = 0; i < SURFACE_SEARCH * 2; i++) {
            if (level.isLoaded(cursor) && level.getBlockState(cursor).isAir()
                    && level.getBlockState(cursor.below()).isFaceSturdy(level, cursor.below(), Direction.UP)) {
                return cursor.immutable();
            }
            cursor.move(Direction.DOWN);
        }
        return null;
    }
}
