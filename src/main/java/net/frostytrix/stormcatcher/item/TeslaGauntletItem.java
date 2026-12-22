package net.frostytrix.stormcatcher.item;

import java.util.Comparator;
import java.util.List;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Hold use to fire a continuous arc from your hand, up to {@link #RANGE} blocks. Whatever the beam touches is zapped
 * every {@link #ZAP_INTERVAL} ticks for {@link #DAMAGE} and Static Charged, and the arc forks to one more hostile beside
 * it. Every second of firing is paid for with one charge as it starts, so short presses aren't free, and the beam cuts
 * out when the next one can't be. Sneak-use instead lets go of a {@linkplain #burst burst} all around you. Works in
 * either hand.
 */
public class TeslaGauntletItem extends Item implements ChargeStorageItem {
    public static final int CAPACITY = 16;
    public static final double RANGE = 12.0;
    public static final float DAMAGE = 3.0F;
    public static final int ZAP_INTERVAL = 10;
    public static final int DRAIN_INTERVAL = 20;
    public static final double BURST_RADIUS = 5.0;
    public static final float BURST_DAMAGE = 4.0F;
    private static final int BURST_COOLDOWN = 30;
    private static final int USE_DURATION = 72000;

    public TeslaGauntletItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getCapacity(ItemStack stack) {
        return CAPACITY;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (StormCharge.get(stack) <= 0) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("item.stormcatcher.tesla_gauntlet.empty").withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (player.isSecondaryUseActive()) {
            if (level instanceof ServerLevel serverLevel && burst(serverLevel, player, stack) == 0) {
                player.displayClientMessage(Component.translatable("item.stormcatcher.tesla_gauntlet.no_targets").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(stack);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_DURATION;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remainingUseDuration) {
        if (level instanceof ServerLevel serverLevel && user instanceof Player player) {
            fire(serverLevel, player, stack, USE_DURATION - remainingUseDuration);
        }
    }

    /**
     * One tick of the beam, {@code firedTicks} after it started. Returns the creature it zapped this tick, if any.
     */
    @Nullable
    public static LivingEntity fire(ServerLevel level, Player player, ItemStack stack, int firedTicks) {
        if (firedTicks % DRAIN_INTERVAL == 0 && StormCharge.extract(stack, 1) <= 0) {
            player.stopUsingItem();
            return null;
        }
        Vec3 hand = player.getEyePosition().add(player.getLookAngle().scale(0.6)).subtract(0.0, 0.35, 0.0);
        HitResult hit = trace(level, player);
        if (firedTicks % 2 == 0) {
            StormArcs.drawArc(level, hand, hit.getLocation());
        }
        LivingEntity zapped = null;
        if (firedTicks % ZAP_INTERVAL == 0 && hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof LivingEntity target) {
            target.hurt(ModDamageTypes.staticArc(level, player, player), DAMAGE);
            if (target.isAlive()) {
                StormArcs.charge(level, target, player, StormArcs.STATIC_CHARGE_DURATION);
            }
            StormArcs.chainDischarge(level, player, target, 1, 4.0, DAMAGE * 0.5F);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 0.6F, 1.5F);
            zapped = target;
        }
        return zapped;
    }

    /**
     * Arcs into the nearest hostiles within {@link #BURST_RADIUS} blocks, one charge each for as many as the gauntlet can
     * pay for. Returns how many it hit; with none around, nothing is spent.
     */
    public static int burst(ServerLevel level, Player player, ItemStack stack) {
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(BURST_RADIUS),
                        candidate -> StormArcs.isHostileTo(candidate, player))
                .stream()
                .sorted(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(player)))
                .limit(StormCharge.get(stack))
                .toList();
        if (targets.isEmpty()) {
            return 0;
        }
        Vec3 origin = player.getEyePosition().subtract(0.0, 0.4, 0.0);
        for (LivingEntity target : targets) {
            StormArcs.drawArc(level, origin, StormArcs.center(target));
            target.hurt(ModDamageTypes.staticArc(level, player, player), BURST_DAMAGE);
            if (target.isAlive()) {
                StormArcs.charge(level, target, player, StormArcs.STATIC_CHARGE_DURATION);
            }
        }
        StormCharge.extract(stack, targets.size());
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 1.0F, 1.1F);
        player.getCooldowns().addCooldown(stack.getItem(), BURST_COOLDOWN);
        return targets.size();
    }

    /** The beam stops at the first block, or at the first creature before it (never your own pets). */
    public static HitResult trace(Level level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(RANGE));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) {
            end = block.getLocation();
        }
        AABB sweep = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(level, player, eye, end, sweep, candidate -> canZap(player, candidate));
        return entity != null ? entity : block;
    }

    private static boolean canZap(Player player, Entity candidate) {
        return candidate instanceof LivingEntity living && living.isAlive() && living != player && !living.isSpectator()
                && !(living instanceof TamableAnimal pet && pet.isOwnedBy(player));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.leyden_jar.charge", StormCharge.get(stack), StormCharge.capacity(stack))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.stormcatcher.tesla_gauntlet.tooltip").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.tesla_gauntlet.tooltip.burst").withStyle(ChatFormatting.GRAY));
    }
}
