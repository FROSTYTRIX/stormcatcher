package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Faraday cage, simplified to its roof: anything whose head is under a copper grate ({@code #stormcatcher:faraday_mesh})
 * within {@link #REACH} blocks, with only air in between, is shielded. Lightning that reaches it is cancelled, Static
 * Charge can't take hold, and storm lightning won't seek it out.
 */
public final class FaradayCage {
    public static final int REACH = 8;

    private FaradayCage() {
    }

    public static boolean isShielded(Entity entity) {
        return isShielded(entity.level(), BlockPos.containing(entity.getEyePosition()));
    }

    /** Whether the first non-air block above {@code head} (within {@link #REACH}) is a mesh block. */
    public static boolean isShielded(Level level, BlockPos head) {
        BlockPos.MutableBlockPos cursor = head.mutable();
        for (int i = 0; i < REACH; i++) {
            cursor.move(0, 1, 0);
            BlockState state = level.getBlockState(cursor);
            if (!state.isAir()) {
                return state.is(ModTags.FARADAY_MESH);
            }
        }
        return false;
    }
}
