package net.frostytrix.stormcatcher.weather;

import java.util.List;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Riptide in a thunderstorm becomes a bolt-dash: while a player spins through the rain, every hostile within
 * {@link #REACH} blocks of them is arced for {@link #DAMAGE} and Static Charged (once per hit-invulnerability window).
 */
public final class RiptideDash {
    public static final double REACH = 2.5;
    public static final float DAMAGE = 5.0F;

    private RiptideDash() {
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level() instanceof ServerLevel level && player.isAutoSpinAttack()) {
            tick(level, player, level.isThundering() && level.isRainingAt(player.blockPosition()));
        }
    }

    /** Returns how many creatures this tick's arcs struck. */
    public static int tick(ServerLevel level, Player player, boolean storming) {
        if (!storming || !player.isAutoSpinAttack()) {
            return 0;
        }
        StormArcs.burst(level, StormArcs.center(player), 4, 0.3);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REACH),
                candidate -> candidate.invulnerableTime == 0 && StormArcs.isHostileTo(candidate, player));
        for (LivingEntity target : targets) {
            StormArcs.drawArc(level, StormArcs.center(player), StormArcs.center(target));
            target.hurt(ModDamageTypes.staticArc(level, player, player), DAMAGE);
            if (target.isAlive()) {
                StormArcs.charge(level, target, player, StormArcs.STATIC_CHARGE_DURATION);
            }
        }
        return targets.size();
    }
}
