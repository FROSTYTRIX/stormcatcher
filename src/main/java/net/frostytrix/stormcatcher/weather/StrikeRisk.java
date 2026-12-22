package net.frostytrix.stormcatcher.weather;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * How likely lightning is to seek a player out right now, in five steps, from {@link ConductiveStrikes#strikeChance}: the
 * Conductor Helmet shows it on screen. It reads only what the client also knows (gear, effects, weather, the storm's
 * tier as last sent by the server), so both sides agree.
 */
public enum StrikeRisk {
    NONE(ChatFormatting.GRAY),
    LOW(ChatFormatting.GREEN),
    MODERATE(ChatFormatting.YELLOW),
    HIGH(ChatFormatting.GOLD),
    EXTREME(ChatFormatting.RED);

    /** Average seconds between strikes above which the risk is low, moderate and high. */
    public static final double LOW_SECONDS = 600.0;
    public static final double MODERATE_SECONDS = 120.0;
    public static final double HIGH_SECONDS = 30.0;

    private final ChatFormatting color;

    StrikeRisk(ChatFormatting color) {
        this.color = color;
    }

    public ChatFormatting color() {
        return color;
    }

    public Component displayName() {
        return Component.translatable("strike_risk.stormcatcher." + name().toLowerCase(Locale.ROOT)).withStyle(color);
    }

    /** The risk for {@code player} under a storm of {@code tier}; {@link #NONE} unless it thunders on them. */
    public static StrikeRisk of(Player player, StormTier tier) {
        if (!player.level().isThundering() || !DryStorms.reaches(player.level(), BlockPos.containing(player.getEyePosition()))) {
            return NONE;
        }
        return fromChance(ConductiveStrikes.strikeChance(player, tier));
    }

    /** Buckets a per-tick strike chance by the average time between strikes. */
    public static StrikeRisk fromChance(double chancePerTick) {
        if (chancePerTick <= 0.0) {
            return NONE;
        }
        double seconds = 1.0 / (chancePerTick * 20.0);
        if (seconds > LOW_SECONDS) {
            return LOW;
        }
        if (seconds > MODERATE_SECONDS) {
            return MODERATE;
        }
        return seconds > HIGH_SECONDS ? HIGH : EXTREME;
    }
}
