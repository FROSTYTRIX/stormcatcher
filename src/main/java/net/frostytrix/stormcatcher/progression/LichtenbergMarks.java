package net.frostytrix.stormcatcher.progression;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.network.LichtenbergMarksPayload;
import net.frostytrix.stormcatcher.registry.ModAttachments;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Lichtenberg Marks: fern-shaped scars left by lightning you survived. A player gains one each time natural lightning
 * strikes them while something protects them (a Stormcaller Hammer, Conductivity, Thunderous, or marks of their own),
 * at most one every {@code lichtenbergCooldown} ticks, up to {@link #MAX_MARKS}. Marks persist through death and unlock:
 * <ol>
 *     <li>{@link #STORM_SIGHT} - night vision whenever it thunders;</li>
 *     <li>{@link #LIGHTNING_PROOF} - lightning no longer hurts you;</li>
 *     <li>{@link #STATIC_AURA} - whatever hits you in melee is Static Charged;</li>
 *     <li>{@link #ARCING_FISTS} - bare-handed blows hit harder and arc to two more monsters.</li>
 * </ol>
 * The count is synced to every client tracking the player, which draws the scars on their skin.
 */
public final class LichtenbergMarks {
    public static final int MAX_MARKS = 7;
    public static final int STORM_SIGHT = 1;
    public static final int LIGHTNING_PROOF = 3;
    public static final int STATIC_AURA = 5;
    public static final int ARCING_FISTS = 7;
    public static final float FIST_BONUS = 4.0F;
    public static final float FIST_ARC_DAMAGE = 3.0F;
    private static final int FIST_ARC_JUMPS = 2;
    private static final double FIST_ARC_RANGE = 5.0;
    private static final int SIGHT_REFRESH = 40;
    /** Long enough that Night Vision never reaches its flickering last ten seconds between refreshes. */
    private static final int SIGHT_DURATION = 260;

    /** Saved per player: the mark count and when the last one was earned (game time). */
    public record Marks(int count, long lastMarkTime) {
        public static final Marks NONE = new Marks(0, 0L);
        public static final Codec<Marks> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("count").forGetter(Marks::count),
                Codec.LONG.fieldOf("last_mark_time").forGetter(Marks::lastMarkTime)
        ).apply(instance, Marks::new));
    }

    private LichtenbergMarks() {
    }

    public static int count(Entity entity) {
        return entity.getData(ModAttachments.LICHTENBERG_MARKS).count();
    }

    /** Sets the count outright (commands, client sync) and pushes it to clients. */
    public static void set(Player player, int count) {
        Marks current = player.getData(ModAttachments.LICHTENBERG_MARKS);
        player.setData(ModAttachments.LICHTENBERG_MARKS, new Marks(Mth.clamp(count, 0, MAX_MARKS), current.lastMarkTime()));
        sync(player);
    }

    /** Players with enough marks shrug lightning off entirely. */
    public static boolean isLightningProof(Entity entity) {
        return entity instanceof Player && count(entity) >= LIGHTNING_PROOF;
    }

    /**
     * Called when natural lightning strikes {@code player} and something protected them. Returns true if a new mark
     * bloomed (false at the cap or while the last mark is still fresh).
     */
    public static boolean onProtectedStrike(ServerLevel level, Player player) {
        Marks marks = player.getData(ModAttachments.LICHTENBERG_MARKS);
        long now = level.getGameTime();
        if (marks.count() >= MAX_MARKS || (marks.count() > 0 && now - marks.lastMarkTime() < StormcatcherConfig.LICHTENBERG_COOLDOWN.get())) {
            return false;
        }
        int count = marks.count() + 1;
        player.setData(ModAttachments.LICHTENBERG_MARKS, new Marks(count, now));
        sync(player);

        player.displayClientMessage(Component.translatable("lichtenberg.stormcatcher.gained", count, MAX_MARKS)
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
        String unlock = switch (count) {
            case STORM_SIGHT -> "storm_sight";
            case LIGHTNING_PROOF -> "lightning_proof";
            case STATIC_AURA -> "static_aura";
            case ARCING_FISTS -> "arcing_fists";
            default -> null;
        };
        if (unlock != null) {
            player.sendSystemMessage(Component.translatable("lichtenberg.stormcatcher.unlock." + unlock).withStyle(ChatFormatting.AQUA));
        }
        if (count == MAX_MARKS) {
            StormAdvancements.award(player, StormAdvancements.FERN_SCARRED);
        }
        StormArcs.burst(level, player.position().add(0.0, 1.0, 0.0), 60, 0.7);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 1.0F, 0.6F);
        return true;
    }

    /** Storm Sight: night vision for as long as it thunders. */
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide && player.tickCount % SIGHT_REFRESH == 0 && player.level().isThundering()
                && count(player) >= STORM_SIGHT) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, SIGHT_DURATION, 0, true, false, true));
        }
    }

    /** Static Aura (defending) and Arcing Fists (attacking). Only melee blows count, so arcs never feed back into this. */
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        DamageSource source = event.getSource();
        LivingEntity target = event.getEntity();
        if (target instanceof Player defender && count(defender) >= STATIC_AURA && StormArcs.isMeleeHit(source)
                && source.getEntity() instanceof LivingEntity attacker && attacker != defender) {
            StormArcs.drawArc(level, StormArcs.center(defender), StormArcs.center(attacker));
            StormArcs.charge(level, attacker, defender, StormArcs.STATIC_CHARGE_DURATION);
        }
        if (source.is(DamageTypes.PLAYER_ATTACK) && source.getEntity() instanceof Player attacker && source.getDirectEntity() == attacker
                && attacker.getMainHandItem().isEmpty() && count(attacker) >= ARCING_FISTS) {
            event.setAmount(event.getAmount() + FIST_BONUS);
            StormArcs.burst(level, StormArcs.center(target), 12, 0.3);
            StormArcs.chainDischarge(level, attacker, target, FIST_ARC_JUMPS, FIST_ARC_RANGE, FIST_ARC_DAMAGE);
        }
    }

    // ------------------------------------------------------------------------------------------------ client sync

    public static LichtenbergMarksPayload payload(Entity entity) {
        return new LichtenbergMarksPayload(entity.getId(), count(entity));
    }

    /** Tells {@code player} and everyone tracking them about the player's marks. */
    public static void sync(Player player) {
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(serverPlayer, payload(serverPlayer));
        }
    }

    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player target && event.getEntity() instanceof ServerPlayer watcher && count(target) > 0) {
            PacketDistributor.sendToPlayer(watcher, payload(target));
        }
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        sync(event.getEntity());
    }

    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        sync(event.getEntity());
    }

    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync(event.getEntity());
    }

    /** Client side of the sync: stores the count on the matching entity, if this client can see it. */
    public static void receive(Player localPlayer, LichtenbergMarksPayload payload) {
        Entity entity = localPlayer.level().getEntity(payload.entityId());
        if (entity != null) {
            entity.setData(ModAttachments.LICHTENBERG_MARKS, new Marks(Mth.clamp(payload.marks(), 0, MAX_MARKS), 0L));
        }
    }
}
