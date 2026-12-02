package net.frostytrix.stormcatcher.item;

import net.minecraft.world.item.ItemStack;

/**
 * An item that keeps storm charge in the {@code stormcatcher:storm_charge} component. Read and write it through
 * {@link net.frostytrix.stormcatcher.util.StormCharge}, which clamps every value to {@link #getCapacity(ItemStack)}.
 */
public interface ChargeStorageItem {
    /** Maximum charge this particular stack can hold (it may depend on its enchantments). */
    int getCapacity(ItemStack stack);
}
