package net.frostytrix.stormcatcher.event;

import java.util.Optional;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.weather.Foreshadowing;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Storm warnings: villagers caught outdoors while it thunders, or in the last minutes before a thunderstorm breaks,
 * head back to their beds. Every {@link #CHECK_INTERVAL} ticks such a villager is sent walking to its home if that is
 * within {@link #HOME_RANGE} blocks. Shares the {@code stormWaryAnimals} switch.
 */
public final class StormShelter {
    public static final int CHECK_INTERVAL = 40;
    public static final double HOME_RANGE = 64.0;
    private static final float SPEED = 0.6F;

    private StormShelter() {
    }

    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof Villager villager) || (villager.tickCount + villager.getId()) % CHECK_INTERVAL != 0
                || !(villager.level() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD
                || !StormcatcherConfig.STORM_WARY_ANIMALS.get()) {
            return;
        }
        if (level.isThundering() || stormIsComing(level)) {
            shelter(level, villager);
        }
    }

    private static boolean stormIsComing(ServerLevel level) {
        int ticks = Foreshadowing.ticksUntilStorm(level);
        return ticks > 0 && ticks <= Foreshadowing.HORIZON;
    }

    /** Sends a villager standing under open sky home. Returns true if it was sent. */
    public static boolean shelter(ServerLevel level, Villager villager) {
        if (!level.canSeeSky(villager.blockPosition())) {
            return false;
        }
        Brain<Villager> brain = villager.getBrain();
        Optional<GlobalPos> home = brain.getMemory(MemoryModuleType.HOME);
        if (home.isEmpty() || !home.get().dimension().equals(level.dimension())
                || home.get().pos().distSqr(villager.blockPosition()) > HOME_RANGE * HOME_RANGE) {
            return false;
        }
        brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(home.get().pos(), SPEED, 1));
        return true;
    }
}
