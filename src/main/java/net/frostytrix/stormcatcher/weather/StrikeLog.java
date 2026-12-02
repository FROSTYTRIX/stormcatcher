package net.frostytrix.stormcatcher.weather;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * A short memory of recent lightning strikes per level, newest first. Not saved: a Strike Compass only cares about the
 * last few minutes. Weak keys, so an unloaded level's log is dropped with it.
 */
public final class StrikeLog {
    private static final int CAPACITY = 64;
    /** Strikes older than this (10 minutes) are forgotten. */
    public static final long MAX_AGE = 12000L;

    private static final Map<ServerLevel, Deque<Strike>> LOGS = new WeakHashMap<>();

    private StrikeLog() {
    }

    public static void record(ServerLevel level, BlockPos pos) {
        Deque<Strike> log = LOGS.computeIfAbsent(level, key -> new ArrayDeque<>());
        log.addFirst(new Strike(pos.immutable(), level.getGameTime()));
        while (log.size() > CAPACITY) {
            log.removeLast();
        }
    }

    /** The most recent strike within {@code radius} blocks of {@code from}, if any happened in the last {@link #MAX_AGE} ticks. */
    public static Optional<BlockPos> latestNear(ServerLevel level, BlockPos from, double radius) {
        return latestStrikeNear(level, from, radius).map(Strike::pos);
    }

    /** Like {@link #latestNear}, with the game time of the strike. */
    public static Optional<Strike> latestStrikeNear(ServerLevel level, BlockPos from, double radius) {
        Deque<Strike> log = LOGS.get(level);
        if (log == null) {
            return Optional.empty();
        }
        long now = level.getGameTime();
        double radiusSqr = radius * radius;
        Iterator<Strike> strikes = log.iterator();
        while (strikes.hasNext()) {
            Strike strike = strikes.next();
            if (now - strike.gameTime() > MAX_AGE) {
                strikes.remove();
            } else if (strike.pos().distSqr(from) <= radiusSqr) {
                return Optional.of(strike);
            }
        }
        return Optional.empty();
    }

    /** Every strike logged in {@code level} in the last {@link #MAX_AGE} ticks, newest first. */
    public static List<Strike> recent(ServerLevel level) {
        Deque<Strike> log = LOGS.get(level);
        if (log == null) {
            return List.of();
        }
        long now = level.getGameTime();
        log.removeIf(strike -> now - strike.gameTime() > MAX_AGE);
        return List.copyOf(log);
    }

    public record Strike(BlockPos pos, long gameTime) {
    }
}
