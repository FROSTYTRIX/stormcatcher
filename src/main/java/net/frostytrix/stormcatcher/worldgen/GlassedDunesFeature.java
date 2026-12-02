package net.frostytrix.stormcatcher.worldgen;

import com.mojang.serialization.Codec;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Glassed Dunes: a patch of desert where lightning has struck again and again. Within an ellipse around the origin, the
 * top sand turns to scorched sand, fulgurite and glassed sandstone, and a few fulgurite tubes break the surface. Only
 * the surface is touched; it never reaches more than {@link #MAX_RADIUS} blocks out.
 */
public class GlassedDunesFeature extends Feature<NoneFeatureConfiguration> {
    public static final int MAX_RADIUS = 9;
    private static final int SURFACE_SEARCH = 4;

    public GlassedDunesFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return placeDunes(context.level(), context.origin(), context.random()) > 0;
    }

    /** Glasses the sand around {@code origin}. Returns how many surface blocks changed. */
    public static int placeDunes(WorldGenLevel level, BlockPos origin, RandomSource random) {
        int radiusX = 6 + random.nextInt(MAX_RADIUS - 5);
        int radiusZ = 6 + random.nextInt(MAX_RADIUS - 5);
        int changed = 0;
        for (int dx = -radiusX; dx <= radiusX; dx++) {
            for (int dz = -radiusZ; dz <= radiusZ; dz++) {
                double spread = (double) (dx * dx) / (radiusX * radiusX) + (double) (dz * dz) / (radiusZ * radiusZ);
                if (spread > 1.0) {
                    continue;
                }
                BlockPos top = surface(level, origin.offset(dx, 0, dz));
                if (top == null) {
                    continue;
                }
                BlockState glassed = pick(random, spread);
                if (glassed != null) {
                    level.setBlock(top, glassed, Block.UPDATE_CLIENTS);
                    changed++;
                }
            }
        }
        int tubes = 3 + random.nextInt(3);
        for (int i = 0; i < tubes; i++) {
            BlockPos top = surface(level, origin.offset(random.nextInt(radiusX * 2 + 1) - radiusX, 0, random.nextInt(radiusZ * 2 + 1) - radiusZ));
            if (top == null) {
                continue;
            }
            int height = 1 + random.nextInt(3);
            for (int y = 1; y <= height && level.isEmptyBlock(top.above(y)); y++) {
                level.setBlock(top.above(y), ModBlocks.FULGURITE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        return changed;
    }

    /** What a surface sand block becomes; the closer to the middle, the more glassed. Null leaves it sand. */
    private static BlockState pick(RandomSource random, double spread) {
        float roll = random.nextFloat() * (float) (0.6 + spread);
        if (roll < 0.12F) {
            return ModBlocks.FULGURITE.get().defaultBlockState();
        }
        if (roll < 0.2F) {
            return ModBlocks.GLASSED_SANDSTONE.get().defaultBlockState();
        }
        if (roll < 0.55F) {
            return ModBlocks.SCORCHED_SAND.get().defaultBlockState();
        }
        return null;
    }

    /** The topmost sand block with open air above, near {@code column}'s height, or null. */
    private static BlockPos surface(WorldGenLevel level, BlockPos column) {
        for (int dy = SURFACE_SEARCH; dy >= -SURFACE_SEARCH; dy--) {
            BlockPos pos = column.above(dy);
            if (level.getBlockState(pos).is(Blocks.SAND) && level.isEmptyBlock(pos.above())) {
                return pos;
            }
        }
        return null;
    }
}
