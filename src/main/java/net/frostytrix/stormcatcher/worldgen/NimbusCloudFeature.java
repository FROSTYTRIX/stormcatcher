package net.frostytrix.stormcatcher.worldgen;

import com.mojang.serialization.Codec;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * The Cloud Layer: flat banks of solid Nimbus drifting high over the overworld (placed between y 192 and 224). Each
 * cloud is two to four overlapping flattened ellipsoids, never more than {@link #MAX_REACH} blocks from its origin, so it
 * stays within the chunks a feature may touch. It only fills air.
 */
public class NimbusCloudFeature extends Feature<NoneFeatureConfiguration> {
    public static final int MAX_REACH = 12;

    public NimbusCloudFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return placeCloud(context.level(), context.origin(), context.random()) > 0;
    }

    /** Builds one cloud around {@code origin}. Returns the number of nimbus blocks placed. */
    public static int placeCloud(WorldGenLevel level, BlockPos origin, RandomSource random) {
        BlockState nimbus = ModBlocks.NIMBUS.get().defaultBlockState();
        int placed = 0;
        int puffs = 2 + random.nextInt(3);
        for (int puff = 0; puff < puffs; puff++) {
            int radiusX = 3 + random.nextInt(4);
            int radiusZ = 3 + random.nextInt(4);
            int radiusY = 1 + random.nextInt(2);
            BlockPos center = origin.offset(random.nextInt(9) - 4, random.nextInt(3) - 1, random.nextInt(9) - 4);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radiusX, -radiusY, -radiusZ), center.offset(radiusX, radiusY, radiusZ))) {
                double dx = (pos.getX() - center.getX()) / (radiusX + 0.5);
                double dy = (pos.getY() - center.getY()) / (radiusY + 0.5);
                double dz = (pos.getZ() - center.getZ()) / (radiusZ + 0.5);
                if (dx * dx + dy * dy + dz * dz > 1.0 || Math.abs(pos.getX() - origin.getX()) > MAX_REACH
                        || Math.abs(pos.getZ() - origin.getZ()) > MAX_REACH || !level.isEmptyBlock(pos)) {
                    continue;
                }
                level.setBlock(pos, nimbus, Block.UPDATE_CLIENTS);
                placed++;
            }
        }
        return placed;
    }
}
