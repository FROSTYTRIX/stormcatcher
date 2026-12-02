package net.frostytrix.stormcatcher.util;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.item.LeydenJarItem;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Stored charge doesn't keep forever. Charged gear carried by a player is stamped with the day; when it comes back to a
 * player after spending whole days elsewhere (a chest, an item frame, the ground), it has leaked {@link #LEAK_PER_DAY}
 * charge per full day away. Leyden Jars, and gear lined with fulgurite glass (see {@code InsulatingRecipe}), are insulated
 * and never leak. Turned off with {@code chargeLeakage}.
 */
public final class ChargeLeakage {
    public static final long DAY = 24000L;
    public static final int LEAK_PER_DAY = 1;
    private static final int CHECK_INTERVAL = 100;

    private ChargeLeakage() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || player.tickCount % CHECK_INTERVAL != 0 || !StormcatcherConfig.CHARGE_LEAKAGE.get()) {
            return;
        }
        long now = player.level().getGameTime();
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (leaks(stack)) {
                settle(stack, now);
            }
        }
    }

    /** Charged gear that leaks: everything that stores charge but a Leyden Jar or gear lined with fulgurite glass. */
    public static boolean leaks(ItemStack stack) {
        return StormCharge.holdsCharge(stack) && !(stack.getItem() instanceof LeydenJarItem) && !stack.has(ModDataComponents.INSULATED.get());
    }

    /** Stamps {@code stack} with today and takes what leaked since its last stamp. Returns the charge lost. */
    public static int settle(ItemStack stack, long gameTime) {
        long today = gameTime / DAY;
        Long stamp = stack.get(ModDataComponents.CHARGE_STAMP.get());
        if (stamp != null && today <= stamp) {
            return 0;
        }
        stack.set(ModDataComponents.CHARGE_STAMP.get(), today);
        if (stamp == null) {
            return 0;
        }
        long daysAway = today - stamp - 1;
        return daysAway > 0 ? StormCharge.extract(stack, (int) Math.min(Integer.MAX_VALUE, daysAway * LEAK_PER_DAY)) : 0;
    }
}
