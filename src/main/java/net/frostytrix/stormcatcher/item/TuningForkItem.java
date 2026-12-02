package net.frostytrix.stormcatcher.item;

import java.util.List;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A galvanized tuning fork. Ring it on a Bolt Beacon to remember it, then on a second beacon to link the two (see
 * {@link net.frostytrix.stormcatcher.block.BoltBeaconBlock}); ring it on a Tesla Tower and a Tesla Receiver to link
 * those (see {@link net.frostytrix.stormcatcher.block.TeslaTowerBlock}). It hums while it remembers a block.
 */
public class TuningForkItem extends Item {
    public TuningForkItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(ModDataComponents.BEACON_LINK.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        GlobalPos link = stack.get(ModDataComponents.BEACON_LINK.get());
        if (link == null) {
            tooltip.add(Component.translatable("item.stormcatcher.tuning_fork.tooltip").withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable("item.stormcatcher.tuning_fork.remembers", link.pos().getX(), link.pos().getY(), link.pos().getZ())
                    .withStyle(ChatFormatting.AQUA));
        }
    }
}
