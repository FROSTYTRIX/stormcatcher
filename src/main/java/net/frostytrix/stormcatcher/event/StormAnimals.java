package net.frostytrix.stormcatcher.event;

import java.util.Optional;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.util.OpenSky;
import net.frostytrix.stormcatcher.weather.Foreshadowing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Animals feel a storm coming. While it thunders, every {@link #REACT_INTERVAL} ticks: tamed wolves that aren't told to
 * sit whine and stay within {@link #WOLF_STAY} blocks of their owner; cats, cows, sheep, pigs and chickens standing under
 * open sky look for a roof within {@link #COVER_RANGE} blocks and go there; parrots fret, flapping and squawking, already
 * in the last minutes before the storm breaks. Turned off with {@code stormWaryAnimals}.
 */
public final class StormAnimals {
    public static final int REACT_INTERVAL = 40;
    public static final double WOLF_STAY = 5.0;
    public static final int COVER_RANGE = 8;
    private static final double OWNER_RANGE = 48.0;
    private static final int COVER_HEIGHT = 3;
    private static final int LOOK_AGAIN_EVERY = 5;
    private static final double SPEED = 1.25;

    private StormAnimals() {
    }

    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof Mob mob) || (mob.tickCount + mob.getId()) % REACT_INTERVAL != 0 || !(mob.level() instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD || !StormcatcherConfig.STORM_WARY_ANIMALS.get() || mob.isNoAi()) {
            return;
        }
        if (level.isThundering() || (mob instanceof Parrot && stormIsComing(level))) {
            react(level, mob);
        }
    }

    private static boolean stormIsComing(ServerLevel level) {
        int ticks = Foreshadowing.ticksUntilStorm(level);
        return ticks > 0 && ticks <= Foreshadowing.HORIZON;
    }

    /** How {@code mob} reacts to the storm, if it is one of the wary kinds. Returns true when it did something. */
    public static boolean react(ServerLevel level, Mob mob) {
        if (mob instanceof TamableAnimal tame && tame.isOrderedToSit()) {
            return false;
        }
        if (mob instanceof Wolf wolf) {
            return wolf.isTame() && stayClose(level, wolf);
        }
        if (mob instanceof Parrot parrot) {
            return fret(level, parrot);
        }
        if ((mob instanceof Cat || mob instanceof Cow || mob instanceof Sheep || mob instanceof Pig || mob instanceof Chicken)
                && mob instanceof PathfinderMob animal && !animal.isLeashed() && OpenSky.above(level, animal.blockPosition())) {
            return seekCover(level, animal);
        }
        return false;
    }

    private static boolean stayClose(ServerLevel level, Wolf wolf) {
        LivingEntity owner = wolf.getOwner();
        if (owner == null || owner.level() != level || wolf.distanceToSqr(owner) > OWNER_RANGE * OWNER_RANGE) {
            return false;
        }
        if (level.getRandom().nextInt(3) == 0) {
            level.playSound(null, wolf.getX(), wolf.getY(), wolf.getZ(), SoundEvents.WOLF_WHINE, SoundSource.NEUTRAL, 0.8F, 1.0F);
        }
        if (wolf.distanceToSqr(owner) > WOLF_STAY * WOLF_STAY) {
            wolf.getNavigation().moveTo(owner, SPEED);
        }
        return true;
    }

    private static boolean fret(ServerLevel level, Parrot parrot) {
        RandomSource random = level.getRandom();
        level.playSound(null, parrot.getX(), parrot.getY(), parrot.getZ(), SoundEvents.PARROT_AMBIENT, SoundSource.NEUTRAL, 1.0F,
                1.4F + random.nextFloat() * 0.3F);
        level.sendParticles(ParticleTypes.CLOUD, parrot.getX(), parrot.getY(0.6), parrot.getZ(), 3, 0.2, 0.1, 0.2, 0.01);
        if (parrot.onGround()) {
            parrot.getJumpControl().jump();
        }
        return true;
    }

    /** Sends {@code animal} toward the nearest spot with a roof over it. False when none is within reach. */
    public static boolean seekCover(ServerLevel level, PathfinderMob animal) {
        Optional<BlockPos> cover = BlockPos.findClosestMatch(animal.blockPosition(), COVER_RANGE, COVER_HEIGHT,
                spot -> !OpenSky.above(level, spot) && level.isEmptyBlock(spot) && level.getBlockState(spot.below()).isSolidRender(level, spot.below()));
        if (cover.isEmpty()) {
            return false;
        }
        BlockPos spot = cover.get();
        return waitsAsCloseAsItCan(animal, spot) || animal.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, SPEED);
    }

    /**
     * True when the animal already walked a path toward {@code spot} that could not get there (a fence stands between,
     * say) and still stands at its end. Planning again would most likely lead it back to where it stands, and hunting
     * for a way that isn't there is the costliest search a mob makes, so it waits instead, looking again for a way in
     * every {@link #LOOK_AGAIN_EVERY}th time in case a gate was opened meanwhile.
     */
    private static boolean waitsAsCloseAsItCan(PathfinderMob animal, BlockPos spot) {
        Path last = animal.getNavigation().getPath();
        Node end = last == null ? null : last.getEndNode();
        return end != null && last.isDone() && !last.canReach() && spot.equals(last.getTarget())
                && end.asBlockPos().closerToCenterThan(animal.position(), 1.5) && (animal.tickCount / REACT_INTERVAL) % LOOK_AGAIN_EVERY != 0;
    }
}
