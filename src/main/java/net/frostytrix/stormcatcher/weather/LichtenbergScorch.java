package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Burns a Lichtenberg figure into the grass and bare stone around a strike: a few jagged branches radiating from the
 * struck block, each forking now and then, following the terrain up and down slopes. The marks are Scorched Grass and
 * Scorched Stone, which heal.
 */
public final class LichtenbergScorch {
    private static final int MIN_BRANCHES = 3;
    private static final int EXTRA_BRANCHES = 3;
    private static final int MIN_LENGTH = 5;
    private static final int EXTRA_LENGTH = 5;
    private static final int MAX_FORK_DEPTH = 2;
    private static final float FORK_CHANCE = 0.25F;
    private static final double WANDER = 0.9;

    private LichtenbergScorch() {
    }

    /** @return how many grass and stone blocks were scorched */
    public static int scorch(ServerLevel level, BlockPos strike) {
        RandomSource random = level.getRandom();
        BlockPos center = findScorchable(level, strike.getX(), strike.getY(), strike.getZ());
        if (center == null) {
            return 0;
        }
        int scorched = burn(level, center);
        int branches = MIN_BRANCHES + random.nextInt(EXTRA_BRANCHES);
        for (int i = 0; i < branches; i++) {
            double angle = (i + random.nextDouble() * 0.6) * Mth.TWO_PI / branches;
            scorched += branch(level, center, angle, MIN_LENGTH + random.nextInt(EXTRA_LENGTH), 0);
        }
        return scorched;
    }

    private static int branch(ServerLevel level, BlockPos start, double angle, int length, int depth) {
        RandomSource random = level.getRandom();
        double x = start.getX() + 0.5;
        double z = start.getZ() + 0.5;
        int y = start.getY();
        int scorched = 0;
        for (int step = 1; step <= length; step++) {
            angle += (random.nextDouble() - 0.5) * WANDER;
            x += Math.cos(angle);
            z += Math.sin(angle);
            BlockPos ground = findScorchable(level, Mth.floor(x), y, Mth.floor(z));
            if (ground == null) {
                return scorched;
            }
            scorched += burn(level, ground);
            y = ground.getY();
            if (depth < MAX_FORK_DEPTH && random.nextFloat() < FORK_CHANCE) {
                double side = random.nextBoolean() ? 0.8 : -0.8;
                scorched += branch(level, ground, angle + side, length - step - 1, depth + 1);
            }
        }
        return scorched;
    }

    /** A grass or stone block (scorched or not) in this column within one block above or two below {@code y}, or null. */
    @Nullable
    private static BlockPos findScorchable(ServerLevel level, int x, int y, int z) {
        for (int dy = 1; dy >= -2; dy--) {
            BlockPos pos = new BlockPos(x, y + dy, z);
            if (!level.isLoaded(pos)) {
                return null;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.GRASS_BLOCK) || state.is(ModBlocks.SCORCHED_GRASS.get()) || state.is(Blocks.STONE)
                    || state.is(ModBlocks.SCORCHED_STONE.get())) {
                return pos;
            }
        }
        return null;
    }

    private static int burn(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.GRASS_BLOCK)) {
            level.setBlockAndUpdate(pos, ModBlocks.SCORCHED_GRASS.get().defaultBlockState());
            return 1;
        }
        if (state.is(Blocks.STONE)) {
            level.setBlockAndUpdate(pos, ModBlocks.SCORCHED_STONE.get().defaultBlockState());
            return 1;
        }
        return 0;
    }
}
