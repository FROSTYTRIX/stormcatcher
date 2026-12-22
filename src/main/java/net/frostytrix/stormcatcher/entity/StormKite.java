package net.frostytrix.stormcatcher.entity;

import java.util.UUID;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.item.StormKiteItem;
import net.frostytrix.stormcatcher.item.StormcallerHammerItem;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.DryStorms;
import net.frostytrix.stormcatcher.weather.Foreshadowing;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.StormSchedule;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A kite flying on a string from its owner's hand. In plain rain it draws the thunder in ({@link StormSchedule}). In a
 * thunderstorm it draws real lightning onto itself; the charge runs down the string into the owner's Leyden Jars, then
 * a held Stormcaller Hammer, and otherwise into the owner.
 * Not saved: a kite only exists while someone is flying it.
 */
public class StormKite extends Entity {
    private static final EntityDataAccessor<Integer> DATA_OWNER_ID = SynchedEntityData.defineId(StormKite.class, EntityDataSerializers.INT);
    public static final double STRING_LENGTH = 48.0;
    private static final double CALM_HEIGHT = 9.0;
    private static final double STORM_HEIGHT = 14.0;
    private static final double TRAIL_DISTANCE = 5.0;
    private static final double FOLLOW_SPEED = 0.08;
    private static final int STRIKE_WEAR = 4;
    private static final float SHOCK_DAMAGE = 4.0F;
    private static final int SHOCK_DURATION = 200;

    @Nullable
    private Player owner;
    @Nullable
    private UUID lastBolt;

    public StormKite(EntityType<? extends StormKite> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public StormKite(Level level, Player owner) {
        this(ModEntities.STORM_KITE.get(), level);
        this.owner = owner;
        this.entityData.set(DATA_OWNER_ID, owner.getId());
        Vec3 start = owner.getEyePosition();
        this.moveTo(start.x, start.y, start.z, owner.getYRot(), 0.0F);
    }

    /** The kite this player is currently flying, if any. */
    @Nullable
    public static StormKite findFlownBy(ServerLevel level, Player player) {
        return level.getEntitiesOfClass(StormKite.class, player.getBoundingBox().inflate(STRING_LENGTH), kite -> kite.getOwner() == player)
                .stream()
                .findFirst()
                .orElse(null);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_OWNER_ID, -1);
    }

    /** Server: the player who launched it. Client: resolved from the synced entity id. */
    @Nullable
    public Player getOwner() {
        if (this.owner == null && this.level().getEntity(this.entityData.get(DATA_OWNER_ID)) instanceof Player player) {
            this.owner = player;
        }
        return this.owner;
    }

    @Override
    public void tick() {
        super.tick();
        Player player = this.getOwner();
        if (!this.level().isClientSide && !isTethered(player)) {
            this.discard();
            return;
        }
        if (player == null) {
            return;
        }
        // Both sides fly the kite the same way, so the client stays smooth between position updates.
        float phase = (this.tickCount + this.getId() * 7) * 0.05F;
        Vec3 behind = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(-TRAIL_DISTANCE);
        double height = this.level().isRaining() ? STORM_HEIGHT : CALM_HEIGHT;
        Vec3 target = player.position().add(
                behind.x + Mth.sin(phase) * 1.5,
                player.getBbHeight() + height + Mth.sin(phase * 1.7F) * 0.8,
                behind.z + Mth.cos(phase * 0.8F) * 1.5);
        Vec3 next = this.position().add(target.subtract(this.position()).scale(FOLLOW_SPEED));
        this.setDeltaMovement(next.subtract(this.position()));
        this.setPos(next);
        this.setYRot(player.getYRot());

        if (this.level().isClientSide) {
            // The string hums and the kite crackles as a storm draws near (one it may be calling in itself).
            if (this.level().isRaining() && !this.level().isThundering() && Foreshadowing.clientTicksUntilStorm() > 0
                    && this.random.nextInt(4) == 0) {
                this.level().addParticle(ParticleTypes.ELECTRIC_SPARK, this.getX() + this.random.nextGaussian() * 0.3,
                        this.getY() + this.random.nextGaussian() * 0.3, this.getZ() + this.random.nextGaussian() * 0.3, 0.0, 0.0, 0.0);
            }
            return;
        }
        ServerLevel serverLevel = (ServerLevel) this.level();
        boolean inWeather = DryStorms.reaches(serverLevel, this.blockPosition());
        if (inWeather && !serverLevel.isThundering()) {
            StormSchedule.kiteFlying(serverLevel, this);
        }
        if (inWeather && serverLevel.isThundering()
                && this.random.nextInt(StormFront.tier(serverLevel).scaledChance(StormcatcherConfig.KITE_STRIKE_CHANCE.get())) == 0) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
            if (bolt != null) {
                bolt.moveTo(this.position());
                bolt.addTag(LightningEvents.DIRECTED_BOLT_TAG);
                serverLevel.addFreshEntity(bolt);
            }
        }
    }

    private boolean isTethered(@Nullable Player player) {
        return player != null && player.isAlive() && !player.isRemoved() && player.level() == this.level()
                && this.distanceToSqr(player) <= STRING_LENGTH * STRING_LENGTH && kiteHand(player) != null;
    }

    @Nullable
    private static InteractionHand kiteHand(Player player) {
        if (player.getMainHandItem().getItem() instanceof StormKiteItem) {
            return InteractionHand.MAIN_HAND;
        }
        if (player.getOffhandItem().getItem() instanceof StormKiteItem) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    /** A bolt lingers for several ticks and re-hits; only the first contact conducts. The kite itself never burns. */
    @Override
    public void thunderHit(ServerLevel level, LightningBolt lightning) {
        if (lightning.getUUID().equals(this.lastBolt)) {
            return;
        }
        this.lastBolt = lightning.getUUID();
        Player player = this.getOwner();
        if (player != null) {
            conduct(level, player);
        }
    }

    private void conduct(ServerLevel level, Player player) {
        StormArcs.drawArc(level, this.position(), player.getRopeHoldPosition(1.0F));
        int amount = StormcatcherConfig.KITE_CHARGE_PER_STRIKE.get();
        int caught = StormCharge.storeInJars(player, amount);
        ItemStack hammer = heldHammer(player);
        if (caught < amount && !hammer.isEmpty()) {
            caught += StormCharge.insert(hammer, amount - caught);
        }

        if (caught > 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.PLAYERS, 1.0F, 1.2F);
            player.displayClientMessage(Component.translatable("item.stormcatcher.storm_kite.caught", caught).withStyle(ChatFormatting.AQUA), true);
        } else {
            player.hurt(ModDamageTypes.staticShock(level), SHOCK_DAMAGE);
            StormArcs.charge(level, player, null, SHOCK_DURATION);
            player.displayClientMessage(Component.translatable("item.stormcatcher.storm_kite.shock").withStyle(ChatFormatting.YELLOW), true);
        }

        InteractionHand hand = kiteHand(player);
        if (hand != null) {
            player.getItemInHand(hand).hurtAndBreak(STRIKE_WEAR, player, LivingEntity.getSlotForHand(hand));
            if (kiteHand(player) == null) {
                this.discard();
            }
        }
    }

    private static ItemStack heldHammer(Player player) {
        if (player.getMainHandItem().getItem() instanceof StormcallerHammerItem) {
            return player.getMainHandItem();
        }
        return player.getOffhandItem().getItem() instanceof StormcallerHammerItem ? player.getOffhandItem() : ItemStack.EMPTY;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 16384.0;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
