package net.frostytrix.stormcatcher.item;

import java.util.List;
import net.frostytrix.stormcatcher.registry.ModArmorMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A piece of Conductor Armor. Each piece has its own trick (see {@link FaradaySuit}); the tooltip names it, plus the
 * full-set bonus.
 */
public class ConductorArmorItem extends ArmorItem {
    public static final int DURABILITY_MULTIPLIER = 15;

    public ConductorArmorItem(Type type, Properties properties) {
        super(ModArmorMaterials.CONDUCTOR, type, properties.durability(type.getDurability(DURABILITY_MULTIPLIER)));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.conductor_" + getType().getName() + ".tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.conductor_armor.set_bonus").withStyle(ChatFormatting.DARK_AQUA));
    }
}
