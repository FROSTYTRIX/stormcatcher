package net.frostytrix.stormcatcher.item;

import java.util.Map;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * What each piece of Conductor Armor does, and the full "Faraday Suit":
 * <ul>
 *     <li>Helmet: storm lightning seeking you gives a {@link net.frostytrix.stormcatcher.weather.ConductiveStrikes#WARNING_TICKS
 *     two-second warning} and falls where you stood.</li>
 *     <li>Chestplate: holds charge, and feeds it into a held Stormcaller Hammer.</li>
 *     <li>Leggings: +{@link #LEGGINGS_SPEED} speed while the chestplate holds charge.</li>
 *     <li>Boots: every {@link #STRIDE_PER_CHARGE} blocks walked on copper put one charge in the chestplate.</li>
 *     <li>Full set: lightning can't hurt you, natural strikes put {@link #SUIT_STRIKE_CHARGE} charge in the chestplate,
 *     and whatever hits you in melee is Static Charged.</li>
 * </ul>
 * Conductor Armor is copper, so storm lightning seeks it out: the suit turns that risk into charge.
 */
public final class FaradaySuit {
    public static final ResourceLocation LEGGINGS_SPEED_ID = Stormcatcher.id("conductor_leggings_speed");
    public static final double LEGGINGS_SPEED = 0.15;
    public static final float STRIDE_PER_CHARGE = 40.0F;
    public static final int SUIT_STRIKE_CHARGE = 4;
    private static final int HAMMER_FEED_INTERVAL = 20;
    /** Larger moves in one tick are teleports or mounts, not steps. */
    private static final double MAX_STEP = 2.0;

    private static final Map<Player, Stride> STRIDES = new WeakHashMap<>();

    /** Where a player stood at the last tick, and how far they walked on copper since the last charge. */
    private static final class Stride {
        private double x;
        private double z;
        private float onCopper;

        private Stride(Player player) {
            this.x = player.getX();
            this.z = player.getZ();
        }
    }

    private FaradaySuit() {
    }

    public static boolean hasHelmet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.CONDUCTOR_HELMET.get());
    }

    /** The worn Conductor Chestplate, or an empty stack. */
    public static ItemStack chestplate(LivingEntity entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        return chest.getItem() instanceof ConductorChestplateItem ? chest : ItemStack.EMPTY;
    }

    public static boolean isWearingFullSet(LivingEntity entity) {
        return hasHelmet(entity) && !chestplate(entity).isEmpty()
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.CONDUCTOR_LEGGINGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.CONDUCTOR_BOOTS.get());
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level() instanceof ServerLevel level) {
            tick(level, player);
        }
    }

    public static void tick(ServerLevel level, Player player) {
        ItemStack chest = chestplate(player);
        boolean charged = !chest.isEmpty() && StormCharge.get(chest) > 0;
        updateLeggingsSpeed(player, charged && player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.CONDUCTOR_LEGGINGS.get()));
        if (chest.isEmpty()) {
            STRIDES.remove(player);
            return;
        }
        if (player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.CONDUCTOR_BOOTS.get())) {
            Stride stride = STRIDES.computeIfAbsent(player, Stride::new);
            double step = Math.hypot(player.getX() - stride.x, player.getZ() - stride.z);
            stride.x = player.getX();
            stride.z = player.getZ();
            if (step > 0.0 && step < MAX_STEP && player.onGround() && !player.isPassenger() && level.getBlockState(player.getOnPos()).is(ModTags.CONDUCTOR_FLOOR)) {
                walkOnCopper(level, player, chest, (float) step);
            }
        }
        if (player.tickCount % HAMMER_FEED_INTERVAL == 0 && charged) {
            feedHammer(level, player, chest);
        }
    }

    /** Counts {@code distance} walked on copper; returns true when that completes a charge for the chestplate. */
    public static boolean walkOnCopper(ServerLevel level, Player player, ItemStack chest, float distance) {
        Stride stride = STRIDES.computeIfAbsent(player, Stride::new);
        stride.onCopper += distance;
        if (stride.onCopper < STRIDE_PER_CHARGE) {
            return false;
        }
        stride.onCopper -= STRIDE_PER_CHARGE;
        if (StormCharge.insert(chest, 1) <= 0) {
            return false;
        }
        StormArcs.burst(level, player.position().add(0.0, 0.2, 0.0), 8, 0.3);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.PLAYERS, 0.4F, 1.8F);
        return true;
    }

    private static void feedHammer(ServerLevel level, Player player, ItemStack chest) {
        for (ItemStack held : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            if (held.getItem() instanceof StormcallerHammerItem && StormCharge.space(held) > 0) {
                StormCharge.insert(held, StormCharge.extract(chest, 1));
                level.playSound(null, player.blockPosition(), ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.PLAYERS, 0.3F, 2.0F);
                return;
            }
        }
    }

    private static void updateLeggingsSpeed(Player player, boolean active) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        boolean present = speed.hasModifier(LEGGINGS_SPEED_ID);
        if (active && !present) {
            speed.addTransientModifier(new AttributeModifier(LEGGINGS_SPEED_ID, LEGGINGS_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (!active && present) {
            speed.removeModifier(LEGGINGS_SPEED_ID);
        }
    }

    /** A natural strike on a full suit: banks charge in the chestplate. Returns the charge stored. */
    public static int absorbStrike(LivingEntity wearer) {
        ItemStack chest = chestplate(wearer);
        return chest.isEmpty() ? 0 : StormCharge.insert(chest, SUIT_STRIKE_CHARGE);
    }

    /** The full suit Static Charges whatever strikes it in melee. */
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level() instanceof ServerLevel level && StormArcs.isMeleeHit(event.getSource())
                && event.getSource().getEntity() instanceof LivingEntity attacker && attacker != event.getEntity()
                && isWearingFullSet(event.getEntity())) {
            StormArcs.drawArc(level, StormArcs.center(event.getEntity()), StormArcs.center(attacker));
            StormArcs.charge(level, attacker, event.getEntity(), StormArcs.STATIC_CHARGE_DURATION);
        }
    }
}
