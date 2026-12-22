package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;

import java.util.List;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.block.ElectrifiedCauldronBlock;
import net.frostytrix.stormcatcher.block.StormTilledSoilBlock;
import net.frostytrix.stormcatcher.block.TeslaCoilBlock;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TeslaCoilBlockEntity;
import net.frostytrix.stormcatcher.entity.ArcWraith;
import net.frostytrix.stormcatcher.entity.Hailstone;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.event.LightningTransformations;
import net.frostytrix.stormcatcher.event.StormBehaviour;
import net.frostytrix.stormcatcher.item.HailstoneItem;
import net.frostytrix.stormcatcher.progression.LichtenbergMarks;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.Hail;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerSpawnPhantomsEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Once-per-bolt lightning rolls, the Stormsteed and spooked horses, grounded phantoms, the Tesla Coil,
 * the Electrified Cauldron, Storm-Tilled Soil, Nimbus, hail, the Arc Wraith and Lichtenberg Marks.
 */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormMachinesGameTests {
    private StormMachinesGameTests() {
    }

    /** A real bolt re-hits for several ticks; only its first contact may roll or pay out. */
    @GameTest(template = PLATFORM)
    public static void lightningRollsOncePerBolt(GameTestHelper helper) {
        Drowned drowned = helper.spawnWithNoFreeWill(EntityType.DROWNED, CENTER);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
        helper.assertTrue(bolt != null, "Could not create a lightning bolt");
        bolt.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(CENTER)));
        // Directed, so a Grounding Rod in a neighbouring test can't steal it.
        bolt.addTag(LightningEvents.DIRECTED_BOLT_TAG);
        helper.assertTrue(LightningEvents.isFirstHit(bolt, drowned), "Before the bolt lands, the drowned has not been hit");
        helper.getLevel().addFreshEntity(bolt);
        helper.runAfterDelay(2, () -> {
            helper.assertFalse(LightningEvents.isFirstHit(bolt, drowned), "After its first hit, the bolt's later hits are repeats");
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM)
    public static void naturalLightningMakesStormsteeds(GameTestHelper helper) {
        Horse horse = helper.spawnWithNoFreeWill(EntityType.HORSE, CENTER);
        double baseSpeed = horse.getAttributeValue(Attributes.MOVEMENT_SPEED);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
        helper.assertTrue(bolt != null, "Could not create a lightning bolt");

        helper.assertTrue(EventHooks.onEntityStruckByLightning(horse, bolt), "Natural lightning spares the horse");
        helper.assertTrue(LightningTransformations.isStormsteed(horse), "The struck horse becomes a Stormsteed");
        helper.assertTrue(horse.getAttributeValue(Attributes.MOVEMENT_SPEED) > baseSpeed,
                "Stormsteeds are faster");

        LightningBolt artificial = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
        helper.assertTrue(artificial != null, "Could not create a lightning bolt");
        artificial.addTag(LightningEvents.ARTIFICIAL_BOLT_TAG);
        helper.assertTrue(EventHooks.onEntityStruckByLightning(horse, artificial), "Stormsteeds are immune to every bolt");
        helper.assertFalse(StormBehaviour.canSpook(horse), "Stormsteeds keep their nerve");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void spookedHorsesThrowTheirRiders(GameTestHelper helper) {
        Horse horse = helper.spawnWithNoFreeWill(EntityType.HORSE, CENTER);
        Zombie rider = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        helper.assertTrue(rider.startRiding(horse, true), "The zombie should mount the horse");
        helper.assertTrue(StormBehaviour.canSpook(horse), "Ordinary horses can be spooked");
        StormBehaviour.spook(horse);
        helper.assertFalse(horse.isVehicle(), "A spooked horse throws its rider");
        helper.succeed();
    }

    /** Own batch: it changes the global weather. */
    @GameTest(template = PLATFORM, batch = "phantoms")
    public static void phantomsStayGroundedInThunder(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        PlayerSpawnPhantomsEvent clearSky = new PlayerSpawnPhantomsEvent(player, 1);
        StormBehaviour.onPlayerSpawnPhantoms(clearSky);
        helper.assertTrue(clearSky.getResult() == PlayerSpawnPhantomsEvent.Result.DEFAULT, "Phantoms fly normally in clear weather");

        level.setWeatherParameters(0, 6000, true, true);
        level.setRainLevel(1.0F);
        level.setThunderLevel(1.0F);
        try {
            PlayerSpawnPhantomsEvent thunder = new PlayerSpawnPhantomsEvent(player, 1);
            StormBehaviour.onPlayerSpawnPhantoms(thunder);
            helper.assertTrue(thunder.getResult() == PlayerSpawnPhantomsEvent.Result.DENY, "Phantoms stay grounded while it thunders");
        } finally {
            level.setWeatherParameters(6000, 0, false, false);
            level.setRainLevel(0.0F);
            level.setThunderLevel(0.0F);
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void teslaCoilZapsMonsters(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos coilPos = new BlockPos(1, 2, 2);
        helper.setBlock(coilPos, ModBlocks.TESLA_COIL.get());
        TeslaCoilBlockEntity coil = helper.getBlockEntity(coilPos);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 2));

        helper.assertTrue(coil.fire(level, false) == 0, "An empty coil can't zap");
        coil.addCharge(1);
        helper.assertTrue(coil.getZaps() == TeslaCoilBlockEntity.ZAPS_PER_CHARGE, "One charge buys four zaps");
        helper.assertBlockProperty(coilPos, TeslaCoilBlock.CHARGED, true);
        helper.assertTrue(coil.fire(level, false) == 1, "The coil zaps the zombie it can see");
        helper.assertTrue(zombie.hasEffect(ModEffects.STATIC_CHARGE), "Zaps leave Static Charge");
        helper.assertTrue(coil.getZaps() == TeslaCoilBlockEntity.ZAPS_PER_CHARGE - 1, "Each zap costs a quarter charge");

        helper.setBlock(coilPos.north(), ModBlocks.STORM_COLLECTOR.get());
        StormCollectorBlockEntity collector = helper.getBlockEntity(coilPos.north());
        collector.setCharge(2);
        helper.setBlock(coilPos.west(), Blocks.REDSTONE_BLOCK);
        BlockPos absolute = helper.absolutePos(coilPos);
        TeslaCoilBlockEntity.serverTick(level, absolute, level.getBlockState(absolute), coil);
        helper.assertBlockProperty(coilPos, TeslaCoilBlock.POWERED, true);
        helper.assertTrue(collector.getCharge() == 1, "The coil tops itself up from a touching collector");
        helper.assertTrue(coil.getZaps() == 2 * TeslaCoilBlockEntity.ZAPS_PER_CHARGE - 1, "Powered by redstone, it stores but doesn't fire");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void electrifiedCauldronChargesDippedItems(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
        BlockPos cauldron = helper.absolutePos(CENTER);
        helper.assertTrue(ElectrifiedCauldronBlock.electrifyAround(level, cauldron.above()) == 1, "The strike electrifies the cauldron");
        helper.assertBlockPresent(ModBlocks.ELECTRIFIED_CAULDRON.get(), CENTER);
        helper.assertBlockProperty(CENTER, ElectrifiedCauldronBlock.LEVEL, 3);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack jar = new ItemStack(ModItems.LEYDEN_JAR.get());
        dip(level, player, cauldron, jar);
        helper.assertTrue(StormCharge.get(jar) == ElectrifiedCauldronBlock.CHARGE_PER_LEVEL, "Dipping a Leyden Jar charges it");
        helper.assertBlockProperty(CENTER, ElectrifiedCauldronBlock.LEVEL, 2);

        dip(level, player, cauldron, new ItemStack(Items.COPPER_INGOT));
        helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).is(ModItems.CHARGED_COPPER_INGOT.get()),
                "A dipped copper ingot comes out charged");
        dip(level, player, cauldron, new ItemStack(Items.COPPER_INGOT));
        helper.assertBlockPresent(Blocks.CAULDRON, CENTER);
        helper.succeed();
    }

    private static void dip(ServerLevel level, Player player, BlockPos pos, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        level.getBlockState(pos).useItemOn(stack, level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    @GameTest(template = PLATFORM)
    public static void stormTilledSoilFeedsCrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos soilPos = new BlockPos(2, 1, 2);
        helper.setBlock(soilPos, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        helper.setBlock(CENTER, Blocks.WHEAT);
        helper.assertTrue(StormTilledSoilBlock.tillAround(level, helper.absolutePos(CENTER)) >= 1, "Strikes till nearby farmland");
        helper.assertBlockPresent(ModBlocks.STORM_TILLED_SOIL.get(), soilPos);
        helper.assertBlockProperty(soilPos, FarmBlock.MOISTURE, 7);

        BlockPos absoluteSoil = helper.absolutePos(soilPos);
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        for (int stage = 1; stage <= wheat.getMaxAge(); stage++) {
            helper.assertTrue(StormTilledSoilBlock.feedCrop(level, absoluteSoil, level.getBlockState(absoluteSoil), level.getRandom()),
                    "The soil should feed the crop");
        }
        helper.assertBlockProperty(CENTER, CropBlock.AGE, wheat.getMaxAge());
        helper.assertBlockProperty(soilPos, StormTilledSoilBlock.NITROGEN, StormTilledSoilBlock.MAX_NITROGEN - wheat.getMaxAge());
        helper.assertTrue(level.getBlockState(helper.absolutePos(CENTER)).canSurvive(level, helper.absolutePos(CENTER)),
                "Crops grow on storm-tilled soil");

        helper.setBlock(CENTER, Blocks.WHEAT);
        StormTilledSoilBlock.feedCrop(level, absoluteSoil, level.getBlockState(absoluteSoil), level.getRandom());
        helper.assertBlockPresent(Blocks.FARMLAND, soilPos);
        helper.succeed();
    }

    /** The Cloud Layer hangs over many bases: collectors below it must still get their rain and lightning. */
    @GameTest(template = PLATFORM)
    public static void rainFallsThroughNimbus(GameTestHelper helper) {
        BlockPos cloud = CENTER.above(2);
        int open = helper.getLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, helper.absolutePos(cloud)).getY();
        helper.setBlock(cloud, ModBlocks.NIMBUS.get());
        helper.assertTrue(helper.getLevel().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, helper.absolutePos(cloud)).getY() == open, "Nimbus is no roof for rain or lightning");
        BlockState nimbus = helper.getBlockState(cloud);
        helper.assertTrue(nimbus.propagatesSkylightDown(helper.getLevel(), helper.absolutePos(cloud)), "...nor for sunlight");
        helper.assertFalse(nimbus.getCollisionShape(helper.getLevel(), helper.absolutePos(cloud)).isEmpty(), "You can still stand on it");
        helper.setBlock(cloud.north(), Blocks.WATER);
        helper.runAfterDelay(30, () -> {
            helper.assertBlockPresent(ModBlocks.NIMBUS.get(), cloud);
            helper.setBlock(cloud.north(), Blocks.AIR);
            helper.succeed();
        });
    }

    @GameTest(template = PLATFORM)
    public static void nimbusCushionsAnyFall(GameTestHelper helper) {
        BlockPos floor = new BlockPos(2, 1, 2);
        helper.setBlock(floor, ModBlocks.NIMBUS.get());
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, CENTER);
        float health = pig.getHealth();
        BlockPos absolute = helper.absolutePos(floor);
        ModBlocks.NIMBUS.get().fallOn(helper.getLevel(), helper.getLevel().getBlockState(absolute), absolute, pig, 40.0F);
        helper.assertTrue(pig.getHealth() == health, "Landing on nimbus never hurts");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void hailStingsUnlessHelmeted(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Pig bare = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 2, 1));
        Pig helmeted = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 3));
        helmeted.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        Hailstone hail = Hailstone.fall(level, bare.getX(), bare.getY() + 3.0, bare.getZ(), level.getRandom());
        helper.assertTrue(hail.isStormHail(), "Hail from the sky has no owner");

        helper.assertTrue(hail.pelt(bare), "Hail stings an unprotected head");
        helper.assertTrue(bare.getHealth() == bare.getMaxHealth() - Hailstone.DAMAGE, "Hail deals half a heart");
        helper.assertFalse(hail.pelt(helmeted), "A helmet keeps hail off");
        helper.assertTrue(helmeted.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() == 1, "The helmet takes the blow");

        helper.assertFalse(Hail.drop(level, bare.getBlockX(), bare.getBlockZ(), bare.getBlockY(), level.getRandom()),
                "No hail where it isn't raining");
        ItemEntity melting = new ItemEntity(level, bare.getX(), bare.getY(), bare.getZ(), new ItemStack(ModItems.HAILSTONE.get()));
        helper.assertTrue(melting.lifespan == HailstoneItem.MELT_TICKS, "Dropped hailstones melt quickly");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void arcWraithLashesForkToNeighbours(GameTestHelper helper) {
        ArcWraith wraith = helper.spawnWithNoFreeWill(ModEntities.ARC_WRAITH.get(), new BlockPos(2, 3, 2));
        Pig first = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 2, 1));
        Pig second = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 1));
        Pig third = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 3));
        helper.assertTrue(wraith.lash(helper.getLevel(), first) == 1 + ArcWraith.CHAIN_JUMPS, "The arc forks to two more creatures");
        for (Pig pig : List.of(first, second, third)) {
            helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "Every pig in the chain is hurt");
        }
        helper.assertFalse(ArcWraith.canChainTo(wraith), "Arcs never fork into storm spirits");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void lichtenbergMarksGrowAndUnlock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STORMCALLER_HAMMER.get()));
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        helper.assertTrue(bolt != null, "Could not create a lightning bolt");

        helper.assertTrue(EventHooks.onEntityStruckByLightning(player, bolt), "The hammer protects its wielder");
        helper.assertTrue(LichtenbergMarks.count(player) == 1, "Surviving a protected natural strike leaves a mark");
        helper.assertFalse(LichtenbergMarks.onProtectedStrike(level, player), "Marks need time between strikes");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        LichtenbergMarks.set(player, LichtenbergMarks.LIGHTNING_PROOF);
        helper.assertTrue(EventHooks.onEntityStruckByLightning(player, bolt), "Three marks make lightning harmless");

        LichtenbergMarks.set(player, LichtenbergMarks.STATIC_AURA);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        player.hurt(level.damageSources().mobAttack(zombie), 1.0F);
        helper.assertTrue(zombie.hasEffect(ModEffects.STATIC_CHARGE), "Static Aura charges melee attackers");

        LichtenbergMarks.set(player, LichtenbergMarks.ARCING_FISTS);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 2, 1));
        pig.hurt(level.damageSources().playerAttack(player), 1.0F);
        helper.assertTrue(pig.getHealth() <= pig.getMaxHealth() - 1.0F - LichtenbergMarks.FIST_BONUS + 0.01F,
                "Arcing Fists add to bare-handed blows");
        helper.succeed();
    }
}
