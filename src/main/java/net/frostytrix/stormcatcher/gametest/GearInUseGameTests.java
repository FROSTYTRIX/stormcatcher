package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.entity.ThrownStormHammer;
import net.frostytrix.stormcatcher.event.TempestCoreDrops;
import net.frostytrix.stormcatcher.item.FaradaySuit;
import net.frostytrix.stormcatcher.item.StormcallerHammerItem;
import net.frostytrix.stormcatcher.item.ThunderforgedTraits;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Gear handled the way players handle it, through the game's own timing: short presses as well as long ones, weapons about
 * to break, the same trait on two pieces of armour, and a world left with creatures still charged.
 */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GearInUseGameTests {
    private GearInUseGameTests() {
    }

    /** A survival player on the platform, looking at their feet (so that flight and throws stay in the test). */
    private static Player player(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = helper.absoluteVec(Vec3.atBottomCenterOf(CENTER));
        player.moveTo(feet.x, feet.y, feet.z, 0.0F, 90.0F);
        return player;
    }

    private static ItemStack hold(Player player, Item item, int charge) {
        ItemStack stack = new ItemStack(item);
        StormCharge.set(stack, charge);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack;
    }

    /** Presses use, holds it for {@code ticks} ticks and lets go. */
    private static void press(Player player, int ticks) {
        startPressing(player, ticks);
        player.releaseUsingItem();
    }

    private static void startPressing(Player player, int ticks) {
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        for (int tick = 0; tick < ticks; tick++) {
            player.tick();
        }
    }

    @GameTest(template = PLATFORM)
    public static void shortPressesArePaidFor(GameTestHelper helper) {
        for (Item item : List.of(ModItems.TESLA_GAUNTLET.get(), ModItems.TEMPEST_MAUL.get())) {
            Player player = player(helper);
            ItemStack stack = hold(player, item, 6);
            for (int i = 0; i < 3; i++) {
                press(player, 5);
            }
            helper.assertTrue(StormCharge.get(stack) == 3, item + ": three short presses cost three charge, not " + (6 - StormCharge.get(stack)));
            press(player, 40);
            helper.assertTrue(StormCharge.get(stack) == 1, item + ": two seconds in one press cost two");
            startPressing(player, 20);
            helper.assertTrue(StormCharge.get(stack) == 0 && player.isUsingItem(), item + ": the last charge lasts its whole second");
            player.tick();
            helper.assertFalse(player.isUsingItem(), item + ": ...and then it cuts out");
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void sneakingGauntletArcsAllAround(GameTestHelper helper) {
        Player player = player(helper);
        player.setShiftKeyDown(true);
        ItemStack gauntlet = hold(player, ModItems.TESLA_GAUNTLET.get(), 6);
        press(player, 5);
        helper.assertTrue(StormCharge.get(gauntlet) == 6 && !player.isUsingItem(), "With nobody around, nothing is spent");

        List<Zombie> zombies = List.of(helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(0, 2, 0)),
                helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 4)));
        press(player, 5);
        helper.assertTrue(StormCharge.get(gauntlet) == 4, "One charge for each zombie, not " + (6 - StormCharge.get(gauntlet)));
        for (Zombie zombie : zombies) {
            helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth() && zombie.hasEffect(ModEffects.STATIC_CHARGE), "Both are hurt and charged");
        }
        helper.assertTrue(player.getCooldowns().isOnCooldown(gauntlet.getItem()), "...then it needs a moment");

        ItemStack jar = hold(player, ModItems.LEYDEN_JAR.get(), 6);
        press(player, 5);
        helper.assertTrue(StormCharge.get(jar) == 6, "A Leyden Jar only stores charge");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void aWeaponAboutToBreakIsNotThrown(GameTestHelper helper) {
        for (Item item : List.of(ModItems.STORMCALLER_HAMMER.get(), ModItems.TEMPEST_MAUL.get())) {
            Player player = player(helper);
            ItemStack stack = hold(player, item, 3);
            stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(ModEnchantments.RECALL), 1);
            // The maul flies on a plain press: it is thrown sneaking.
            player.setShiftKeyDown(item == ModItems.TEMPEST_MAUL.get());

            stack.setDamageValue(stack.getMaxDamage() - 1);
            press(player, StormcallerHammerItem.THROW_THRESHOLD + 2);
            helper.assertTrue(player.getMainHandItem() == stack && !stack.isEmpty(), item + ": on its last use it stays in the hand");
            helper.assertTrue(thrown(helper, player).isEmpty(), item + ": ...and nothing flies off");

            stack.setDamageValue(stack.getMaxDamage() - 2);
            press(player, StormcallerHammerItem.THROW_THRESHOLD + 2);
            List<ThrownStormHammer> thrown = thrown(helper, player);
            helper.assertTrue(thrown.size() == 1 && thrown.getFirst().getWeapon().is(item), item + ": with a use to spare it is thrown");
            helper.assertTrue(player.getMainHandItem().isEmpty(), item + ": ...out of the hand");
            thrown.forEach(ThrownStormHammer::discard);
        }
        helper.succeed();
    }

    private static List<ThrownStormHammer> thrown(GameTestHelper helper, Player player) {
        return helper.getLevel().getEntitiesOfClass(ThrownStormHammer.class, player.getBoundingBox().inflate(4.0), hammer -> hammer.getOwner() == player);
    }

    @GameTest(template = PLATFORM)
    public static void theSameTraitOnTwoPiecesAddsUp(GameTestHelper helper) {
        Player player = player(helper);
        double bare = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        ItemStack helmet = new ItemStack(Items.IRON_HELMET);
        ItemStack boots = new ItemStack(Items.IRON_BOOTS);
        ThunderforgedTraits.apply(helmet, ThunderforgedTraits.Trait.FLEET);
        ThunderforgedTraits.apply(boots, ThunderforgedTraits.Trait.FLEET);

        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        player.tick();
        assertSpeed(helper, player, bare * 1.10, "Two Fleet pieces are 10% faster");
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        player.tick();
        assertSpeed(helper, player, bare * 1.05, "Taking one off leaves the other's 5%");
        helper.succeed();
    }

    private static void assertSpeed(GameTestHelper helper, Player player, double expected, String message) {
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(Math.abs(speed - expected) < 1.0E-6, message + " (" + expected + "), not " + speed);
    }

    @GameTest(template = PLATFORM)
    public static void aChargedCreatureDoesNotKeepItsAttackerInMemory(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        WeakReference<Player> attacker = shockAndLeave(helper, zombie);
        for (int i = 0; i < 5 && attacker.get() != null; i++) {
            System.gc();
        }
        helper.assertTrue(attacker.get() == null, "The player who left (and their world with them) is still in memory");
        helper.assertTrue(StormArcs.chargedBy(zombie) == null, "...so the charge has no one to credit any more");
        helper.succeed();
    }

    /** Its own method, so that nothing here holds on to the player afterwards. */
    private static WeakReference<Player> shockAndLeave(GameTestHelper helper, Zombie zombie) {
        Player player = player(helper);
        StormArcs.charge(helper.getLevel(), zombie, player, StormArcs.STATIC_CHARGE_DURATION);
        return new WeakReference<>(player);
    }

    /** Real steps, as the boots see them: 40 blocks of copper floor make one charge. */
    @GameTest(template = PLATFORM)
    public static void bootsCountRealBlocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.CONDUCTOR_CHESTPLATE.get()));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.CONDUCTOR_BOOTS.get()));
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.COPPER_BLOCK);
        Vec3 feet = helper.absoluteVec(new Vec3(2.25, 2.0, 2.5));
        player.setPos(feet.x, feet.y, feet.z);
        player.setOnGround(true);
        FaradaySuit.tick(level, player);
        for (int step = 1; step <= 78; step++) {
            player.setPos(feet.x + (step % 2) * 0.5, feet.y, feet.z);
            FaradaySuit.tick(level, player);
        }
        helper.assertTrue(StormCharge.get(FaradaySuit.chestplate(player)) == 0, "39 blocks aren't enough");
        for (int step = 1; step <= 4; step++) {
            player.setPos(feet.x + (step % 2) * 0.5, feet.y, feet.z);
            FaradaySuit.tick(level, player);
        }
        helper.assertTrue(StormCharge.get(FaradaySuit.chestplate(player)) == 1, "41 blocks make one charge");
        helper.succeed();
    }

    /** The fire a bolt lights under a lightning-proof player goes out, and so do they. */
    @GameTest(template = PLATFORM)
    public static void lightningProofGearDoesNotBurn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos spot = new BlockPos(2, 2, 2);
        Vec3 feet = helper.absoluteVec(Vec3.atBottomCenterOf(spot));
        player.setPos(feet.x, feet.y, feet.z);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STORMCALLER_HAMMER.get()));
        helper.setBlock(spot, Blocks.FIRE);
        player.igniteForSeconds(8.0F);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        helper.assertTrue(bolt != null && EventHooks.onEntityStruckByLightning(player, bolt), "The hammer's wielder is lightning-proof");
        helper.assertBlockNotPresent(Blocks.FIRE, spot);
        helper.assertTrue(player.getRemainingFireTicks() <= 0, "...and doesn't keep burning");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void chargedHammersBiteStormSpirits(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        LivingEntity wisp = helper.spawnWithNoFreeWill(ModEntities.STORM_WISP.get(), CENTER);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        for (Item item : List.of(ModItems.STORMCALLER_HAMMER.get(), ModItems.TEMPEST_MAUL.get())) {
            ItemStack hammer = new ItemStack(item);
            player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
            helper.assertTrue(meleeDamage(player, wisp) == 8.0F, "An empty hammer hits a wisp like anything else");
            StormCharge.set(hammer, 2);
            helper.assertTrue(meleeDamage(player, wisp) == 12.0F, "A charged one deals 50% more");
            helper.assertTrue(meleeDamage(player, zombie) == 8.0F, "...but only to storm spirits");
        }
        helper.succeed();
    }

    /** What an 8-damage hit by {@code attacker} becomes once every listener has had its say. */
    private static float meleeDamage(Player attacker, LivingEntity target) {
        LivingIncomingDamageEvent event = new LivingIncomingDamageEvent(target,
                new DamageContainer(attacker.level().damageSources().playerAttack(attacker), 8.0F));
        return NeoForge.EVENT_BUS.post(event).getAmount();
    }

    /** Wraiths get their Tempest Core from this rule, the Tempest Elemental from its loot table: one each. */
    @GameTest(template = PLATFORM, batch = "tempest_cores")
    public static void oneTempestCoreEach(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StormFront front = StormFront.get(level.getServer());
        StormTier before = front.getTier();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        try {
            front.setTier(StormTier.TEMPEST);
            helper.assertTrue(coresAdded(level, player, ModEntities.ARC_WRAITH.get()) == 1, "A wraith killed in a Tempest drops a core");
            helper.assertTrue(coresAdded(level, player, ModEntities.TEMPEST_ELEMENTAL.get()) == 0, "The elemental gets no second one");
        } finally {
            front.setTier(before);
        }
        helper.succeed();
    }

    private static int coresAdded(ServerLevel level, Player killer, EntityType<? extends LivingEntity> type) {
        List<ItemEntity> drops = new ArrayList<>();
        TempestCoreDrops.onLivingDrops(new LivingDropsEvent(type.create(level), level.damageSources().playerAttack(killer), drops, true));
        return drops.size();
    }
}
