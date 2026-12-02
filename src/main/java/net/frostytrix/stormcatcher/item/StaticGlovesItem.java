package net.frostytrix.stormcatcher.item;

import java.util.List;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Wool-and-copper gloves that harvest everyday static. Held in either hand, they soak up a player's dry static the moment
 * it builds to a crackle (see {@link net.frostytrix.stormcatcher.weather.DryStatic}) as one charge, up to
 * {@link #CAPACITY}, and they let you touch iron doors without a zap. Use them to pour their charge into the Leyden Jars
 * you carry: a tiny source of charge that needs no storm.
 */
public class StaticGlovesItem extends Item implements ChargeStorageItem {
    public static final int CAPACITY = 4;

    public StaticGlovesItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getCapacity(ItemStack stack) {
        return CAPACITY;
    }

    /** The gloves in {@code player}'s hands, off hand first, or an empty stack. */
    public static ItemStack held(Player player) {
        for (InteractionHand hand : new InteractionHand[] {InteractionHand.OFF_HAND, InteractionHand.MAIN_HAND}) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof StaticGlovesItem) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Soaks a full crackle of static into held gloves as one charge. False when there are none, or they are full. */
    public static boolean absorb(ServerLevel level, Player player) {
        ItemStack gloves = held(player);
        if (gloves.isEmpty() || StormCharge.insert(gloves, 1) <= 0) {
            return false;
        }
        StormArcs.burst(level, player.position().add(0.0, 1.0, 0.0), 6, 0.3);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.PLAYERS, 0.4F, 1.9F);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gloves = player.getItemInHand(hand);
        if (StormCharge.get(gloves) <= 0) {
            return InteractionResultHolder.pass(gloves);
        }
        if (level instanceof ServerLevel serverLevel) {
            int stored = StormCharge.storeInJars(player, StormCharge.get(gloves));
            if (stored <= 0) {
                player.displayClientMessage(Component.translatable("item.stormcatcher.static_gloves.no_jar").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(gloves);
            }
            StormCharge.extract(gloves, stored);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.PLAYERS, 0.6F, 1.4F);
            player.displayClientMessage(Component.translatable("item.stormcatcher.static_gloves.poured", stored).withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResultHolder.sidedSuccess(gloves, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.leyden_jar.charge", StormCharge.get(stack), StormCharge.capacity(stack))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.stormcatcher.static_gloves.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
