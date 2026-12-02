package net.frostytrix.stormcatcher.item;

import java.util.List;
import net.frostytrix.stormcatcher.entity.StormKite;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Franklin's experiment as a tool: use it to fly a {@link StormKite} on its string, use it again to reel it in.
 * The kite stays up only while this item is held.
 */
public class StormKiteItem extends Item {
    public StormKiteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            StormKite flying = StormKite.findFlownBy(serverLevel, player);
            if (flying != null) {
                flying.discard();
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 1.0F, 0.6F);
            } else if (!serverLevel.canSeeSky(player.blockPosition().above())) {
                player.displayClientMessage(Component.translatable("item.stormcatcher.storm_kite.no_sky").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(stack);
            } else {
                serverLevel.addFreshEntity(new StormKite(serverLevel, player));
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.8F, 0.6F);
                player.awardStat(Stats.ITEM_USED.get(this));
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.storm_kite.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
