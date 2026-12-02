package net.frostytrix.stormcatcher.event;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Sheep struck by lightning become Static Sheep (a saved entity tag; their fleece turns light blue). They crackle, and
 * shearing one by hand gives {@link #MIN_WOOL}-{@link #MAX_WOOL} Static Wool instead of plain wool: a glowing wool that
 * builds dry static twice as fast underfoot.
 */
public final class StaticSheep {
    public static final String TAG = Stormcatcher.MOD_ID + ".static_sheep";
    public static final int MIN_WOOL = 1;
    public static final int MAX_WOOL = 3;
    private static final int SPARK_INTERVAL = 30;

    private StaticSheep() {
    }

    public static boolean isStatic(Sheep sheep) {
        return sheep.getTags().contains(TAG);
    }

    /** Shears a Static Sheep by hand. The client still predicts the swing; the server does the shearing. */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Sheep sheep) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        ItemStack shears = event.getItemStack();
        if (isStatic(sheep) && shears.canPerformAction(ItemAbilities.SHEARS_HARVEST) && sheep.readyForShearing()) {
            shear(level, sheep, event.getEntity(), shears);
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** Shears {@code sheep} for Static Wool. Returns how much fell. */
    public static int shear(ServerLevel level, Sheep sheep, Player player, ItemStack shears) {
        sheep.setSheared(true);
        int count = MIN_WOOL + level.getRandom().nextInt(MAX_WOOL - MIN_WOOL + 1);
        for (int i = 0; i < count; i++) {
            sheep.spawnAtLocation(new ItemStack(ModItems.STATIC_WOOL.get()), 1.0F);
        }
        level.playSound(null, sheep, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, sheep.getX(), sheep.getY(0.7), sheep.getZ(), 12, 0.3, 0.3, 0.3, 0.05);
        sheep.gameEvent(GameEvent.SHEAR, player);
        shears.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
        return count;
    }

    /** Static Sheep crackle now and then. */
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Sheep sheep && sheep.tickCount % SPARK_INTERVAL == 0 && isStatic(sheep)
                && sheep.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, sheep.getX(), sheep.getY(0.8), sheep.getZ(), 2, 0.3, 0.2, 0.3, 0.0);
        }
    }
}
