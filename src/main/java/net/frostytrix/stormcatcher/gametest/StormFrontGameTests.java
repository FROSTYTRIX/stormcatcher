package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.strike;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.entity.BallLightning;
import net.frostytrix.stormcatcher.entity.Spark;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Phase 1.2 "The Gathering Storm": storm fronts, pressure, conductive targeting, new spirits, geodes and crops. */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormFrontGameTests {
    private static final int GEODE_TEST_HEIGHT = 40;
    /** Covers the geode's maximum random offset (16) plus its outer radius. */
    private static final int GEODE_SCAN = 24;
    /** Solid rock around every point the geode samples (outer wall distance plus point offset, at most 8). */
    private static final int GEODE_HOST_RADIUS = 10;
    private StormFrontGameTests() {
    }

    @GameTest(template = PLATFORM)
    public static void stormTiersScaleOddsAndPersist(GameTestHelper helper) {
        helper.assertTrue(StormTier.SQUALL.scaledChance(600) == 1200, "A squall halves storm odds");
        helper.assertTrue(StormTier.SUPERCELL.scaledChance(600) == 300, "A supercell doubles storm odds");
        helper.assertTrue(StormTier.TEMPEST.scaledChance(600) == 200, "A tempest triples storm odds");

        StormFront front = StormFront.get(helper.getLevel().getServer());
        front.setTier(StormTier.TEMPEST);
        helper.assertTrue(StormFront.tier(helper.getLevel()) == StormTier.TEMPEST, "The storm front should report the tier it was given");
        front.setTier(StormTier.NONE);
        helper.succeed();
    }

    /** Own batch: it changes the global weather. */
    @GameTest(template = PLATFORM, batch = "pressure")
    public static void barometerComparatorReadsPressure(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, ModBlocks.STORM_BAROMETER.get());
        BlockPos absolute = helper.absolutePos(CENTER);

        level.setWeatherParameters(0, 6000, true, true);
        StormFront.get(level.getServer()).setTier(StormTier.SUPERCELL);
        int stormPressure = helper.getBlockState(CENTER).getAnalogOutputSignal(level, absolute);

        level.setWeatherParameters(6000, 0, false, false);
        StormFront.get(level.getServer()).setTier(StormTier.NONE);
        int fairPressure = helper.getBlockState(CENTER).getAnalogOutputSignal(level, absolute);

        helper.assertTrue(stormPressure == StormTier.SUPERCELL.pressure(), "A supercell should read pressure 2, got " + stormPressure);
        helper.assertTrue(fairPressure == 15, "Settled fair weather should read pressure 15, got " + fairPressure);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void conductiveGearDrawsLightningUnlessGrounded(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(ConductiveStrikes.strikeChance(player, StormTier.THUNDERSTORM) == 0.0, "No metal, no attraction");

        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
        ItemStack boots = new ItemStack(Items.IRON_BOOTS);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        helper.assertTrue(ConductiveStrikes.conductivity(player) == 4, "Full iron armor is four conductive pieces");
        double ironChance = ConductiveStrikes.strikeChance(player, StormTier.THUNDERSTORM);
        helper.assertTrue(ironChance > 0.0, "Iron armor should attract lightning");
        helper.assertTrue(ConductiveStrikes.strikeChance(player, StormTier.TEMPEST) > ironChance, "Worse storms strike more often");

        boots.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.GROUNDED), 1);
        helper.assertTrue(ConductiveStrikes.strikeChance(player, StormTier.TEMPEST) == 0.0, "Grounded boots make the wearer safe");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void sparkZapAddsStaticCharge(GameTestHelper helper) {
        Spark spark = helper.spawnWithNoFreeWill(ModEntities.SPARK.get(), new BlockPos(2, 3, 2));
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        helper.assertTrue(spark.doHurtTarget(zombie), "The spark's touch should land");
        MobEffectInstance effect = zombie.getEffect(ModEffects.STATIC_CHARGE);
        helper.assertTrue(effect != null && effect.getAmplifier() == 0, "A zap adds one stack of Static Charge");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void ballLightningDetonatesOnTouch(GameTestHelper helper) {
        BallLightning ball = helper.spawnWithNoFreeWill(ModEntities.BALL_LIGHTNING.get(), new BlockPos(2, 3, 2));
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        float healthBefore = zombie.getHealth();
        ball.doHurtTarget(zombie);
        helper.assertTrue(ball.isRemoved(), "Ball lightning is spent once it detonates");
        helper.assertTrue(zombie.getHealth() < healthBefore, "The burst should hurt what it touches");
        helper.assertTrue(zombie.hasEffect(ModEffects.STATIC_CHARGE), "The burst leaves Static Charge behind");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void ballLightningBurstsWhenHitInMelee(GameTestHelper helper) {
        BallLightning ball = helper.spawnWithNoFreeWill(ModEntities.BALL_LIGHTNING.get(), new BlockPos(2, 3, 2));
        Zombie bystander = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        float healthBefore = bystander.getHealth();
        ball.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F);
        helper.assertTrue(ball.isRemoved(), "A melee hit should set ball lightning off");
        helper.assertTrue(bystander.getHealth() < healthBefore, "The burst should reach anything close by");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void lightningGrowsFulguriteGeode(GameTestHelper helper) {
        BlockPos budding = new BlockPos(2, 3, 2);
        helper.setBlock(budding, ModBlocks.BUDDING_FULGURITE.get());
        helper.startSequence()
                // Points of interest are indexed a tick after the block is placed.
                .thenIdle(2)
                .thenExecute(() -> strike(helper, new BlockPos(0, 2, 0), LightningEvents.ARTIFICIAL_BOLT_TAG))
                .thenExecute(() -> {
                    boolean grew = false;
                    for (Direction direction : Direction.values()) {
                        var neighbour = helper.getBlockState(budding.relative(direction));
                        grew |= neighbour.is(ModBlocks.FULGURITE_BUD.get()) || neighbour.is(ModBlocks.FULGURITE_CLUSTER.get());
                    }
                    helper.assertTrue(grew, "A strike should grow crystals on budding fulgurite");
                })
                .thenSucceed();
    }

    /**
     * Places the real worldgen feature inside a block of stone high above the platforms (geodes refuse to generate in
     * open air, which they count as invalid), checks it builds its polished fulgurite shell, then clears the area again. Own batch: a geode
     * is large and its random offset reaches well beyond the test area.
     */
    @GameTest(template = PLATFORM, batch = "worldgen")
    public static void fulguriteGeodeFeatureGenerates(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ConfiguredFeature<?, ?> geode = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(Stormcatcher.id("fulgurite_geode"));
        helper.assertTrue(geode != null, "The fulgurite geode feature should be registered");
        helper.assertTrue(level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).containsKey(Stormcatcher.id("fulgurite_geode")),
                "The fulgurite geode placement should be registered");

        BlockPos origin = helper.absolutePos(CENTER).above(GEODE_TEST_HEIGHT);
        fill(level, origin, GEODE_HOST_RADIUS, Blocks.STONE.defaultBlockState());
        boolean placed = geode.place(level, level.getChunkSource().getGenerator(), level.getRandom(), origin);
        long fulgurite = BlockPos.betweenClosedStream(origin.offset(-GEODE_SCAN, -GEODE_SCAN, -GEODE_SCAN), origin.offset(GEODE_SCAN, GEODE_SCAN, GEODE_SCAN))
                .filter(pos -> level.getBlockState(pos).is(ModBlocks.POLISHED_FULGURITE.get()))
                .count();
        fill(level, origin, GEODE_SCAN, Blocks.AIR.defaultBlockState());

        helper.assertTrue(placed, "The geode should generate inside solid stone");
        helper.assertTrue(fulgurite > 0, "The geode's inner layer should be polished fulgurite");
        helper.succeed();
    }

    private static void fill(ServerLevel level, BlockPos center, int radius, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
    }

    @GameTest(template = PLATFORM)
    public static void lightningFertilizesCrops(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 2, 1, 3, 2, 3)) {
            helper.setBlock(pos, Blocks.FARMLAND);
            helper.setBlock(pos.above(), Blocks.WHEAT);
        }
        strike(helper, new BlockPos(2, 4, 2), LightningEvents.ARTIFICIAL_BOLT_TAG);

        boolean grew = false;
        for (BlockPos pos : BlockPos.betweenClosed(1, 3, 1, 3, 3, 3)) {
            grew |= helper.getBlockState(pos).getValue(CropBlock.AGE) > 0;
        }
        helper.assertTrue(grew, "A strike should fertilize the wheat around it");
        helper.succeed();
    }
}
