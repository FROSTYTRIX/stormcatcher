package net.frostytrix.stormcatcher.weather;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.frostytrix.stormcatcher.Stormcatcher;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Lightning seeks out metal. In a thunderstorm, a player under open sky is struck at random, more often for every piece
 * of metal gear worn or held ({@link #isMetal}, unless galvanized; and every level of Conductive), less for every piece of
 * {@code #stormcatcher:insulating_gear} worn, and twice as often above y = 100, all scaled by difficulty
 * ({@link Hazards}). Being grounded (boots or potion) or under a Faraday cage makes the player an unattractive target.
 * The bolt is natural lightning, so Grounding Rods can intercept it, and a hammer wielder simply absorbs it.
 * <p>
 * It never comes unannounced. The metal crackles for {@link #TELL_TICKS} ticks first, and the bolt then finds the player
 * wherever they are, unless they got under cover in time. A Conductor Helmet sees it sooner: the bolt falls
 * {@link #WARNING_TICKS} ticks later, on the spot where they stood.
 */
public final class ConductiveStrikes {
    private static final int HIGH_ALTITUDE = 100;
    /** Each insulating piece worn has this chance to shrug off a stack of Static Charge. */
    public static final float INSULATION_PER_PIECE = 0.25F;
    public static final int WARNING_TICKS = 40;
    /** How long the metal crackles before a strike that the player had no helmet to see coming. */
    public static final int TELL_TICKS = 16;

    private static final Map<ServerLevel, List<PendingStrike>> PENDING = new WeakHashMap<>();
    /** Other mods' gear, by whether it is mended with an ingot; cleared whenever tags reload. */
    private static final Map<Item, Boolean> MODDED_METAL = new ConcurrentHashMap<>();

    private ConductiveStrikes() {
    }

    /**
     * A strike on its way. A helmet's warned strike falls where the player stood; an unwarned one follows them and
     * fizzles if they reach cover first.
     */
    private static final class PendingStrike {
        private Vec3 pos;
        private final UUID targetId;
        /**
         * The player an unwarned strike follows; null for a helmet's warned strike, which stays where it was marked. Held
         * weakly: a player leads back to the level, which a strike caught by the world closing would keep in memory.
         */
        @Nullable
        private final WeakReference<Player> seeking;
        private int ticks;

        private PendingStrike(Player target, boolean seeking) {
            this.pos = target.position();
            this.targetId = target.getUUID();
            this.seeking = seeking ? new WeakReference<>(target) : null;
            this.ticks = seeking ? TELL_TICKS : WARNING_TICKS;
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

    /** Metal gear that hasn't been galvanized. */
    public static boolean isConductive(ItemStack stack) {
        return isMetal(stack) && !stack.has(ModDataComponents.GALVANIZED.get());
    }

    /**
     * Metal gear: {@code #stormcatcher:conductive_gear}, or armour and tools from other mods that are mended with an ingot
     * ({@code #c:ingots}), unless tagged {@code #stormcatcher:non_conductive_gear} or insulating. Vanilla's and this mod's
     * own gear only count through the tag, so netherite and diamond stay out.
     */
    public static boolean isMetal(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(ModTags.CONDUCTIVE_GEAR)) {
            return true;
        }
        if (stack.is(ModTags.NON_CONDUCTIVE_GEAR) || stack.is(ModTags.INSULATING_GEAR)) {
            return false;
        }
        return MODDED_METAL.computeIfAbsent(stack.getItem(), ConductiveStrikes::isModdedMetal);
    }

    private static boolean isModdedMetal(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return !id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) && !id.getNamespace().equals(Stormcatcher.MOD_ID)
                && mendedWithIngot(item);
    }

    /** Armour or a tool whose repair material is an ingot ({@code #c:ingots}). */
    public static boolean mendedWithIngot(Item item) {
        Ingredient repair = null;
        if (item instanceof ArmorItem armor) {
            repair = armor.getMaterial().value().repairIngredient().get();
        } else if (item instanceof TieredItem tiered) {
            repair = tiered.getTier().getRepairIngredient();
        }
        return repair != null && Arrays.stream(repair.getItems()).anyMatch(material -> material.is(Tags.Items.INGOTS));
    }

    /** Tags decide what counts as an ingot, so the answers are worked out again after a reload. */
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        MODDED_METAL.clear();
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
        double chance = conductivity(player) * tier.strikeMultiplier() * Hazards.scale(player.level())
                / StormcatcherConfig.CONDUCTIVE_STRIKE_CHANCE.get();
        return player.getY() > HIGH_ALTITUDE ? chance * 2.0 : chance;
    }

    public static void tick(ServerLevel level, Player player, StormTier tier) {
        double chance = strikeChance(player, tier);
        if (chance <= 0.0 || !exposed(level, player) || level.getRandom().nextDouble() >= chance) {
            return;
        }
        if (FaradaySuit.hasHelmet(player)) {
            scheduleStrike(level, player);
        } else {
            scheduleSeekingStrike(level, player);
        }
    }

    /** Out in the rain, where a bolt can reach. */
    private static boolean exposed(ServerLevel level, Player player) {
        return DryStorms.reaches(level, BlockPos.containing(player.getEyePosition()));
    }

    /** A Conductor Helmet's warning: lightning will fall where {@code player} stands now. Returns false if one is pending. */
    public static boolean scheduleStrike(ServerLevel level, Player player) {
        if (!schedule(level, new PendingStrike(player, false))) {
            return false;
        }
        player.displayClientMessage(Component.translatable("item.stormcatcher.conductor_helmet.warning").withStyle(ChatFormatting.RED), true);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 1.0F, 2.0F);
        return true;
    }

    /**
     * No helmet: the player's metal crackles, and {@link #TELL_TICKS} ticks later the bolt finds them, unless they are
     * under cover by then. Returns false if a strike is already on its way.
     */
    public static boolean scheduleSeekingStrike(ServerLevel level, Player player) {
        if (!schedule(level, new PendingStrike(player, true))) {
            return false;
        }
        player.displayClientMessage(Component.translatable("stormcatcher.conductive.warning").withStyle(ChatFormatting.GOLD), true);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.METAL_CRACKLE.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        return true;
    }

    private static boolean schedule(ServerLevel level, PendingStrike strike) {
        List<PendingStrike> pending = PENDING.computeIfAbsent(level, key -> new ArrayList<>());
        if (pending.stream().anyMatch(other -> other.targetId.equals(strike.targetId))) {
            return false;
        }
        pending.add(strike);
        return true;
    }

    public static int pendingStrikes(ServerLevel level) {
        List<PendingStrike> pending = PENDING.get(level);
        return pending == null ? 0 : pending.size();
    }

    /** Counts strikes on their way down, marking each spot (or crackling over each target) with sparks, and lets them fall. */
    public static void tickPending(ServerLevel level) {
        List<PendingStrike> pending = PENDING.get(level);
        if (pending == null || pending.isEmpty()) {
            return;
        }
        Iterator<PendingStrike> iterator = pending.iterator();
        while (iterator.hasNext()) {
            PendingStrike strike = iterator.next();
            Player target = strike.seeking == null ? null : strike.seeking.get();
            if (strike.seeking != null && (target == null || target.isRemoved() || !target.isAlive() || target.level() != level)) {
                iterator.remove();
                continue;
            }
            if (target != null) {
                strike.pos = target.position();
                if (strike.ticks % 3 == 0) {
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY() + target.getBbHeight() * 0.6,
                            target.getZ(), 6, target.getBbWidth() * 0.6, target.getBbHeight() * 0.4, target.getBbWidth() * 0.6, 0.05);
                }
            } else if (strike.ticks % 5 == 0) {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, strike.pos.x, strike.pos.y + 0.1, strike.pos.z, 8, 0.3, 0.05, 0.3, 0.02);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, strike.pos.x, strike.pos.y + 2.0, strike.pos.z, 4, 0.05, 1.5, 0.05, 0.0);
            }
            if (--strike.ticks > 0) {
                continue;
            }
            iterator.remove();
            if (target != null && !exposed(level, target)) {
                level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.WEATHER, 0.4F, 1.6F);
                continue;
            }
            strikeAt(level, strike.pos);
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
