package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.BoltBeaconBlock;
import net.frostytrix.stormcatcher.block.ElectrifiedTrapdoorBlock;
import net.frostytrix.stormcatcher.block.SparkGapBlock;
import net.frostytrix.stormcatcher.block.TreadmillBlock;
import net.frostytrix.stormcatcher.block.entity.ArcFurnaceBlockEntity;
import net.frostytrix.stormcatcher.block.entity.BoltBeaconBlockEntity;
import net.frostytrix.stormcatcher.block.entity.CapacitorBankBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TreadmillBlockEntity;
import net.frostytrix.stormcatcher.entity.ThrownStormHammer;
import net.frostytrix.stormcatcher.event.LightningTransformations;
import net.frostytrix.stormcatcher.item.StormTomeItem;
import net.frostytrix.stormcatcher.item.StormcallerHammerItem;
import net.frostytrix.stormcatcher.item.StrikeCompassItem;
import net.frostytrix.stormcatcher.network.StormTierPayload;
import net.frostytrix.stormcatcher.recipe.GalvanizingRecipe;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.frostytrix.stormcatcher.weather.StrikeRisk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Storm Tome, galvanizing, the Electrified Trapdoor, Channeling drowned, strike risk, Recall throws, Bolt Beacons,
 * the tuned Strike Compass, the Treadmill and the Spark Gap.
 */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormNetworkGameTests {
    private StormNetworkGameTests() {
    }

    @GameTest(template = PLATFORM)
    public static void stormTomeReadsIntoAStormEnchantment(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Optional<ItemStack> book = StormTomeItem.read(level, level.getRandom());
        helper.assertTrue(book.isPresent() && book.get().is(Items.ENCHANTED_BOOK), "A Storm Tome reads into an enchanted book");
        ItemEnchantments stored = book.get().getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        helper.assertTrue(stored.keySet().stream().allMatch(enchantment -> enchantment.is(ModTags.STORM_TOME_ENCHANTMENTS)) && stored.size() == 1,
                "...holding one storm enchantment");
        helper.assertTrue(level.getRecipeManager().byKey(Stormcatcher.id("transmutation/storm_tome")).isPresent(),
                "Natural lightning turns a Static Tome into a Storm Tome");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void galvanizedGearStopsDrawingLightning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(ArcFurnaceBlockEntity.findSmelt(level, new ItemStack(Items.IRON_INGOT))
                .map(smelt -> smelt.result().is(ModItems.GALVANIZED_IRON_INGOT.get())).orElse(false), "The Arc Furnace galvanizes iron");
        GalvanizingRecipe recipe = new GalvanizingRecipe(CraftingBookCategory.EQUIPMENT);
        CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(Items.IRON_CHESTPLATE), new ItemStack(ModItems.GALVANIZED_IRON_INGOT.get())));
        helper.assertTrue(recipe.matches(input, level), "Iron gear and a galvanized ingot make a galvanizing recipe");
        ItemStack galvanized = recipe.assemble(input, level.registryAccess());
        helper.assertTrue(galvanized.is(Items.IRON_CHESTPLATE) && galvanized.has(ModDataComponents.GALVANIZED.get()), "...out comes the coated chestplate");
        helper.assertFalse(recipe.matches(CraftingInput.of(2, 1, List.of(galvanized, new ItemStack(ModItems.GALVANIZED_IRON_INGOT.get()))), level),
                "...which can't be galvanized twice");

        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        helper.assertTrue(ConductiveStrikes.conductivity(zombie) == 1, "Bare iron draws lightning");
        zombie.setItemSlot(EquipmentSlot.CHEST, galvanized);
        helper.assertTrue(ConductiveStrikes.conductivity(zombie) == 0, "Galvanized iron doesn't");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void electrifiedTrapdoorShocksMonsters(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, ModBlocks.ELECTRIFIED_COPPER_TRAPDOOR.get());
        helper.setBlock(CENTER.north(), Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(CENTER, TrapDoorBlock.POWERED, true);
        helper.assertBlockProperty(CENTER, TrapDoorBlock.OPEN, false);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER.above());
        helper.assertTrue(ElectrifiedTrapdoorBlock.zap(level, helper.absolutePos(CENTER)) == 1, "The electrified trapdoor shocks the zombie on it");
        helper.assertTrue(zombie.hasEffect(ModEffects.STATIC_CHARGE), "...charging it");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void struckDrownedCarryChanneling(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack trident = LightningTransformations.channelingTrident(level);
        int channeling = trident.getTagEnchantments().getLevel(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.CHANNELING));
        helper.assertTrue(trident.is(Items.TRIDENT) && channeling == 1, "A struck drowned's trident has Channeling");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void strikeRiskReadsTheOdds(GameTestHelper helper) {
        helper.assertTrue(StrikeRisk.fromChance(0.0) == StrikeRisk.NONE, "No chance, no risk");
        helper.assertTrue(StrikeRisk.fromChance(1.0 / (20.0 * 1000.0)) == StrikeRisk.LOW, "A strike every 17 minutes is low");
        helper.assertTrue(StrikeRisk.fromChance(1.0 / (20.0 * 300.0)) == StrikeRisk.MODERATE, "Every 5 minutes is moderate");
        helper.assertTrue(StrikeRisk.fromChance(1.0 / (20.0 * 60.0)) == StrikeRisk.HIGH, "Every minute is high");
        helper.assertTrue(StrikeRisk.fromChance(1.0 / (20.0 * 10.0)) == StrikeRisk.EXTREME, "Every 10 seconds is extreme");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(StrikeRisk.of(player, StormTier.TEMPEST) == StrikeRisk.NONE, "Without a storm overhead there's no risk");
        StormFront.receive(new StormTierPayload(StormTier.SUPERCELL.ordinal()));
        helper.assertTrue(StormFront.clientTier() == StormTier.SUPERCELL, "Clients learn the storm's tier");
        StormFront.receive(new StormTierPayload(StormTier.NONE.ordinal()));
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void recallThrowsTheHammer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack hammer = new ItemStack(ModItems.STORMCALLER_HAMMER.get());
        hammer.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.RECALL), 1);
        StormCharge.set(hammer, 3);
        helper.assertTrue(StormcallerHammerItem.hasRecall(hammer), "The hammer carries Recall");
        Player thrower = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 hand = helper.absoluteVec(new Vec3(0.5, 3.5, 0.5));
        thrower.setPos(hand.x, hand.y - 1.5, hand.z);
        ThrownStormHammer thrown = new ThrownStormHammer(level, thrower, hammer);
        Vec3 start = helper.absoluteVec(new Vec3(2.5, 3.5, 2.5));
        thrown.setPos(start.x, start.y, start.z);
        thrown.setDeltaMovement(0.0, -1.0, 0.0);
        level.addFreshEntity(thrown);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(thrown.hasStruck(), "The thrown hammer strikes the ground"))
                .thenExecute(() -> {
                    helper.assertTrue(StormCharge.get(thrown.getWeapon()) == 2, "...spending a charge on a bolt");
                    List<LightningBolt> bolts = level.getEntitiesOfClass(LightningBolt.class, new AABB(helper.absolutePos(CENTER)).inflate(4.0));
                    helper.assertFalse(bolts.isEmpty(), "...which falls where it landed");
                    bolts.forEach(LightningBolt::discard);
                })
                .thenWaitUntil(() -> helper.assertTrue(thrown.isNoPhysics(), "Then it flies back to its thrower"))
                .thenExecute(thrown::discard)
                .thenSucceed();
    }

    @GameTest(template = PLATFORM)
    public static void boltBeaconsCarryRiders(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos first = new BlockPos(0, 2, 0);
        BlockPos second = new BlockPos(4, 2, 4);
        helper.setBlock(first, ModBlocks.BOLT_BEACON.get());
        helper.setBlock(second, ModBlocks.BOLT_BEACON.get());
        ItemStack fork = new ItemStack(ModItems.TUNING_FORK.get());
        helper.assertTrue("tuned".equals(BoltBeaconBlock.tune(level, helper.absolutePos(first), fork)), "The fork remembers the first beacon");
        helper.assertTrue("linked".equals(BoltBeaconBlock.tune(level, helper.absolutePos(second), fork)), "...and links it to the second");
        BoltBeaconBlockEntity origin = helper.getBlockEntity(first);
        helper.assertTrue(origin.getLink().map(link -> link.pos().equals(helper.absolutePos(second))).orElse(false), "The link is stored");

        Player rider = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 pad = helper.absoluteVec(new Vec3(0.5, 2.5, 0.5));
        rider.setPos(pad.x, pad.y, pad.z);
        helper.assertTrue(BoltBeaconBlock.travel(level, helper.absolutePos(first), rider) == BoltBeaconBlock.Travel.NO_CHARGE,
                "With no charge and no storm, the trip can't be paid");
        origin.setCharge(BoltBeaconBlock.cost(level, helper.absolutePos(first)));
        helper.assertTrue(BoltBeaconBlock.travel(level, helper.absolutePos(first), rider) == BoltBeaconBlock.Travel.SENT, "Paid, the rider goes");
        helper.assertTrue(rider.blockPosition().closerThan(helper.absolutePos(second), 1.5), "...to the other beacon");
        helper.assertTrue(origin.getCharge() == 0, "...for one charge");
        helper.assertFalse(origin.canSupply(), "Machines can't drain a beacon");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void tunedCompassFindsFulgurite(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(4, 2, 4), ModBlocks.FULGURITE.get());
        Optional<BlockPos> found = StrikeCompassItem.nearestFulgurite(level, helper.absolutePos(new BlockPos(0, 2, 0)));
        helper.assertTrue(found.isPresent() && found.get().equals(helper.absolutePos(new BlockPos(4, 2, 4))), "A tuned compass finds the fulgurite");
        ItemStack tuned = level.getRecipeManager().byKey(Stormcatcher.id("tuned_strike_compass"))
                .map(recipe -> recipe.value().getResultItem(level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(StrikeCompassItem.isTuned(tuned), "A fulgurite shard tunes the Strike Compass");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void treadmillTurnsStepsIntoCharge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, ModBlocks.TREADMILL.get());
        Pig pig = helper.spawn(EntityType.PIG, CENTER);
        List<LivingEntity> riders = TreadmillBlockEntity.riders(level, helper.absolutePos(CENTER));
        helper.assertTrue(riders.contains(pig) && TreadmillBlockEntity.workOf(riders, Direction.NORTH) == 1, "A pig on the belt walks it");
        pig.discard();
        // The treadmill faces north, so a walker faces north (yaw 180).
        Player walker = helper.makeMockPlayer(GameType.SURVIVAL);
        walker.setYRot(180.0F);
        helper.assertTrue(TreadmillBlockEntity.workOf(List.of(walker), Direction.NORTH) == 1, "A player walking it forward counts");
        walker.setSprinting(true);
        helper.assertTrue(TreadmillBlockEntity.workOf(List.of(walker), Direction.NORTH) == 2, "...double while sprinting");
        walker.setYRot(0.0F);
        helper.assertTrue(TreadmillBlockEntity.workOf(List.of(walker), Direction.NORTH) == 0, "Facing the back doesn't count");
        walker.setYRot(180.0F);
        walker.setShiftKeyDown(true);
        helper.assertTrue(TreadmillBlockEntity.workOf(List.of(walker), Direction.NORTH) == 0, "Neither does sneaking");

        TreadmillBlockEntity treadmill = helper.getBlockEntity(CENTER);
        int perCharge = StormcatcherConfig.TREADMILL_SECONDS_PER_CHARGE.get();
        helper.assertFalse(treadmill.addWork(perCharge / 2), "Half the walking makes no charge yet");
        helper.assertTrue(treadmill.progressPercent() == 50, "...and the readout says half way");
        helper.assertTrue(treadmill.addWork(perCharge - perCharge / 2) && treadmill.getCharge() == 1, "Enough walking makes a charge");

        // A pig standing on the belt is carried off its back (south).
        Pig rider = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(2.5, 2.4, 2.5));
        double startZ = rider.getZ();
        helper.succeedWhen(() -> helper.assertTrue(rider.getZ() > startZ + 0.6, "The belt carries a standing pig off its back"));
    }

    @GameTest(template = PLATFORM, timeoutTicks = 300)
    public static void treadmillMatchesAWalkersPace(GameTestHelper helper) {
        // Facing north, the belt runs from its front at z = 2 to its back at z = 3.
        helper.setBlock(CENTER, ModBlocks.TREADMILL.get());
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(2.5, 2.0, 4.3));
        Vec3 ahead = helper.absoluteVec(new Vec3(2.5, 2.0, 0.2));
        AtomicBoolean walking = new AtomicBoolean(true);
        helper.onEachTick(() -> {
            if (walking.get()) {
                pig.getMoveControl().setWantedPosition(ahead.x, ahead.y, ahead.z, 1.0);
            }
        });
        helper.startSequence()
                .thenIdle(100)
                .thenExecute(() -> {
                    Vec3 at = helper.relativeVec(pig.position());
                    helper.assertTrue(Math.abs(at.z - 2.5) < 0.25 && Math.abs(at.y - TreadmillBlock.HEIGHT / 16.0 - 2.0) < 0.01,
                            "A pig walking north climbs on from the back and is held mid-belt at its own pace (it is at " + at + ")");
                    walking.set(false);
                })
                .thenWaitUntil(() -> helper.assertTrue(helper.relativeVec(pig.position()).z > 3.0 + pig.getBbWidth() / 2.0,
                        "Once it stops walking, the belt carries it off the back"))
                .thenSucceed();
    }

    @GameTest(template = PLATFORM)
    public static void sparkGapDumpsChargeIntoMonsters(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, ModBlocks.SPARK_GAP.get());
        helper.setBlock(CENTER.north(), ModBlocks.CAPACITOR_BANK.get());
        CapacitorBankBlockEntity bank = helper.getBlockEntity(CENTER.north());
        bank.setCharge(5);
        BlockPos gap = helper.absolutePos(CENTER);
        helper.assertTrue(SparkGapBlock.discharge(level, gap) == 0 && bank.getCharge() == 5, "With no monster near, it only sparks");
        Zombie first = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 2));
        Zombie second = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 2));
        helper.assertTrue(SparkGapBlock.discharge(level, gap) == 2, "One arc per monster");
        helper.assertTrue(bank.getCharge() == 3, "...one charge each, drawn from the bank");
        helper.assertTrue(first.hasEffect(ModEffects.STATIC_CHARGE) && second.hasEffect(ModEffects.STATIC_CHARGE), "...charging them");
        helper.succeed();
    }
}
