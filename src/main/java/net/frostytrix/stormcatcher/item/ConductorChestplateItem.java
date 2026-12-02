package net.frostytrix.stormcatcher.item;

import java.util.List;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * The Conductor Chestplate is also a capacitor: it holds {@link #CAPACITY} charge, which it feeds into a held
 * Stormcaller Hammer and which powers the leggings' speed. Charge it like a Leyden Jar, or by walking on copper in
 * Conductor Boots.
 */
public class ConductorChestplateItem extends ConductorArmorItem implements ChargeStorageItem {
    public static final int CAPACITY = 8;

    public ConductorChestplateItem(Properties properties) {
        super(Type.CHESTPLATE, properties);
    }

    @Override
    public int getCapacity(ItemStack stack) {
        return CAPACITY;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.leyden_jar.charge", StormCharge.get(stack), StormCharge.capacity(stack))
                .withStyle(ChatFormatting.AQUA));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
