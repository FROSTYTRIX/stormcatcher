package net.frostytrix.stormcatcher.gametest;

import net.frostytrix.stormcatcher.registry.ModEffects;
import net.minecraft.core.BlockPos;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;

import java.lang.ref.WeakReference;
import java.util.List;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.entity.ThrownStormHammer;
import net.frostytrix.stormcatcher.item.StormcallerHammerItem;
import net.frostytrix.stormcatcher.item.ThunderforgedTraits;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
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
}
