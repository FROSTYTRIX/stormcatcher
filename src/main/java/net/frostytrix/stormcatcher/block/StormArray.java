package net.frostytrix.stormcatcher.block;

import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LightningRodBlock;

/**
 * The Storm Array multiblock: a Storm Collector with a Fulgurite Lens directly on top and a lightning rod on each of its
 * four diagonal corners (same level). A complete array {@link #CAPACITY_FACTOR doubles} the collector's capacity and
 * calls lightning and gathers rain twice as often.
 */
public final class StormArray {
    public static final int CAPACITY_FACTOR = 2;
    public static final int RATE_FACTOR = 2;
    private static final int[][] CORNERS = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private StormArray() {
    }

    /** Whether the collector at {@code collector} sits in a complete array. */
    public static boolean isComplete(BlockGetter level, BlockPos collector) {
        if (!level.getBlockState(collector.above()).is(ModBlocks.FULGURITE_LENS.get())) {
            return false;
        }
        for (int[] corner : CORNERS) {
            if (!(level.getBlockState(collector.offset(corner[0], 0, corner[1])).getBlock() instanceof LightningRodBlock)) {
                return false;
            }
        }
        return true;
    }
}
