package net.frostytrix.stormcatcher.client;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.item.FaradaySuit;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.StrikeRisk;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * The Conductor Helmet's readout: while you wear it, a line in the top-left corner tells your current lightning-strike
 * risk (see {@link StrikeRisk}), coloured from green to red. Hidden with the rest of the HUD (F1) and under the debug
 * screen.
 */
public final class StrikeRiskHud {
    public static final ResourceLocation ID = Stormcatcher.id("strike_risk");
    private static final int MARGIN = 4;

    private StrikeRiskHud() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.getDebugOverlay().showDebugScreen() || !FaradaySuit.hasHelmet(player)) {
            return;
        }
        StrikeRisk risk = StrikeRisk.of(player, StormFront.clientTier());
        Component line = Component.translatable("strike_risk.stormcatcher.label", risk.displayName());
        graphics.drawString(minecraft.font, line, MARGIN, MARGIN, 0xFFFFFF, true);
    }
}
