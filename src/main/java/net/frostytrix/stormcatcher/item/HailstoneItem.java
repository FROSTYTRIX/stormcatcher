package net.frostytrix.stormcatcher.item;

import java.util.List;
import net.frostytrix.stormcatcher.entity.Hailstone;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Supercell hail. Thrown like a snowball, it stings for half a heart; four make a block of ice. Left lying on the ground
 * it melts away within a minute.
 */
public class HailstoneItem extends Item implements ProjectileItem {
    /** Ticks a dropped hailstone survives before melting (a normal item lasts 6000). */
    public static final int MELT_TICKS = 1200;

    public HailstoneItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL,
                0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!level.isClientSide) {
            Hailstone hailstone = new Hailstone(level, player);
            hailstone.setItem(stack);
            hailstone.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.5F, 1.0F);
            level.addFreshEntity(hailstone);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        Hailstone hailstone = new Hailstone(level, pos.x(), pos.y(), pos.z());
        hailstone.setItem(stack);
        return hailstone;
    }

    @Override
    public int getEntityLifespan(ItemStack stack, Level level) {
        return MELT_TICKS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.hailstone.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
