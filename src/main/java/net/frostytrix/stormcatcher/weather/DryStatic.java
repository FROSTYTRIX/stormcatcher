package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.item.StaticGlovesItem;
import net.frostytrix.stormcatcher.registry.ModAttachments;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Static electricity, the everyday kind: sprinting across wool or carpet (Static Wool twice as fast) in dry weather
 * builds static on a player who wears {@linkplain #picksUpStatic metal boots enchanted with Conductivity}. After
 * {@link #THRESHOLD} ticks they crackle, and their next melee hit lands {@link #SHOCK_BONUS} extra damage plus a stack of
 * Static Charge. Water, rain or
 * being grounded bleeds the static away. Held Static Gloves soak a full crackle up as charge instead. Touching an iron
 * or copper door ({@code #stormcatcher:static_discharge}) with bare hands while charged discharges it into you with a
 * small zap. Disabled with {@code dryStatic}.
 */
public final class DryStatic {
    public static final int THRESHOLD = 100;
    public static final float SHOCK_BONUS = 3.0F;
    private static final int SPARK_INTERVAL = 10;
    private static final int SHOCK_DURATION = 100;
    public static final float DOOR_ZAP = 1.0F;

    private DryStatic() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().level() instanceof ServerLevel level) {
            tick(level, event.getEntity());
        }
    }

    public static void tick(ServerLevel level, Player player) {
        int buildup = player.getData(ModAttachments.STATIC_BUILDUP);
        int next = buildup;
        if (player.isInWaterRainOrBubble() || ConductiveStrikes.isGrounded(player)) {
            next = 0;
        } else if (builds(level, player)) {
            next = Math.min(THRESHOLD, buildup + (onStaticWool(level, player) ? 2 : 1));
        } else if (buildup < THRESHOLD) {
            next = Math.max(0, buildup - 1);
        }
        if (next >= THRESHOLD && StaticGlovesItem.absorb(level, player)) {
            next = 0;
        }
        if (next == THRESHOLD && buildup < THRESHOLD) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 0.3F, 2.0F);
        }
        if (next >= THRESHOLD && player.tickCount % SPARK_INTERVAL == 0) {
            StormArcs.burst(level, player.position().add(0.0, 1.0, 0.0), 3, 0.3);
        }
        if (next != buildup) {
            player.setData(ModAttachments.STATIC_BUILDUP, next);
        }
    }

    /** Metal boots (from {@code #stormcatcher:conductive_gear}) enchanted with Conductivity. */
    public static boolean picksUpStatic(Player player) {
        ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
        return boots.is(ModTags.CONDUCTIVE_GEAR) && ModEnchantments.level(boots, ModEnchantments.CONDUCTIVITY) > 0;
    }

    private static boolean builds(ServerLevel level, Player player) {
        if (!StormcatcherConfig.DRY_STATIC.get() || !player.isSprinting() || !player.onGround()
                || level.isRainingAt(player.blockPosition()) || !picksUpStatic(player)) {
            return false;
        }
        BlockPos feet = player.blockPosition();
        return level.getBlockState(feet).is(BlockTags.WOOL_CARPETS) || level.getBlockState(feet.below()).is(BlockTags.WOOL);
    }

    /** Static Wool (sheared from a Static Sheep) builds static twice as fast. */
    public static boolean onStaticWool(ServerLevel level, Player player) {
        return level.getBlockState(player.blockPosition().below()).is(ModBlocks.STATIC_WOOL.get());
    }

    public static boolean isCharged(Player player) {
        return player.getData(ModAttachments.STATIC_BUILDUP) >= THRESHOLD;
    }

    /** Right-clicking a door knob of iron or copper. */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel() instanceof ServerLevel level) {
            touch(level, event.getEntity(), event.getPos());
        }
    }

    /**
     * A charged player touching a {@code #stormcatcher:static_discharge} block: the static jumps to it with a
     * {@link #DOOR_ZAP} zap, or into held Static Gloves. Returns false when nothing happened.
     */
    public static boolean touch(ServerLevel level, Player player, BlockPos pos) {
        if (!isCharged(player) || !level.getBlockState(pos).is(ModTags.STATIC_DISCHARGE)) {
            return false;
        }
        Vec3 knob = Vec3.atCenterOf(pos);
        StormArcs.drawArc(level, player.getEyePosition().subtract(0.0, 0.5, 0.0), knob);
        level.playSound(null, pos, ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 0.5F, 2.0F);
        if (!StaticGlovesItem.absorb(level, player)) {
            player.hurt(ModDamageTypes.staticShock(level), DOOR_ZAP);
        }
        player.setData(ModAttachments.STATIC_BUILDUP, 0);
        return true;
    }

    /** A charged player's melee hit carries the static into the target. */
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof Player player && event.getSource().getEntity() == player
                && player.level() instanceof ServerLevel level) {
            event.setAmount(discharge(level, player, event.getEntity(), event.getAmount()));
        }
    }

    /** Spends the player's static on {@code target}: returns the boosted damage, or {@code amount} when not charged. */
    public static float discharge(ServerLevel level, Player player, LivingEntity target, float amount) {
        if (!isCharged(player)) {
            return amount;
        }
        player.setData(ModAttachments.STATIC_BUILDUP, 0);
        StormArcs.drawArc(level, player.position().add(0.0, 1.0, 0.0), StormArcs.center(target));
        StormArcs.charge(level, target, player, SHOCK_DURATION);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY(0.5), target.getZ(), 12, 0.2, 0.3, 0.2, 0.1);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 0.6F, 1.6F);
        return amount + SHOCK_BONUS;
    }
}
