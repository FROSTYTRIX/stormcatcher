package net.frostytrix.stormcatcher.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Captured storm air. Anywhere in the inventory, it grants one extra jump in mid-air per flight; see
 * {@link net.frostytrix.stormcatcher.weather.CloudJump}.
 */
public class CloudInABottleItem extends Item {
    public CloudInABottleItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.cloud_in_a_bottle.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
