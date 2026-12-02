package net.frostytrix.stormcatcher.entity;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A copper-tipped arrow. Once two of them, shot by the same archer, are stuck within {@link #LINK_RANGE} blocks of each
 * other, an arc snaps between them: a tripwire that zaps whatever crosses it for {@link #DAMAGE} and Static Charges it,
 * every {@link #ZAP_INTERVAL} ticks. The archer can step through their own wire. It lasts as long as the arrows do.
 */
public class ConductiveArrow extends AbstractArrow {
    public static final double LINK_RANGE = 8.0;
    public static final float DAMAGE = 3.0F;
    public static final int ZAP_INTERVAL = 10;

    public ConductiveArrow(EntityType<? extends ConductiveArrow> type, Level level) {
        super(type, level);
    }

    public ConductiveArrow(Level level, LivingEntity owner, ItemStack pickup, @Nullable ItemStack weapon) {
        super(ModEntities.CONDUCTIVE_ARROW.get(), owner, level, pickup, weapon);
    }

    public ConductiveArrow(Level level, double x, double y, double z, ItemStack pickup, @Nullable ItemStack weapon) {
        super(ModEntities.CONDUCTIVE_ARROW.get(), x, y, z, level, pickup, weapon);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.CONDUCTIVE_ARROW.get());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level && this.inGround && this.tickCount % ZAP_INTERVAL == 0) {
            ConductiveArrow partner = findPartner(level);
            // Each pair is handled once, by the arrow with the lower id.
            if (partner != null && this.getId() < partner.getId()) {
                zapLine(level, partner);
            }
        }
    }

    /** Whether the arrow is stuck in a block, ready to carry the wire. */
    public boolean isStuck() {
        return this.inGround;
    }

    /** The nearest other stuck conductive arrow from the same archer, within {@link #LINK_RANGE}. */
    @Nullable
    public ConductiveArrow findPartner(Level level) {
        return level.getEntitiesOfClass(ConductiveArrow.class, this.getBoundingBox().inflate(LINK_RANGE),
                        other -> other != this && other.isAlive() && other.inGround && sameArcher(other)
                                && other.distanceToSqr(this) <= LINK_RANGE * LINK_RANGE)
                .stream()
                .min(Comparator.comparingDouble(other -> other.distanceToSqr(this)))
                .orElse(null);
    }

    private boolean sameArcher(ConductiveArrow other) {
        Entity mine = this.getOwner();
        Entity theirs = other.getOwner();
        return Objects.equals(mine == null ? null : mine.getUUID(), theirs == null ? null : theirs.getUUID());
    }

    /** Arcs between this arrow and {@code partner}, zapping every creature on the line. Returns how many were hit. */
    public int zapLine(ServerLevel level, ConductiveArrow partner) {
        Vec3 from = this.position();
        Vec3 to = partner.position();
        StormArcs.drawArc(level, from, to);
        Entity archer = this.getOwner();
        List<LivingEntity> crossing = level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(0.5),
                victim -> victim.isAlive() && victim != archer && !victim.isSpectator()
                        && victim.getBoundingBox().inflate(0.1).clip(from, to).isPresent());
        for (LivingEntity victim : crossing) {
            victim.hurt(ModDamageTypes.staticArc(level, this, archer), DAMAGE);
            if (victim.isAlive()) {
                StormArcs.charge(level, victim, archer, StormArcs.STATIC_CHARGE_DURATION);
            }
        }
        if (!crossing.isEmpty()) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.NEUTRAL, 0.6F, 1.5F);
        }
        return crossing.size();
    }
}
