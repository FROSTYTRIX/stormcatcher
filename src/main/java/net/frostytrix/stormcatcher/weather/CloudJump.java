package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.registry.ModAttachments;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Cloud in a Bottle: one extra jump in mid-air per flight, and how to get one.
 * <p>
 * The client predicts the jump (it owns player movement) and sends {@code CloudJumpPayload}; the server re-checks the same
 * rules here, marks the jump spent and resets the fall distance, Terraria-style: the fall counts again from the top of
 * the cloud jump, so a jump used close to the ground lands safely. Landing restores the jump on each side.
 * <p>
 * A glass bottle used against nothing (so water bottling is untouched) captures a cloud above
 * {@link #CLOUD_ALTITUDE}, or anywhere under an open sky during a Supercell or Tempest.
 */
public final class CloudJump {
    public static final double JUMP_VELOCITY = 0.62;
    public static final int CLOUD_ALTITUDE = 192;

    private CloudJump() {
    }

    /**
     * Turns the raw jump key into cloud-jump requests. A press only counts once the key has been released in mid-air,
     * so the press (or the long hold) that started a normal jump from the ground never fires the cloud jump too.
     */
    public static final class Trigger {
        private boolean armed;

        /** Feeds one tick of input; returns true on a fresh press made while airborne. */
        public boolean update(boolean onGround, boolean jumpDown) {
            if (onGround) {
                armed = false;
                return false;
            }
            if (!jumpDown) {
                armed = true;
                return false;
            }
            if (armed) {
                armed = false;
                return true;
            }
            return false;
        }

        public void reset() {
            armed = false;
        }
    }

    public static boolean hasCloud(Player player) {
        return player.getInventory().hasAnyMatching(stack -> stack.is(ModItems.CLOUD_IN_A_BOTTLE.get()));
    }

    /** Whether {@code player} may cloud-jump right now. Shared by the client prediction and the server check. */
    public static boolean canJump(Player player) {
        return !player.onGround() && !player.isPassenger() && !player.getAbilities().flying && !player.isFallFlying()
                && !player.isInWater() && !player.isInLava() && !player.onClimbable()
                && !player.getData(ModAttachments.CLOUD_JUMP_USED) && hasCloud(player);
    }

    /** Server side of a jump: validates it, spends it, resets the fall and puffs a cloud. */
    public static boolean serverJump(Player player) {
        if (!canJump(player)) {
            return false;
        }
        player.setData(ModAttachments.CLOUD_JUMP_USED, true);
        player.resetFallDistance();
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 12, 0.3, 0.05, 0.3, 0.02);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREEZE_JUMP, SoundSource.PLAYERS, 0.6F, 1.4F);
        }
        return true;
    }

    /** Landing restores the jump. Called every tick on both sides. */
    public static void land(Player player) {
        if (player.onGround() && player.getData(ModAttachments.CLOUD_JUMP_USED)) {
            player.setData(ModAttachments.CLOUD_JUMP_USED, false);
        }
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide) {
            land(event.getEntity());
        }
    }

    public static boolean canBottle(Level level, Player player) {
        if (player.getY() >= CLOUD_ALTITUDE) {
            return true;
        }
        return StormFront.tier(level).atLeast(StormTier.SUPERCELL) && DryStorms.reaches(level, BlockPos.containing(player.getEyePosition()));
    }

    /** Fills a glass bottle with storm air instead of nothing, when the sky allows it. */
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        Level level = event.getLevel();
        if (!stack.is(Items.GLASS_BOTTLE) || !canBottle(level, player)
                || player.pick(player.blockInteractionRange(), 1.0F, true).getType() == HitResult.Type.BLOCK) {
            return;
        }
        if (!level.isClientSide) {
            player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, new ItemStack(ModItems.CLOUD_IN_A_BOTTLE.get())));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }
}
