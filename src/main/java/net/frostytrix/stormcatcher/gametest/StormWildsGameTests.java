package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.event.StormShelter;
import net.frostytrix.stormcatcher.progression.StormAdvancements;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.weather.StormTicker;
import net.frostytrix.stormcatcher.weather.VoidStorms;
import net.frostytrix.stormcatcher.worldgen.NimbusCloudFeature;
import net.frostytrix.stormcatcher.worldgen.StormChaserCacheFeature;
import net.frostytrix.stormcatcher.worldgen.StormRelicsFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Villagers sheltering, the storm chaser's cache, buried relics, the Cloud Layer, void storms, thunderpeaks, the
 * challenge advancements and the almanac.
 */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormWildsGameTests {
    private StormWildsGameTests() {
    }

    @GameTest(template = PLATFORM, skyAccess = true)
    public static void villagersHeadHomeFromTheStorm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(2, 2, 4));
        helper.assertFalse(StormShelter.shelter(level, villager), "A villager without a home has nowhere to go");
        BlockPos bed = helper.absolutePos(new BlockPos(0, 2, 0));
        villager.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), bed));
        helper.assertTrue(StormShelter.shelter(level, villager), "One caught in the open heads home");
        helper.assertTrue(villager.getBrain().getMemory(MemoryModuleType.WALK_TARGET).map(target -> target.getTarget().currentBlockPosition().equals(bed))
                .orElse(false), "...walking to its bed");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void stormChasersLeaveCaches(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 4, 1, 4)) {
            helper.setBlock(pos, Blocks.GRASS_BLOCK);
        }
        helper.assertTrue(StormChaserCacheFeature.placeCache(level, helper.absolutePos(CENTER), level.getRandom()), "The cache fits here");
        helper.assertBlockPresent(ModBlocks.THUNDERSTRUCK_LOG.get(), CENTER);
        boolean chest = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(helper.absolutePos(CENTER.relative(side))) instanceof ChestBlockEntity found) {
                chest = StormChaserCacheFeature.LOOT.equals(found.getLootTable());
            }
        }
        helper.assertTrue(chest, "A chest with storm chaser's loot sits at the trunk's foot");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void fulguriteMarksBuriedRelics(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 4, 1, 4)) {
            helper.setBlock(pos, Blocks.SAND);
        }
        int buried = StormRelicsFeature.placeRelics(level, helper.absolutePos(CENTER), level.getRandom());
        helper.assertTrue(buried >= 1, "Relics are buried under the marker");
        helper.assertBlockPresent(ModBlocks.FULGURITE.get(), CENTER);
        boolean relic = BlockPos.betweenClosedStream(0, 1, 0, 4, 1, 4)
                .anyMatch(pos -> level.getBlockEntity(helper.absolutePos(pos)) instanceof BrushableBlockEntity brushable
                        && helper.getBlockState(pos).is(Blocks.SUSPICIOUS_SAND));
        helper.assertTrue(relic, "...as suspicious sand to brush");
        helper.succeed();
    }

    /** Its own batch: a cloud high over the grid would shade the sky-dependent tests running beside it. */
    @GameTest(template = PLATFORM, batch = "clouds")
    public static void cloudBanksFormHighUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(CENTER).above(80);
        int placed = NimbusCloudFeature.placeCloud(level, origin, level.getRandom());
        helper.assertTrue(placed > 0, "A cloud of nimbus forms");
        int counted = 0;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-13, -4, -13), origin.offset(13, 4, 13))) {
            if (level.getBlockState(pos).is(ModBlocks.NIMBUS.get())) {
                counted++;
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        }
        helper.assertTrue(counted == placed, "...within reach of its origin");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void voidStormsAndThunderpeaks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(VoidStorms.onOuterIslands(new BlockPos(1500, 64, 0)), "1500 blocks out is the outer End");
        helper.assertFalse(VoidStorms.onOuterIslands(new BlockPos(100, 64, 100)), "...the main island is not");
        helper.assertTrue(level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.JAGGED_PEAKS).is(ModTags.THUNDERPEAKS),
                "Jagged peaks are thunderpeaks");
        helper.assertFalse(StormTicker.isThunderpeak(level, helper.absolutePos(CENTER)), "...the test world's lowland is not");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void challengeAdvancementsAndShockCredit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (String name : new String[] {StormAdvancements.POND_ELECTROCUTED, StormAdvancements.SUPERCELL_SURVIVOR,
                StormAdvancements.WEATHER_MAKER, StormAdvancements.LIGHTNING_EXPRESS}) {
            helper.assertTrue(level.getServer().getAdvancements().get(Stormcatcher.id(name)) != null, "Missing advancement " + name);
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        StormArcs.charge(level, zombie, player, StormArcs.STATIC_CHARGE_DURATION);
        helper.assertTrue(StormArcs.chargedBy(zombie) == player, "The shock remembers who charged it, for the pond");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void almanacAndRecall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(level.getRecipeManager().byKey(Stormcatcher.id("storm_chasers_almanac")).isPresent(),
                "With Patchouli installed, a book and a shard make the Storm Chaser's Almanac");
        helper.assertTrue(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(ModEnchantments.RECALL)
                .is(ModTags.STORM_TOME_ENCHANTMENTS), "Recall can come out of a Storm Tome");
        helper.succeed();
    }
}
