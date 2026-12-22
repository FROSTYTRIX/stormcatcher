package net.frostytrix.stormcatcher.item;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Stormcaller Hammer reforged around a Tempest Core (smithing: Tempest Core + hammer + netherite ingot). It keeps
 * everything the hammer does in combat (charged arcs, overloads, Thunderclap, lightning immunity) and holds
 * {@link #BASE_CAPACITY} charge, plus one per Capacitance level.
 * <ul>
 *     <li>Hold use, Flight: spin the maul and fly where you look, for one charge a second, paid as each second starts.</li>
 *     <li>Sneak-use, Sky Barrage: {@link #BARRAGE_COST} charge for five bolts around the point you aim at.</li>
 *     <li>With Recall: a held sneaking press throws the maul (it strikes, calls a bolt and flies back); a sneaking tap
 *     still calls the barrage, on release.</li>
 * </ul>
 */
public class TempestMaulItem extends StormcallerHammerItem {
    public static final int BASE_CAPACITY = 12;
    public static final int BARRAGE_COST = 4;
    public static final double FLIGHT_SPEED = 0.9;
    public static final int FLIGHT_DRAIN_TICKS = 20;
    private static final int BARRAGE_COOLDOWN = 100;
    private static final double BARRAGE_RADIUS = 3.0;
    private static final int USE_DURATION = 72000;
    private static final int DURABILITY = 2048;
    /**
     * Players holding a sneaking Recall press (throw or barrage), not flying. Each side keeps its own players; in
     * singleplayer both sides are threads of one game, so the set is locked.
     */
    private static final Set<Player> THROWING = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    public TempestMaulItem(Properties properties) {
        super(properties);
    }

    public static Item.Properties createMaulProperties() {
        return new Item.Properties()
                .durability(DURABILITY)
                .rarity(Rarity.EPIC)
                .fireResistant()
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE,
                                new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 9.0, AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED,
                                new AttributeModifier(BASE_ATTACK_SPEED_ID, -3.0, AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .build());
    }

    @Override
    public int getCapacity(ItemStack stack) {
        return BASE_CAPACITY + ModEnchantments.level(stack, ModEnchantments.CAPACITANCE);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            if (hasRecall(stack)) {
                // Recall: a sneaking tap still calls the barrage (on release); a held sneaking press throws the maul.
                THROWING.add(player);
                player.startUsingItem(hand);
                return InteractionResultHolder.consume(stack);
            }
            return barrage(level, player, hand, stack);
        }
        THROWING.remove(player);
        if (StormCharge.get(stack) <= 0) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("item.stormcatcher.stormcaller_hammer.insufficient_charge", 1)
                        .withStyle(ChatFormatting.RED), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_DURATION;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPEAR;
    }

    /**
     * Flight runs on both sides: the client moves its own player, the server spends the charge. The riptide spin it
     * keeps up hits whatever it flies into, and also tells the server this player is not hovering illegally.
     */
    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remainingUseDuration) {
        if (!(user instanceof Player player) || THROWING.contains(player)) {
            return;
        }
        int flown = USE_DURATION - remainingUseDuration;
        if (flown % FLIGHT_DRAIN_TICKS == 0 && !payForFlight(level, stack)) {
            player.stopUsingItem();
            return;
        }
        fly(player, stack);
        if (level instanceof ServerLevel serverLevel) {
            StormArcs.burst(serverLevel, player.position().add(0.0, 1.0, 0.0), 2, 0.3);
        }
    }

    /** The next second of flight: the server spends the charge, the client only checks that there is some. */
    private static boolean payForFlight(Level level, ItemStack stack) {
        return level.isClientSide ? StormCharge.get(stack) > 0 : StormCharge.extract(stack, 1) > 0;
    }

    /** A Recall throw-or-barrage press ends: long enough throws the maul, a tap calls the barrage. Flight just stops. */
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player) || !THROWING.remove(player)) {
            return;
        }
        if (getUseDuration(stack, entity) - timeLeft >= THROW_THRESHOLD) {
            throwWeapon(level, player, stack);
        } else {
            barrage(level, player, entity.getUsedItemHand(), stack);
        }
    }

    /** One tick of flight along the player's look. */
    public static void fly(Player player, ItemStack stack) {
        player.setDeltaMovement(player.getLookAngle().scale(FLIGHT_SPEED));
        player.resetFallDistance();
        player.startAutoSpinAttack(3, 8.0F, stack);
        player.hasImpulse = true;
    }

    /** Sky Barrage: an artificial bolt where the player aims and four around it. */
    private InteractionResultHolder<ItemStack> barrage(Level level, Player player, InteractionHand hand, ItemStack stack) {
        if (StormCharge.get(stack) < BARRAGE_COST) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("item.stormcatcher.stormcaller_hammer.insufficient_charge", BARRAGE_COST)
                        .withStyle(ChatFormatting.RED), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        Vec3 center = strikeTarget(level, player, StormcatcherConfig.HAMMER_CALL_RANGE.get());
        if (center == null) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("item.stormcatcher.stormcaller_hammer.no_target").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (level instanceof ServerLevel serverLevel) {
            barrageAt(serverLevel, player, center);
            StormCharge.extract(stack, BARRAGE_COST);
            stack.hurtAndBreak(4, player, LivingEntity.getSlotForHand(hand));
        }
        player.getCooldowns().addCooldown(this, BARRAGE_COOLDOWN);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Five artificial bolts: on {@code center} and on four points around it. Returns how many fell. */
    public static int barrageAt(ServerLevel level, Player player, Vec3 center) {
        int fallen = 0;
        double[][] offsets = {{0, 0}, {BARRAGE_RADIUS, 0}, {-BARRAGE_RADIUS, 0}, {0, BARRAGE_RADIUS}, {0, -BARRAGE_RADIUS}};
        for (double[] offset : offsets) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(center.add(offset[0], 0.0, offset[1]));
                bolt.setCause(player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
                bolt.addTag(LightningEvents.ARTIFICIAL_BOLT_TAG);
                level.addFreshEntity(bolt);
                fallen++;
            }
        }
        return fallen;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int charge = StormCharge.get(stack);
        MutableComponent pips = Component.empty();
        for (int i = 0; i < StormCharge.capacity(stack); i++) {
            pips.append(Component.literal(i < charge ? "⚡" : "·").withStyle(i < charge ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("item.stormcatcher.stormcaller_hammer.charge", pips).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.stormcatcher.tempest_maul.tooltip.flight").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.tempest_maul.tooltip.barrage", BARRAGE_COST).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.stormcaller_hammer.tooltip.strike").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.stormcaller_hammer.tooltip.thunderclap").withStyle(ChatFormatting.GRAY));
        if (hasRecall(stack)) {
            tooltip.add(Component.translatable("item.stormcatcher.tempest_maul.tooltip.recall").withStyle(ChatFormatting.GRAY));
        }
    }
}
