package net.frostytrix.stormcatcher.weather;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.effect.ConductiveEffect;
import net.frostytrix.stormcatcher.item.FaradaySuit;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Lightning seeks out metal. In a thunderstorm, a player under open sky is struck at random, more often for every piece
 * of {@code #stormcatcher:conductive_gear} worn or held (unless galvanized; and every level of Conductive), less for every piece of
 * {@code #stormcatcher:insulating_gear} worn, and twice as often above y = 100. Being grounded (boots or potion) or under
 * a Faraday cage makes the player an unattractive target. The bolt is natural lightning, so Grounding Rods can intercept
 * it, and a hammer wielder simply absorbs it. A Conductor Helmet warns its wearer: the bolt falls
 * {@link #WARNING_TICKS} ticks later, on the spot where they stood.
 */
public final class ConductiveStrikes {
    private static final int HIGH_ALTITUDE = 100;
    /** Each insulating piece worn has this chance to shrug off a stack of Static Charge. */
    public static final float INSULATION_PER_PIECE = 0.25F;
    public static final int WARNING_TICKS = 40;

    private static final Map<ServerLevel, List<PendingStrike>> PENDING = new WeakHashMap<>();

    private ConductiveStrikes() {
    }

    /** A strike a Conductor Helmet saw coming. */
    private static final class PendingStrike {
        private final Vec3 pos;
        private final UUID target;
        private int ticks = WARNING_TICKS;

        private PendingStrike(Vec3 pos, UUID target) {
            this.pos = pos;
            this.target = target;
        }
    }

    /**
     * Pieces of conductive gear worn or held, plus two per level of the Conductive effect, minus one per insulating
     * piece worn (never below zero).
     */
    public static int conductivity(LivingEntity entity) {
        int pieces = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (isConductive(entity.getItemBySlot(slot))) {
                pieces++;
            }
        }
        MobEffectInstance conductive = entity.getEffect(ModEffects.CONDUCTIVE);
        if (conductive != null) {
            pieces += ConductiveEffect.CONDUCTIVITY_PER_LEVEL * (conductive.getAmplifier() + 1);
        }
        return Math.max(0, pieces - insulation(entity));
    }

    /** Metal gear ({@code #stormcatcher:conductive_gear}) that hasn't been galvanized. */
    public static boolean isConductive(ItemStack stack) {
        return stack.is(ModTags.CONDUCTIVE_GEAR) && !stack.has(ModDataComponents.GALVANIZED.get());
    }

    /** Armour pieces from {@code #stormcatcher:insulating_gear} worn. */
    public static int insulation(LivingEntity entity) {
        int pieces = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && entity.getItemBySlot(slot).is(ModTags.INSULATING_GEAR)) {
                pieces++;
            }
        }
        return pieces;
    }

    /**
     * Grounded boots, Grounding Boots or the Grounded effect: immune to Static Charge and never sought out by lightning.
     */
    public static boolean isGrounded(LivingEntity entity) {
        ItemStack boots = entity.getItemBySlot(EquipmentSlot.FEET);
        return entity.hasEffect(ModEffects.GROUNDED) || boots.is(ModItems.GROUNDING_BOOTS.get())
                || ModEnchantments.level(boots, ModEnchantments.GROUNDED) > 0;
    }

    /** Chance per tick that lightning targets {@code player}; 0 when it never would. Ignores sky exposure. */
    public static double strikeChance(Player player, StormTier tier) {
        if (!StormcatcherConfig.CONDUCTIVE_TARGETING.get() || player.isSpectator() || player.isCreative() || isGrounded(player)
                || FaradayCage.isShielded(player)) {
            return 0.0;
        }
        double chance = conductivity(player) * tier.strikeMultiplier() / StormcatcherConfig.CONDUCTIVE_STRIKE_CHANCE.get();
        return player.getY() > HIGH_ALTITUDE ? chance * 2.0 : chance;
    }

    public static void tick(ServerLevel level, Player player, StormTier tier) {
        double chance = strikeChance(player, tier);
        if (chance <= 0.0 || !level.isRainingAt(BlockPos.containing(player.getEyePosition())) || level.getRandom().nextDouble() >= chance) {
            return;
        }
        if (FaradaySuit.hasHelmet(player)) {
            scheduleStrike(level, player);
        } else {
            strikeAt(level, player.position());
        }
    }

    /** A Conductor Helmet's warning: lightning will fall where {@code player} stands now. Returns false if one is pending. */
    public static boolean scheduleStrike(ServerLevel level, Player player) {
        List<PendingStrike> pending = PENDING.computeIfAbsent(level, key -> new ArrayList<>());
        if (pending.stream().anyMatch(strike -> strike.target.equals(player.getUUID()))) {
            return false;
        }
        pending.add(new PendingStrike(player.position(), player.getUUID()));
        player.displayClientMessage(Component.translatable("item.stormcatcher.conductor_helmet.warning").withStyle(ChatFormatting.RED), true);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 1.0F, 2.0F);
        return true;
    }

    public static int pendingStrikes(ServerLevel level) {
        List<PendingStrike> pending = PENDING.get(level);
        return pending == null ? 0 : pending.size();
    }

    /** Counts warned strikes down, marking each spot with sparks, and lets them fall. Run every tick per level. */
    public static void tickPending(ServerLevel level) {
        List<PendingStrike> pending = PENDING.get(level);
        if (pending == null || pending.isEmpty()) {
            return;
        }
        Iterator<PendingStrike> iterator = pending.iterator();
        while (iterator.hasNext()) {
            PendingStrike strike = iterator.next();
            if (--strike.ticks % 5 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, strike.pos.x, strike.pos.y + 0.1, strike.pos.z, 8, 0.3, 0.05, 0.3, 0.02);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, strike.pos.x, strike.pos.y + 2.0, strike.pos.z, 4, 0.05, 1.5, 0.05, 0.0);
            }
            if (strike.ticks <= 0) {
                strikeAt(level, strike.pos);
                iterator.remove();
            }
        }
    }

    private static void strikeAt(ServerLevel level, Vec3 pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(pos);
            level.addFreshEntity(bolt);
        }
    }
}
