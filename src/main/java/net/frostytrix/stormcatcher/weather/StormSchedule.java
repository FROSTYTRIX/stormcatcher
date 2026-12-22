package net.frostytrix.stormcatcher.weather;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.entity.StormKite;
import net.frostytrix.stormcatcher.progression.StormAdvancements;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.ServerLevelData;

/**
 * Thunderstorms come more often than vanilla's, and can be called in.
 * <p>
 * Vanilla runs rain and thunder on two separate timers, and a storm needs both at once: about 1.5% of the time, one
 * storm every 17 in-game days on average. Here, each time a clear spell starts, it is scaled by
 * {@code clearWeatherScale}, and with {@code thunderstormChance} the thunder timer is set to run out with it, so thunder
 * breaks with the rain. Everything that reads the timers (barometers, the gathering gloom, distant thunder) sees the
 * storm coming as usual.
 * <p>
 * A Storm Kite flown in the rain draws the thunder in ({@link #kiteFlying}): the thunder timer is cut to
 * {@code kiteSeedSeconds}, the rain held until then, and the storm breaks unless every kite comes down first. That
 * works once per rain.
 */
public final class StormSchedule {
    /** Rain kept going at least this long past the moment a kite's storm is due, so the storm gets to break. */
    private static final int SEEDED_RAIN_MARGIN = 6000;
    /** When a new world's first storm breaks: 30 to 45 minutes in. */
    public static final int FIRST_STORM_MIN = 36000;
    public static final int FIRST_STORM_MAX = 54000;
    /** A kite can dip out of the rain this long (a cloud overhead, a turn of the string) without losing its storm. */
    public static final int KITE_GRACE_TICKS = 40;

    private static final Map<ServerLevel, State> STATES = new WeakHashMap<>();

    private StormSchedule() {
    }

    private static final class State {
        /** The rain timer at the end of the last tick; -1 when unknown (before the first tick, or the cycle was off). */
        private int lastRainTime = -1;
        /** A kite already called a storm in this rain. */
        private boolean seededThisRain;
        /** Game time of the last tick a kite flew in the rain. */
        private long kiteTick = -KITE_GRACE_TICKS - 1L;
        @Nullable
        private UUID kiteFlyer;
        /** A kite's storm is on its way: the thunder timer was cut down from {@link #savedThunderTime}. */
        private boolean seeding;
        private int savedThunderTime;
        private long seedStart;
        @Nullable
        private UUID seeder;
    }

    /** Runs once per overworld tick, after vanilla's own weather step and every entity's tick. */
    public static void tick(ServerLevel level) {
        State state = STATES.computeIfAbsent(level, key -> new State());
        ServerLevelData weather = level.getServer().getWorldData().overworldData();
        if (!level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE)) {
            state.lastRainTime = -1;
            if (state.seeding) {
                restoreThunder(level, state, weather);
            }
            return;
        }

        // Vanilla flips the rain off and leaves the timer at 0 for one tick, then draws the new clear spell's length.
        // A new world draws its first one on its very first tick.
        int rainTime = weather.getRainTime();
        boolean newWorld = state.lastRainTime < 0 && level.getGameTime() <= 1;
        boolean justDrawn = state.lastRainTime == 0 || newWorld;
        if (newWorld && !weather.isRaining() && StormcatcherConfig.EARLY_FIRST_STORM.get()) {
            planFirstStorm(weather, level.getRandom());
            rainTime = weather.getRainTime();
        } else if (!weather.isRaining() && weather.getClearWeatherTime() <= 0 && justDrawn && rainTime > 0) {
            planClearSpell(weather, level.getRandom(), StormcatcherConfig.CLEAR_WEATHER_SCALE.get(),
                    StormcatcherConfig.THUNDERSTORM_CHANCE.get());
            rainTime = weather.getRainTime();
        }
        state.lastRainTime = rainTime;

        if (!weather.isRaining()) {
            state.seededThisRain = false;
        }
        boolean kiteUp = level.getGameTime() - state.kiteTick <= KITE_GRACE_TICKS;
        if (state.seeding) {
            if (weather.isRaining() && weather.isThundering()) {
                state.seeding = false;
                state.seededThisRain = true;
                Player seeder = state.seeder == null ? null : level.getPlayerByUUID(state.seeder);
                if (seeder != null) {
                    seeder.displayClientMessage(Component.translatable("item.stormcatcher.storm_kite.storm_called")
                            .withStyle(ChatFormatting.AQUA), true);
                    StormAdvancements.award(seeder, StormAdvancements.STORM_CALLER);
                }
            } else if (!kiteUp || !weather.isRaining()) {
                cancelSeeding(level, state, weather);
            }
        } else if (level.getGameTime() - state.kiteTick <= 1 && canSeed(weather, state)) {
            startSeeding(level, state, weather);
        }
    }

    /** How a clear spell of vanilla's drawing plays out: how long it lasts, and whether thunder breaks with the rain after it. */
    public record Plan(int clearTicks, boolean thunderstorm) {
    }

    /** {@code roll} is a random number in [0, 1). */
    public static Plan plan(int vanillaClearTicks, double roll, double scale, double chance) {
        return new Plan(Math.max(1, (int) Math.round(vanillaClearTicks * scale)), roll < chance);
    }

    /**
     * A clear spell just began: shorten it by {@code scale}, and with {@code chance} make the thunder break with the rain
     * that ends it. Returns true if a thunderstorm is now due.
     */
    public static boolean planClearSpell(ServerLevelData weather, RandomSource random, double scale, double chance) {
        Plan plan = plan(weather.getRainTime(), random.nextDouble(), scale, chance);
        weather.setRainTime(plan.clearTicks());
        if (plan.thunderstorm()) {
            weather.setThundering(false);
            weather.setThunderTime(plan.clearTicks());
        }
        return plan.thunderstorm();
    }

    /** A new world's first rain: soon, and always a thunderstorm. */
    public static void planFirstStorm(ServerLevelData weather, RandomSource random) {
        int ticks = Mth.nextInt(random, FIRST_STORM_MIN, FIRST_STORM_MAX);
        weather.setRainTime(ticks);
        weather.setThundering(false);
        weather.setThunderTime(ticks);
    }

    /** A kite flew in the rain this tick ({@link StormKite}, server side). */
    public static void kiteFlying(ServerLevel level, StormKite kite) {
        State state = STATES.computeIfAbsent(level, key -> new State());
        state.kiteTick = level.getGameTime();
        Player owner = kite.getOwner();
        if (owner != null && (state.kiteFlyer == null || !state.seeding)) {
            state.kiteFlyer = owner.getUUID();
        }
    }

    private static boolean canSeed(ServerLevelData weather, State state) {
        return StormcatcherConfig.KITE_SEEDS_STORMS.get() && weather.isRaining() && !weather.isThundering()
                && weather.getClearWeatherTime() <= 0 && !state.seededThisRain;
    }

    private static void startSeeding(ServerLevel level, State state, ServerLevelData weather) {
        int due = seedTicks();
        if (weather.getThunderTime() <= due) {
            return; // the thunder is coming sooner anyway
        }
        state.seeding = true;
        state.savedThunderTime = weather.getThunderTime();
        state.seedStart = level.getGameTime();
        state.seeder = state.kiteFlyer;
        weather.setThunderTime(due);
        weather.setRainTime(Math.max(weather.getRainTime(), due + SEEDED_RAIN_MARGIN));
        message(level, state.seeder, "item.stormcatcher.storm_kite.seeding", ChatFormatting.AQUA);
    }

    /** Every kite came down (or the rain stopped) before the storm broke: the thunder goes back to its own time. */
    private static void cancelSeeding(ServerLevel level, State state, ServerLevelData weather) {
        restoreThunder(level, state, weather);
        message(level, state.seeder, "item.stormcatcher.storm_kite.seeding_lost", ChatFormatting.GRAY);
    }

    private static void restoreThunder(ServerLevel level, State state, ServerLevelData weather) {
        state.seeding = false;
        if (!weather.isThundering()) {
            int elapsed = (int) Math.min(Integer.MAX_VALUE, level.getGameTime() - state.seedStart);
            weather.setThunderTime(Math.max(1, state.savedThunderTime - elapsed));
        }
    }

    private static void message(ServerLevel level, @Nullable UUID player, String key, ChatFormatting colour) {
        Player target = player == null ? null : level.getPlayerByUUID(player);
        if (target != null) {
            target.displayClientMessage(Component.translatable(key).withStyle(colour), true);
        }
    }

    /** Ticks a kite has to fly in the rain before its storm breaks. */
    public static int seedTicks() {
        return StormcatcherConfig.KITE_SEED_SECONDS.get() * 20;
    }

    /** Whether a kite is drawing a storm in over {@code level} right now. */
    public static boolean isSeeding(ServerLevel level) {
        State state = STATES.get(level);
        return state != null && state.seeding;
    }
}
