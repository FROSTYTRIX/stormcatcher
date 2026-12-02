package net.frostytrix.stormcatcher.item;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.frostytrix.stormcatcher.weather.StrikeLog;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * A compass whose needle swings toward the most recent lightning strike within {@link #SEARCH_RADIUS} blocks in the last
 * ten minutes (see {@link StrikeLog}). Tuned with a fulgurite shard ({@code stormcatcher:compass_tuned}), it points at
 * the nearest fulgurite ({@code #stormcatcher:fulgurite_deposits}) within {@link #TUNED_RADIUS} blocks instead. With
 * nothing to point at, it spins like a compass in the Nether.
 */
public class StrikeCompassItem extends Item {
    public static final double SEARCH_RADIUS = 256.0;
    public static final int TUNED_RADIUS = 48;
    private static final int UPDATE_INTERVAL = 20;
    private static final int TUNED_UPDATE_INTERVAL = 40;

    public StrikeCompassItem(Properties properties) {
        super(properties);
    }

    public static boolean isTuned(ItemStack stack) {
        return stack.has(ModDataComponents.COMPASS_TUNED.get());
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (isTuned(stack)) {
            if (level.getGameTime() % TUNED_UPDATE_INTERVAL == 0) {
                point(stack, nearestFulgurite(serverLevel, entity.blockPosition()).map(pos -> GlobalPos.of(level.dimension(), pos)).orElse(null));
            }
        } else if (level.getGameTime() % UPDATE_INTERVAL == 0) {
            updateTarget(stack, serverLevel, entity.blockPosition());
        }
    }

    /** Points {@code stack} at the latest strike near {@code holder}, or clears it. */
    public static void updateTarget(ItemStack stack, ServerLevel level, BlockPos holder) {
        point(stack, StrikeLog.latestNear(level, holder, SEARCH_RADIUS).map(pos -> GlobalPos.of(level.dimension(), pos)).orElse(null));
    }

    private static void point(ItemStack stack, GlobalPos target) {
        if (Objects.equals(stack.get(ModDataComponents.STRIKE_TARGET.get()), target)) {
            return;
        }
        if (target == null) {
            stack.remove(ModDataComponents.STRIKE_TARGET.get());
        } else {
            stack.set(ModDataComponents.STRIKE_TARGET.get(), target);
        }
    }

    /**
     * The nearest fulgurite deposit within {@link #TUNED_RADIUS} blocks of {@code center}, in loaded chunks. Chunk
     * sections whose palette holds no fulgurite are skipped without looking at their blocks.
     */
    public static Optional<BlockPos> nearestFulgurite(ServerLevel level, BlockPos center) {
        BlockPos best = null;
        double bestDistance = (double) TUNED_RADIUS * TUNED_RADIUS;
        int chunkRadius = SectionPos.blockToSectionCoord(TUNED_RADIUS) + 1;
        int centerChunkX = SectionPos.blockToSectionCoord(center.getX());
        int centerChunkZ = SectionPos.blockToSectionCoord(center.getZ());
        int minSection = Math.max(level.getMinSection(), SectionPos.blockToSectionCoord(center.getY() - TUNED_RADIUS));
        int maxSection = Math.min(level.getMaxSection() - 1, SectionPos.blockToSectionCoord(center.getY() + TUNED_RADIUS));
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int chunkX = centerChunkX - chunkRadius; chunkX <= centerChunkX + chunkRadius; chunkX++) {
            for (int chunkZ = centerChunkZ - chunkRadius; chunkZ <= centerChunkZ + chunkRadius; chunkZ++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }
                for (int sectionY = minSection; sectionY <= maxSection; sectionY++) {
                    LevelChunkSection section = chunk.getSection(level.getSectionIndexFromSectionY(sectionY));
                    if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(ModTags.FULGURITE_DEPOSITS))) {
                        continue;
                    }
                    for (int y = 0; y < 16; y++) {
                        for (int z = 0; z < 16; z++) {
                            for (int x = 0; x < 16; x++) {
                                if (!section.getBlockState(x, y, z).is(ModTags.FULGURITE_DEPOSITS)) {
                                    continue;
                                }
                                cursor.set(SectionPos.sectionToBlockCoord(chunkX) + x, SectionPos.sectionToBlockCoord(sectionY) + y,
                                        SectionPos.sectionToBlockCoord(chunkZ) + z);
                                double distance = cursor.distSqr(center);
                                if (distance < bestDistance) {
                                    bestDistance = distance;
                                    best = cursor.immutable();
                                }
                            }
                        }
                    }
                }
            }
        }
        return Optional.ofNullable(best);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        boolean tracking = stack.has(ModDataComponents.STRIKE_TARGET.get());
        if (isTuned(stack)) {
            tooltip.add(Component.translatable(tracking ? "item.stormcatcher.strike_compass.tuned_tracking" : "item.stormcatcher.strike_compass.tuned_idle")
                    .withStyle(tracking ? ChatFormatting.AQUA : ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable(tracking ? "item.stormcatcher.strike_compass.tracking" : "item.stormcatcher.strike_compass.idle")
                .withStyle(tracking ? ChatFormatting.AQUA : ChatFormatting.GRAY));
    }
}
