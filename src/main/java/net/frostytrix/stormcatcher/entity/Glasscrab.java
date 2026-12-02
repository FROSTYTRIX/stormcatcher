package net.frostytrix.stormcatcher.entity;

import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * A little beach crab whose shell is fulgurite glass. It loves fulgurite shards (tempt and breed it with them), and
 * every thunderstorm it lives through leaves it molting once the storm clears: its old shell breaks off as
 * {@link #MOLT_MIN}-{@link #MOLT_MAX} shards. Babies don't molt yet.
 */
public class Glasscrab extends Animal {
    public static final int MOLT_MIN = 1;
    public static final int MOLT_MAX = 2;
    private static final String TAG_SAW_STORM = "SawStorm";
    private static final int STORM_CHECK_INTERVAL = 20;

    /** Lived through (part of) a thunderstorm since its last molt. */
    private boolean sawStorm;

    public Glasscrab(EntityType<? extends Glasscrab> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ARMOR, 4.0);
    }

    /** On sand, in daylight or torchlight. */
    public static boolean checkGlasscrabSpawnRules(EntityType<Glasscrab> type, LevelAccessor level, MobSpawnType spawnType,
                                                   BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(BlockTags.SAND) && level.getRawBrightness(pos, 0) > 8;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.2, Ingredient.of(ModItems.FULGURITE_SHARD.get()), false));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ModItems.FULGURITE_SHARD.get());
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return ModEntities.GLASSCRAB.get().create(level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level() instanceof ServerLevel level && this.tickCount % STORM_CHECK_INTERVAL == 0) {
            updateMolt(level);
        }
    }

    /** Notes storms as they pass; once one has cleared, molts. Returns the shards shed this call (0 most of the time). */
    public int updateMolt(ServerLevel level) {
        if (level.isThundering()) {
            sawStorm = true;
            return 0;
        }
        if (!sawStorm || this.isBaby()) {
            return 0;
        }
        sawStorm = false;
        int shards = MOLT_MIN + this.random.nextInt(MOLT_MAX - MOLT_MIN + 1);
        this.spawnAtLocation(new ItemStack(ModItems.FULGURITE_SHARD.get(), shards));
        this.playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8F, 1.4F);
        return shards;
    }

    public boolean hasSeenStorm() {
        return sawStorm;
    }

    public void setSawStorm(boolean sawStorm) {
        this.sawStorm = sawStorm;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.AMETHYST_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_BLOCK_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.ARMADILLO_STEP, 0.15F, 1.6F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(TAG_SAW_STORM, sawStorm);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        sawStorm = tag.getBoolean(TAG_SAW_STORM);
    }
}
