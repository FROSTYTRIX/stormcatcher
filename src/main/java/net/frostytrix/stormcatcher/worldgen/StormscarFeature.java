package net.frostytrix.stormcatcher.worldgen;

import com.mojang.serialization.Codec;
import net.frostytrix.stormcatcher.block.ScorchedGrassBlock;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * A Stormscar: the old wound of a great strike in a meadow or plain. A crater of fulgurite and coarse dirt, a few
 * charred stumps, and branching Lichtenberg scars of Scorched Grass running outward that, unlike fresh scorch marks,
 * never heal. Everything stays within {@link #MAX_REACH} blocks of the origin.
 */
public class StormscarFeature extends Feature<NoneFeatureConfiguration> {
    public static final int MAX_REACH = 12;
    private static final int SURFACE_SEARCH = 4;

    public StormscarFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return placeScar(context.level(), context.origin(), context.random()) > 0;
    }

    /** Burns a scar around {@code origin}. Returns how many blocks changed. */
    public static int placeScar(WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockPos center = surface(level, origin);
        if (center == null) {
            return 0;
        }
        int changed = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 0, 2))) {
            if (pos.distManhattan(center) > 3 || !isGround(level.getBlockState(pos))) {
                continue;
            }
            level.setBlock(pos, (random.nextInt(3) == 0 ? Blocks.COARSE_DIRT : ModBlocks.FULGURITE.get()).defaultBlockState(), Block.UPDATE_CLIENTS);
            changed++;
        }
        BlockState scorched = ModBlocks.SCORCHED_GRASS.get().defaultBlockState().setValue(ScorchedGrassBlock.PERSISTENT, true);
        int branches = 5 + random.nextInt(3);
        for (int i = 0; i < branches; i++) {
            double angle = (i + random.nextDouble() * 0.5) * Mth.TWO_PI / branches;
            double x = center.getX() + 0.5;
            double z = center.getZ() + 0.5;
            int y = center.getY();
            int length = 6 + random.nextInt(MAX_REACH - 6);
            for (int step = 0; step < length; step++) {
                angle += (random.nextDouble() - 0.5) * 0.8;
                x += Math.cos(angle);
                z += Math.sin(angle);
                if (Math.abs(x - center.getX()) > MAX_REACH || Math.abs(z - center.getZ()) > MAX_REACH) {
                    break;
                }
                BlockPos ground = surface(level, new BlockPos(Mth.floor(x), y, Mth.floor(z)));
                if (ground == null) {
                    break;
                }
                y = ground.getY();
                if (level.getBlockState(ground).is(Blocks.GRASS_BLOCK)) {
                    level.setBlock(ground, scorched, Block.UPDATE_CLIENTS);
                    changed++;
                }
            }
        }
        int stumps = 1 + random.nextInt(3);
        for (int i = 0; i < stumps; i++) {
            BlockPos ground = surface(level, center.offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4));
            if (ground == null) {
                continue;
            }
            int height = 1 + random.nextInt(2);
            for (int h = 1; h <= height && level.isEmptyBlock(ground.above(h)); h++) {
                level.setBlock(ground.above(h), ModBlocks.THUNDERSTRUCK_LOG.get().defaultBlockState()
                        .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), Block.UPDATE_CLIENTS);
                changed++;
            }
        }
        return changed;
    }

    private static boolean isGround(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT);
    }

    /** The topmost grass or dirt block with open air above, near {@code column}'s height, or null. */
    private static BlockPos surface(WorldGenLevel level, BlockPos column) {
        for (int dy = SURFACE_SEARCH; dy >= -SURFACE_SEARCH; dy--) {
            BlockPos pos = column.above(dy);
            if (isGround(level.getBlockState(pos)) && level.isEmptyBlock(pos.above())) {
                return pos;
            }
        }
        return null;
    }
}
