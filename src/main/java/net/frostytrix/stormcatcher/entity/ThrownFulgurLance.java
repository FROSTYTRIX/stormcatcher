package net.frostytrix.stormcatcher.entity;

import java.util.Comparator;
import java.util.Optional;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LightningRodBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A thrown Fulgur Lance. It strikes like a trident ({@link #DAMAGE}) and sticks where it lands, and a stuck lance under
 * open sky is a temporary lightning rod: natural lightning falling within {@link #ATTRACT_RANGE} blocks (but not on a
 * real lightning rod) bends onto it, so you choose where the storm lands: on sand for fulgurite, beside a creeper, or
 * away from yourself. Every strike wears the lance by {@link #STRIKE_WEAR}; a worn-out lance shatters. Thrown lances
 * stay until picked up.
 */
public class ThrownFulgurLance extends AbstractArrow {
    public static final float DAMAGE = 8.0F;
    public static final double ATTRACT_RANGE = 32.0;
    public static final int STRIKE_WEAR = 10;
    private static final String TAG_DEALT_DAMAGE = "DealtDamage";

    private boolean dealtDamage;

    public ThrownFulgurLance(EntityType<? extends ThrownFulgurLance> type, Level level) {
        super(type, level);
    }

    public ThrownFulgurLance(Level level, LivingEntity shooter, ItemStack lance) {
        super(ModEntities.FULGUR_LANCE.get(), shooter, level, lance, null);
    }

    public ThrownFulgurLance(Level level, double x, double y, double z, ItemStack lance) {
        super(ModEntities.FULGUR_LANCE.get(), x, y, z, level, lance, lance);
    }

    @Override
    public void tick() {
        if (this.inGroundTime > 4) {
            this.dealtDamage = true;
        }
        super.tick();
    }

    public boolean isStuck() {
        return this.inGround;
    }

    /** The lance item this entity carries (its wear included). */
    public ItemStack getLance() {
        return this.getPickupItemStackOrigin();
    }

    @Nullable
    @Override
    protected EntityHitResult findHitEntity(Vec3 startVec, Vec3 endVec) {
        return this.dealtDamage ? null : super.findHitEntity(startVec, endVec);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        DamageSource source = this.damageSources().trident(this, owner == null ? this : owner);
        this.dealtDamage = true;
        if (target.hurt(source, DAMAGE) && target instanceof LivingEntity living) {
            this.doKnockback(living, source);
            this.doPostHurtEffects(living);
        }
        this.setDeltaMovement(this.getDeltaMovement().multiply(-0.01, -0.1, -0.01));
        this.playSound(SoundEvents.TRIDENT_HIT, 1.0F, 1.0F);
    }

    /** Lightning feeds the lance instead of burning it; each bolt wears it once. */
    @Override
    public void thunderHit(ServerLevel level, LightningBolt lightning) {
        if (!LightningEvents.isFirstHit(lightning, this)) {
            return;
        }
        ItemStack lance = getLance();
        StormArcs.burst(level, this.position(), 24, 0.4);
        lance.setDamageValue(lance.getDamageValue() + STRIKE_WEAR);
        if (lance.isDamageableItem() && lance.getDamageValue() >= lance.getMaxDamage()) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ITEM_BREAK, SoundSource.NEUTRAL, 1.0F, 0.8F);
            this.discard();
        }
    }

    /**
     * Bends a natural bolt onto the nearest stuck lance within {@link #ATTRACT_RANGE} blocks (horizontally) that sees the
     * sky. Bolts already on a lightning rod stay there. Returns the lance, if one took the bolt.
     */
    public static Optional<ThrownFulgurLance> attract(ServerLevel level, LightningBolt bolt) {
        Vec3 strike = bolt.position();
        if (level.getBlockState(BlockPos.containing(strike.subtract(0.0, 1.0E-6, 0.0))).getBlock() instanceof LightningRodBlock) {
            return Optional.empty();
        }
        Optional<ThrownFulgurLance> lance = level.getEntitiesOfClass(ThrownFulgurLance.class,
                        new AABB(strike, strike).inflate(ATTRACT_RANGE, level.getHeight(), ATTRACT_RANGE),
                        candidate -> candidate.isAlive() && candidate.isStuck() && level.canSeeSky(candidate.blockPosition())
                                && horizontalDistanceSqr(candidate.position(), strike) <= ATTRACT_RANGE * ATTRACT_RANGE)
                .stream()
                .min(Comparator.comparingDouble(candidate -> horizontalDistanceSqr(candidate.position(), strike)));
        lance.ifPresent(found -> bolt.moveTo(found.position()));
        return lance;
    }

    private static double horizontalDistanceSqr(Vec3 a, Vec3 b) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return dx * dx + dz * dz;
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.FULGUR_LANCE.get());
    }

    @Override
    public ItemStack getWeaponItem() {
        return this.getPickupItemStackOrigin();
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.TRIDENT_HIT_GROUND;
    }

    @Override
    public void playerTouch(Player player) {
        if (this.ownedBy(player) || this.getOwner() == null) {
            super.playerTouch(player);
        }
    }

    /** A player's lance never despawns; one only a creative player may pick up does. */
    @Override
    public void tickDespawn() {
        if (this.pickup != AbstractArrow.Pickup.ALLOWED) {
            super.tickDespawn();
        }
    }

    @Override
    protected float getWaterInertia() {
        return 0.99F;
    }

    @Override
    public boolean shouldRender(double x, double y, double z) {
        return true;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.dealtDamage = tag.getBoolean(TAG_DEALT_DAMAGE);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(TAG_DEALT_DAMAGE, this.dealtDamage);
    }
}
