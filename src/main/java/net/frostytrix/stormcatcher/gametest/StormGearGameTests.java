package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;

import java.util.List;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.ElectroFishingSnareBlock;
import net.frostytrix.stormcatcher.block.StormArray;
import net.frostytrix.stormcatcher.block.StormBarometerBlock;
import net.frostytrix.stormcatcher.block.entity.ElectroFishingSnareBlockEntity;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.block.entity.StormTransformerBlockEntity;
import net.frostytrix.stormcatcher.entity.Glasscrab;
import net.frostytrix.stormcatcher.entity.StaticMite;
import net.frostytrix.stormcatcher.event.GroundingEvents;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.event.LightningTransformations;
import net.frostytrix.stormcatcher.event.WoodEvents;
import net.frostytrix.stormcatcher.item.FaradaySuit;
import net.frostytrix.stormcatcher.item.StormcallerHammerItem;
import net.frostytrix.stormcatcher.item.TeslaGauntletItem;
import net.frostytrix.stormcatcher.recipe.StormRocketRecipe;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModGameRules;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.AshStorms;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.frostytrix.stormcatcher.weather.FaradayCage;
import net.frostytrix.stormcatcher.weather.LightningCharring;
import net.frostytrix.stormcatcher.weather.StrikeLog;
import net.frostytrix.stormcatcher.weather.Updrafts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.windcharge.BreezeWindCharge;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Insulation, Faraday cages, the hammer's Stormstep and Thunderclap, Storm Arrays, the barometer's strike report,
 * Conductor Armor, the Tesla Gauntlet, Storm Rockets, the Electro-Fishing Snare, the Storm Transformer, Thunderstruck
 * wood and struck trees, Static Mites, Glasscrabs, the new lightning transformations, ominous vault loot, elytra
 * updrafts, ash storms, the doStormFronts gamerule and the decorative blocks.
 */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormGearGameTests {
    private static final int SKY_TEST_HEIGHT = 40;

    private StormGearGameTests() {
    }

    @GameTest(template = PLATFORM)
    public static void leatherInsulatesAgainstStatic(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(ConductiveStrikes.conductivity(player) == 1, "An iron sword is one piece of metal");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        helper.assertTrue(ConductiveStrikes.conductivity(player) == 0, "Leather boots cancel it out");
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS)) {
            player.setItemSlot(slot, new ItemStack(slot == EquipmentSlot.HEAD ? Items.LEATHER_HELMET
                    : slot == EquipmentSlot.CHEST ? Items.LEATHER_CHESTPLATE : Items.LEATHER_LEGGINGS));
        }
        helper.assertTrue(ConductiveStrikes.insulation(player) == 4, "Four leather pieces worn");
        helper.assertTrue(GroundingEvents.resistsStatic(player), "A full leather suit always shrugs off Static Charge");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void copperGrateRoofsAreFaradayCages(GameTestHelper helper) {
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, CENTER);
        helper.assertFalse(FaradayCage.isShielded(pig), "Open air above: not shielded");
        helper.setBlock(CENTER.above(2), Blocks.WAXED_COPPER_GRATE);
        helper.assertTrue(FaradayCage.isShielded(pig), "A copper grate roof shields what's under it");
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
        helper.assertTrue(bolt != null, "Could not create a lightning bolt");
        helper.assertTrue(EventHooks.onEntityStruckByLightning(pig, bolt), "Lightning can't reach inside the cage");
        helper.setBlock(CENTER.above(2), Blocks.STONE);
        helper.assertFalse(FaradayCage.isShielded(pig), "Only copper grates make a cage");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void hammerStormstepAndThunderclap(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack hammer = new ItemStack(ModItems.STORMCALLER_HAMMER.get());
        StormCharge.set(hammer, 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        player.setShiftKeyDown(true);
        hammer.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(StormCharge.get(hammer) == 3 - StormcallerHammerItem.STORMSTEP_COST, "Stormstep costs one charge");
        helper.assertTrue(player.isAutoSpinAttack(), "Stormstep spins like riptide");
        helper.assertTrue(player.getDeltaMovement().length() > 1.0, "Stormstep launches you");

        helper.assertTrue(StormcallerHammerItem.thunderclapDamage(4.0F) < StormcallerHammerItem.thunderclapDamage(10.0F),
                "The further the fall, the harder the clap");
        helper.assertTrue(StormcallerHammerItem.thunderclapDamage(100.0F) == 12.0F, "Thunderclap damage is capped");
        Zombie target = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        Zombie bystander = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 2));
        helper.assertTrue(StormcallerHammerItem.thunderclap(level, player, target, 8.0F) == 1, "The shockwave hits the zombie beside the target");
        helper.assertTrue(bystander.getHealth() < bystander.getMaxHealth() && bystander.hasEffect(ModEffects.STATIC_CHARGE),
                "...hurting and charging it");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void stormArrayDoublesTheCollector(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.STORM_COLLECTOR.get());
        StormCollectorBlockEntity collector = helper.getBlockEntity(CENTER);
        int baseCapacity = collector.getCapacity();
        helper.setBlock(CENTER.above(), ModBlocks.FULGURITE_LENS.get());
        int[][] corners = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
        for (int[] corner : corners) {
            helper.setBlock(CENTER.offset(corner[0], 0, corner[1]), Blocks.LIGHTNING_ROD);
        }
        helper.assertTrue(StormArray.isComplete(helper.getLevel(), helper.absolutePos(CENTER)), "Lens on top, rods on the corners: an array");
        helper.assertTrue(collector.getCapacity() == baseCapacity * StormArray.CAPACITY_FACTOR, "An array doubles the capacity");
        helper.setBlock(CENTER.offset(1, 0, 1), Blocks.AIR);
        helper.assertFalse(collector.isArray(), "A missing rod breaks the array");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void barometerReportsTheLastStrike(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos barometer = helper.absolutePos(CENTER);
        BlockPos strike = barometer.east(30);
        StrikeLog.record(level, strike);
        Component report = StormBarometerBlock.strikeReport(level, barometer);
        helper.assertTrue(report.getContents() instanceof TranslatableContents contents
                && contents.getKey().equals("block.stormcatcher.storm_barometer.strike")
                && contents.getArgs()[0].equals(30), "The barometer names the strike 30 blocks away");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void faradaySuitDrinksLightning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = helper.absoluteVec(Vec3.atBottomCenterOf(CENTER));
        player.setPos(feet.x, feet.y, feet.z);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.CONDUCTOR_HELMET.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.CONDUCTOR_CHESTPLATE.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.CONDUCTOR_LEGGINGS.get()));
        helper.assertFalse(FaradaySuit.isWearingFullSet(player), "Three pieces aren't a suit");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.CONDUCTOR_BOOTS.get()));
        helper.assertTrue(FaradaySuit.isWearingFullSet(player), "Four pieces are");
        ItemStack chest = FaradaySuit.chestplate(player);

        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        helper.assertTrue(bolt != null, "Could not create a lightning bolt");
        helper.assertTrue(EventHooks.onEntityStruckByLightning(player, bolt), "The suit is lightning-proof");
        helper.assertTrue(StormCharge.get(chest) == FaradaySuit.SUIT_STRIKE_CHARGE, "A natural strike charges the chestplate");

        FaradaySuit.tick(level, player);
        helper.assertTrue(player.getAttribute(Attributes.MOVEMENT_SPEED).hasModifier(FaradaySuit.LEGGINGS_SPEED_ID),
                "Charged chestplate: the leggings add speed");
        helper.assertTrue(FaradaySuit.walkOnCopper(level, player, chest, FaradaySuit.STRIDE_PER_CHARGE), "40 blocks on copper make a charge");
        helper.assertTrue(StormCharge.get(chest) == FaradaySuit.SUIT_STRIKE_CHARGE + 1, "...stored in the chestplate");

        Zombie attacker = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER.east());
        player.hurt(level.damageSources().mobAttack(attacker), 1.0F);
        helper.assertTrue(attacker.hasEffect(ModEffects.STATIC_CHARGE), "Hitting the suit charges the attacker");

        helper.assertTrue(ConductiveStrikes.scheduleStrike(level, player), "The helmet sees a strike coming");
        helper.assertFalse(ConductiveStrikes.scheduleStrike(level, player), "One warning at a time");
        for (int tick = 0; tick < ConductiveStrikes.WARNING_TICKS; tick++) {
            ConductiveStrikes.tickPending(level);
        }
        helper.assertTrue(ConductiveStrikes.pendingStrikes(level) == 0, "The warned strike has fallen");
        AABB spot = new AABB(BlockPos.containing(feet)).inflate(1.0);
        helper.assertTrue(!level.getEntitiesOfClass(LightningBolt.class, spot).isEmpty(), "...on the spot where the player stood");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void teslaGauntletBeamZaps(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = helper.absoluteVec(new Vec3(0.5, 2.0, 2.5));
        player.moveTo(feet.x, feet.y, feet.z, -90.0F, 0.0F);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 2));
        ItemStack gauntlet = new ItemStack(ModItems.TESLA_GAUNTLET.get());
        StormCharge.set(gauntlet, 2);
        helper.assertTrue(TeslaGauntletItem.fire(level, player, gauntlet, 0) == zombie, "The beam zaps the zombie it points at");
        helper.assertTrue(zombie.hasEffect(ModEffects.STATIC_CHARGE), "...and charges it");
        helper.assertTrue(StormCharge.get(gauntlet) == 1, "The first second costs one charge");
        TeslaGauntletItem.fire(level, player, gauntlet, TeslaGauntletItem.DRAIN_INTERVAL);
        helper.assertTrue(StormCharge.get(gauntlet) == 0, "...and the next one another");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void stormRocketsCallLightning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        StormRocketRecipe recipe = new StormRocketRecipe(CraftingBookCategory.MISC);
        CraftingInput input = CraftingInput.of(2, 1, List.of(rocket, new ItemStack(ModItems.STATIC_ESSENCE.get())));
        helper.assertTrue(recipe.matches(input, level), "Rocket + Static Essence is a Storm Rocket");
        ItemStack stormRocket = recipe.assemble(input, level.registryAccess());
        helper.assertTrue(stormRocket.has(ModDataComponents.STORM_ROCKET.get()), "The result is wired");
        helper.assertFalse(recipe.matches(CraftingInput.of(2, 1, List.of(stormRocket, new ItemStack(ModItems.STATIC_ESSENCE.get()))), level),
                "A rocket is only wired once");

        Vec3 burst = helper.absoluteVec(new Vec3(2.5, 3.0, 2.5));
        FireworkRocketEntity firework = new FireworkRocketEntity(level, burst.x, burst.y, burst.z, stormRocket);
        level.addFreshEntity(firework);
        firework.discard();
        helper.assertTrue(level.getEntitiesOfClass(LightningBolt.class, new AABB(burst, burst).inflate(1.0),
                bolt -> bolt.getTags().contains(LightningEvents.ARTIFICIAL_BOLT_TAG)).size() == 1, "The burst calls one artificial bolt");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void snareStunsFish(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, ModBlocks.ELECTRO_FISHING_SNARE.get().defaultBlockState().setValue(ElectroFishingSnareBlock.WATERLOGGED, false));
        ElectroFishingSnareBlockEntity snare = helper.getBlockEntity(CENTER);
        snare.setCharge(2);
        helper.assertTrue(snare.pulse(level).isEmpty(), "Out of the water, the snare does nothing");
        helper.setBlock(CENTER, ModBlocks.ELECTRO_FISHING_SNARE.get().defaultBlockState().setValue(ElectroFishingSnareBlock.WATERLOGGED, true));
        ElectroFishingSnareBlockEntity wet = helper.getBlockEntity(CENTER);
        wet.setCharge(2);
        helper.assertFalse(wet.pulse(level).isEmpty(), "Underwater, a pulse brings up fish");
        helper.assertTrue(wet.getCharge() == 1, "...for one charge");
        helper.assertFalse(wet.canSupply(), "Snares are consumers: nothing draws from them");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void stormTransformerMakesEnergy(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, ModBlocks.STORM_TRANSFORMER.get());
        helper.setBlock(CENTER.east(), ModBlocks.STORM_COLLECTOR.get());
        StormCollectorBlockEntity collector = helper.getBlockEntity(CENTER.east());
        collector.setCharge(3);
        StormTransformerBlockEntity transformer = helper.getBlockEntity(CENTER);
        int fe = StormcatcherConfig.TRANSFORMER_FE_PER_CHARGE.get();
        helper.assertTrue(transformer.convert(level) == fe, "One storm charge becomes " + fe + " FE");
        helper.assertTrue(collector.getCharge() == 2, "...drawn from the touching collector");

        IEnergyStorage energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(CENTER), Direction.UP);
        helper.assertTrue(energy != null && !energy.canReceive() && energy.canExtract(), "Other mods see an extract-only energy storage");
        helper.assertTrue(energy.extractEnergy(500, false) == 500 && energy.getEnergyStored() == fe - 500, "Machines can pull FE out");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void lightningCharsTreesIntoThunderstruckWood(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int y = 2; y <= 4; y++) {
            helper.setBlock(new BlockPos(2, y, 2), Blocks.BIRCH_LOG);
        }
        helper.assertTrue(LightningCharring.charAround(level, helper.absolutePos(new BlockPos(2, 4, 2))) == 0,
                "A bare column of logs is a building, not a tree");
        helper.setBlock(new BlockPos(2, 5, 2), Blocks.BIRCH_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1));
        helper.assertTrue(LightningCharring.charAround(level, helper.absolutePos(new BlockPos(2, 5, 2))) == 3, "The whole trunk chars");
        helper.assertBlockPresent(ModBlocks.THUNDERSTRUCK_LOG.get(), new BlockPos(2, 2, 2));
        BlockState log = helper.getBlockState(new BlockPos(2, 3, 2));
        BlockState stripped = WoodEvents.stripped(log);
        helper.assertTrue(stripped != null && stripped.is(ModBlocks.STRIPPED_THUNDERSTRUCK_LOG.get())
                && stripped.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y, "Axes strip Thunderstruck logs");
        helper.assertTrue(ModBlocks.THUNDERSTRUCK_PLANKS.get().defaultBlockState().is(BlockTags.PLANKS), "Thunderstruck planks are planks");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void lightningSparesLogCabins(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int y = 2; y <= 4; y++) {
            helper.setBlock(new BlockPos(2, y, 2), Blocks.OAK_LOG);
        }
        // A player's hedge on the roof: placed leaves are persistent.
        helper.setBlock(new BlockPos(2, 5, 2), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        helper.assertTrue(LightningCharring.charAround(level, helper.absolutePos(new BlockPos(2, 5, 2))) == 0, "Builds never char");
        helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(2, 2, 2));
        helper.succeed();
    }

    /** Own batch: it builds a dirt floor high above the platforms. */
    @GameTest(template = PLATFORM, batch = "worldgen_struck_trees")
    public static void struckTreesGrowFromDirt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ConfiguredFeature<?, ?> tree = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(Stormcatcher.id("struck_tree"));
        helper.assertTrue(tree != null, "The struck tree feature should be registered");
        BlockPos origin = helper.absolutePos(CENTER).above(SKY_TEST_HEIGHT);
        level.setBlockAndUpdate(origin.below(), Blocks.DIRT.defaultBlockState());
        tree.place(level, level.getChunkSource().getGenerator(), level.getRandom(), origin);
        boolean grew = level.getBlockState(origin).is(ModBlocks.THUNDERSTRUCK_LOG.get());
        for (int y = -1; y <= 6; y++) {
            level.setBlockAndUpdate(origin.above(y), Blocks.AIR.defaultBlockState());
        }
        helper.assertTrue(grew, "A charred trunk rises from the dirt");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void staticMitesEatCharge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, ModBlocks.STORM_COLLECTOR.get());
        StormCollectorBlockEntity collector = helper.getBlockEntity(CENTER);
        collector.setCharge(5);
        StaticMite mite = helper.spawnWithNoFreeWill(ModEntities.STATIC_MITE.get(), CENTER.east());
        helper.assertTrue(mite.feedOn(level, helper.absolutePos(CENTER), collector), "The mite eats charge");
        helper.assertTrue(collector.getCharge() == 4, "...one at a time");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertFalse(StaticMite.carriesCharge(player), "An empty-handed player doesn't interest it");
        ItemStack jar = new ItemStack(ModItems.LEYDEN_JAR.get());
        StormCharge.set(jar, 3);
        player.getInventory().setItem(0, jar);
        helper.assertTrue(StaticMite.carriesCharge(player), "A charged jar does");
        helper.succeed();
    }

    /** Own batch: its Grounding Rod would pull neighbouring tests' lightning onto itself. */
    @GameTest(template = PLATFORM, batch = "mite_rod")
    public static void groundingRodsShockMites(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StaticMite mite = helper.spawnWithNoFreeWill(ModEntities.STATIC_MITE.get(), CENTER);
        helper.assertFalse(mite.shockNearRods(level), "No rod, no shock");
        helper.setBlock(new BlockPos(1, 2, 1), ModBlocks.GROUNDING_ROD.get());
        helper.startSequence()
                // Points of interest are indexed a tick after the block is placed.
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(mite.shockNearRods(level), "A Grounding Rod nearby shocks the mite");
                    helper.assertTrue(mite.getHealth() < mite.getMaxHealth(), "...and hurts it");
                    helper.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);
                })
                .thenSucceed();
    }

    @GameTest(template = PLATFORM)
    public static void glasscrabsMoltAfterStorms(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Glasscrab crab = helper.spawnWithNoFreeWill(ModEntities.GLASSCRAB.get(), CENTER);
        helper.assertTrue(crab.isFood(new ItemStack(ModItems.FULGURITE_SHARD.get())), "Glasscrabs love fulgurite shards");
        helper.assertTrue(crab.updateMolt(level) == 0, "No storm, no molt");
        crab.setSawStorm(true);
        int shards = crab.updateMolt(level);
        helper.assertTrue(shards >= Glasscrab.MOLT_MIN && shards <= Glasscrab.MOLT_MAX, "After a storm, the crab sheds shards");
        helper.assertFalse(crab.hasSeenStorm(), "...once per storm");
        Glasscrab baby = helper.spawnWithNoFreeWill(ModEntities.GLASSCRAB.get(), CENTER.east());
        baby.setBaby(true);
        baby.setSawStorm(true);
        helper.assertTrue(baby.updateMolt(level) == 0, "Babies don't molt");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void lightningChargesBreezesAllaysAndCreepers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Breeze breeze = helper.spawnWithNoFreeWill(EntityType.BREEZE, new BlockPos(1, 2, 1));
        Allay allay = helper.spawnWithNoFreeWill(EntityType.ALLAY, new BlockPos(3, 2, 3));
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        helper.assertTrue(bolt != null, "Could not create a lightning bolt");
        helper.assertTrue(EventHooks.onEntityStruckByLightning(breeze, bolt), "Breezes ride the strike out");
        helper.assertTrue(LightningTransformations.isStormBreeze(breeze), "...as Storm Breezes");
        helper.assertTrue(EventHooks.onEntityStruckByLightning(allay, bolt), "Allays survive it");
        helper.assertTrue(LightningTransformations.isChargedAllay(allay), "...charged");

        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 2, 3));
        BreezeWindCharge windCharge = new BreezeWindCharge(EntityType.BREEZE_WIND_CHARGE, level);
        windCharge.setOwner(breeze);
        windCharge.setPos(pig.position());
        LightningTransformations.onProjectileImpact(new ProjectileImpactEvent(windCharge,
                new BlockHitResult(pig.position(), Direction.UP, pig.blockPosition(), false)));
        helper.assertTrue(pig.hasEffect(ModEffects.STATIC_CHARGE), "A Storm Breeze's wind charge carries static");

        Creeper creeper = helper.spawnWithNoFreeWill(EntityType.CREEPER, CENTER);
        StormArcs.overload(level, creeper, null, 0.0F);
        helper.assertTrue(creeper.isPowered(), "Overloading a creeper charges it");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void ominousVaultsHoldStormLoot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LootTable vault = level.getServer().reloadableRegistries().getLootTable(
                ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace("chests/trial_chambers/reward_ominous")));
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.atCenterOf(CENTER)))
                .create(LootContextParamSets.CHEST);
        boolean found = false;
        for (int roll = 0; roll < 100 && !found; roll++) {
            found = vault.getRandomItems(params).stream().anyMatch(stack -> stack.is(ModItems.BOTTLED_LIGHTNING.get())
                    || stack.is(ModItems.THUNDER_CHARGE.get()) || stack.is(ModItems.STATIC_ESSENCE.get()) || stack.is(Items.ENCHANTED_BOOK));
        }
        helper.assertTrue(found, "Ominous vaults should sometimes hold storm loot");
        helper.assertTrue(level.getRecipeManager().byKey(Stormcatcher.id("thunder_charge_from_breeze_rod")).isPresent(),
                "Breeze rods make Thunder Charges");
        helper.succeed();
    }

    /** Own batch: it changes the global weather. Sky access lifts the barrier ceiling so the rain reaches the flyer. */
    @GameTest(template = PLATFORM, batch = "storm_updrafts", skyAccess = true)
    public static void stormsLiftGlidersAndAshStormsRage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = helper.absoluteVec(Vec3.atBottomCenterOf(CENTER).add(0.0, 1.0, 0.0));
        player.setPos(feet.x, feet.y, feet.z);
        player.startFallFlying();
        helper.assertFalse(Updrafts.lift(level, player), "No storm, no updraft");
        level.setWeatherParameters(0, 6000, true, true);
        level.setRainLevel(1.0F);
        level.setThunderLevel(1.0F);
        try {
            player.setDeltaMovement(0.0, -0.2, 0.0);
            helper.assertTrue(Updrafts.lift(level, player), "Gliding through storm rain catches an updraft");
            helper.assertTrue(player.getDeltaMovement().y > -0.2, "...which lifts the glider");
        } finally {
            level.setWeatherParameters(6000, 0, false, false);
            level.setRainLevel(0.0F);
            level.setThunderLevel(0.0F);
        }

        ServerLevel nether = level.getServer().getLevel(Level.NETHER);
        helper.assertTrue(nether != null, "The Nether should exist");
        AshStorms.start(nether, 20);
        helper.assertTrue(AshStorms.isRaging(nether), "An ash storm can be started over the deltas");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void gameruleAndDecorRegistered(GameTestHelper helper) {
        helper.assertTrue(ModGameRules.doStormFronts() != null, "doStormFronts should be registered");
        helper.assertTrue(ModGameRules.stormFronts(helper.getLevel().getGameRules()), "Storm fronts are on by default");
        helper.assertTrue(ModBlocks.POLISHED_FULGURITE.get().defaultBlockState().is(BlockTags.BEACON_BASE_BLOCKS),
                "Polished fulgurite can carry a beacon");
        helper.setBlock(CENTER, ModBlocks.PLASMA_GLOBE.get());
        helper.assertTrue(helper.getBlockState(CENTER).getLightEmission(helper.getLevel(), helper.absolutePos(CENTER)) == 8, "The plasma globe glows");
        helper.succeed();
    }
}
