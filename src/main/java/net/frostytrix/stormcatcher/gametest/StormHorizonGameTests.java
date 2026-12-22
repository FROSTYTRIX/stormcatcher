package net.frostytrix.stormcatcher.gametest;

import net.minecraft.world.InteractionHand;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;

import java.util.List;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.block.CapacitorBankBlock;
import net.frostytrix.stormcatcher.block.TeslaTowerBlock;
import net.frostytrix.stormcatcher.block.entity.CapacitorBankBlockEntity;
import net.frostytrix.stormcatcher.block.entity.IonizedCapacitorBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TeslaReceiverBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TeslaTowerBlockEntity;
import net.frostytrix.stormcatcher.effect.StaticChargeEffect;
import net.frostytrix.stormcatcher.entity.ArcWraith;
import net.frostytrix.stormcatcher.entity.CloudWhale;
import net.frostytrix.stormcatcher.entity.TempestElemental;
import net.frostytrix.stormcatcher.event.StaticSheep;
import net.frostytrix.stormcatcher.item.ElectromagnetItem;
import net.frostytrix.stormcatcher.item.StormBarometerItem;
import net.frostytrix.stormcatcher.network.ForecastPayload;
import net.frostytrix.stormcatcher.recipe.InsulatingRecipe;
import net.frostytrix.stormcatcher.recipe.LightningTransmutationRecipe;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModMapDecorations;
import net.frostytrix.stormcatcher.util.ChargeLeakage;
import net.frostytrix.stormcatcher.weather.CloudWhales;
import net.frostytrix.stormcatcher.weather.Foreshadowing;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.frostytrix.stormcatcher.weather.StormsWrath;
import net.frostytrix.stormcatcher.weather.StrikeLog;
import net.frostytrix.stormcatcher.weather.StrikeMaps;
import net.frostytrix.stormcatcher.worldgen.GlassedDunesFeature;
import net.frostytrix.stormcatcher.worldgen.StormscarFeature;
import net.frostytrix.stormcatcher.worldgen.StruckTreeFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Insulated gear, the magnetic pulse, Static Sheep, the Ionized tier, the Tempest Elemental, Tesla Towers, strike maps,
 * the Storm Society journals and the held Storm Barometer, the Glassed Dunes, Stormscars, struck-tree roots, static drawn to metal,
 * the gathering gloom and the Cloud Whale.
 */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormHorizonGameTests {
    private StormHorizonGameTests() {
    }

    @GameTest(template = PLATFORM)
    public static void fulguriteLiningStopsLeaks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        InsulatingRecipe recipe = new InsulatingRecipe(CraftingBookCategory.EQUIPMENT);
        ItemStack pane = new ItemStack(ModItems.FULGURITE_GLASS_PANE.get());
        CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(ModItems.STORMCALLER_HAMMER.get()), pane));
        helper.assertTrue(recipe.matches(input, level), "A hammer and a fulgurite pane make an insulating recipe");
        ItemStack lined = recipe.assemble(input, level.registryAccess());
        helper.assertTrue(lined.has(ModDataComponents.INSULATED.get()) && !ChargeLeakage.leaks(lined), "The lined hammer never leaks");
        helper.assertFalse(recipe.matches(CraftingInput.of(2, 1, List.of(new ItemStack(ModItems.LEYDEN_JAR.get()), pane)), level),
                "Leyden Jars are insulated already");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void magneticPulseYanksMetal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = helper.absoluteVec(new Vec3(0.5, 2.0, 0.5));
        player.setPos(feet.x, feet.y, feet.z);
        Zombie knight = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
        knight.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 2, 0));
        helper.assertTrue(ElectromagnetItem.pulse(level, player) == 1, "The pulse catches the one creature wearing iron");
        Vec3 toPlayer = player.position().subtract(knight.position());
        helper.assertTrue(knight.getDeltaMovement().dot(toPlayer) > 0.0, "...and pulls it toward the magnet");
        helper.assertTrue(pig.getDeltaMovement().horizontalDistanceSqr() < 1.0E-4, "The pig, wearing nothing, stays put");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void staticSheepGiveStaticWool(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, CENTER);
        sheep.addTag(StaticSheep.TAG);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        int dropped = StaticSheep.shear(level, sheep, player, new ItemStack(Items.SHEARS));
        helper.assertTrue(dropped >= StaticSheep.MIN_WOOL && dropped <= StaticSheep.MAX_WOOL && sheep.isSheared(), "Shearing a Static Sheep...");
        List<ItemEntity> wool = level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(CENTER)).inflate(3.0),
                item -> item.getItem().is(ModItems.STATIC_WOOL.get()));
        helper.assertTrue(!wool.isEmpty(), "...drops Static Wool");
        helper.assertTrue(ModBlocks.STATIC_WOOL.get().defaultBlockState().is(BlockTags.WOOL), "It counts as wool");
        wool.forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void plasmaCoresAndIonizedCapacitors(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LightningTransmutationRecipe plasma = (LightningTransmutationRecipe) level.getRecipeManager()
                .byKey(Stormcatcher.id("transmutation/plasma_core")).orElseThrow().value();
        helper.assertTrue(plasma.minTier() == StormTier.SUPERCELL && plasma.naturalOnly(), "A Plasma Core needs a Supercell's own lightning");
        helper.setBlock(new BlockPos(2, 2, 2), ModBlocks.CAPACITOR_BANK.get());
        helper.setBlock(new BlockPos(2, 3, 2), ModBlocks.IONIZED_CAPACITOR.get());
        IonizedCapacitorBlockEntity ionized = helper.getBlockEntity(new BlockPos(2, 3, 2));
        ionized.setCharge(200);
        helper.assertTrue(ionized.getCharge() == 200 && ionized.getCapacity() == IonizedCapacitorBlockEntity.CAPACITY,
                "It holds far more than a bank");
        helper.assertBlockProperty(new BlockPos(2, 3, 2), CapacitorBankBlock.LEVEL, 3);
        ionized.transfer(level);
        CapacitorBankBlockEntity bank = helper.getBlockEntity(new BlockPos(2, 2, 2));
        helper.assertTrue(bank.getCharge() == IonizedCapacitorBlockEntity.FLOW, "...and settles into a bank below, like any bank");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void tempestElementalLeadsTheWrath(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 center = helper.absoluteVec(Vec3.atCenterOf(CENTER));
        helper.assertTrue(StormsWrath.unleash(level, player, center, 2, true) == 3, "In a Tempest the wrath sends three");
        List<ArcWraith> spirits = level.getEntitiesOfClass(ArcWraith.class, new AABB(center, center).inflate(4.0, 10.0, 4.0));
        List<TempestElemental> elementals = spirits.stream().filter(TempestElemental.class::isInstance).map(TempestElemental.class::cast).toList();
        helper.assertTrue(elementals.size() == 1, "...led by a Tempest Elemental");
        TempestElemental elemental = elementals.get(0);
        elemental.markStrike(center);
        LightningBolt bolt = null;
        for (int tick = 0; tick <= TempestElemental.CHARGE_TICKS && bolt == null; tick++) {
            bolt = elemental.updateStrike(level);
        }
        helper.assertTrue(bolt != null && bolt.getTags().contains(TempestElemental.OWN_BOLT_TAG), "It calls its own bolt onto the marked spot");
        elemental.setHealth(50.0F);
        elemental.thunderHit(helper.getLevel(), bolt);
        helper.assertTrue(elemental.getHealth() == 50.0F, "Its own bolts give it nothing");
        LightningBolt other = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
        elemental.thunderHit(helper.getLevel(), other);
        helper.assertTrue(elemental.getHealth() == 50.0F + TempestElemental.STRIKE_HEALING, "Others give back a little, not everything");
        bolt.discard();
        spirits.forEach(ArcWraith::discard);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void teslaTowerBeamsToItsReceiver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(0, 2, 0), ModBlocks.TESLA_TOWER.get());
        helper.setBlock(new BlockPos(4, 2, 4), ModBlocks.TESLA_RECEIVER.get());
        ItemStack fork = new ItemStack(ModItems.TUNING_FORK.get());
        helper.assertTrue("tuned".equals(TeslaTowerBlock.tune(level, helper.absolutePos(new BlockPos(4, 2, 4)), fork)), "The fork remembers the receiver");
        helper.assertTrue("linked".equals(TeslaTowerBlock.tune(level, helper.absolutePos(new BlockPos(0, 2, 0)), fork)), "...and links the tower to it");
        TeslaTowerBlockEntity tower = helper.getBlockEntity(new BlockPos(0, 2, 0));
        TeslaReceiverBlockEntity receiver = helper.getBlockEntity(new BlockPos(4, 2, 4));
        tower.setCharge(TeslaTowerBlockEntity.BEAM_RATE);
        int arrived = tower.beam(level);
        helper.assertTrue(tower.getCharge() == 0 && receiver.getCharge() == arrived && arrived <= TeslaTowerBlockEntity.BEAM_RATE,
                "The tower beams its charge across, losing some on the way");
        helper.assertFalse(tower.canSupply(), "Machines can't drain the tower itself");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void heldMapsMarkStrikes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos here = helper.absolutePos(CENTER);
        ItemStack map = MapItem.create(level, here.getX(), here.getZ(), (byte) 0, true, false);
        MapItemSavedData data = MapItem.getSavedData(map, level);
        StrikeLog.record(level, here);
        helper.assertTrue(data != null && StrikeMaps.mark(level, data) >= 1, "A strike on the map's area is marked");
        boolean marked = false;
        for (MapDecoration decoration : data.getDecorations()) {
            marked |= decoration.type().is(ModMapDecorations.STRIKE.getKey());
        }
        helper.assertTrue(marked, "...with a bolt marker");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void journalsAndTheHeldBarometer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LootTable journals = level.getServer().reloadableRegistries()
                .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Stormcatcher.id("items/storm_society_journal")));
        List<ItemStack> drop = journals.getRandomItems(new LootParams.Builder(level).create(LootContextParamSets.EMPTY));
        helper.assertTrue(drop.size() == 1 && drop.get(0).is(Items.WRITTEN_BOOK), "A Storm Society journal is a written book");
        WrittenBookContent content = drop.get(0).get(DataComponents.WRITTEN_BOOK_CONTENT);
        helper.assertTrue(content != null && content.pages().size() == 2 && content.title().raw().startsWith("Storm Society Journal"),
                "...with two pages and its title");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack barometer = new ItemStack(ModItems.STORM_BAROMETER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, barometer);
        helper.assertTrue(barometer.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                && StormBarometerItem.read(level).size() == 2, "Used in the air, a barometer reads the forecast and the wind");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void glassedDunesForm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 4, 1, 4)) {
            helper.setBlock(pos, Blocks.SAND);
        }
        helper.assertTrue(GlassedDunesFeature.placeDunes(level, helper.absolutePos(CENTER), level.getRandom()) > 0, "Lightning-glassed dunes form");
        boolean glassed = BlockPos.betweenClosedStream(0, 1, 0, 4, 1, 4).anyMatch(pos -> helper.getBlockState(pos).is(ModBlocks.SCORCHED_SAND.get())
                || helper.getBlockState(pos).is(ModBlocks.FULGURITE.get()) || helper.getBlockState(pos).is(ModBlocks.GLASSED_SANDSTONE.get()));
        helper.assertTrue(glassed, "...out of the sand");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void stormscarsAndStruckTreeRoots(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 4, 1, 4)) {
            helper.setBlock(pos, Blocks.GRASS_BLOCK);
        }
        helper.assertTrue(StormscarFeature.placeScar(level, helper.absolutePos(CENTER), level.getRandom()) > 0, "A Stormscar burns into the grass");
        helper.assertTrue(helper.getBlockState(new BlockPos(2, 1, 2)).is(ModBlocks.FULGURITE.get())
                || helper.getBlockState(new BlockPos(2, 1, 2)).is(Blocks.COARSE_DIRT), "...around a fused crater");
        helper.setBlock(new BlockPos(0, 1, 0), Blocks.DIRT);
        helper.setBlock(new BlockPos(0, 2, 0), Blocks.AIR);
        helper.assertTrue(StruckTreeFeature.placeTree(level, helper.absolutePos(new BlockPos(0, 2, 0)), level.getRandom()) >= StruckTreeFeature.MIN_HEIGHT,
                "A struck trunk rises");
        helper.assertBlockPresent(ModBlocks.FULGURITE.get(), new BlockPos(0, 1, 0));
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void staticSeeksOutMetal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie source = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 2));
        helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 2, 2));
        Zombie knight = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 2));
        knight.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        helper.assertTrue(StaticChargeEffect.spreadTarget(level, source, 2.5) == knight, "Static skips the nearer pig for the iron helmet");
        knight.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        helper.assertTrue(StaticChargeEffect.spreadTarget(level, source, 2.5) instanceof Pig, "Without metal around, the nearest creature takes it");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void theGloomGathers(GameTestHelper helper) {
        helper.assertTrue(Foreshadowing.gloom(Foreshadowing.HORIZON) == 0.0F, "Three minutes out the light is still clear");
        helper.assertTrue(Foreshadowing.gloom(Foreshadowing.HORIZON / 2) > 0.0F, "Halfway there it dims");
        helper.assertTrue(Foreshadowing.gloom(1) > Foreshadowing.gloom(Foreshadowing.HORIZON / 2), "...and more as the storm nears");
        helper.assertTrue(Foreshadowing.gloom(0) == 0.0F && Foreshadowing.gloom(-1) == 0.0F, "No storm coming, no gloom");
        helper.assertTrue(Foreshadowing.sent(1200) == 1200, "Clients hear of a storm a minute away");
        helper.assertTrue(Foreshadowing.sent(Foreshadowing.HORIZON + 1) == 0 && Foreshadowing.sent(-1) == 0,
                "...but not of one further out, nor when none is coming");
        Foreshadowing.receive(new ForecastPayload(1200));
        helper.assertTrue(Foreshadowing.clientTicksUntilStorm() == 1200, "Clients learn the countdown");
        Foreshadowing.receive(new ForecastPayload(0));
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void cloudWhalesGiveNimbus(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CloudWhale whale = CloudWhales.spawnAt(level, helper.absolutePos(CENTER));
        helper.assertTrue(whale != null, "A whale fits in open air");
        int nimbus = whale.shear(level);
        helper.assertTrue(nimbus >= CloudWhale.MIN_NIMBUS && nimbus <= CloudWhale.MAX_NIMBUS && whale.isSheared(), "Shearing its back gives nimbus");
        level.getEntitiesOfClass(ItemEntity.class, whale.getBoundingBox().inflate(3.0)).forEach(ItemEntity::discard);
        whale.discard();
        helper.succeed();
    }

    /** Own batch: for a moment, the level has a player. */
    @GameTest(template = PLATFORM, batch = "cloud_whale")
    public static void cloudWhalesPassOverTheGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos ground = helper.absolutePos(CENTER);
        ServerPlayer player = FakePlayerFactory.getMinecraft(level);
        CloudWhale whale = CloudWhales.spawnAt(level, ground.above(150));
        helper.assertTrue(whale != null, "A whale fits in the open sky");
        level.players().add(player);
        try {
            player.moveTo(ground, 0.0F, 0.0F);
            whale.checkDespawn();
            helper.assertFalse(whale.isRemoved(), "A whale high overhead stays");
            player.moveTo(ground.east((int) CloudWhale.DESPAWN_RANGE + 2), 0.0F, 0.0F);
            whale.checkDespawn();
            helper.assertTrue(whale.isRemoved(), "...until it has swum out of sight");
        } finally {
            level.players().remove(player);
            whale.discard();
        }
        helper.succeed();
    }

    /** Own batch: the closest rod has to be this one. */
    @GameTest(template = PLATFORM, batch = "cloud_whale_rod", skyAccess = true)
    public static void whaleLightningFindsRods(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rod = helper.absolutePos(CENTER.above());
        level.setBlockAndUpdate(rod, Blocks.LIGHTNING_ROD.defaultBlockState());
        helper.runAfterDelay(2, () -> {
            CloudWhale whale = CloudWhales.spawnAt(level, rod.above(30));
            helper.assertTrue(whale != null, "A whale fits in the open sky");
            LightningBolt bolt = whale.wakeStrike(level);
            whale.discard();
            helper.assertTrue(bolt != null, "The wake sends a bolt down");
            bolt.discard();
            helper.assertTrue(bolt.blockPosition().equals(rod.above()), "...to the lightning rod, not just anywhere below");
            helper.succeed();
        });
    }
}
