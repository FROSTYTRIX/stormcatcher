package net.frostytrix.stormcatcher.client;

import net.frostytrix.stormcatcher.weather.Foreshadowing;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * The gathering gloom: in the last minutes before a thunderstorm the overworld's fog and horizon darken a little more
 * each moment (see {@link Foreshadowing#gloom}), until the rain takes over the sky.
 */
public final class GloomHandler {
    private GloomHandler() {
    }

    public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != Level.OVERWORLD || level.isRaining()) {
            return;
        }
        float gloom = Foreshadowing.gloom(Foreshadowing.clientTicksUntilStorm());
        if (gloom <= 0.0F) {
            return;
        }
        float keep = 1.0F - gloom;
        event.setRed(event.getRed() * keep);
        event.setGreen(event.getGreen() * keep);
        event.setBlue(event.getBlue() * keep);
    }
}
