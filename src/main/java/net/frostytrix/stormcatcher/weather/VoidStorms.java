package net.frostytrix.stormcatcher.weather;

import java.util.Map;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Purple storms in the End. Every {@link #MIN_GAP}-{@link #MAX_GAP} ticks a void storm sweeps the outer islands (more than
 * {@link #OUTER_RADIUS} blocks from the main island) for {@link #MIN_LENGTH}-{@link #MAX_LENGTH} ticks; meanwhile natural
 * bolts fall around every player out there, about one every {@link #STRIKE_CHANCE} ticks. Lightning in the End is
 * drawn violet on the client. Like ash storms, the countdown lives in memory. Turned off with {@code voidStorms}.
 */
public final class VoidStorms {
    public static final int MIN_GAP = 9000;
    public static final int MAX_GAP = 18000;
    public static final int MIN_LENGTH = 1200;
    public static final int MAX_LENGTH = 2400;
    public static final int STRIKE_CHANCE = 120;
    public static final int OUTER_RADIUS = 1000;

    private static final Map<ServerLevel, int[]> STATES = new WeakHashMap<>();

    private VoidStorms() {
    }

    /** [remaining storm ticks, ticks until the next storm]. */
    private static int[] state(ServerLevel level) {
        return STATES.computeIfAbsent(level, key -> new int[] {0, MIN_GAP + key.getRandom().nextInt(MAX_GAP - MIN_GAP + 1)});
    }

    public static boolean isRaging(ServerLevel level) {
        return state(level)[0] > 0;
    }

    /** Starts (or extends) a void storm lasting {@code ticks}. */
    public static void start(ServerLevel level, int ticks) {
        int[] state = state(level);
        state[0] = Math.max(state[0], ticks);
        Component message = Component.translatable("weather.stormcatcher.void_storm.start").withStyle(ChatFormatting.LIGHT_PURPLE);
        for (ServerPlayer player : level.players()) {
            if (onOuterIslands(player.blockPosition())) {
                player.displayClientMessage(message, true);
            }
        }
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.END || !StormcatcherConfig.VOID_STORMS.get()) {
            return;
        }
        RandomSource random = level.getRandom();
        int[] state = state(level);
        if (state[0] > 0) {
            if (--state[0] == 0) {
                state[1] = MIN_GAP + random.nextInt(MAX_GAP - MIN_GAP + 1);
            }
            for (ServerPlayer player : level.players()) {
                if (random.nextInt(STRIKE_CHANCE) == 0 && onOuterIslands(player.blockPosition())) {
                    AshStorms.strikeNear(level, player.blockPosition(), random);
                }
            }
        } else if (--state[1] <= 0) {
            start(level, MIN_LENGTH + random.nextInt(MAX_LENGTH - MIN_LENGTH + 1));
        }
    }

    public static boolean onOuterIslands(BlockPos pos) {
        return (long) pos.getX() * pos.getX() + (long) pos.getZ() * pos.getZ() > (long) OUTER_RADIUS * OUTER_RADIUS;
    }
}
