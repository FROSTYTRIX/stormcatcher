package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lightning that hits a tree chars its trunk: natural logs ({@code #stormcatcher:chars_into_thunderstruck}) in the
 * column below the strike, one block around and up to {@link #DEPTH} blocks down, turn into Thunderstruck Logs. Only a
 * real tree burns: there must be natural leaves near the strike ({@link #struckATree}), so log cabins are spared.
 */
public final class LightningCharring {
    public static final int DEPTH = 10;
    /** How far from the strike natural leaves are looked for; lightning hits a tree at its crown. */
    public static final int CROWN_REACH = 3;

    private LightningCharring() {
    }

    /** Returns how many logs were charred. */
    public static int charAround(ServerLevel level, BlockPos strikePos) {
        if (!struckATree(level, strikePos)) {
            return 0;
        }
        int charred = 0;
        for (BlockPos pos : BlockPos.betweenClosed(strikePos.offset(-1, -DEPTH, -1), strikePos.offset(1, 1, 1))) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(ModTags.CHARS_INTO_THUNDERSTRUCK)) {
                BlockState log = ModBlocks.THUNDERSTRUCK_LOG.get().defaultBlockState();
                if (state.hasProperty(RotatedPillarBlock.AXIS)) {
                    log = log.setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS));
                }
                level.setBlock(pos, log, Block.UPDATE_ALL);
                charred++;
            }
        }
        if (charred > 0) {
            level.playSound(null, strikePos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 0.6F);
        }
        return charred;
    }

    /**
     * Whether the bolt hit a tree rather than a building: natural leaves (not {@code persistent}) within
     * {@link #CROWN_REACH} blocks of the strike. Leaves that players place are persistent, so builds never count.
     */
    public static boolean struckATree(ServerLevel level, BlockPos strikePos) {
        for (BlockPos pos : BlockPos.betweenClosed(strikePos.offset(-CROWN_REACH, -CROWN_REACH, -CROWN_REACH),
                strikePos.offset(CROWN_REACH, CROWN_REACH, CROWN_REACH))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.LEAVES) && state.hasProperty(LeavesBlock.PERSISTENT) && !state.getValue(LeavesBlock.PERSISTENT)) {
                return true;
            }
        }
        return false;
    }
}
