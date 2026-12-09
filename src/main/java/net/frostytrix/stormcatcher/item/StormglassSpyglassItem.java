package net.frostytrix.stormcatcher.item;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.entity.StormSpirit;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpyglassItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A spyglass with a fulgurite lens that sees through rain. While you look through it, storm spirits in your view within
 * {@link #SPOT_RANGE} blocks glow, and the creature under the crosshair (up to {@link #PAINT_RANGE} blocks away) is
 * painted for {@link #PAINT_TICKS} ticks: a Stormcaller Hammer's or Tempest Maul's call-lightning then strikes it from
 * any distance. Both sides paint the same target, so the hammer agrees with itself.
 */
public class StormglassSpyglassItem extends SpyglassItem {
    public static final double SPOT_RANGE = 96.0;
    public static final double PAINT_RANGE = 128.0;
    public static final int PAINT_TICKS = 400;
    public static final double STRIKE_RANGE = 256.0;
    private static final int SCAN_INTERVAL = 5;
    private static final double VIEW_CONE = 0.97;
    private static final int SPOT_GLOW_TICKS = 60;
    private static final int PAINT_GLOW_TICKS = 100;

    /**
     * Per player (each side has its own players): the painted creature's network id, and when the paint fades. Locked,
     * as in singleplayer both sides are threads of one game.
     */
    private static final Map<Player, Paint> PAINTED = Collections.synchronizedMap(new WeakHashMap<>());

    private record Paint(int entityId, long until) {
    }

    public StormglassSpyglassItem(Properties properties) {
        super(properties);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remainingUseDuration) {
        if (user instanceof Player player && player.tickCount % SCAN_INTERVAL == 0) {
            scan(level, player);
        }
    }

    /** One look through the glass: spirits in view glow, the creature under the crosshair is painted. Returns it. */
    @Nullable
    public static LivingEntity scan(Level level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        if (level instanceof ServerLevel) {
            for (StormSpirit spirit : level.getEntitiesOfClass(StormSpirit.class, player.getBoundingBox().inflate(SPOT_RANGE),
                    spirit -> spirit.isAlive() && spirit.position().subtract(eye).normalize().dot(look) > VIEW_CONE)) {
                spirit.addEffect(new MobEffectInstance(MobEffects.GLOWING, SPOT_GLOW_TICKS, 0, false, false));
            }
        }
        Vec3 reach = eye.add(look.scale(PAINT_RANGE));
        BlockHitResult blockHit = level.clip(new ClipContext(eye, reach, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        Vec3 end = blockHit.getType() == HitResult.Type.MISS ? reach : blockHit.getLocation();
        AABB search = player.getBoundingBox().expandTowards(look.scale(PAINT_RANGE)).inflate(1.0);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(player, eye, end, search,
                entity -> entity instanceof LivingEntity && entity.isAlive() && !entity.isSpectator(), eye.distanceToSqr(end));
        if (entityHit == null || !(entityHit.getEntity() instanceof LivingEntity target)) {
            return null;
        }
        paint(player, target);
        if (level instanceof ServerLevel serverLevel) {
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, PAINT_GLOW_TICKS, 0, false, false));
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY(1.0) + 0.3, target.getZ(), 4, 0.2, 0.1, 0.2, 0.0);
        }
        return target;
    }

    public static void paint(Player player, LivingEntity target) {
        PAINTED.put(player, new Paint(target.getId(), player.level().getGameTime() + PAINT_TICKS));
    }

    /** The creature {@code player} painted, while the paint lasts and it is alive within {@link #STRIKE_RANGE}. */
    @Nullable
    public static LivingEntity painted(Level level, Player player) {
        Paint paint = PAINTED.get(player);
        if (paint == null || level.getGameTime() > paint.until()) {
            return null;
        }
        Entity entity = level.getEntity(paint.entityId());
        return entity instanceof LivingEntity target && target.isAlive() && target.distanceToSqr(player) <= STRIKE_RANGE * STRIKE_RANGE
                ? target : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.stormglass_spyglass.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
