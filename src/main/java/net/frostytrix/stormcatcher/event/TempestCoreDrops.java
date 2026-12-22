package net.frostytrix.stormcatcher.event;

import net.frostytrix.stormcatcher.entity.ArcWraith;
import net.frostytrix.stormcatcher.entity.TempestElemental;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Tempest Cores, the heart of the Tempest Maul, only exist in the worst storms: an Arc Wraith killed by a player while a
 * Tempest rages always drops one. The Tempest Elemental has a core of its own in its loot table.
 */
public final class TempestCoreDrops {
    private TempestCoreDrops() {
    }

    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof ArcWraith wraith && !(wraith instanceof TempestElemental) && wraith.level() instanceof ServerLevel level
                && event.getSource().getEntity() instanceof Player && dropsCore(level)) {
            event.getDrops().add(new ItemEntity(level, wraith.getX(), wraith.getY(), wraith.getZ(), new ItemStack(ModItems.TEMPEST_CORE.get())));
        }
    }

    public static boolean dropsCore(ServerLevel level) {
        return StormFront.tier(level) == StormTier.TEMPEST;
    }
}
