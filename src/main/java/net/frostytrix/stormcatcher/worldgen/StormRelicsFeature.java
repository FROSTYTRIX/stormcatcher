package net.frostytrix.stormcatcher.worldgen;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Buried storm relics in desert and beach sand: a stub of fulgurite breaking the surface marks where lightning once
 * struck, and the sand just under it hides a few blocks of Suspicious Sand to brush for {@link #LOOT}.
 */
public class StormRelicsFeature extends Feature<NoneFeatureConfiguration> {
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Stormcatcher.id("archaeology/storm_relics"));

    public StormRelicsFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return placeRelics(context.level(), context.origin(), context.random()) > 0;
    }

    /** Marks {@code origin} (the air above the sand) with fulgurite and buries relics below. Returns how many. */
    public static int placeRelics(WorldGenLevel level, BlockPos origin, RandomSource random) {
        if (!level.isEmptyBlock(origin) || !level.getBlockState(origin.below()).is(Blocks.SAND)) {
            return 0;
        }
        level.setBlock(origin, ModBlocks.FULGURITE.get().defaultBlockState(), Block.UPDATE_CLIENTS);
        List<BlockPos> sand = new ArrayList<>();
        for (BlockPos spot : BlockPos.betweenClosed(origin.offset(-2, -3, -2), origin.offset(2, -1, 2))) {
            if (level.getBlockState(spot).is(Blocks.SAND)) {
                sand.add(spot.immutable());
            }
        }
        Util.shuffle(sand, random);
        int buried = 0;
        for (BlockPos spot : sand.subList(0, Math.min(sand.size(), 1 + random.nextInt(3)))) {
            level.setBlock(spot, Blocks.SUSPICIOUS_SAND.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (level.getBlockEntity(spot) instanceof BrushableBlockEntity brushable) {
                brushable.setLootTable(LOOT, random.nextLong());
                buried++;
            }
        }
        return buried;
    }
}
