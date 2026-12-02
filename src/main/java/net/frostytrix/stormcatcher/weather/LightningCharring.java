package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lightning that hits a tree chars its trunk: natural logs ({@code #stormcatcher:chars_into_thunderstruck}) in the
 * column below the strike, one block around and up to {@link #DEPTH} blocks down, turn into Thunderstruck Logs.
 */
public final class LightningCharring {
    public static final int DEPTH = 10;

    private LightningCharring() {
    }

    /** Returns how many logs were charred. */
    public static int charAround(ServerLevel level, BlockPos strikePos) {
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
}
