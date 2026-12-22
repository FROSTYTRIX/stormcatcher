package net.frostytrix.stormcatcher.util;

import java.lang.ref.WeakReference;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Server-side electricity: jagged particle arcs, chain discharges between living targets, and the stacking rules of
 * Static Charge (I, II, III, then an Overload).
 */
public final class StormArcs {
    /**
     * Who last charged each creature, for advancements that credit the player behind a shock. The player is held weakly too:
     * through their world they lead back to the creature, and would keep a closed world in memory.
     */
    private static final Map<LivingEntity, WeakReference<Player>> CHARGED_BY = new WeakHashMap<>();

    private static final double PARTICLES_PER_BLOCK = 4.0;
    private static final double JITTER = 0.18;
    public static final int STATIC_CHARGE_DURATION = 100;
    /** Static Charge III. One more stack overloads the target instead. */
    public static final int MAX_STATIC_AMPLIFIER = 2;

    private StormArcs() {
    }

    /** Draws a crackling line of electric sparks from {@code from} to {@code to}, visible to every nearby player. */
    public static void drawArc(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 delta = to.subtract(from);
        int steps = Math.max(2, (int) Math.ceil(delta.length() * PARTICLES_PER_BLOCK));
        RandomSource random = level.getRandom();
        for (int i = 0; i <= steps; i++) {
            double progress = i / (double) steps;
            // Endpoints stay pinned; the middle of the arc wanders the most.
            double wander = JITTER * Math.sin(progress * Math.PI);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    from.x + delta.x * progress + (random.nextDouble() - 0.5) * 2.0 * wander,
                    from.y + delta.y * progress + (random.nextDouble() - 0.5) * 2.0 * wander,
                    from.z + delta.z * progress + (random.nextDouble() - 0.5) * 2.0 * wander,
                    1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /** A radial puff of sparks. */
    public static void burst(ServerLevel level, Vec3 center, int count, double spread) {
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, count, spread, spread, spread, 0.12);
    }

    /**
     * Adds one stack of Static Charge (I, then II, then III), keeping the longer of the two durations. A target already
     * at III overloads instead. Every source of static goes through here so they all stack together.
     */
    public static void charge(ServerLevel level, LivingEntity target, @Nullable Entity source, int duration) {
        if (source instanceof Player player) {
            CHARGED_BY.put(target, new WeakReference<>(player));
        }
        MobEffectInstance current = target.getEffect(ModEffects.STATIC_CHARGE);
        if (current != null && current.getAmplifier() >= MAX_STATIC_AMPLIFIER) {
            overload(level, target, source, StormcatcherConfig.STATIC_OVERLOAD_DAMAGE.get().floatValue());
            return;
        }
        int amplifier = current == null ? 0 : current.getAmplifier() + 1;
        int length = current == null ? duration : Math.max(duration, current.getDuration());
        target.addEffect(new MobEffectInstance(ModEffects.STATIC_CHARGE, length, amplifier), source);
    }

    /** The player who last Static-Charged {@code target}, if any (forgotten with the creature). */
    @Nullable
    public static Player chargedBy(LivingEntity target) {
        WeakReference<Player> player = CHARGED_BY.get(target);
        return player == null ? null : player.get();
    }

    /**
     * Detonates the static stored in {@code target}: the effect is consumed and a single burst of damage lands,
     * ignoring the target's post-hit invulnerability so it can follow a melee blow.
     */
    public static void overload(ServerLevel level, LivingEntity target, @Nullable Entity source, float damage) {
        target.removeEffect(ModEffects.STATIC_CHARGE);
        if (target instanceof Creeper creeper) {
            chargeCreeper(creeper);
        }
        target.invulnerableTime = 0;
        target.hurt(source == null ? ModDamageTypes.staticShock(level) : ModDamageTypes.staticArc(level, source, source), damage);
        Vec3 center = center(target);
        level.sendParticles(ParticleTypes.FLASH, center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
        burst(level, center, 40, 0.5);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.HOSTILE, 1.0F, 0.8F);
    }

    /** A blow dealt by hand or claw (not a projectile, an arc or any other indirect damage). */
    public static boolean isMeleeHit(DamageSource source) {
        return (source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO) || source.is(DamageTypes.PLAYER_ATTACK))
                && source.getDirectEntity() == source.getEntity();
    }

    /**
     * Overloading a creeper charges it, exactly as lightning would but without the bolt. Creepers have no public setter
     * for that, so this goes through the creeper's own save data: write it, flip "powered", read it back.
     */
    public static void chargeCreeper(Creeper creeper) {
        if (creeper.isPowered()) {
            return;
        }
        CompoundTag data = new CompoundTag();
        creeper.addAdditionalSaveData(data);
        data.putBoolean("powered", true);
        creeper.readAdditionalSaveData(data);
    }

    public static Vec3 center(LivingEntity entity) {
        return entity.position().add(0.0, entity.getBbHeight() * 0.5, 0.0);
    }

    /**
     * Chains lightning outward from {@code origin}: each jump picks the nearest valid target within {@code range} of
     * the previous one, damages it and leaves it Static Charged.
     *
     * @return how many extra targets were struck
     */
    public static int chainDischarge(ServerLevel level, LivingEntity attacker, LivingEntity origin, int maxJumps, double range, float damage) {
        Set<LivingEntity> struck = new HashSet<>();
        struck.add(origin);
        LivingEntity current = origin;
        int hits = 0;

        for (int jump = 0; jump < maxJumps; jump++) {
            LivingEntity next = findNextTarget(level, attacker, current, range, struck);
            if (next == null) {
                break;
            }
            drawArc(level, center(current), center(next));
            next.hurt(ModDamageTypes.staticArc(level, attacker, attacker), damage);
            if (next.isAlive()) {
                charge(level, next, attacker, STATIC_CHARGE_DURATION);
            }
            struck.add(next);
            current = next;
            hits++;
        }
        return hits;
    }

    @Nullable
    private static LivingEntity findNextTarget(ServerLevel level, LivingEntity attacker, LivingEntity from, double range, Set<LivingEntity> struck) {
        AABB area = from.getBoundingBox().inflate(range);
        double maxDistanceSqr = range * range;
        return level.getEntitiesOfClass(LivingEntity.class, area, candidate -> !struck.contains(candidate) && isHostileTo(candidate, attacker))
                .stream()
                .filter(candidate -> candidate.distanceToSqr(from) <= maxDistanceSqr)
                .min(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(from)))
                .orElse(null);
    }

    /** Arcs only seek out hostiles (or mobs hunting {@code attacker}), never players, pets or decorations. */
    public static boolean isHostileTo(LivingEntity candidate, LivingEntity attacker) {
        if (!candidate.isAlive() || candidate == attacker || candidate.isSpectator()) {
            return false;
        }
        if (candidate instanceof Player || candidate instanceof ArmorStand || candidate.isAlliedTo(attacker)) {
            return false;
        }
        if (candidate instanceof TamableAnimal pet && pet.isOwnedBy(attacker)) {
            return false;
        }
        return candidate instanceof Enemy || (candidate instanceof Mob mob && mob.getTarget() == attacker);
    }
}
