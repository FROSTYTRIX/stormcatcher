package net.frostytrix.stormcatcher.client;

import net.frostytrix.stormcatcher.network.CloudJumpPayload;
import net.frostytrix.stormcatcher.registry.ModAttachments;
import net.frostytrix.stormcatcher.weather.CloudJump;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Client half of the Cloud in a Bottle: a fresh press of jump in mid-air launches the player at once (the client owns
 * its own movement) and tells the server, which validates the jump and resets the fall.
 */
public final class CloudJumpHandler {
    private static final CloudJump.Trigger TRIGGER = new CloudJump.Trigger();

    private CloudJumpHandler() {
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            TRIGGER.reset();
            return;
        }
        CloudJump.land(player);
        boolean pressed = TRIGGER.update(player.onGround(), minecraft.options.keyJump.isDown());
        if (pressed && minecraft.screen == null && CloudJump.canJump(player)) {
            player.setData(ModAttachments.CLOUD_JUMP_USED, true);
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, CloudJump.JUMP_VELOCITY, motion.z);
            player.resetFallDistance();
            for (int i = 0; i < 8; i++) {
                player.level().addParticle(ParticleTypes.CLOUD, player.getRandomX(0.6), player.getY(), player.getRandomZ(0.6), 0.0, -0.05, 0.0);
            }
            PacketDistributor.sendToServer(CloudJumpPayload.INSTANCE);
        }
    }
}
