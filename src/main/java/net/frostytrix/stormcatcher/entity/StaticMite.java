package net.frostytrix.stormcatcher.entity;

import java.util.EnumSet;
import net.frostytrix.stormcatcher.block.entity.ChargeBuffer;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModPoiTypes;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A silverfish-like pest that infests fulgurite geodes: strikes that charge Budding Fulgurite sometimes wake one. Mites
 * eat charge. They scurry to Storm Collectors, Capacitor Banks and generators and drain them, and their bites drain the
 * charge you carry. A Grounding Rod within {@link #ROD_REACH} blocks shocks them every second.
 */
public class StaticMite extends Monster {
    public static final int ROD_REACH = 8;
    public static final float ROD_SHOCK = 2.0F;
    /** Chance, per budding fulgurite charged by a strike, that a mite crawls out. */
    public static final float INFEST_CHANCE = 0.04F;
    private static final int FEED_INTERVAL = 20;
    private static final int SEARCH_RADIUS = 8;

    public StaticMite(EntityType<? extends StaticMite> type, Level level) {
        super(type, level);
        this.xpReward = 3;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, false));
        this.goalSelector.addGoal(3, new DrainChargeGoal(this));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, player -> carriesCharge((Player) player)));
    }

    /** Wakes a mite beside a budding fulgurite block a strike just charged, if a roll of {@link #INFEST_CHANCE} says so. */
    @Nullable
    public static StaticMite maybeInfest(ServerLevel level, BlockPos budding, RandomSource random) {
        if (random.nextFloat() >= INFEST_CHANCE) {
            return null;
        }
        for (Direction direction : Direction.values()) {
            BlockPos spot = budding.relative(direction);
            if (level.getBlockState(spot).isAir() && level.getBlockState(spot.above()).isAir()) {
                StaticMite mite = ModEntities.STATIC_MITE.get().create(level);
                if (mite != null) {
                    mite.moveTo(Vec3.atBottomCenterOf(spot));
                    level.addFreshEntity(mite);
                    return mite;
                }
            }
        }
        return null;
    }

    public static boolean carriesCharge(Player player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (StormCharge.get(inventory.getItem(slot)) > 0) {
                return true;
            }
        }
        return false;
    }

    /** A bite drains one charge from the first charged item the victim carries. */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof Player player && this.level() instanceof ServerLevel level) {
            Inventory inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (StormCharge.extract(stack, 1) > 0) {
                    StormArcs.drawArc(level, StormArcs.center(player), StormArcs.center(this));
                    this.heal(1.0F);
                    break;
                }
            }
        }
        return hit;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel level && this.tickCount % 20 == 0) {
            shockNearRods(level);
        }
    }

    /** Grounding Rods earth the mite's stolen charge through it. Returns true if it was shocked. */
    public boolean shockNearRods(ServerLevel level) {
        boolean rodNearby = level.getPoiManager().getInRange(type -> type.is(ModPoiTypes.GROUNDING_ROD.getKey()), this.blockPosition(),
                ROD_REACH, PoiManager.Occupancy.ANY).findAny().isPresent();
        if (!rodNearby) {
            return false;
        }
        StormArcs.burst(level, StormArcs.center(this), 8, 0.2);
        this.hurt(ModDamageTypes.staticShock(level), ROD_SHOCK);
        return true;
    }

    /** Eats one charge out of {@code buffer}. Returns true if there was any. */
    public boolean feedOn(ServerLevel level, BlockPos pos, ChargeBuffer buffer) {
        if (buffer.extractCharge(1) <= 0) {
            return false;
        }
        StormArcs.drawArc(level, Vec3.atCenterOf(pos), StormArcs.center(this));
        this.heal(1.0F);
        level.playSound(null, pos, SoundEvents.SILVERFISH_AMBIENT, SoundSource.HOSTILE, 0.6F, 1.6F);
        return true;
    }

    /** Walks to the nearest charge source with charge in it and eats from it while beside it. */
    static class DrainChargeGoal extends Goal {
        private final StaticMite mite;
        @Nullable
        private BlockPos target;
        private int feedTimer;

        DrainChargeGoal(StaticMite mite) {
            this.mite = mite;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mite.getTarget() != null || mite.getRandom().nextInt(20) != 0) {
                return false;
            }
            target = findFood();
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && mite.getTarget() == null
                    && mite.level().getBlockEntity(target) instanceof ChargeBuffer buffer && buffer.getCharge() > 0;
        }

        @Override
        public void start() {
            feedTimer = FEED_INTERVAL;
            if (target != null) {
                mite.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public void tick() {
            if (target == null || !(mite.level() instanceof ServerLevel level)) {
                return;
            }
            if (mite.distanceToSqr(Vec3.atCenterOf(target)) > 4.0) {
                if (mite.getNavigation().isDone()) {
                    mite.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
                }
                return;
            }
            mite.getLookControl().setLookAt(Vec3.atCenterOf(target));
            if (--feedTimer <= 0 && level.getBlockEntity(target) instanceof ChargeBuffer buffer) {
                feedTimer = FEED_INTERVAL;
                mite.feedOn(level, target, buffer);
            }
        }

        @Override
        public void stop() {
            target = null;
        }

        @Nullable
        private BlockPos findFood() {
            BlockPos origin = mite.blockPosition();
            BlockPos best = null;
            double bestDistance = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-SEARCH_RADIUS, -4, -SEARCH_RADIUS), origin.offset(SEARCH_RADIUS, 4, SEARCH_RADIUS))) {
                if (mite.level().getBlockEntity(pos) instanceof ChargeBuffer buffer && buffer.getCharge() > 0) {
                    double distance = pos.distSqr(origin);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = pos.immutable();
                    }
                }
            }
            return best;
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SILVERFISH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SILVERFISH_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.SILVERFISH_STEP, 0.15F, 1.4F);
    }
}
