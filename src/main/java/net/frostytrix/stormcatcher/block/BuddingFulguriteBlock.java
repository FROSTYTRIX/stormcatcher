package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.entity.StaticMite;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModPoiTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BuddingAmethystBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/**
 * The heart of a fulgurite geode. Unlike budding amethyst it never grows on its own: it only grows when lightning
 * strikes within {@code geodeRadius} above it, or is grounded into the earth by a Grounding Rod. Each charge lets every
 * budding block in range grow a fulgurite bud on a random face, or ripen a bud into a cluster.
 */
public class BuddingFulguriteBlock extends Block {
    public static final MapCodec<BuddingFulguriteBlock> CODEC = simpleCodec(BuddingFulguriteBlock::new);

    public BuddingFulguriteBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    /** Pushes a strike at {@code origin} into every budding fulgurite in range. Returns how many crystals grew. */
    public static int chargeGeodes(ServerLevel level, BlockPos origin) {
        int attempts = StormcatcherConfig.GEODE_GROWTH_PER_STRIKE.get();
        List<BlockPos> budding = level.getPoiManager()
                .getInRange(type -> type.is(ModPoiTypes.BUDDING_FULGURITE.getKey()), origin, StormcatcherConfig.GEODE_RADIUS.get(),
                        PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos)
                .toList();
        int grown = 0;
        for (BlockPos pos : budding) {
            if (!level.isLoaded(pos) || !(level.getBlockState(pos).getBlock() instanceof BuddingFulguriteBlock)) {
                continue;
            }
            for (int i = 0; i < attempts; i++) {
                if (grow(level, pos, level.getRandom())) {
                    grown++;
                }
            }
            // The jolt sometimes wakes a Static Mite in the geode.
            StaticMite.maybeInfest(level, pos, level.getRandom());
        }
        return grown;
    }

    /** One growth step on a random face, mirroring vanilla budding amethyst: empty face, then bud, then cluster. */
    private static boolean grow(ServerLevel level, BlockPos pos, RandomSource random) {
        Direction direction = Direction.getRandom(random);
        BlockPos target = pos.relative(direction);
        BlockState current = level.getBlockState(target);
        Block next = null;
        if (BuddingAmethystBlock.canClusterGrowAtState(current)) {
            next = ModBlocks.FULGURITE_BUD.get();
        } else if (current.is(ModBlocks.FULGURITE_BUD.get()) && current.getValue(AmethystClusterBlock.FACING) == direction) {
            next = ModBlocks.FULGURITE_CLUSTER.get();
        }
        if (next == null) {
            return false;
        }
        level.setBlockAndUpdate(target, next.defaultBlockState()
                .setValue(AmethystClusterBlock.FACING, direction)
                .setValue(AmethystClusterBlock.WATERLOGGED, current.getFluidState().getType() == Fluids.WATER));
        return true;
    }
}
