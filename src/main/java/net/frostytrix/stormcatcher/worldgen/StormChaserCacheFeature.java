package net.frostytrix.stormcatcher.worldgen;

import com.mojang.serialization.Codec;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.block.ScorchedGrassBlock;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A storm chaser's last stand: a lightning-split trunk of Thunderstruck Logs with a chest left at its foot, on scorched
 * ground. The chest holds {@link #LOOT}: storm gear and notes from someone who chased one storm too many.
 */
public class StormChaserCacheFeature extends Feature<NoneFeatureConfiguration> {
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Stormcatcher.id("chests/storm_chaser_cache"));

    public StormChaserCacheFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return placeCache(context.level(), context.origin(), context.random());
    }

    /** Places the trunk at {@code origin} (the air above the ground) and the chest beside it. False when it doesn't fit. */
    public static boolean placeCache(WorldGenLevel level, BlockPos origin, RandomSource random) {
        if (!level.isEmptyBlock(origin) || !level.getBlockState(origin.below()).is(BlockTags.DIRT)) {
            return false;
        }
        Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos chestPos = origin.relative(side);
        if (!level.isEmptyBlock(chestPos) || !level.getBlockState(chestPos.below()).isFaceSturdy(level, chestPos.below(), Direction.UP)) {
            return false;
        }
        int height = 2 + random.nextInt(3);
        for (int i = 0; i < height; i++) {
            if (level.isEmptyBlock(origin.above(i))) {
                level.setBlock(origin.above(i), ModBlocks.THUNDERSTRUCK_LOG.get().defaultBlockState()
                        .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), Block.UPDATE_CLIENTS);
            }
        }
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, side), Block.UPDATE_CLIENTS);
        RandomizableContainer.setBlockEntityLootTable(level, random, chestPos, LOOT);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos ground = origin.below().relative(direction);
            if (level.getBlockState(ground).is(Blocks.GRASS_BLOCK) && random.nextBoolean()) {
                level.setBlock(ground, ModBlocks.SCORCHED_GRASS.get().defaultBlockState().setValue(ScorchedGrassBlock.PERSISTENT, true),
                        Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }
}
