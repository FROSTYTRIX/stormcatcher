package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;

import java.util.Set;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.block.ArcLampBlock;
import net.frostytrix.stormcatcher.block.ScorchedGrassBlock;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.item.StrikeCompassItem;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.frostytrix.stormcatcher.weather.CloudJump;
import net.frostytrix.stormcatcher.weather.DryStatic;
import net.frostytrix.stormcatcher.weather.StrikeLog;
import net.frostytrix.stormcatcher.weather.ThunderTiming;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BannerPatternItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Scorched grass placement, thunder timing, the Strike Compass, Cloud in a Bottle, the Arc Lamp, lightning
 * transformations, fulgurite tubes, the thunderbolt banner pattern, storm fishing and dry static.
 */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormUtilitiesGameTests {
    private static final int SKY_TEST_HEIGHT = 40;
    private static final int FISHING_ROLLS = 200;

    private StormUtilitiesGameTests() {
    }

    @GameTest(template = PLATFORM)
    public static void handPlacedScorchedGrassStays(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(ModBlocks.SCORCHED_GRASS.get().defaultBlockState().isRandomlyTicking(), "Lightning-made scorch marks heal");
        BlockState placed = ModBlocks.SCORCHED_GRASS.get().defaultBlockState().setValue(ScorchedGrassBlock.PERSISTENT, true);
        helper.assertFalse(placed.isRandomlyTicking(), "Hand-placed scorched grass should never heal");

        helper.setBlock(CENTER, placed);
        BlockPos absolute = helper.absolutePos(CENTER);
        for (int tick = 0; tick < 100; tick++) {
            level.getBlockState(absolute).randomTick(level, absolute, level.getRandom());
        }
        helper.assertBlockPresent(ModBlocks.SCORCHED_GRASS.get(), CENTER);
        helper.assertTrue(new ItemStack(ModItems.SCORCHED_GRASS.get()).is(ModItems.SCORCHED_GRASS.get()), "Scorched grass has an item");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void thunderArrivesAtTheSpeedOfSound(GameTestHelper helper) {
        helper.assertTrue(ThunderTiming.delayTicks(10.0) == 0, "Nearby thunder plays at once");
        helper.assertTrue(ThunderTiming.delayTicks(343.0) == 20, "343 blocks away, thunder takes one second");
        helper.assertTrue(ThunderTiming.delayTicks(100000.0) == ThunderTiming.MAX_DELAY, "Very distant thunder is capped");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void strikeCompassPointsAtLatestStrike(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos strike = helper.absolutePos(new BlockPos(4, 1, 4));
        StrikeLog.record(level, strike);
        ItemStack compass = new ItemStack(ModItems.STRIKE_COMPASS.get());
        StrikeCompassItem.updateTarget(compass, level, helper.absolutePos(CENTER));
        GlobalPos target = compass.get(ModDataComponents.STRIKE_TARGET.get());
        helper.assertTrue(target != null && target.pos().equals(strike) && target.dimension() == level.dimension(),
                "The compass should point at the strike just logged");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void cloudJumpOncePerFlight(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertFalse(CloudJump.serverJump(player), "No bottle, no cloud jump");

        player.getInventory().add(new ItemStack(ModItems.CLOUD_IN_A_BOTTLE.get()));
        player.setOnGround(false);
        helper.assertTrue(CloudJump.serverJump(player), "Airborne with a bottle, the jump should work");
        helper.assertFalse(CloudJump.serverJump(player), "Only one cloud jump per flight");

        player.setOnGround(true);
        CloudJump.land(player);
        player.setOnGround(false);
        helper.assertTrue(CloudJump.serverJump(player), "Landing restores the jump");

        // The key press that starts a normal jump, even held down, must never also fire the cloud jump.
        CloudJump.Trigger trigger = new CloudJump.Trigger();
        helper.assertFalse(trigger.update(true, true), "Pressing jump on the ground is a normal jump");
        helper.assertFalse(trigger.update(false, true), "Holding that press after take-off is still the normal jump");
        helper.assertFalse(trigger.update(false, true), "Holding it longer changes nothing");
        helper.assertFalse(trigger.update(false, false), "Letting go in mid-air arms the cloud jump");
        helper.assertTrue(trigger.update(false, true), "A fresh press in mid-air fires it");
        helper.assertFalse(trigger.update(false, true), "Holding the key fires it only once");
        helper.assertFalse(trigger.update(false, false), "Releasing again");
        helper.assertTrue(trigger.update(false, true), "Further presses are allowed; the server limits the jump to one per flight");
        helper.assertFalse(trigger.update(true, false), "Landing disarms it");
        helper.assertFalse(trigger.update(false, true), "Walking off a ledge while holding jump does nothing");

        helper.assertFalse(CloudJump.canBottle(helper.getLevel(), player), "Clear skies near the ground hold no clouds");
        player.setPos(player.getX(), CloudJump.CLOUD_ALTITUDE + 8, player.getZ());
        helper.assertTrue(CloudJump.canBottle(helper.getLevel(), player), "Up at cloud height, a bottle catches a cloud");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void arcLampRefuelsAndWardsMonsters(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos collectorPos = CENTER.east();
        helper.setBlock(collectorPos, ModBlocks.STORM_COLLECTOR.get());
        StormCollectorBlockEntity collector = helper.getBlockEntity(collectorPos);
        collector.setCharge(10);
        helper.setBlock(CENTER, ModBlocks.ARC_LAMP.get());

        BlockPos lamp = helper.absolutePos(CENTER);
        level.getBlockState(lamp).tick(level, lamp, level.getRandom());
        helper.assertBlockProperty(CENTER, ArcLampBlock.CHARGE, ArcLampBlock.MAX_CHARGE);
        helper.assertTrue(collector.getCharge() == 10 - ArcLampBlock.MAX_CHARGE, "The lamp fills up from the collector it touches");

        helper.startSequence()
                // Points of interest are indexed a tick after the block is placed.
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(ArcLampBlock.suppressesSpawnsAt(level, lamp), "A lit lamp wards its surroundings");
                    Zombie zombie = EntityType.ZOMBIE.create(level);
                    helper.assertTrue(zombie != null, "Could not create a zombie");
                    zombie.moveTo(Vec3.atBottomCenterOf(lamp.north(3)));
                    helper.assertFalse(EventHooks.checkSpawnPosition(zombie, level, MobSpawnType.NATURAL),
                            "Natural monster spawns must fail next to a lit lamp");

                    helper.setBlock(CENTER, ModBlocks.ARC_LAMP.get().defaultBlockState());
                    helper.assertFalse(ArcLampBlock.suppressesSpawnsAt(level, lamp), "A dark lamp wards nothing");
                })
                .thenSucceed();
    }

    @GameTest(template = PLATFORM)
    public static void lightningTransformsSheepAndGolems(GameTestHelper helper) {
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(1, 2, 1));
        sheep.setColor(DyeColor.WHITE);
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 2, 3));
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
        helper.assertTrue(bolt != null, "Could not create a lightning bolt");

        helper.assertTrue(EventHooks.onEntityStruckByLightning(sheep, bolt), "Struck sheep survive the bolt");
        helper.assertTrue(sheep.getColor() == DyeColor.LIGHT_BLUE, "Struck sheep grow static fleece");
        helper.assertTrue(EventHooks.onEntityStruckByLightning(golem, bolt), "Iron golems soak lightning up");
        helper.assertTrue(golem.hasEffect(MobEffects.DAMAGE_BOOST), "Struck iron golems are overcharged");
        helper.succeed();
    }

    /** Own batch: it builds a sand floor high above the platforms, and feature placement wanders a few blocks. */
    @GameTest(template = PLATFORM, batch = "worldgen_tubes")
    public static void fulguriteTubesGrowOnSand(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ConfiguredFeature<?, ?> tubes = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(Stormcatcher.id("fulgurite_tubes"));
        helper.assertTrue(tubes != null, "The fulgurite tubes feature should be registered");

        BlockPos origin = helper.absolutePos(CENTER).above(SKY_TEST_HEIGHT);
        int radius = 7;
        fillLayer(level, origin.below(), radius, Blocks.SAND.defaultBlockState());
        for (int attempt = 0; attempt < 5; attempt++) {
            tubes.place(level, level.getChunkSource().getGenerator(), level.getRandom(), origin);
        }
        long fulgurite = BlockPos.betweenClosedStream(origin.offset(-radius, 0, -radius), origin.offset(radius, 3, radius))
                .filter(pos -> level.getBlockState(pos).is(ModBlocks.FULGURITE.get()))
                .count();
        for (int y = -1; y <= 3; y++) {
            fillLayer(level, origin.above(y), radius, Blocks.AIR.defaultBlockState());
        }
        helper.assertTrue(fulgurite > 0, "Fulgurite tubes should grow out of the sand");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void thunderboltBannerPatternIsRegistered(GameTestHelper helper) {
        var patterns = helper.getLevel().registryAccess().registryOrThrow(Registries.BANNER_PATTERN);
        helper.assertTrue(patterns.containsKey(Stormcatcher.id("thunderbolt")), "The thunderbolt pattern should be registered");
        helper.assertTrue(patterns.getTag(ModTags.THUNDERBOLT_PATTERN_ITEM).map(tag -> tag.size() == 1).orElse(false),
                "The pattern item tag should hold the thunderbolt");
        Item item = ModItems.THUNDERBOLT_BANNER_PATTERN.get();
        helper.assertTrue(item instanceof BannerPatternItem pattern && pattern.getBannerPattern() == ModTags.THUNDERBOLT_PATTERN_ITEM,
                "The pattern item should unlock the thunderbolt in a loom");
        helper.succeed();
    }

    /** Own batch: it changes the global weather. */
    @GameTest(template = PLATFORM, batch = "storm_fishing")
    public static void stormFishingCatchesStormLoot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.setWeatherParameters(0, 6000, true, true);
        level.setRainLevel(1.0F);
        level.setThunderLevel(1.0F);

        LootTable fishing = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.atCenterOf(CENTER)))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .create(LootContextParamSets.FISHING);
        Set<Item> stormLoot = Set.of(ModItems.FULGURITE_SHARD.get(), ModItems.STATIC_ESSENCE.get(),
                ModItems.CHARGED_COPPER_INGOT.get(), ModItems.BOTTLED_LIGHTNING.get());
        boolean caught = false;
        for (int roll = 0; roll < FISHING_ROLLS && !caught; roll++) {
            caught = fishing.getRandomItems(params).stream().anyMatch(stack -> stormLoot.contains(stack.getItem()));
        }

        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0.0F);
        level.setThunderLevel(0.0F);
        helper.assertTrue(caught, "Fishing in a thunderstorm should sometimes bring up storm loot");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void dryStaticBuildsAndDischarges(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.WHITE_WOOL);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = helper.absoluteVec(Vec3.atBottomCenterOf(CENTER));
        player.setPos(feet.x, feet.y, feet.z);
        player.setSprinting(true);
        player.setOnGround(true);

        sprint(level, player);
        helper.assertFalse(DryStatic.isCharged(player), "Without conductive boots, no static builds up");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        sprint(level, player);
        helper.assertFalse(DryStatic.isCharged(player), "Leather boots don't pick up static");

        ItemStack boots = new ItemStack(Items.IRON_BOOTS);
        boots.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.CONDUCTIVITY), 1);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        sprint(level, player);
        helper.assertTrue(DryStatic.isCharged(player), "Sprinting over wool in Conductivity iron boots builds static");

        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 2));
        float damage = DryStatic.discharge(level, player, zombie, 1.0F);
        helper.assertTrue(damage == 1.0F + DryStatic.SHOCK_BONUS, "The next hit carries the static");
        helper.assertTrue(zombie.hasEffect(ModEffects.STATIC_CHARGE), "The shock leaves Static Charge");
        helper.assertFalse(DryStatic.isCharged(player), "Discharging spends the static");
        helper.succeed();
    }

    private static void sprint(ServerLevel level, Player player) {
        for (int tick = 0; tick < DryStatic.THRESHOLD; tick++) {
            DryStatic.tick(level, player);
        }
    }

    private static void fillLayer(ServerLevel level, BlockPos center, int radius, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius))) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
    }
}
