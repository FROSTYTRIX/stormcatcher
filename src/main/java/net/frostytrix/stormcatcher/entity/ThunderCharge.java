package net.frostytrix.stormcatcher.entity;

import java.util.Optional;
import java.util.function.Function;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.windcharge.AbstractWindCharge;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SimpleExplosionDamageCalculator;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A wind charge with a bottled storm inside: it bursts like a player's wind charge (same knockback, same blocks
 * triggered) and calls a lightning bolt down onto the burst. The bolt is made from stored charge, so it counts as
 * artificial: it fuses and transmutes but never pays charge back.
 */
public class ThunderCharge extends AbstractWindCharge {
    private static final ExplosionDamageCalculator BURST_CALCULATOR = new SimpleExplosionDamageCalculator(
            true, false, Optional.of(1.22F), BuiltInRegistries.BLOCK.getTag(BlockTags.BLOCKS_WIND_CHARGE_EXPLOSIONS).map(Function.identity()));
    private static final float BURST_RADIUS = 1.2F;

    public ThunderCharge(EntityType<? extends ThunderCharge> type, Level level) {
        super(type, level);
    }

    public ThunderCharge(Player player, Level level, double x, double y, double z) {
        super(ModEntities.THUNDER_CHARGE.get(), level, player, x, y, z);
    }

    @Override
    protected void explode(Vec3 pos) {
        Level level = this.level();
        level.explode(this, null, BURST_CALCULATOR, pos.x(), pos.y(), pos.z(), BURST_RADIUS, false, Level.ExplosionInteraction.TRIGGER,
                ParticleTypes.GUST_EMITTER_SMALL, ParticleTypes.GUST_EMITTER_LARGE, SoundEvents.WIND_CHARGE_BURST);
        strike(level, pos, this.getOwner() instanceof ServerPlayer player ? player : null);
    }

    /** Calls an artificial bolt onto {@code pos}, credited to {@code cause} when a player threw the charge. */
    public static void strike(Level level, Vec3 pos, @Nullable ServerPlayer cause) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) {
            return;
        }
        bolt.moveTo(pos);
        bolt.addTag(LightningEvents.ARTIFICIAL_BOLT_TAG);
        bolt.setCause(cause);
        level.addFreshEntity(bolt);
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.ELECTRIC_SPARK;
    }
}
