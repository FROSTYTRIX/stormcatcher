package net.frostytrix.stormcatcher.client;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.item.ThunderforgedTraits;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.frostytrix.stormcatcher.util.ChargeLeakage;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Tooltip lines the mod adds across items: Storm Rockets, Thunderforged gear, insulating (leather) armour, insulated and
 * galvanized gear, and the reminder that charged gear leaks while stored.
 */
public final class StormcatcherTooltips {
    private StormcatcherTooltips() {
    }

    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.has(ModDataComponents.STORM_ROCKET.get())) {
            event.getToolTip().add(Component.translatable("item.stormcatcher.storm_rocket.tooltip").withStyle(ChatFormatting.AQUA));
        }
        String trait = stack.get(ModDataComponents.THUNDERFORGED.get());
        if (trait != null) {
            ThunderforgedTraits.Trait.byId(trait).ifPresent(forged -> event.getToolTip().add(
                    Component.translatable("item.stormcatcher.thunderforged.tooltip", forged.displayName()).withStyle(ChatFormatting.GOLD)));
        }
        if (stack.is(ModTags.INSULATING_GEAR)) {
            event.getToolTip().add(Component.translatable("item.stormcatcher.insulating.tooltip").withStyle(ChatFormatting.DARK_AQUA));
        }
        if (stack.has(ModDataComponents.INSULATED.get())) {
            event.getToolTip().add(Component.translatable("item.stormcatcher.insulated.tooltip").withStyle(ChatFormatting.DARK_AQUA));
        }
        if (stack.has(ModDataComponents.GALVANIZED.get())) {
            event.getToolTip().add(Component.translatable("item.stormcatcher.galvanized.tooltip").withStyle(ChatFormatting.DARK_AQUA));
        }
        if (ChargeLeakage.leaks(stack) && StormcatcherConfig.SPEC.isLoaded() && StormcatcherConfig.CHARGE_LEAKAGE.get()) {
            event.getToolTip().add(Component.translatable("item.stormcatcher.leaks.tooltip").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
