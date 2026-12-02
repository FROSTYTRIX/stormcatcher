package net.frostytrix.stormcatcher.weather;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.registry.ModMapDecorations;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * A filled map held in the hand marks the lightning that fell on it in the last ten minutes (see {@link StrikeLog}),
 * up to {@link #MAX_MARKS} bolts, newest first. The marks live only in memory: they come and go with the strikes and are
 * never saved with the map.
 */
public final class StrikeMaps {
    public static final int MAX_MARKS = 8;
    public static final int UPDATE_INTERVAL = 40;
    private static final String ID_PREFIX = "stormcatcher_strike_";

    /** The strike marks this mod put on each map, so stale ones can be taken off. */
    private static final Map<MapItemSavedData, Set<String>> MARKS = new WeakHashMap<>();

    private StrikeMaps() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level) || player.tickCount % UPDATE_INTERVAL != 0) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.is(Items.FILLED_MAP)) {
                MapItemSavedData data = MapItem.getSavedData(stack, level);
                if (data != null && data.dimension == level.dimension()) {
                    mark(level, data);
                }
            }
        }
    }

    /** Puts the recent strikes inside {@code data}'s area on it and takes old marks off. Returns the marks shown. */
    public static int mark(ServerLevel level, MapItemSavedData data) {
        int half = 64 << data.scale;
        List<StrikeLog.Strike> strikes = StrikeLog.recent(level).stream()
                .filter(strike -> Math.abs(strike.pos().getX() - data.centerX) < half && Math.abs(strike.pos().getZ() - data.centerZ) < half)
                .limit(MAX_MARKS)
                .toList();
        Set<String> previous = MARKS.computeIfAbsent(data, key -> new HashSet<>());
        Set<String> current = new HashSet<>();
        for (int i = 0; i < strikes.size(); i++) {
            BlockPos pos = strikes.get(i).pos();
            String id = ID_PREFIX + i;
            current.add(id);
            data.addDecoration(ModMapDecorations.STRIKE, level, id, pos.getX(), pos.getZ(), 180.0, null);
        }
        for (String stale : previous) {
            if (!current.contains(stale)) {
                data.removeDecoration(stale);
            }
        }
        MARKS.put(data, current);
        return current.size();
    }
}
