package net.frostytrix.stormcatcher.item;

import java.util.List;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A charged electromagnet. Use it to switch it on or off. While on, anywhere in the inventory, it pulls dropped items and
 * experience within {@link #RADIUS} blocks to its holder (but never items they threw away themselves), burning one
 * charge every {@link #DRAIN_INTERVAL} ticks. It switches itself off when empty. Charge it like a Leyden Jar.
 * Sneak-use fires a magnetic pulse: for one charge, every creature within {@link #PULSE_RADIUS} blocks wearing or holding
 * metal (ungalvanized {@code #stormcatcher:conductive_gear}) is yanked toward you.
 */
public class ElectromagnetItem extends Item implements ChargeStorageItem {
    public static final int CAPACITY = 16;
    public static final double RADIUS = 8.0;
    /** One charge lasts 30 seconds of pulling. */
    public static final int DRAIN_INTERVAL = 600;
    private static final int PULL_INTERVAL = 4;
    public static final double PULSE_RADIUS = 10.0;
    public static final double PULSE_STRENGTH = 1.2;
    private static final int PULSE_COOLDOWN = 40;

    public ElectromagnetItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getCapacity(ItemStack stack) {
        return CAPACITY;
    }

    public static boolean isActive(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.MAGNET_ACTIVE.get(), false);
    }

    public static void setActive(ItemStack stack, boolean active) {
        if (active) {
            stack.set(ModDataComponents.MAGNET_ACTIVE.get(), true);
        } else {
            stack.remove(ModDataComponents.MAGNET_ACTIVE.get());
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            if (StormCharge.get(stack) <= 0) {
                return InteractionResultHolder.fail(stack);
            }
            if (level instanceof ServerLevel serverLevel) {
                if (pulse(serverLevel, player) > 0) {
                    StormCharge.extract(stack, 1);
                } else {
                    player.displayClientMessage(Component.translatable("item.stormcatcher.electromagnet.no_metal").withStyle(ChatFormatting.GRAY), true);
                }
            }
            player.getCooldowns().addCooldown(this, PULSE_COOLDOWN);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        boolean turnOn = !isActive(stack);
        if (turnOn && StormCharge.get(stack) <= 0) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("item.stormcatcher.electromagnet.empty").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            setActive(stack, turnOn);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    turnOn ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.4F, 1.8F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player) || !isActive(stack)) {
            return;
        }
        if (StormCharge.get(stack) <= 0) {
            setActive(stack, false);
            return;
        }
        if (player.isSpectator()) {
            return;
        }
        if (serverLevel.getGameTime() % DRAIN_INTERVAL == 0) {
            StormCharge.extract(stack, 1);
        }
        if (serverLevel.getGameTime() % PULL_INTERVAL == 0) {
            pull(serverLevel, player);
        }
    }

    /** Draws loose items and experience around {@code player} to their feet. Returns how many entities moved. */
    public static int pull(ServerLevel level, Player player) {
        AABB area = player.getBoundingBox().inflate(RADIUS);
        Vec3 feet = player.position();
        int moved = 0;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area,
                item -> item.isAlive() && !item.hasPickUpDelay() && item.getOwner() != player)) {
            moved += attract(level, item, feet);
        }
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, area, Entity::isAlive)) {
            moved += attract(level, orb, feet);
        }
        return moved;
    }

    /** The magnetic pulse: yanks every metal-clad creature around {@code player} toward them. Returns how many moved. */
    public static int pulse(ServerLevel level, Player player) {
        Vec3 center = player.position().add(0.0, 1.0, 0.0);
        List<LivingEntity> metal = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(PULSE_RADIUS),
                entity -> entity != player && entity.isAlive() && !entity.isSpectator() && ConductiveStrikes.conductivity(entity) > 0
                        && entity.distanceToSqr(player) <= PULSE_RADIUS * PULSE_RADIUS);
        for (LivingEntity entity : metal) {
            Vec3 pull = center.subtract(entity.position()).normalize().scale(PULSE_STRENGTH);
            entity.setDeltaMovement(entity.getDeltaMovement().add(pull.x, Math.max(0.25, pull.y), pull.z));
            entity.hurtMarked = true;
            StormArcs.drawArc(level, center, StormArcs.center(entity));
        }
        if (!metal.isEmpty()) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8F, 1.8F);
        }
        return metal.size();
    }

    private static int attract(ServerLevel level, Entity target, Vec3 feet) {
        if (target.position().distanceToSqr(feet) < 1.0) {
            return 0;
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + 0.2, target.getZ(), 2, 0.1, 0.1, 0.1, 0.0);
        target.teleportTo(feet.x, feet.y, feet.z);
        target.setDeltaMovement(Vec3.ZERO);
        return 1;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return isActive(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.leyden_jar.charge", StormCharge.get(stack), StormCharge.capacity(stack))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable(isActive(stack) ? "item.stormcatcher.electromagnet.on" : "item.stormcatcher.electromagnet.off")
                .withStyle(isActive(stack) ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.electromagnet.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.electromagnet.tooltip.pulse").withStyle(ChatFormatting.GRAY));
    }
}
