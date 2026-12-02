package net.frostytrix.stormcatcher.client;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.weather.ThunderTiming;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * Holds thunder back until sound could have travelled from the strike to the listener, so distant storms flash first
 * and rumble later. The rescheduled sound fires this event again when it plays; {@link #DELAYED} lets it through.
 */
public final class ThunderSoundHandler {
    private static final Set<SoundInstance> DELAYED = Collections.newSetFromMap(new WeakHashMap<>());

    private ThunderSoundHandler() {
    }

    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (sound == null || DELAYED.remove(sound) || !StormcatcherClientConfig.THUNDER_DELAY.get()
                || !sound.getLocation().equals(SoundEvents.LIGHTNING_BOLT_THUNDER.getLocation())) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 listener = minecraft.gameRenderer.getMainCamera().getPosition();
        int delay = ThunderTiming.delayTicks(listener.distanceTo(new Vec3(sound.getX(), sound.getY(), sound.getZ())));
        if (delay <= 0) {
            return;
        }
        DELAYED.add(sound);
        event.setSound(null);
        minecraft.getSoundManager().playDelayed(sound, delay);
    }
}
