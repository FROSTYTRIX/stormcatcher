package net.frostytrix.stormcatcher.item;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import org.jetbrains.annotations.Nullable;

/**
 * A copper shield wired to catch the current. Raised just in time (within {@link #PARRY_TICKS} ticks of the shield coming
 * up), a block is a parry: the hit is absorbed as one charge (at most once every {@link #PARRY_COOLDOWN} ticks, up to
 * {@link #CAPACITY}) and an arc snaps back into the attacker. A sneaking melee hit with the shield in the off hand
 * spends all its charge on a Discharge Bash: {@link #BASH_DAMAGE_PER_CHARGE} extra damage per charge, a hard shove and
 * Static Charge. The charge is the shield's own and can't be poured out.
 */
public class StormShieldItem extends ShieldItem implements ChargeStorageItem {
    public static final int CAPACITY = 4;
    /** A shield blocks once raised for 5 ticks; a parry is a block within this many ticks of raising it. */
    public static final int PARRY_TICKS = 10;
    public static final int PARRY_COOLDOWN = 20;
    public static final float BASH_DAMAGE_PER_CHARGE = 2.0F;
    private static final double BASH_KNOCKBACK = 0.5;

    private static final Map<Player, Long> LAST_PARRY = new WeakHashMap<>();

    public StormShieldItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getCapacity(ItemStack stack) {
        return CAPACITY;
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return getDescriptionId();
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(ModItems.CHARGED_COPPER_INGOT.get());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return StormCharge.get(stack) > 0 || super.isFoil(stack);
    }

    /** A block with a Storm Shield raised just in time parries. */
    public static void onShieldBlock(LivingShieldBlockEvent event) {
        if (event.getBlocked() && event.getEntity() instanceof Player player && player.level() instanceof ServerLevel level
                && player.getUseItem().getItem() instanceof StormShieldItem && player.getTicksUsingItem() <= PARRY_TICKS) {
            LivingEntity attacker = event.getDamageSource().getEntity() instanceof LivingEntity living ? living : null;
            parry(level, player, player.getUseItem(), attacker);
        }
    }

    /** A parry: one charge into the shield and an arc back at {@code attacker}. False while the last parry is too recent. */
    public static boolean parry(ServerLevel level, Player player, ItemStack shield, @Nullable LivingEntity attacker) {
        long now = level.getGameTime();
        if (now - LAST_PARRY.getOrDefault(player, Long.MIN_VALUE / 2) < PARRY_COOLDOWN) {
            return false;
        }
        LAST_PARRY.put(player, now);
        StormCharge.insert(shield, 1);
        if (attacker != null && attacker != player && attacker.isAlive()) {
            StormArcs.drawArc(level, StormArcs.center(player), StormArcs.center(attacker));
            StormArcs.charge(level, attacker, player, StormArcs.STATIC_CHARGE_DURATION);
        }
        StormArcs.burst(level, player.getEyePosition().subtract(0.0, 0.4, 0.0), 12, 0.3);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 0.8F, 1.5F);
        return true;
    }

    /** Sneak-hitting with a charged Storm Shield in the off hand lands a Discharge Bash. */
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (StormArcs.isMeleeHit(event.getSource()) && event.getSource().getEntity() instanceof Player player && player.isShiftKeyDown()
                && player.level() instanceof ServerLevel level && player.getOffhandItem().getItem() instanceof StormShieldItem) {
            event.setAmount(bash(level, player, player.getOffhandItem(), event.getEntity(), event.getAmount()));
        }
    }

    /** Spends all of {@code shield}'s charge on {@code target}; returns the boosted damage (unchanged when empty). */
    public static float bash(ServerLevel level, Player player, ItemStack shield, LivingEntity target, float amount) {
        int charge = StormCharge.extract(shield, CAPACITY);
        if (charge <= 0) {
            return amount;
        }
        StormArcs.drawArc(level, StormArcs.center(player), StormArcs.center(target));
        StormArcs.burst(level, StormArcs.center(target), 20 + charge * 8, 0.6);
        target.knockback(BASH_KNOCKBACK * (1 + charge), player.getX() - target.getX(), player.getZ() - target.getZ());
        StormArcs.charge(level, target, player, StormArcs.STATIC_CHARGE_DURATION);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 1.0F, 0.8F);
        return amount + BASH_DAMAGE_PER_CHARGE * charge;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int charge = StormCharge.get(stack);
        MutableComponent pips = Component.empty();
        for (int i = 0; i < CAPACITY; i++) {
            pips.append(Component.literal(i < charge ? "⚡" : "·").withStyle(i < charge ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("item.stormcatcher.stormcaller_hammer.charge", pips).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.stormcatcher.storm_shield.tooltip.parry").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.storm_shield.tooltip.bash").withStyle(ChatFormatting.GRAY));
    }
}
