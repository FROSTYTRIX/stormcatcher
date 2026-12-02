package net.frostytrix.stormcatcher.worldgen;

import com.mojang.serialization.Codec;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A lightning-struck dead tree: a trunk of {@link #MIN_HEIGHT}-{@link #MAX_HEIGHT} Thunderstruck Logs standing on dirt,
 * with the bolt's path fused into fulgurite roots below it (straight down under the trunk, and in the dirt around it now
 * and then).
 */
public class StruckTreeFeature extends Feature<NoneFeatureConfiguration> {
    public static final int MIN_HEIGHT = 2;
    public static final int MAX_HEIGHT = 5;
    public static final int ROOT_DEPTH = 3;

    public StruckTreeFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return placeTree(context.level(), context.origin(), context.random()) > 0;
    }

    /** Grows the trunk at {@code origin} (the air above dirt) and fuses its roots. Returns the trunk's height. */
    public static int placeTree(WorldGenLevel level, BlockPos origin, RandomSource random) {
        if (!level.isEmptyBlock(origin) || !level.getBlockState(origin.below()).is(BlockTags.DIRT)) {
            return 0;
        }
        int height = MIN_HEIGHT + random.nextInt(MAX_HEIGHT - MIN_HEIGHT + 1);
        int placed = 0;
        for (int y = 0; y < height && level.isEmptyBlock(origin.above(y)); y++) {
            level.setBlock(origin.above(y), ModBlocks.THUNDERSTRUCK_LOG.get().defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), Block.UPDATE_CLIENTS);
            placed++;
        }
        for (int depth = 1; depth <= ROOT_DEPTH; depth++) {
            fuse(level, origin.below(depth));
            if (depth == 1) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (random.nextInt(3) == 0) {
                        fuse(level, origin.below().relative(side));
                    }
                }
            }
        }
        return placed;
    }

    private static void fuse(WorldGenLevel level, BlockPos pos) {
        if (level.getBlockState(pos).is(BlockTags.DIRT) || level.getBlockState(pos).is(BlockTags.SAND)) {
            level.setBlock(pos, ModBlocks.FULGURITE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }
}
