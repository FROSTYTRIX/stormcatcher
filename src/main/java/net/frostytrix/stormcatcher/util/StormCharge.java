package net.frostytrix.stormcatcher.util;

import net.frostytrix.stormcatcher.item.ChargeStorageItem;
import net.frostytrix.stormcatcher.item.LeydenJarItem;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Reads, writes and moves storm charge stored on {@link ChargeStorageItem} stacks. */
public final class StormCharge {
    private StormCharge() {
    }

    public static boolean holdsCharge(ItemStack stack) {
        return stack.getItem() instanceof ChargeStorageItem;
    }

    public static int capacity(ItemStack stack) {
        return stack.getItem() instanceof ChargeStorageItem storage ? storage.getCapacity(stack) : 0;
    }

    public static int get(ItemStack stack) {
        return Mth.clamp(stack.getOrDefault(ModDataComponents.STORM_CHARGE.get(), 0), 0, capacity(stack));
    }

    public static void set(ItemStack stack, int charge) {
        if (holdsCharge(stack)) {
            stack.set(ModDataComponents.STORM_CHARGE.get(), Mth.clamp(charge, 0, capacity(stack)));
        }
    }

    /** 0..1 fill level; drives item bars and the "charged" model overrides. */
    public static float fraction(ItemStack stack) {
        int capacity = capacity(stack);
        return capacity <= 0 ? 0.0F : get(stack) / (float) capacity;
    }

    public static int space(ItemStack stack) {
        return capacity(stack) - get(stack);
    }

    /** Adds up to {@code amount} charge and returns how much was actually accepted. */
    public static int insert(ItemStack stack, int amount) {
        int accepted = Math.max(0, Math.min(amount, space(stack)));
        if (accepted > 0) {
            set(stack, get(stack) + accepted);
        }
        return accepted;
    }

    /** Removes up to {@code amount} charge and returns how much was actually taken. */
    public static int extract(ItemStack stack, int amount) {
        int taken = Math.max(0, Math.min(amount, get(stack)));
        if (taken > 0) {
            set(stack, get(stack) - taken);
        }
        return taken;
    }

    /** Fills the Leyden Jars in a player's inventory, first slot first. Returns the charge stored. */
    public static int storeInJars(Player player, int amount) {
        Inventory inventory = player.getInventory();
        int remaining = amount;
        for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof LeydenJarItem) {
                remaining -= insert(stack, remaining);
            }
        }
        return amount - remaining;
    }

    /** Drains the Leyden Jars in a player's inventory, first slot first. Returns the charge taken. */
    public static int drawFromJars(Player player, int amount) {
        Inventory inventory = player.getInventory();
        int remaining = amount;
        for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.getItem() instanceof LeydenJarItem) {
                remaining -= extract(stack, remaining);
            }
        }
        return amount - remaining;
    }
}
