package net.frostytrix.stormcatcher.item;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * A little storm cloud worn on the head. It rains on its wearer, and soaks up charge while real rain falls on them (one
 * every {@link #RAIN_CHARGE_TICKS} ticks, up to {@link #CAPACITY}). Hitting a creature marks it for
 * {@link #MARK_TICKS} ticks; while the mark lasts, the cloud strikes it with an arc every {@link #STRIKE_INTERVAL} ticks,
 * for one charge each.
 */
public class RaincloudCrownItem extends Item implements ChargeStorageItem, Equipable {
    public static final int CAPACITY = 8;
    public static final int RAIN_CHARGE_TICKS = 600;
    public static final int MARK_TICKS = 200;
    public static final int STRIKE_INTERVAL = 40;
    public static final float STRIKE_DAMAGE = 4.0F;
    public static final double STRIKE_RANGE = 16.0;

    /** Per wearer: who they marked last, and until when (game time). */
    private static final Map<Player, Mark> MARKS = new WeakHashMap<>();

    private record Mark(UUID target, long until) {
    }

    public RaincloudCrownItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getCapacity(ItemStack stack) {
        return CAPACITY;
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.HEAD;
    }

    @Override
    public Holder<SoundEvent> getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_GENERIC;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return this.swapWithEquipmentSlot(this, level, player, hand);
    }

    /** The crown worn by {@code entity}, or an empty stack. */
    public static ItemStack worn(LivingEntity entity) {
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        return head.is(ModItems.RAINCLOUD_CROWN.get()) ? head : ItemStack.EMPTY;
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level() instanceof ServerLevel level) {
            ItemStack crown = worn(player);
            if (!crown.isEmpty()) {
                tick(level, player, crown);
            }
        }
    }

    public static void tick(ServerLevel level, Player player, ItemStack crown) {
        Vec3 cloud = player.position().add(0.0, player.getBbHeight() + 0.6, 0.0);
        if (player.tickCount % 10 == 0) {
            level.sendParticles(ParticleTypes.CLOUD, cloud.x, cloud.y, cloud.z, 2, 0.25, 0.05, 0.25, 0.0);
            level.sendParticles(ParticleTypes.FALLING_WATER, cloud.x, cloud.y - 0.1, cloud.z, 3, 0.25, 0.0, 0.25, 0.0);
        }
        if (player.tickCount % RAIN_CHARGE_TICKS == 0 && level.isRainingAt(BlockPos.containing(player.getEyePosition()))) {
            StormCharge.insert(crown, 1);
        }
        if (player.tickCount % STRIKE_INTERVAL == 0) {
            LivingEntity target = markedTarget(level, player);
            if (target != null) {
                strike(level, player, crown, target);
            }
        }
    }

    /** Arcs from the cloud into {@code target}, for one charge. Returns false when the crown is empty. */
    public static boolean strike(ServerLevel level, Player wearer, ItemStack crown, LivingEntity target) {
        if (StormCharge.extract(crown, 1) <= 0) {
            return false;
        }
        StormArcs.drawArc(level, wearer.position().add(0.0, wearer.getBbHeight() + 0.6, 0.0), StormArcs.center(target));
        target.hurt(ModDamageTypes.staticArc(level, wearer, wearer), STRIKE_DAMAGE);
        if (target.isAlive()) {
            StormArcs.charge(level, target, wearer, StormArcs.STATIC_CHARGE_DURATION);
        }
        level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 0.7F, 1.4F);
        return true;
    }

    public static void mark(Player wearer, LivingEntity target) {
        MARKS.put(wearer, new Mark(target.getUUID(), wearer.level().getGameTime() + MARK_TICKS));
    }

    /** The creature {@code wearer} marked, if the mark is fresh and it is alive and in range. */
    @Nullable
    public static LivingEntity markedTarget(ServerLevel level, Player wearer) {
        Mark mark = MARKS.get(wearer);
        if (mark == null || level.getGameTime() > mark.until()) {
            return null;
        }
        Entity entity = level.getEntity(mark.target());
        return entity instanceof LivingEntity target && target.isAlive() && target.distanceTo(wearer) <= STRIKE_RANGE ? target : null;
    }

    /** Whatever the wearer hits in melee becomes the cloud's target. */
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (StormArcs.isMeleeHit(event.getSource()) && event.getSource().getEntity() instanceof Player wearer
                && !worn(wearer).isEmpty() && event.getEntity() != wearer) {
            mark(wearer, event.getEntity());
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.leyden_jar.charge", StormCharge.get(stack), StormCharge.capacity(stack))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.stormcatcher.raincloud_crown.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
