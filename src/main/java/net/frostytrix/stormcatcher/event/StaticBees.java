package net.frostytrix.stormcatcher.event;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Bees struck by lightning become Static Bees (a saved entity tag, so it survives a stay in the hive). Their sting
 * Static-Charges and they shed sparks. Bees sit out a thunderstorm in the hive, but static ones keep working from there:
 * every {@link #PULSE_INTERVAL} ticks, each hive or nest housing static bees near a player crackles and grows
 * {@link #GROWTH_PER_BEE} crop per static bee within {@link #CROP_RADIUS} blocks, as their charge fixes nitrogen into
 * the soil.
 */
public final class StaticBees {
    public static final String TAG = Stormcatcher.MOD_ID + ".static_bee";
    public static final int PULSE_INTERVAL = 100;
    public static final int HIVE_RANGE = 24;
    public static final int CROP_RADIUS = 5;
    public static final int GROWTH_PER_BEE = 1;
    private static final int SPARK_INTERVAL = 20;

    /** Per level: when each hive last pulsed, so two players near one hive don't double it. */
    private static final Map<ServerLevel, Map<BlockPos, Long>> LAST_PULSE = new WeakHashMap<>();

    private StaticBees() {
    }

    public static boolean isStatic(Bee bee) {
        return bee.getTags().contains(TAG);
    }

    /** Turns a struck bee into a Static Bee. False if it already was one. */
    public static boolean electrify(ServerLevel level, Bee bee) {
        if (!bee.addTag(TAG)) {
            return false;
        }
        bee.heal(bee.getMaxHealth());
        StormArcs.burst(level, StormArcs.center(bee), 16, 0.3);
        level.playSound(null, bee.getX(), bee.getY(), bee.getZ(), SoundEvents.BEE_LOOP_AGGRESSIVE, SoundSource.NEUTRAL, 1.0F, 1.6F);
        return true;
    }

    /** Static Bees shed a spark now and then. */
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Bee bee && bee.tickCount % SPARK_INTERVAL == 0 && isStatic(bee)
                && bee.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, bee.getX(), bee.getY(0.5), bee.getZ(), 2, 0.15, 0.1, 0.15, 0.0);
        }
    }

    /** A Static Bee's sting carries a stack of Static Charge. */
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof Bee bee && isStatic(bee) && bee.level() instanceof ServerLevel level) {
            StormArcs.drawArc(level, StormArcs.center(bee), StormArcs.center(event.getEntity()));
            StormArcs.charge(level, event.getEntity(), bee, StormArcs.STATIC_CHARGE_DURATION);
        }
    }

    /** Thunderstorm tick for one player: the static hives around them pulse. */
    public static void tick(ServerLevel level, Player player) {
        if (player.tickCount % PULSE_INTERVAL != 0) {
            return;
        }
        List<BlockPos> hives = level.getPoiManager()
                .getInRange(type -> type.is(PoiTypes.BEEHIVE) || type.is(PoiTypes.BEE_NEST), player.blockPosition(), HIVE_RANGE,
                        PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos)
                .toList();
        Map<BlockPos, Long> pulses = LAST_PULSE.computeIfAbsent(level, key -> new HashMap<>());
        long now = level.getGameTime();
        pulses.values().removeIf(time -> now - time >= PULSE_INTERVAL);
        for (BlockPos hive : hives) {
            if (!pulses.containsKey(hive)) {
                pulses.put(hive, now);
                pulseHive(level, hive);
            }
        }
    }

    /** Static bees living in the hive at {@code pos}. */
    public static int staticOccupants(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive)) {
            return 0;
        }
        int count = 0;
        List<BeehiveBlockEntity.Occupant> occupants = hive.collectComponents().get(DataComponents.BEES);
        if (occupants == null) {
            return 0;
        }
        for (BeehiveBlockEntity.Occupant occupant : occupants) {
            CompoundTag data = occupant.entityData().copyTag();
            ListTag tags = data.getList("Tags", Tag.TAG_STRING);
            for (int i = 0; i < tags.size(); i++) {
                if (TAG.equals(tags.getString(i))) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }

    /** The hive at {@code pos} crackles and grows crops around it, per static bee inside. Returns the crops grown. */
    public static int pulseHive(ServerLevel level, BlockPos pos) {
        int bees = staticOccupants(level, pos);
        if (bees <= 0) {
            return 0;
        }
        RandomSource random = level.getRandom();
        List<BlockPos> crops = new ArrayList<>();
        for (BlockPos crop : BlockPos.betweenClosed(pos.offset(-CROP_RADIUS, -3, -CROP_RADIUS), pos.offset(CROP_RADIUS, 1, CROP_RADIUS))) {
            BlockState state = level.getBlockState(crop);
            if (state.is(ModTags.STORM_FERTILIZED) && state.getBlock() instanceof BonemealableBlock plant
                    && plant.isValidBonemealTarget(level, crop, state)) {
                crops.add(crop.immutable());
            }
        }
        Util.shuffle(crops, random);
        int grown = 0;
        for (BlockPos crop : crops.subList(0, Math.min(crops.size(), bees * GROWTH_PER_BEE))) {
            BlockState state = level.getBlockState(crop);
            ((BonemealableBlock) state.getBlock()).performBonemeal(level, random, crop, state);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, crop.getX() + 0.5, crop.getY() + 0.6, crop.getZ() + 0.5, 6, 0.25, 0.2, 0.25, 0.02);
            grown++;
        }
        Vec3 center = Vec3.atCenterOf(pos);
        StormArcs.burst(level, center, 8 + bees * 4, 0.6);
        level.playSound(null, pos, SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS, 1.0F, 1.5F);
        return grown;
    }
}
