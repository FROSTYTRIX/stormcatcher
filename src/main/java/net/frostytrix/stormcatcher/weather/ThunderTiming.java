package net.frostytrix.stormcatcher.weather;

/**
 * How long thunder takes to reach a listener. Shared, side-neutral maths; the client uses it to delay thunder sounds.
 * A block is a metre and sound travels at 343 m/s, so it covers about 17 blocks per tick.
 */
public final class ThunderTiming {
    public static final double BLOCKS_PER_TICK = 343.0 / 20.0;
    /** Delays shorter than this are inaudible, so nearby thunder plays at once. */
    public static final int MIN_DELAY = 2;
    /** Far-off thunder still arrives within ten seconds. */
    public static final int MAX_DELAY = 200;

    private ThunderTiming() {
    }

    /** Ticks between seeing a flash {@code distance} blocks away and hearing its thunder; 0 for "play now". */
    public static int delayTicks(double distance) {
        int ticks = (int) Math.round(distance / BLOCKS_PER_TICK);
        return ticks < MIN_DELAY ? 0 : Math.min(ticks, MAX_DELAY);
    }
}
