package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.strike;

import java.util.List;
import java.util.Optional;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModPotions;
import net.frostytrix.stormcatcher.registry.ModVillagers;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The Meteorologist, storm brewing, scorch marks and the fulgurite building set. */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormcraftGameTests {
    private static final int HEALING_TICKS = 200;

    private StormcraftGameTests() {
    }

    @GameTest(template = PLATFORM)
    public static void meteorologistWorksAtTheBarometer(GameTestHelper helper) {
        Optional<Holder<PoiType>> poi = PoiTypes.forState(ModBlocks.STORM_BAROMETER.get().defaultBlockState());
        helper.assertTrue(poi.isPresent(), "The Storm Barometer should be a point of interest");
        helper.assertTrue(poi.get().is(PoiTypeTags.ACQUIRABLE_JOB_SITE), "Jobless villagers should look for barometers");
        helper.assertTrue(ModVillagers.METEOROLOGIST.get().acquirableJobSite().test(poi.get()), "The barometer is the Meteorologist's job site");

        Villager villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, CENTER);
        villager.setVillagerData(villager.getVillagerData().setProfession(ModVillagers.METEOROLOGIST.get()));
        MerchantOffers offers = villager.getOffers();
        boolean stormTrade = offers.stream().anyMatch(offer ->
                offer.getResult().is(ModItems.STORM_BAROMETER.get()) || offer.getCostA().is(Items.COPPER_INGOT));
        helper.assertTrue(stormTrade, "A novice Meteorologist should trade copper or barometers, offers: " + offers.size());
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void stormPotionsBrew(GameTestHelper helper) {
        PotionBrewing brewing = helper.getLevel().potionBrewing();
        ItemStack awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);

        ItemStack grounding = brewing.mix(new ItemStack(ModItems.FULGURITE_SHARD.get()), awkward);
        helper.assertTrue(grounding.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(ModPotions.GROUNDING),
                "Awkward + fulgurite shard should brew Grounding");
        ItemStack longGrounding = brewing.mix(new ItemStack(Items.REDSTONE), grounding);
        helper.assertTrue(longGrounding.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(ModPotions.LONG_GROUNDING),
                "Redstone should lengthen Grounding");

        ItemStack staticCharge = brewing.mix(new ItemStack(ModItems.STATIC_ESSENCE.get()), awkward);
        helper.assertTrue(staticCharge.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(ModPotions.STATIC_CHARGE),
                "Awkward + static essence should brew Static Charge");
        ItemStack strong = brewing.mix(new ItemStack(Items.GLOWSTONE_DUST), staticCharge);
        helper.assertTrue(strong.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(ModPotions.STRONG_STATIC_CHARGE),
                "Glowstone should strengthen Static Charge");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void groundedEffectRepelsStaticAndLightning(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        zombie.addEffect(new MobEffectInstance(ModEffects.GROUNDED, 600));
        helper.assertFalse(zombie.addEffect(new MobEffectInstance(ModEffects.STATIC_CHARGE, 100)), "Grounded creatures shed Static Charge");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        helper.assertTrue(ConductiveStrikes.strikeChance(player, StormTier.TEMPEST) > 0.0, "Iron should draw lightning");
        player.addEffect(new MobEffectInstance(ModEffects.GROUNDED, 600));
        helper.assertTrue(ConductiveStrikes.strikeChance(player, StormTier.TEMPEST) == 0.0, "A Potion of Grounding makes iron safe");
        helper.succeed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 100)
    public static void lightningScorchesGrassThatHeals(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 4, 1, 4)) {
            helper.setBlock(pos, Blocks.GRASS_BLOCK);
        }
        strike(helper, new BlockPos(2, 2, 2), LightningEvents.ARTIFICIAL_BOLT_TAG);

        List<BlockPos> scorched = BlockPos.betweenClosedStream(0, 1, 0, 4, 1, 4)
                .filter(pos -> helper.getBlockState(pos).is(ModBlocks.SCORCHED_GRASS.get()))
                .map(BlockPos::immutable)
                .toList();
        helper.assertTrue(!scorched.isEmpty(), "A strike on grass should leave scorch marks");

        for (BlockPos pos : scorched) {
            BlockPos absolute = helper.absolutePos(pos);
            for (int tick = 0; tick < HEALING_TICKS && level.getBlockState(absolute).is(ModBlocks.SCORCHED_GRASS.get()); tick++) {
                BlockState state = level.getBlockState(absolute);
                state.randomTick(level, absolute, level.getRandom());
            }
            helper.assertBlockPresent(Blocks.GRASS_BLOCK, pos);
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void fulguriteBuildingSetIsWired(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (String recipe : List.of("fulgurite_bricks", "fulgurite_brick_wall_from_fulgurite_bricks_stonecutting",
                "polished_fulgurite_slab_from_polished_fulgurite_stonecutting", "fulgurite_glass", "fulgurite_glass_pane")) {
            helper.assertTrue(level.getRecipeManager().byKey(Stormcatcher.id(recipe)).isPresent(), "Missing recipe " + recipe);
        }
        helper.assertTrue(ModBlocks.FULGURITE_BRICK_WALL.get().defaultBlockState().is(BlockTags.WALLS), "Walls must be tagged to connect");
        helper.assertTrue(ModBlocks.POLISHED_FULGURITE_STAIRS.get().defaultBlockState().is(BlockTags.STAIRS), "Stairs must be tagged");
        helper.assertTrue(ModBlocks.FULGURITE_BRICK_SLAB.get().defaultBlockState().is(BlockTags.SLABS), "Slabs must be tagged");
        helper.succeed();
    }
}
