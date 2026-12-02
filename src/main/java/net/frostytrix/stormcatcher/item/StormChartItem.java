package net.frostytrix.stormcatcher.item;

import java.util.List;
import net.frostytrix.stormcatcher.block.StormBarometerBlock;
import net.frostytrix.stormcatcher.weather.Wind;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A storm chaser's chart: the barometer's forecast, the wind and the last strike nearby, on a sheet you carry. Use it to
 * read it (three lines in chat). Meteorologists sell them.
 */
public class StormChartItem extends Item {
    private static final int COOLDOWN = 20;

    public StormChartItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack chart = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            for (Component line : read(serverLevel, player)) {
                player.sendSystemMessage(line);
            }
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        return InteractionResultHolder.sidedSuccess(chart, level.isClientSide);
    }

    /** The chart's three lines for {@code player}: forecast and pressure, wind, and the last strike nearby. */
    public static List<Component> read(ServerLevel level, Player player) {
        Wind.State wind = Wind.current(level);
        Component windLine = wind.strength() <= 0.0F
                ? Component.translatable("item.stormcatcher.storm_chart.calm").withStyle(ChatFormatting.GRAY)
                : Component.translatable("item.stormcatcher.storm_chart.wind", wind.directionName(), Math.round(wind.strength() * 100.0F))
                        .withStyle(ChatFormatting.AQUA);
        return List.of(
                Component.translatable("block.stormcatcher.storm_barometer.reading", StormBarometerBlock.pressure(level),
                        StormBarometerBlock.forecast(level)),
                windLine,
                StormBarometerBlock.strikeReport(level, player.blockPosition()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.storm_chart.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
