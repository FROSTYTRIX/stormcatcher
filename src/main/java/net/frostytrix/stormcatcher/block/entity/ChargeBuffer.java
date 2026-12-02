package net.frostytrix.stormcatcher.block.entity;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * A block entity that holds storm charge: Storm Collectors, Capacitor Banks and Van de Graaff Generators. Machines that
 * burn charge (Arc Lamps, Tesla Coils, Capacitor Banks...) draw from any buffer that {@linkplain #canSupply supplies}
 * it, touching them directly or joined by Copper Cable, and a sneaking player can pour a Leyden Jar into one.
 */
public interface ChargeBuffer {
    int getCharge();

    int getCapacity();

    /** Sets the stored charge, clamped to {@code 0..capacity}. Implementations refresh their block state and sync. */
    void setCharge(int charge);

    default int space() {
        return Math.max(0, getCapacity() - getCharge());
    }

    /** Adds up to {@code amount} and returns how much was accepted. */
    default int insertCharge(int amount) {
        int accepted = Math.max(0, Math.min(amount, space()));
        if (accepted > 0) {
            setCharge(getCharge() + accepted);
        }
        return accepted;
    }

    /** Removes up to {@code amount} and returns how much was taken. */
    default int extractCharge(int amount) {
        int taken = Math.max(0, Math.min(amount, getCharge()));
        if (taken > 0) {
            setCharge(getCharge() - taken);
        }
        return taken;
    }

    /** Whether touching machines may draw from this buffer right now (a redstone-locked bank may not). */
    default boolean canSupply() {
        return true;
    }

    /**
     * Draws up to {@code amount} charge from the supplying buffers touching {@code pos}, in {@link Direction} order,
     * then, if that wasn't enough, through any Copper Cable touching it ({@link ChargeNetwork}).
     *
     * @param accept which sources to draw from
     * @return the charge drawn
     */
    static int drawFromNeighbours(Level level, BlockPos pos, int amount, Predicate<ChargeBuffer> accept) {
        int drawn = 0;
        for (Direction direction : Direction.values()) {
            if (drawn >= amount) {
                break;
            }
            if (level.getBlockEntity(pos.relative(direction)) instanceof ChargeBuffer buffer && buffer.canSupply() && accept.test(buffer)) {
                drawn += buffer.extractCharge(amount - drawn);
            }
        }
        if (drawn < amount) {
            drawn += ChargeNetwork.draw(level, pos, amount - drawn, accept);
        }
        return drawn;
    }
}
