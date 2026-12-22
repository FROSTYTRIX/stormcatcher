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
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * A compass whose needle swings toward the most recent lightning strike within {@link #SEARCH_RADIUS} blocks in the last
 * ten minutes (see {@link StrikeLog}). Without one it points at the nearest fulgurite
 * ({@code #stormcatcher:fulgurite_deposits}) within {@link #FULGURITE_RADIUS} blocks, and with neither it spins like a
 * compass in the Nether.
 */
public class StrikeCompassItem extends Item {
    public static final double SEARCH_RADIUS = 256.0;
    public static final int FULGURITE_RADIUS = 48;
    private static final int UPDATE_INTERVAL = 40;

    public StrikeCompassItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (level instanceof ServerLevel serverLevel && level.getGameTime() % UPDATE_INTERVAL == 0) {
            updateTarget(stack, serverLevel, entity.blockPosition());
        }
    }

    /** Points {@code stack} at the latest strike near {@code holder}, else at the nearest fulgurite, else at nothing. */
    public static void updateTarget(ItemStack stack, ServerLevel level, BlockPos holder) {
        Optional<BlockPos> strike = StrikeLog.latestNear(level, holder, SEARCH_RADIUS);
        Optional<BlockPos> target = strike.or(() -> nearestFulgurite(level, holder));
        point(stack, target.map(pos -> GlobalPos.of(level.dimension(), pos)).orElse(null));
        if (strike.isEmpty() && target.isPresent()) {
            stack.set(ModDataComponents.COMPASS_ON_FULGURITE.get(), Unit.INSTANCE);
        } else {
            stack.remove(ModDataComponents.COMPASS_ON_FULGURITE.get());
        }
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
     * The nearest fulgurite deposit within {@link #FULGURITE_RADIUS} blocks of {@code center}, in loaded chunks. Chunk
     * sections whose palette holds no fulgurite are skipped without looking at their blocks.
     */
    public static Optional<BlockPos> nearestFulgurite(ServerLevel level, BlockPos center) {
        BlockPos best = null;
        double bestDistance = (double) FULGURITE_RADIUS * FULGURITE_RADIUS;
        int chunkRadius = SectionPos.blockToSectionCoord(FULGURITE_RADIUS) + 1;
        int centerChunkX = SectionPos.blockToSectionCoord(center.getX());
        int centerChunkZ = SectionPos.blockToSectionCoord(center.getZ());
        int minSection = Math.max(level.getMinSection(), SectionPos.blockToSectionCoord(center.getY() - FULGURITE_RADIUS));
        int maxSection = Math.min(level.getMaxSection() - 1, SectionPos.blockToSectionCoord(center.getY() + FULGURITE_RADIUS));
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
        String key = !tracking ? "idle" : stack.has(ModDataComponents.COMPASS_ON_FULGURITE.get()) ? "fulgurite" : "tracking";
        tooltip.add(Component.translatable("item.stormcatcher.strike_compass." + key).withStyle(tracking ? ChatFormatting.AQUA : ChatFormatting.GRAY));
    }
}
