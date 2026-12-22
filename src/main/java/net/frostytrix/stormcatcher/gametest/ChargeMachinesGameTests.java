package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;

import java.util.List;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.ArcLampBlock;
import net.frostytrix.stormcatcher.block.CapacitorBankBlock;
import net.frostytrix.stormcatcher.block.entity.CapacitorBankBlockEntity;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.block.entity.VanDeGraaffBlockEntity;
import net.frostytrix.stormcatcher.entity.BallLightning;
import net.frostytrix.stormcatcher.entity.Thunderhead;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.item.ElectromagnetItem;
import net.frostytrix.stormcatcher.item.GalvanicPickaxeItem;
import net.frostytrix.stormcatcher.progression.StormAdvancements;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModPotions;
import net.frostytrix.stormcatcher.registry.ModStats;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.frostytrix.stormcatcher.weather.Foreshadowing;
import net.frostytrix.stormcatcher.weather.RiptideDash;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Capacitor Banks, the Van de Graaff Generator, the Electromagnet, the Galvanic Pickaxe, the Thunderhead, Ball Lightning
 * in a Jar, the Potion of Conductivity, storm foreshadowing, the riptide bolt-dash and the storm advancements.
 */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChargeMachinesGameTests {
    private ChargeMachinesGameTests() {
    }

    @GameTest(template = PLATFORM)
    public static void capacitorBanksStoreAndSupply(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos bottom = new BlockPos(2, 2, 2);
        BlockPos top = bottom.above();
        helper.setBlock(bottom, ModBlocks.CAPACITOR_BANK.get());
        helper.setBlock(top, ModBlocks.CAPACITOR_BANK.get());
        helper.setBlock(top.east(), ModBlocks.STORM_COLLECTOR.get());
        StormCollectorBlockEntity collector = helper.getBlockEntity(top.east());
        collector.setCharge(10);
        CapacitorBankBlockEntity lower = helper.getBlockEntity(bottom);
        CapacitorBankBlockEntity upper = helper.getBlockEntity(top);

        upper.transfer(level);
        helper.assertTrue(collector.getCharge() == 10 - CapacitorBankBlockEntity.INTAKE, "The bank draws from the collector it touches");
        helper.assertTrue(upper.getCharge() == 0 && lower.getCharge() == CapacitorBankBlockEntity.INTAKE,
                "Charge settles into the bank below, so towers fill from the bottom");
        helper.assertBlockProperty(bottom, CapacitorBankBlock.LEVEL, 1);

        helper.setBlock(bottom.west(), ModBlocks.ARC_LAMP.get());
        BlockPos lamp = helper.absolutePos(bottom.west());
        level.getBlockState(lamp).tick(level, lamp, level.getRandom());
        helper.assertBlockProperty(bottom.west(), ArcLampBlock.CHARGE, CapacitorBankBlockEntity.INTAKE);
        helper.assertTrue(lower.getCharge() == 0, "Arc Lamps draw from Capacitor Banks");

        lower.setCharge(5);
        helper.setBlock(bottom.south(), Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(bottom, CapacitorBankBlock.POWERED, true);
        level.getBlockState(lamp).tick(level, lamp, level.getRandom());
        helper.assertTrue(lower.getCharge() == 5, "A redstone-locked bank supplies nothing");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void vanDeGraaffCranksUpCharge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, ModBlocks.VAN_DE_GRAAFF_GENERATOR.get());
        VanDeGraaffBlockEntity generator = helper.getBlockEntity(CENTER);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        float exhaustion = player.getFoodData().getExhaustionLevel();

        int cranks = StormcatcherConfig.GENERATOR_CRANKS_PER_CHARGE.get();
        long now = 1000L;
        helper.assertTrue(generator.crank(level, player, now) == VanDeGraaffBlockEntity.CrankResult.TURNED, "The first turn turns the belt");
        helper.assertTrue(generator.crank(level, player, now + 1) == VanDeGraaffBlockEntity.CrankResult.TOO_SOON, "Cranking is rate-limited");
        VanDeGraaffBlockEntity.CrankResult last = null;
        for (int turn = 1; turn < cranks; turn++) {
            last = generator.crank(level, player, now + (long) turn * VanDeGraaffBlockEntity.CRANK_INTERVAL);
        }
        helper.assertTrue(last == VanDeGraaffBlockEntity.CrankResult.CHARGED && generator.getCharge() == 1,
                "Every " + cranks + " turns make one charge");
        helper.assertTrue(player.getFoodData().getExhaustionLevel() > exhaustion || player.getFoodData().getFoodLevel() < 20,
                "Cranking makes you hungry");

        player.getFoodData().setFoodLevel(0);
        helper.assertTrue(generator.crank(level, player, now + 10_000L) == VanDeGraaffBlockEntity.CrankResult.EXHAUSTED,
                "A starving player can't turn the crank");
        helper.succeed();
    }

    /** Own batch: the magnet would also pull items dropped by neighbouring tests. */
    @GameTest(template = PLATFORM, batch = "electromagnet")
    public static void electromagnetPullsLooseItems(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(1, 2, 1)));
        player.setPos(feet.x, feet.y, feet.z);
        ItemStack magnet = new ItemStack(ModItems.ELECTROMAGNET.get());

        player.setItemInHand(InteractionHand.MAIN_HAND, magnet);
        helper.assertFalse(magnet.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "An empty electromagnet won't switch on");
        StormCharge.set(magnet, 4);
        magnet.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(ElectromagnetItem.isActive(magnet), "Using a charged electromagnet switches it on");

        Vec3 far = helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(4, 2, 4)));
        ItemEntity loose = new ItemEntity(level, far.x, far.y, far.z, new ItemStack(Items.IRON_INGOT));
        ItemEntity thrown = new ItemEntity(level, far.x, far.y, far.z, new ItemStack(Items.GOLD_INGOT));
        thrown.setThrower(player);
        level.addFreshEntity(loose);
        level.addFreshEntity(thrown);
        helper.assertTrue(ElectromagnetItem.pull(level, player) == 1, "One item to pull: the player's own throw stays put");
        helper.assertTrue(loose.position().distanceTo(feet) < 0.5, "Loose items land at the holder's feet");
        helper.assertTrue(thrown.position().distanceTo(far) < 0.5, "Items the holder threw away are left alone");
        loose.discard();
        thrown.discard();
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void galvanicPickaxeFollowsTheVein(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.IRON_ORE);
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.IRON_ORE);
        helper.setBlock(new BlockPos(3, 3, 2), Blocks.IRON_ORE);
        helper.setBlock(new BlockPos(4, 2, 4), Blocks.IRON_ORE);
        helper.setBlock(new BlockPos(1, 3, 1), Blocks.COAL_ORE);

        List<BlockPos> vein = GalvanicPickaxeItem.findVein(level, origin, Blocks.IRON_ORE, GalvanicPickaxeItem.MAX_VEIN);
        helper.assertTrue(vein.size() == 2, "The vein holds the two touching iron ores (diagonals count), not the distant one or the coal");
        helper.assertFalse(vein.contains(origin), "The mined block isn't part of its own vein");
        helper.assertTrue(GalvanicPickaxeItem.findVein(level, origin, Blocks.IRON_ORE, 1).size() == 1, "Veins are capped");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack pickaxe = new ItemStack(ModItems.GALVANIC_PICKAXE.get());
        helper.assertFalse(GalvanicPickaxeItem.canVeinMine(pickaxe, Blocks.IRON_ORE.defaultBlockState(), player), "No charge, no vein mining");
        StormCharge.set(pickaxe, 1);
        helper.assertTrue(GalvanicPickaxeItem.canVeinMine(pickaxe, Blocks.IRON_ORE.defaultBlockState(), player), "Charged, ores split");
        helper.assertFalse(GalvanicPickaxeItem.canVeinMine(pickaxe, Blocks.STONE.defaultBlockState(), player), "Only ores split");
        player.setShiftKeyDown(true);
        helper.assertFalse(GalvanicPickaxeItem.canVeinMine(pickaxe, Blocks.IRON_ORE.defaultBlockState(), player), "Sneaking mines one block");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void thunderheadTelegraphsItsStrikes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Thunderhead cloud = helper.spawnWithNoFreeWill(ModEntities.THUNDERHEAD.get(), new BlockPos(2, 4, 2));
        Vec3 spot = helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(1, 2, 1)));
        cloud.beginStrike(spot);
        LightningBolt bolt = null;
        for (int tick = 0; tick < Thunderhead.CHARGE_TICKS && bolt == null; tick++) {
            helper.assertTrue(cloud.getStrikeSpot() != null, "The marked spot stays marked while the cloud charges");
            bolt = cloud.updateStrike(level);
        }
        helper.assertTrue(bolt != null && bolt.position().distanceTo(spot) < 0.01, "Lightning falls on the marked spot");
        helper.assertTrue(bolt.getTags().contains(LightningEvents.ARTIFICIAL_BOLT_TAG), "A Thunderhead's bolt pays out no charge");
        float health = cloud.getHealth();
        cloud.setHealth(health - 5.0F);
        cloud.thunderHit(level, bolt);
        helper.assertTrue(cloud.getHealth() == health - 5.0F, "Its own bolts don't heal it");
        bolt.discard();
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void ballLightningJarCatchesAndReleases(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BallLightning wild = helper.spawnWithNoFreeWill(ModEntities.BALL_LIGHTNING.get(), new BlockPos(2, 3, 2));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        wild.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).is(ModItems.BALL_LIGHTNING_JAR.get()), "A glass bottle catches the orb");
        helper.assertTrue(wild.isRemoved(), "The caught orb leaves the world");

        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 3));
        BallLightning tame = BallLightning.release(level, player, helper.absoluteVec(new Vec3(2.0, 2.5, 2.0)), Vec3.ZERO);
        helper.assertTrue(tame != null && tame.isReleased() && player.getUUID().equals(tame.getOwnerId()), "Uncorked, the orb is tame");
        tame.detonate();
        helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "A tame orb's burst hurts monsters");
        helper.assertTrue(pig.getHealth() == pig.getMaxHealth(), "...and spares everything else");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void conductivityPotionDrawsLightning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack awkward = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
        ItemStack brewed = level.potionBrewing().mix(new ItemStack(ModItems.CHARGED_COPPER_INGOT.get()), awkward);
        helper.assertTrue(brewed.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
                .is(ModPotions.CONDUCTIVITY), "Awkward Potion + Charged Copper Ingot brews Conductivity");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(ConductiveStrikes.conductivity(player) == 0, "No metal, no conductivity");
        player.addEffect(new MobEffectInstance(ModEffects.CONDUCTIVE, 200, 0));
        helper.assertTrue(ConductiveStrikes.conductivity(player) == 2, "Conductive I counts as two pieces of metal gear");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void foreshadowingReadsTheWeatherTimers(GameTestHelper helper) {
        helper.assertTrue(Foreshadowing.ticksUntilStorm(true, true, 500, 500, 0) == 0, "A storm already raging");
        helper.assertTrue(Foreshadowing.ticksUntilStorm(true, false, 6000, 1200, 0) == 1200, "Raining: the storm starts with the thunder");
        helper.assertTrue(Foreshadowing.ticksUntilStorm(true, false, 600, 1200, 0) == -1, "The rain ends before the thunder comes");
        helper.assertTrue(Foreshadowing.ticksUntilStorm(false, true, 900, 4000, 0) == 900, "Thunder building: the storm starts with the rain");
        helper.assertTrue(Foreshadowing.ticksUntilStorm(false, false, 1500, 2400, 0) == 2400, "Both off: the later of the two");
        helper.assertTrue(Foreshadowing.ticksUntilStorm(false, false, 1500, 2400, 100) == -1, "/weather clear holds storms back");
        helper.assertTrue(Foreshadowing.interval(Foreshadowing.HORIZON) > Foreshadowing.interval(100), "Rumbles come faster as the storm nears");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void riptideBoltDashArcsThroughMonsters(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = helper.absoluteVec(Vec3.atBottomCenterOf(CENTER));
        player.setPos(feet.x, feet.y, feet.z);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER.east());
        helper.assertTrue(RiptideDash.tick(level, player, true) == 0, "No spin, no dash");
        player.startAutoSpinAttack(20, 8.0F, new ItemStack(Items.TRIDENT));
        helper.assertTrue(RiptideDash.tick(level, player, false) == 0, "Outside a thunderstorm it's an ordinary riptide");
        helper.assertTrue(RiptideDash.tick(level, player, true) == 1, "In a storm the spin arcs into the zombie");
        helper.assertTrue(zombie.hasEffect(ModEffects.STATIC_CHARGE), "The arc leaves Static Charge");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void stormAdvancementsAndStatExist(GameTestHelper helper) {
        var advancements = helper.getLevel().getServer().getAdvancements();
        for (String name : List.of(StormAdvancements.LIGHTNING_ROD, StormAdvancements.EYE_OF_THE_TEMPEST, StormAdvancements.FERN_SCARRED,
                "bottled_ball_lightning")) {
            helper.assertTrue(advancements.get(Stormcatcher.id(name)) != null, "Missing advancement " + name);
        }
        helper.assertTrue(BuiltInRegistries.CUSTOM_STAT.containsKey(ModStats.STRUCK_BY_LIGHTNING.getId()),
                "The struck-by-lightning statistic is registered");
        helper.assertTrue(ModItems.GALVANIC_PICKAXE.get().getDefaultInstance().is(ItemTags.PICKAXES),
                "The Galvanic Pickaxe is a pickaxe for enchanting");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void leversHoldOnToMachines(GameTestHelper helper) {
        for (Block machine : List.of(ModBlocks.ARC_FURNACE.get(), ModBlocks.CAPACITOR_BANK.get(), ModBlocks.IONIZED_CAPACITOR.get(),
                ModBlocks.STORM_TRANSFORMER.get(), ModBlocks.TEMPEST_ENGINE.get())) {
            helper.setBlock(CENTER, machine);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockState lever = Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACING, side);
                helper.assertTrue(lever.canSurvive(helper.getLevel(), helper.absolutePos(CENTER.relative(side))),
                        "A lever holds on to the " + side + " side of " + machine);
            }
        }
        helper.succeed();
    }
}
