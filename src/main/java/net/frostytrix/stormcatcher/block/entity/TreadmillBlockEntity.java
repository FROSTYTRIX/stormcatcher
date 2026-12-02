package net.frostytrix.stormcatcher.block.entity;

import java.util.List;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.TreadmillBlock;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Charge from walking. The belt matches the pace of whoever walks forward on it, holding them in the middle, and carries
 * anything that stops off the back (see {@link #carry}). Once a second the treadmill counts its best walker: a creature on
 * the belt adds one second of work, a player walking forward one, a sprinting player two. Every {@code treadmillSecondsPerCharge} seconds of work make one
 * charge ({@link #CAPACITY} max) for touching machines and Copper Cable. Creatures that sit, sleep or have no AI don't
 * walk; neither does a sneaking player or one facing away from the belt's front.
 */
public class TreadmillBlockEntity extends BlockEntity implements ChargeBuffer {
    public static final int CAPACITY = 4;
    public static final int COUNT_INTERVAL = 20;
    /** Blocks per tick the belt carries something that isn't walking forward toward the back. */
    public static final double IDLE_DRIFT = 0.04;
    /** A forward walker is eased toward the middle of the belt by this share of its distance from it every tick... */
    private static final double CENTERING = 0.2;
    /** ...but never faster than this many blocks per tick. */
    private static final double MAX_CENTERING = 0.05;
    /** Below this much forward stride per tick, a walker counts as standing still. */
    private static final double MIN_STRIDE = 0.005;
    /** How squarely a player must face the belt's front to count as walking it (dot product of look and facing). */
    private static final double FACING_FORWARD = 0.5;
    private static final String TAG_CHARGE = "Charge";
    private static final String TAG_WORK = "Work";

    private int charge;
    private int work;

    public TreadmillBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TREADMILL.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TreadmillBlockEntity treadmill) {
        if (level instanceof ServerLevel serverLevel && Math.floorMod(level.getGameTime() + pos.asLong(), COUNT_INTERVAL) == 0) {
            if (treadmill.addWork(workOf(riders(serverLevel, pos), state.getValue(TreadmillBlock.FACING)))) {
                Vec3 top = Vec3.atCenterOf(pos).add(0.0, TreadmillBlock.HEIGHT / 16.0 - 0.5, 0.0);
                StormArcs.burst(serverLevel, top, 8, 0.4);
                level.playSound(null, pos, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, 0.3F, 1.6F);
            }
        }
    }

    /**
     * Runs the belt under {@code walker}. A walker striding forward is matched pace for pace: its speed along the belt is
     * set so that its next stride lands it a little closer to the middle of the belt, which is where it then stays, walking
     * on the spot, however fast it walks. Anything else (standing, turning, walking backward) is carried toward the back at
     * {@link #IDLE_DRIFT}. Only the side that moves the walker does this: the server for creatures, the player's own client
     * for a player (the server never moves players itself).
     */
    public static void carry(Level level, BlockPos pos, BlockState state, LivingEntity walker) {
        boolean movedHere = walker instanceof Player player ? level.isClientSide && player.isLocalPlayer() : walker.isControlledByLocalInstance();
        if (!movedHere || walker.isSpectator()) {
            return;
        }
        Direction forward = state.getValue(TreadmillBlock.FACING);
        BlockPos below = pos.below();
        // Walkers on the belt get their grip from the block under the treadmill (see LivingEntity.travel).
        float friction = level.getBlockState(below).getFriction(level, below, walker);
        double kept = friction * 0.91;
        double stride = strideAlong(walker, friction, forward);
        // Next tick the walker moves by (its speed after friction) + (its next stride, taken to equal this one).
        double next;
        if (stride > MIN_STRIDE) {
            double offset = (walker.getX() - pos.getX() - 0.5) * forward.getStepX() + (walker.getZ() - pos.getZ() - 0.5) * forward.getStepZ();
            next = Mth.clamp(-offset * CENTERING, -MAX_CENTERING, MAX_CENTERING);
        } else {
            next = stride - IDLE_DRIFT;
        }
        double speed = (next - stride) / kept;
        Vec3 motion = walker.getDeltaMovement();
        walker.setDeltaMovement(forward.getStepX() != 0 ? forward.getStepX() * speed : motion.x, motion.y,
                forward.getStepZ() != 0 ? forward.getStepZ() * speed : motion.z);
    }

    /**
     * How much speed along {@code forward} the walker gave itself this tick: the same sum LivingEntity.travel and
     * Entity.moveRelative make from its movement input (keys for a player, the move control for a creature), its speed and
     * the ground's grip.
     */
    public static double strideAlong(LivingEntity walker, float friction, Direction forward) {
        Vec3 input = new Vec3(walker.xxa, 0.0, walker.zza);
        double lengthSqr = input.lengthSqr();
        if (lengthSqr < 1.0E-7) {
            return 0.0;
        }
        double grip = walker.getSpeed() * (0.21600002F / (friction * friction * friction));
        Vec3 push = (lengthSqr > 1.0 ? input.normalize() : input).scale(grip);
        float sin = Mth.sin(walker.getYRot() * Mth.DEG_TO_RAD);
        float cos = Mth.cos(walker.getYRot() * Mth.DEG_TO_RAD);
        double x = push.x * cos - push.z * sin;
        double z = push.z * cos + push.x * sin;
        return x * forward.getStepX() + z * forward.getStepZ();
    }

    /** Living things standing on the belt. */
    public static List<LivingEntity> riders(Level level, BlockPos pos) {
        AABB belt = new AABB(pos.getX(), pos.getY() + TreadmillBlock.HEIGHT / 16.0 - 0.05, pos.getZ(),
                pos.getX() + 1.0, pos.getY() + TreadmillBlock.HEIGHT / 16.0 + 0.3, pos.getZ() + 1.0);
        return level.getEntitiesOfClass(LivingEntity.class, belt, entity -> entity.isAlive() && !entity.isSpectator());
    }

    /**
     * Seconds of work the riders put in this second (the best one counts): 1 for a creature, 1 for a player walking toward
     * the belt's front ({@code facing}), 2 for one sprinting.
     */
    public static int workOf(List<LivingEntity> riders, Direction facing) {
        int best = 0;
        for (LivingEntity rider : riders) {
            if (rider instanceof Player player) {
                if (!player.isShiftKeyDown() && facesForward(player, facing)) {
                    best = Math.max(best, player.isSprinting() ? 2 : 1);
                }
            } else if (rider instanceof Mob mob && !mob.isNoAi() && !mob.isSleeping()
                    && !(mob instanceof TamableAnimal tame && tame.isOrderedToSit())) {
                best = Math.max(best, 1);
            }
        }
        return best;
    }

    private static boolean facesForward(Player player, Direction facing) {
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
        return look.x * facing.getStepX() + look.z * facing.getStepZ() > FACING_FORWARD;
    }

    /**
     * Adds {@code seconds} of work, turning every full {@code treadmillSecondsPerCharge} into a charge.
     *
     * @return whether a charge was made
     */
    public boolean addWork(int seconds) {
        if (seconds <= 0 || charge >= CAPACITY) {
            return false;
        }
        work += seconds;
        int perCharge = StormcatcherConfig.TREADMILL_SECONDS_PER_CHARGE.get();
        boolean made = false;
        while (work >= perCharge && charge < CAPACITY) {
            work -= perCharge;
            insertCharge(1);
            made = true;
        }
        setChanged();
        return made;
    }

    public int getWork() {
        return work;
    }

    /** How far the walking has got toward the next charge, 0-99 (0 once the treadmill is full). */
    public int progressPercent() {
        return charge >= CAPACITY ? 0 : Math.min(99, work * 100 / StormcatcherConfig.TREADMILL_SECONDS_PER_CHARGE.get());
    }

    @Override
    public int getCharge() {
        return charge;
    }

    @Override
    public int getCapacity() {
        return CAPACITY;
    }

    @Override
    public void setCharge(int value) {
        int clamped = Mth.clamp(value, 0, CAPACITY);
        if (clamped == charge) {
            return;
        }
        charge = clamped;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_CHARGE, charge);
        tag.putInt(TAG_WORK, work);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge = Mth.clamp(tag.getInt(TAG_CHARGE), 0, CAPACITY);
        work = Math.max(0, tag.getInt(TAG_WORK));
    }
}
