package net.frostytrix.stormcatcher.event;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerSpawnPhantomsEvent;

/**
 * How the living world reacts to storms: horses spook at nearby strikes and throw their riders (Stormsteeds and undead
 * horses keep their nerve), and phantoms stay grounded while it thunders.
 */
public final class StormBehaviour {
    /** Horses within this many blocks of a strike may spook; the closer, the likelier. */
    public static final double SPOOK_RADIUS = 16.0;

    private StormBehaviour() {
    }

    public static void spookHorses(ServerLevel level, BlockPos strikePos) {
        if (!StormcatcherConfig.SPOOKED_HORSES.get()) {
            return;
        }
        Vec3 strike = Vec3.atCenterOf(strikePos);
        RandomSource random = level.getRandom();
        for (AbstractHorse horse : level.getEntitiesOfClass(AbstractHorse.class, new AABB(strikePos).inflate(SPOOK_RADIUS), StormBehaviour::canSpook)) {
            double distance = horse.position().distanceTo(strike);
            if (distance <= SPOOK_RADIUS && random.nextDouble() < 1.0 - distance / SPOOK_RADIUS) {
                spook(horse);
            }
        }
    }

    public static boolean canSpook(AbstractHorse horse) {
        return horse.isAlive() && !horse.getType().is(EntityTypeTags.UNDEAD) && !LightningTransformations.isStormsteed(horse);
    }

    /** Rears up and bucks off whoever is riding. */
    public static void spook(AbstractHorse horse) {
        if (horse.isVehicle()) {
            horse.ejectPassengers();
        }
        horse.makeMad();
    }

    /** Phantoms never take wing while it thunders. */
    public static void onPlayerSpawnPhantoms(PlayerSpawnPhantomsEvent event) {
        if (StormcatcherConfig.GROUNDED_PHANTOMS.get() && event.getEntity().level().isThundering()) {
            event.setResult(PlayerSpawnPhantomsEvent.Result.DENY);
        }
    }
}
