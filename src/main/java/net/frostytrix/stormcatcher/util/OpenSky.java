package net.frostytrix.stormcatcher.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * "Under open sky" the way rain sees it: nothing that blocks motion stands above the position (the same heightmap rain
 * and snow use). Unlike sky light it is updated the moment a block is placed, and glass counts as a roof.
 */
public final class OpenSky {
    private OpenSky() {
    }

    public static boolean above(Level level, BlockPos pos) {
        return pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
    }
}
