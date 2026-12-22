package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.event.StaticBees;
import net.frostytrix.stormcatcher.progression.StormAdvancements;
import net.frostytrix.stormcatcher.registry.ModGameRules;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Drives storm fronts from the overworld tick: when storms come ({@link StormSchedule}), rumbles of distant thunder
 * before a storm, then the tier rolled as it begins, and during it the tier's extra lightning (more still on mountain
 * peaks) and its hail. It also turns the wind.
 */
public final class StormTicker {
    private static final int EXTRA_STRIKE_RANGE = 32;
    /** Average ticks between extra strikes around a player standing on a thunderpeak in any thunderstorm. */
    public static final int THUNDERPEAK_INTERVAL = 160;

    private StormTicker() {
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        StormSchedule.tick(level);
        ConductiveStrikes.tickPending(level);
        Wind.get(level.getServer()).tick(level);
        StormFront front = StormFront.get(level.getServer());
        // The weather flags flip at once; isThundering() only turns true once the sky has darkened.
        boolean storming = level.getLevelData().isRaining() && level.getLevelData().isThundering();
        if (storming && front.getTier() == StormTier.NONE) {
            StormTier tier = ModGameRules.stormFronts(level.getGameRules()) ? StormTier.roll(level.getRandom()) : StormTier.THUNDERSTORM;
            front.setTier(tier);
            announce(level, tier);
        } else if (!storming && front.getTier() != StormTier.NONE) {
            if (front.getTier().atLeast(StormTier.SUPERCELL)) {
                for (ServerPlayer player : level.players()) {
                    if (player.isAlive() && level.canSeeSky(player.blockPosition())) {
                        StormAdvancements.award(player, StormAdvancements.SUPERCELL_SURVIVOR);
                    }
                }
            }
            front.setTier(StormTier.NONE);
        }

        // Sent even while foreshadowing is turned off (as 0), so no client is left with the gloom it had before.
        int untilStorm = Foreshadowing.countdown(level);
        if (level.getGameTime() % Foreshadowing.SYNC_INTERVAL == 0) {
            Foreshadowing.sync(level, untilStorm);
        }
        if (untilStorm > 0 && untilStorm <= Foreshadowing.HORIZON) {
            for (ServerPlayer player : level.players()) {
                Foreshadowing.tick(level, player, untilStorm);
            }
        }

        StormTier tier = front.getTier();
        if (tier == StormTier.NONE || !level.isThundering()) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            extraStrike(level, player, tier);
            DryStorms.tick(level, player, tier);
            if (isThunderpeak(level, player.blockPosition()) && level.getRandom().nextInt(THUNDERPEAK_INTERVAL) == 0) {
                strikeAround(level, player);
            }
            ConductiveStrikes.tick(level, player, tier);
            Hail.tick(level, player, tier);
            StormsWrath.tick(level, player, tier);
            StaticBees.tick(level, player);
            if (tier == StormTier.TEMPEST && player.tickCount % 20 == 0 && level.canSeeSky(player.blockPosition())) {
                StormAdvancements.award(player, StormAdvancements.EYE_OF_THE_TEMPEST);
            }
        }
    }

    private static void announce(ServerLevel level, StormTier tier) {
        if (!tier.atLeast(StormTier.SUPERCELL)) {
            return;
        }
        Component message = Component.translatable("storm_tier.stormcatcher.announce." + tier.getSerializedName())
                .withStyle(tier == StormTier.TEMPEST ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.AQUA);
        for (ServerPlayer player : level.players()) {
            player.displayClientMessage(message, true);
        }
    }

    /** Mountain peaks ({@code #stormcatcher:thunderpeaks}) draw extra strikes in every thunderstorm. */
    public static boolean isThunderpeak(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).is(ModTags.THUNDERPEAKS);
    }

    /** Supercells and Tempests rain extra natural lightning on open ground around each player. */
    private static void extraStrike(ServerLevel level, ServerPlayer player, StormTier tier) {
        RandomSource random = level.getRandom();
        if (tier.extraStrikeInterval() <= 0 || random.nextInt(tier.extraStrikeInterval()) != 0) {
            return;
        }
        strikeAround(level, player);
    }

    /** One natural bolt on open ground the storm reaches, within {@link #EXTRA_STRIKE_RANGE} blocks of {@code player}. */
    public static void strikeAround(ServerLevel level, ServerPlayer player) {
        RandomSource random = level.getRandom();
        int x = player.getBlockX() + random.nextInt(EXTRA_STRIKE_RANGE * 2 + 1) - EXTRA_STRIKE_RANGE;
        int z = player.getBlockZ() + random.nextInt(EXTRA_STRIKE_RANGE * 2 + 1) - EXTRA_STRIKE_RANGE;
        BlockPos column = new BlockPos(x, 0, z);
        if (!level.isLoaded(column)) {
            return;
        }
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        if (!DryStorms.reaches(level, ground)) {
            return;
        }
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(Vec3.atBottomCenterOf(ground));
            level.addFreshEntity(bolt);
        }
    }
}
