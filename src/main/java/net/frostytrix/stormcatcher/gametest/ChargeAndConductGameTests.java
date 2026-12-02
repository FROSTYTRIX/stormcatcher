package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.strike;

import java.util.List;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.entity.StormKite;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.item.LeydenJarItem;
import net.frostytrix.stormcatcher.item.StormcallerHammerItem;
import net.frostytrix.stormcatcher.recipe.LightningTransmutation;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Phase 1.1 "Charge & Conduct": transmutation, Leyden Jar, Storm Kite and the data-driven enchantments. */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChargeAndConductGameTests {
    private ChargeAndConductGameTests() {
    }

    @GameTest(template = PLATFORM)
    public static void lightningTransmutesDroppedItems(GameTestHelper helper) {
        dropStack(helper, new ItemStack(Items.COPPER_INGOT, 4));
        strike(helper, CENTER, null);

        int charged = countItems(helper, ModItems.CHARGED_COPPER_INGOT.get());
        helper.assertTrue(charged == 4, "Expected 4 charged copper ingots but found " + charged);
        helper.assertTrue(countItems(helper, Items.COPPER_INGOT) == 0, "The copper ingots should have been consumed");
        boolean shielded = helper.getEntities(EntityType.ITEM, CENTER, 3.0).stream().allMatch(LightningTransmutation::isProtected);
        helper.assertTrue(shielded, "Freshly transmuted items must be shielded from their own strike");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void naturalOnlyRecipesIgnoreArtificialLightning(GameTestHelper helper) {
        dropStack(helper, new ItemStack(Items.GLASS_BOTTLE, 8));
        strike(helper, CENTER, LightningEvents.ARTIFICIAL_BOLT_TAG);
        helper.assertTrue(countItems(helper, ModItems.BOTTLED_LIGHTNING.get()) == 0, "Bottled lightning must not refill glass bottles");
        helper.assertTrue(countItems(helper, Items.GLASS_BOTTLE) == 8, "Glass bottles should be untouched by artificial lightning");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void leydenJarFillsFromAndPoursIntoCollector(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.STORM_COLLECTOR.get());
        StormCollectorBlockEntity collector = helper.getBlockEntity(CENTER);
        collector.setCharge(10);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.LEYDEN_JAR.get()));

        helper.useBlock(CENTER, player);
        ItemStack jar = player.getMainHandItem();
        helper.assertTrue(StormCharge.get(jar) == 10 && collector.getCharge() == 0, "The jar should drain the collector");

        player.setShiftKeyDown(true);
        BlockPos absolute = helper.absolutePos(CENTER);
        jar.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false)));
        helper.assertTrue(StormCharge.get(jar) == 0 && collector.getCharge() == 10, "Sneak-use should pour the jar back");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void heldHammerDrawsFromLeydenJars(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack hammer = new ItemStack(ModItems.STORMCALLER_HAMMER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        ItemStack jar = giveJar(player, 8);

        hammer.getItem().inventoryTick(hammer, helper.getLevel(), player, player.getInventory().selected, true);
        int expected = StormcallerHammerItem.BASE_CAPACITY;
        helper.assertTrue(StormCharge.get(hammer) == expected, "The hammer should refill from the jar");
        helper.assertTrue(StormCharge.get(jar) == 8 - expected, "The jar should pay for the refill");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void stormKiteConductsIntoLeydenJar(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STORM_KITE.get()));
        ItemStack jar = giveJar(player, 0);

        StormKite kite = new StormKite(helper.getLevel(), player);
        kite.thunderHit(helper.getLevel(), newBolt(helper));
        int expected = StormcatcherConfig.KITE_CHARGE_PER_STRIKE.get();
        helper.assertTrue(StormCharge.get(jar) == expected, "Expected " + expected + " charge in the jar, found " + StormCharge.get(jar));
        helper.assertTrue(player.getMainHandItem().getDamageValue() > 0, "A strike should singe the kite");
        helper.assertFalse(player.hasEffect(ModEffects.STATIC_CHARGE), "With a jar, the flyer is not shocked");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void stormKiteShocksFlyerWithoutJar(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STORM_KITE.get()));
        StormKite kite = new StormKite(helper.getLevel(), player);
        kite.thunderHit(helper.getLevel(), newBolt(helper));
        helper.assertTrue(player.hasEffect(ModEffects.STATIC_CHARGE), "With nowhere to go, the charge should run into the flyer");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void allEnchantmentsAreRegistered(GameTestHelper helper) {
        for (ResourceKey<Enchantment> key : List.of(ModEnchantments.ARCING, ModEnchantments.CONDUCTIVITY, ModEnchantments.GROUNDED,
                ModEnchantments.CAPACITANCE, ModEnchantments.THUNDEROUS, ModEnchantments.STORMBORN)) {
            helper.assertTrue(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key).isPresent(),
                    "Missing enchantment " + key.location());
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void capacitanceRaisesCapacity(GameTestHelper helper) {
        ItemStack hammer = new ItemStack(ModItems.STORMCALLER_HAMMER.get());
        hammer.enchant(enchantment(helper, ModEnchantments.CAPACITANCE), 2);
        StormCharge.set(hammer, 99);
        helper.assertTrue(StormCharge.get(hammer) == StormcallerHammerItem.BASE_CAPACITY + 2, "Capacitance II should add 2 hammer charge");

        ItemStack jar = new ItemStack(ModItems.LEYDEN_JAR.get());
        jar.enchant(enchantment(helper, ModEnchantments.CAPACITANCE), 1);
        helper.assertTrue(StormCharge.capacity(jar) == LeydenJarItem.BASE_CAPACITY + LeydenJarItem.CAPACITY_PER_CAPACITANCE_LEVEL,
                "Capacitance I should enlarge a Leyden Jar");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void conductivityBanksLightningInJars(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack chestplate = new ItemStack(Items.IRON_CHESTPLATE);
        chestplate.enchant(enchantment(helper, ModEnchantments.CONDUCTIVITY), 3);
        player.setItemSlot(EquipmentSlot.CHEST, chestplate);
        ItemStack jar = giveJar(player, 0);

        // One hit only: a real bolt's repeat hits are recognised by LightningEvents.isFirstHit (see lightningRollsOncePerBolt).
        LightningBolt bolt = newBolt(helper);
        helper.assertTrue(EventHooks.onEntityStruckByLightning(player, bolt), "Conductivity should cancel the strike");
        helper.assertTrue(StormCharge.get(jar) == 4, "Conductivity III banks 4 charge; found " + StormCharge.get(jar));
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void groundedBootsRepelStaticCharge(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        ItemStack boots = new ItemStack(Items.IRON_BOOTS);
        boots.enchant(enchantment(helper, ModEnchantments.GROUNDED), 1);
        zombie.setItemSlot(EquipmentSlot.FEET, boots);
        helper.assertFalse(zombie.addEffect(new MobEffectInstance(ModEffects.STATIC_CHARGE, 100, 0)), "Grounded boots shed Static Charge");
        helper.succeed();
    }

    /**
     * Puts a jar in the first backpack slot and returns that exact stack. ({@code Inventory.add} would move a copy and
     * empty the original, so assertions on it would read nothing.)
     */
    private static ItemStack giveJar(Player player, int charge) {
        ItemStack jar = new ItemStack(ModItems.LEYDEN_JAR.get());
        StormCharge.set(jar, charge);
        player.getInventory().setItem(Inventory.getSelectionSize(), jar);
        return jar;
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static LightningBolt newBolt(GameTestHelper helper) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
        if (bolt == null) {
            throw new IllegalStateException("Could not create a lightning bolt");
        }
        return bolt;
    }

    private static void dropStack(GameTestHelper helper, ItemStack stack) {
        Vec3 pos = helper.absoluteVec(Vec3.atBottomCenterOf(CENTER));
        ItemEntity item = new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack);
        item.setNoPickUpDelay();
        helper.getLevel().addFreshEntity(item);
    }

    private static int countItems(GameTestHelper helper, Item item) {
        return helper.getEntities(EntityType.ITEM, CENTER, 3.0).stream()
                .map(ItemEntity::getItem)
                .filter(stack -> stack.is(item))
                .mapToInt(ItemStack::getCount)
                .sum();
    }
}
