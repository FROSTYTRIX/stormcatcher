package net.frostytrix.stormcatcher.effect;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.frostytrix.stormcatcher.progression.StormAdvancements;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Static Charge: the body crackles with stray electricity.
 * <ul>
 *     <li>Stacks I, II, III through {@link StormArcs#charge}; one more stack past III overloads the target.</li>
 *     <li>Slows movement (attribute modifier added at registration). Pulses come faster with each stack.</li>
 *     <li>Shorts out for damage every pulse while wet: in water, rain or a bubble column.</li>
 *     <li>In water, every pulse also electrifies everything else swimming nearby.</li>
 *     <li>Each pulse may jump to a nearby creature, passing on half of the remaining duration; twice as far in rain, and
 *     twice as far again toward anyone wearing or holding metal, who draws it first.</li>
 *     <li>A charged Stormcaller Hammer hit on a Static Charged target consumes it for an Overload.</li>
 * </ul>
 */
public class StaticChargeEffect extends MobEffect {
    /** Static reaches this many times further toward a creature wearing or holding metal. */
    public static final double CONDUCTOR_REACH = 2.0;
    private static final int BASE_PULSE_INTERVAL = 40;
    private static final int MIN_PULSE_INTERVAL = 10;
    private static final double SPREAD_RADIUS = 2.5;
    private static final double WATER_CONDUCTION_RADIUS = 6.0;
    private static final float SPREAD_CHANCE = 0.35F;
    private static final int MIN_SPREAD_DURATION = 20;

    public StaticChargeEffect() {
        super(MobEffectCategory.HARMFUL, 0x7FDBFF, ParticleTypes.ELECTRIC_SPARK);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        int interval = Math.max(MIN_PULSE_INTERVAL, BASE_PULSE_INTERVAL >> amplifier);
        return duration % interval == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (!(entity.level() instanceof ServerLevel level)) {
            return true;
        }

        float shock = 1.0F + amplifier;
        if (entity.isInWaterRainOrBubble()) {
            entity.hurt(ModDamageTypes.staticShock(level), shock);
            StormArcs.burst(level, StormArcs.center(entity), 10, 0.3);
        }
        if (entity.isInWater()) {
            conductThroughWater(level, entity, shock);
        }

        if (level.getRandom().nextFloat() < SPREAD_CHANCE) {
            MobEffectInstance current = entity.getEffect(ModEffects.STATIC_CHARGE);
            int spreadDuration = current == null ? 0 : current.getDuration() / 2;
            double radius = level.isRainingAt(entity.blockPosition()) ? SPREAD_RADIUS * 2.0 : SPREAD_RADIUS;
            if (spreadDuration >= MIN_SPREAD_DURATION) {
                LivingEntity neighbour = spreadTarget(level, entity, radius);
                if (neighbour != null) {
                    StormArcs.drawArc(level, StormArcs.center(entity), StormArcs.center(neighbour));
                    neighbour.addEffect(new MobEffectInstance(ModEffects.STATIC_CHARGE, spreadDuration, 0), entity);
                }
            }
        }
        return true;
    }

    /**
     * Who the static jumps to: metal draws it, so the nearest creature wearing or holding ungalvanized metal within twice
     * {@code radius} goes first; otherwise the nearest one within {@code radius}. Null when nobody uncharged is in reach.
     */
    @Nullable
    public static LivingEntity spreadTarget(ServerLevel level, LivingEntity source, double radius) {
        Comparator<LivingEntity> nearest = Comparator.comparingDouble(other -> other.distanceToSqr(source));
        Optional<LivingEntity> conductor = level.getEntitiesOfClass(LivingEntity.class, source.getBoundingBox().inflate(radius * CONDUCTOR_REACH),
                        other -> canTake(source, other) && ConductiveStrikes.conductivity(other) > 0)
                .stream()
                .min(nearest);
        if (conductor.isPresent()) {
            return conductor.get();
        }
        return level.getEntitiesOfClass(LivingEntity.class, source.getBoundingBox().inflate(radius), other -> canTake(source, other))
                .stream()
                .min(nearest)
                .orElse(null);
    }

    private static boolean canTake(LivingEntity source, LivingEntity other) {
        return other != source && other.isAlive() && !other.isSpectator() && !other.hasEffect(ModEffects.STATIC_CHARGE);
    }

    /** The pool lights up: everything else in the water nearby takes the same shock. */
    private static void conductThroughWater(ServerLevel level, LivingEntity source, float shock) {
        List<LivingEntity> swimmers = level.getEntitiesOfClass(LivingEntity.class, source.getBoundingBox().inflate(WATER_CONDUCTION_RADIUS),
                other -> other != source && other.isAlive() && !other.isSpectator() && other.isInWater());
        for (LivingEntity swimmer : swimmers) {
            StormArcs.drawArc(level, StormArcs.center(source), StormArcs.center(swimmer));
            swimmer.hurt(ModDamageTypes.staticShock(level), shock);
        }
        Player culprit = StormArcs.chargedBy(source);
        if (swimmers.size() >= StormAdvancements.POND_SIZE && culprit != null) {
            StormAdvancements.award(culprit, StormAdvancements.POND_ELECTROCUTED);
        }
    }
}
