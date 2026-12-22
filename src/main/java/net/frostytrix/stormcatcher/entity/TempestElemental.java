package net.frostytrix.stormcatcher.entity;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The storm's own retaliation: a towering Arc Wraith that only the Storm's Wrath brings down, in a Tempest, onto
 * players who hoard too many collectors. It lashes and forks like a wraith, and every {@link #STRIKE_INTERVAL} ticks it
 * marks the ground under its target and calls a bolt there {@link #CHARGE_TICKS} ticks later. Its own bolts never heal
 * it, and any other gives back only {@link #STRIKE_HEALING} health: in a Tempest, a full recovery would never let the fight
 * end. It always leaves a Tempest Core behind.
 */
public class TempestElemental extends ArcWraith {
    public static final int STRIKE_INTERVAL = 120;
    public static final int CHARGE_TICKS = 30;
    public static final float STRIKE_HEALING = 20.0F;
    public static final double STRIKE_RANGE = 32.0;
    public static final String OWN_BOLT_TAG = Stormcatcher.MOD_ID + ".tempest_elemental";

    private int strikeCooldown = STRIKE_INTERVAL;
    private int chargeTicks;
    @Nullable
    private Vec3 strikeSpot;

    public TempestElemental(EntityType<? extends TempestElemental> type, Level level) {
        super(type, level);
        this.xpReward = 50;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 200.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.FLYING_SPEED, 0.14)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel level) {
            updateStrike(level);
        }
    }

    /** One tick of its strike cycle. Returns the bolt on the tick it falls, otherwise null. */
    @Nullable
    public LightningBolt updateStrike(ServerLevel level) {
        if (strikeSpot != null) {
            if (++chargeTicks % 3 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, strikeSpot.x, strikeSpot.y + 0.1, strikeSpot.z, 10, 0.5, 0.05, 0.5, 0.03);
            }
            if (chargeTicks >= CHARGE_TICKS) {
                LightningBolt bolt = callBolt(level, strikeSpot);
                strikeSpot = null;
                chargeTicks = 0;
                strikeCooldown = STRIKE_INTERVAL;
                return bolt;
            }
            return null;
        }
        if (strikeCooldown > 0) {
            strikeCooldown--;
            return null;
        }
        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive() && this.distanceTo(target) <= STRIKE_RANGE && level.canSeeSky(target.blockPosition())) {
            markStrike(target.position());
        }
        return null;
    }

    public void markStrike(Vec3 spot) {
        this.strikeSpot = spot;
        this.chargeTicks = 0;
        this.playSound(ModSounds.STORM_WISP_SHOOT.get(), 2.0F, 0.4F);
    }

    @Nullable
    public Vec3 getStrikeSpot() {
        return strikeSpot;
    }

    private LightningBolt callBolt(ServerLevel level, Vec3 spot) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(spot);
            bolt.addTag(LightningEvents.ARTIFICIAL_BOLT_TAG);
            bolt.addTag(OWN_BOLT_TAG);
            level.addFreshEntity(bolt);
            level.playSound(null, spot.x, spot.y, spot.z, ModSounds.LIGHTNING_ARC.get(), SoundSource.HOSTILE, 2.0F, 0.5F);
        }
        return bolt;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7F;
    }

    @Override
    protected float getSoundVolume() {
        return 1.5F;
    }

    /** Once per bolt, which hits several times as it flashes. */
    @Override
    protected float lightningHealing(LightningBolt lightning) {
        return LightningEvents.isFirstHit(lightning, this) ? STRIKE_HEALING : 0.0F;
    }

    @Override
    public void thunderHit(ServerLevel level, LightningBolt lightning) {
        if (!lightning.getTags().contains(OWN_BOLT_TAG)) {
            super.thunderHit(level, lightning);
        }
    }
}
