package net.frostytrix.stormcatcher.item;

import java.util.List;
import net.frostytrix.stormcatcher.block.StormBarometerBlock;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.weather.Wind;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** The Storm Barometer in the hand: use it in the air to read the forecast and the wind (two lines in chat). */
public class StormBarometerItem extends BlockItem {
    private static final int COOLDOWN = 20;

    public StormBarometerItem(Properties properties) {
        super(ModBlocks.STORM_BAROMETER.get(), properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            read(serverLevel).forEach(player::sendSystemMessage);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 0.5F, 1.2F);
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** What it says in the hand: the pressure and forecast, then the wind. */
    public static List<Component> read(ServerLevel level) {
        Wind.State wind = Wind.current(level);
        Component windLine = wind.strength() <= 0.0F
                ? Component.translatable("block.stormcatcher.weather_vane.still").withStyle(ChatFormatting.GRAY)
                : Component.translatable("block.stormcatcher.weather_vane.reading", wind.directionName(), Math.round(wind.strength() * 100.0F))
                        .withStyle(ChatFormatting.AQUA);
        return List.of(StormBarometerBlock.reading(level), windLine);
    }
}
