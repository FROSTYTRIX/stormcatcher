package net.frostytrix.stormcatcher.event;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.projectile.windcharge.BreezeWindCharge;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/**
 * Lightning reshapes some vanilla mobs, alongside vanilla's own creeper, pig, villager and mooshroom conversions:
 * <ul>
 *     <li>Iron golems soak the strike up and become overcharged: healed, Strength II and Speed I for two minutes.</li>
 *     <li>Sheep survive it with crackling, light-blue "static fleece".</li>
 *     <li>A horse struck by natural lightning becomes a Stormsteed: permanently faster, a better jumper, immune to
 *     lightning and never spooked by it.</li>
 *     <li>A bare-handed drowned struck by natural lightning sometimes rises holding a Channeling trident.</li>
 *     <li>A breeze becomes a Storm Breeze: its wind charges carry static, Static Charging whatever they burst on.</li>
 *     <li>An allay becomes a Charged Allay: permanently half again as fast, and immune to lightning.</li>
 * </ul>
 * A bolt keeps hitting what stands near it for several ticks, so every roll and conversion happens on its first hit only.
 */
public final class LightningTransformations {
    private static final int OVERCHARGE_TICKS = 2400;
    private static final float DROWNED_TRIDENT_CHANCE = 0.3F;
    public static final ResourceLocation STORMSTEED_SPEED = Stormcatcher.id("stormsteed_speed");
    public static final ResourceLocation STORMSTEED_JUMP = Stormcatcher.id("stormsteed_jump");
    private static final double STORMSTEED_SPEED_BONUS = 0.35;
    private static final double STORMSTEED_JUMP_BONUS = 0.2;
    public static final String STORM_BREEZE_TAG = Stormcatcher.MOD_ID + ".storm_breeze";
    public static final ResourceLocation CHARGED_ALLAY_SPEED = Stormcatcher.id("charged_allay_speed");
    private static final double CHARGED_ALLAY_BONUS = 0.5;
    /** Creatures within this many blocks of a Storm Breeze's wind charge burst get Static Charged. */
    public static final double STORM_BREEZE_RADIUS = 2.5;

    private LightningTransformations() {
    }

    /**
     * Applies a transformation if {@code event}'s entity has one. Returns true when the event has been fully handled.
     *
     * @param firstHit whether this is the bolt's first hit on the entity (see {@link LightningEvents#isFirstHit})
     */
    public static boolean apply(EntityStruckByLightningEvent event, boolean firstHit) {
        Entity entity = event.getEntity();
        LightningBolt bolt = event.getLightning();
        if (!(entity.level() instanceof ServerLevel level)) {
            return false;
        }
        if (entity instanceof IronGolem golem) {
            event.setCanceled(true);
            if (firstHit && !golem.hasEffect(MobEffects.DAMAGE_BOOST)) {
                golem.heal(golem.getMaxHealth());
                golem.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, OVERCHARGE_TICKS, 1));
                golem.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, OVERCHARGE_TICKS, 0));
                StormArcs.burst(level, StormArcs.center(golem), 40, 0.6);
            }
            return true;
        }
        if (entity instanceof Sheep sheep) {
            event.setCanceled(true);
            if (firstHit && sheep.addTag(StaticSheep.TAG)) {
                if (!sheep.isSheared()) {
                    sheep.setColor(DyeColor.LIGHT_BLUE);
                }
                StormArcs.burst(level, StormArcs.center(sheep), 24, 0.5);
            }
            return true;
        }
        if (entity instanceof AbstractHorse horse && isStormsteed(horse)) {
            event.setCanceled(true);
            return true;
        }
        if (entity instanceof Horse horse && LightningEvents.isNatural(bolt)) {
            event.setCanceled(true);
            if (firstHit) {
                makeStormsteed(level, horse);
            }
            return true;
        }
        if (entity instanceof Breeze breeze) {
            event.setCanceled(true);
            if (firstHit && breeze.addTag(STORM_BREEZE_TAG)) {
                breeze.heal(breeze.getMaxHealth());
                StormArcs.burst(level, StormArcs.center(breeze), 40, 0.6);
            }
            return true;
        }
        if (entity instanceof Bee bee) {
            event.setCanceled(true);
            if (firstHit) {
                StaticBees.electrify(level, bee);
            }
            return true;
        }
        if (entity instanceof Allay allay) {
            event.setCanceled(true);
            if (firstHit) {
                makeChargedAllay(level, allay);
            }
            return true;
        }
        if (entity instanceof Drowned drowned && firstHit && LightningEvents.isNatural(bolt) && drowned.getMainHandItem().isEmpty()
                && level.getRandom().nextFloat() < DROWNED_TRIDENT_CHANCE) {
            drowned.setItemSlot(EquipmentSlot.MAINHAND, channelingTrident(level));
        }
        return false;
    }

    /** The trident a struck drowned rises with: it carries Channeling, so its throws call lightning in a storm. */
    public static ItemStack channelingTrident(ServerLevel level) {
        ItemStack trident = new ItemStack(Items.TRIDENT);
        trident.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.CHANNELING), 1);
        return trident;
    }

    public static boolean isStormBreeze(Breeze breeze) {
        return breeze.getTags().contains(STORM_BREEZE_TAG);
    }

    public static boolean isChargedAllay(Allay allay) {
        AttributeInstance speed = allay.getAttribute(Attributes.FLYING_SPEED);
        return speed != null && speed.hasModifier(CHARGED_ALLAY_SPEED);
    }

    public static void makeChargedAllay(ServerLevel level, Allay allay) {
        if (isChargedAllay(allay)) {
            return;
        }
        for (AttributeInstance speed : new AttributeInstance[] {allay.getAttribute(Attributes.FLYING_SPEED), allay.getAttribute(Attributes.MOVEMENT_SPEED)}) {
            if (speed != null && !speed.hasModifier(CHARGED_ALLAY_SPEED)) {
                speed.addPermanentModifier(new AttributeModifier(CHARGED_ALLAY_SPEED, CHARGED_ALLAY_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
        allay.heal(allay.getMaxHealth());
        StormArcs.burst(level, StormArcs.center(allay), 30, 0.4);
        level.playSound(null, allay.getX(), allay.getY(), allay.getZ(), SoundEvents.ALLAY_ITEM_GIVEN, SoundSource.NEUTRAL, 1.0F, 1.6F);
    }

    /** A Storm Breeze's wind charge bursts in a crackle: every creature nearby but breezes gets Static Charged. */
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof BreezeWindCharge charge && charge.getOwner() instanceof Breeze breeze && isStormBreeze(breeze)
                && charge.level() instanceof ServerLevel level) {
            Vec3 burst = event.getRayTraceResult().getLocation();
            for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(burst, burst).inflate(STORM_BREEZE_RADIUS),
                    candidate -> candidate.isAlive() && !(candidate instanceof Breeze) && !candidate.isSpectator())) {
                StormArcs.drawArc(level, burst, StormArcs.center(victim));
                StormArcs.charge(level, victim, breeze, StormArcs.STATIC_CHARGE_DURATION);
            }
            StormArcs.burst(level, burst, 16, 0.5);
        }
    }

    /** Stormsteeds carry their permanent speed modifier, which also saves with the horse. */
    public static boolean isStormsteed(AbstractHorse horse) {
        AttributeInstance speed = horse.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(STORMSTEED_SPEED);
    }

    public static void makeStormsteed(ServerLevel level, Horse horse) {
        AttributeInstance speed = horse.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeInstance jump = horse.getAttribute(Attributes.JUMP_STRENGTH);
        if (speed == null || speed.hasModifier(STORMSTEED_SPEED)) {
            return;
        }
        speed.addPermanentModifier(new AttributeModifier(STORMSTEED_SPEED, STORMSTEED_SPEED_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        if (jump != null && !jump.hasModifier(STORMSTEED_JUMP)) {
            jump.addPermanentModifier(new AttributeModifier(STORMSTEED_JUMP, STORMSTEED_JUMP_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        horse.heal(horse.getMaxHealth());
        horse.clearFire();
        StormArcs.burst(level, StormArcs.center(horse), 48, 0.7);
        level.playSound(null, horse.getX(), horse.getY(), horse.getZ(), SoundEvents.HORSE_ANGRY, SoundSource.NEUTRAL, 1.2F, 1.4F);
    }
}
