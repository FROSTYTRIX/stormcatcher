package net.frostytrix.stormcatcher.item;

import java.util.List;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.entity.StormSpirit;
import net.frostytrix.stormcatcher.entity.ThrownStormHammer;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.DryStorms;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.jetbrains.annotations.Nullable;

/**
 * A copper-and-fulgurite war hammer that stores {@link #BASE_CAPACITY} storm charge, plus 1 per Capacitance level.
 * <ul>
 *     <li>Charged hits spend 1 charge to chain lightning between nearby hostiles and leave them Static Charged.</li>
 *     <li>Hitting a target that already has Static Charge overloads it for bonus damage.</li>
 *     <li>Use spends {@link #CALL_LIGHTNING_COST} charge to call a real lightning bolt where you aim.</li>
 *     <li>Sneak-use, Stormstep: spends {@link #STORMSTEP_COST} charge to dash forward, spinning through whatever is in
 *     the way.</li>
 *     <li>A charged hit while falling at least {@link #THUNDERCLAP_MIN_FALL} blocks, Thunderclap: spends 1 more charge
 *     for a shockwave that arcs into every hostile around the target, harder the further you fell, and cancels your
 *     fall.</li>
 *     <li>With Recall: a held press throws the hammer; it strikes, calls a bolt with one charge and flies back. A tap
 *     still calls lightning, on release.</li>
 *     <li>Recharges at a Storm Collector, from carried Leyden Jars, slowly under a stormy sky, and instantly when struck
 *     by lightning.</li>
 * </ul>
 */
public class StormcallerHammerItem extends Item implements ChargeStorageItem {
    public static final int BASE_CAPACITY = 5;
    public static final int CALL_LIGHTNING_COST = 2;
    private static final int CALL_LIGHTNING_COOLDOWN = 60;
    private static final int DURABILITY = 1024;
    private static final int ENCHANTMENT_VALUE = 14;
    private static final int JAR_REFILL_INTERVAL = 10;

    public static final int THROW_THRESHOLD = 10;
    public static final float THROW_POWER = 2.0F;
    private static final int RECALL_USE_DURATION = 72000;

    public static final int STORMSTEP_COST = 1;
    private static final int STORMSTEP_COOLDOWN = 30;
    private static final int STORMSTEP_SPIN_TICKS = 10;
    private static final float STORMSTEP_SPIN_DAMAGE = 6.0F;
    private static final double STORMSTEP_SPEED = 1.6;
    public static final float THUNDERCLAP_MIN_FALL = 2.5F;
    public static final double THUNDERCLAP_RADIUS = 3.5;
    private static final float THUNDERCLAP_MAX_DAMAGE = 12.0F;
    /** What a charged hit's damage is multiplied by against {@link StormSpirit storm spirits}. */
    public static final float SPIRIT_DAMAGE_MULTIPLIER = 1.5F;

    public StormcallerHammerItem(Properties properties) {
        super(properties);
    }

    public static Item.Properties createProperties() {
        return new Item.Properties()
                .durability(DURABILITY)
                .rarity(Rarity.RARE)
                .fireResistant()
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE,
                                new AttributeModifier(BASE_ATTACK_DAMAGE_ID, 7.0, AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED,
                                new AttributeModifier(BASE_ATTACK_SPEED_ID, -3.0, AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .build());
    }

    @Override
    public int getCapacity(ItemStack stack) {
        return BASE_CAPACITY + ModEnchantments.level(stack, ModEnchantments.CAPACITANCE);
    }

    /** Charged hits bite deeper into storm spirits. The charge itself is spent in {@link #hurtEnemy}, after the damage. */
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof StormSpirit && StormArcs.isMeleeHit(event.getSource())
                && event.getSource().getEntity() instanceof LivingEntity attacker
                && attacker.getMainHandItem().getItem() instanceof StormcallerHammerItem
                && StormCharge.get(attacker.getMainHandItem()) > 0) {
            event.setAmount(event.getAmount() * SPIRIT_DAMAGE_MULTIPLIER);
        }
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (StormCharge.get(stack) > 0 && attacker.level() instanceof ServerLevel level) {
            discharge(level, attacker, target);
            StormCharge.extract(stack, 1);
            if (attacker.fallDistance >= THUNDERCLAP_MIN_FALL && StormCharge.get(stack) > 0) {
                thunderclap(level, attacker, target, attacker.fallDistance);
                StormCharge.extract(stack, 1);
                attacker.resetFallDistance();
            }
        }
        return true;
    }

    /** Thunderclap damage for a smash from {@code fallDistance} blocks: 2, plus 0.75 per block, capped at 12. */
    public static float thunderclapDamage(float fallDistance) {
        return Math.min(THUNDERCLAP_MAX_DAMAGE, 2.0F + fallDistance * 0.75F);
    }

    /** The shockwave of a falling smash: every hostile around {@code target} is arced, lifted and Static Charged. */
    public static int thunderclap(ServerLevel level, LivingEntity attacker, LivingEntity target, float fallDistance) {
        float damage = thunderclapDamage(fallDistance);
        List<LivingEntity> caught = level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(THUNDERCLAP_RADIUS),
                candidate -> candidate != target && StormArcs.isHostileTo(candidate, attacker));
        for (LivingEntity victim : caught) {
            StormArcs.drawArc(level, StormArcs.center(target), StormArcs.center(victim));
            victim.hurt(ModDamageTypes.staticArc(level, attacker, attacker), damage);
            victim.push(0.0, 0.4, 0.0);
            if (victim.isAlive()) {
                StormArcs.charge(level, victim, attacker, StormArcs.STATIC_CHARGE_DURATION);
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, target.getX(), target.getY(), target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
        StormArcs.burst(level, target.position().add(0.0, 0.2, 0.0), 40, 1.2);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.0F, 1.0F);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 1.0F, 0.7F);
        return caught.size();
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
    }

    private static void discharge(ServerLevel level, LivingEntity attacker, LivingEntity target) {
        float arcDamage = StormcatcherConfig.HAMMER_ARC_DAMAGE.get().floatValue();
        double arcRange = StormcatcherConfig.HAMMER_ARC_RANGE.get();
        int jumps = StormcatcherConfig.HAMMER_ARC_JUMPS.get();

        MobEffectInstance stored = target.getEffect(ModEffects.STATIC_CHARGE);
        if (target.isAlive() && stored != null) {
            // Overload: the stored static detonates, harder for every stack (I: x1, II: x1.5, III: x2).
            float stacks = stored.getAmplifier() + 1.0F;
            float multiplier = StormcatcherConfig.HAMMER_OVERLOAD_MULTIPLIER.get().floatValue() * (0.5F + 0.5F * stacks);
            StormArcs.overload(level, target, attacker, arcDamage * multiplier);
            jumps += 2;
        } else if (target.isAlive()) {
            StormArcs.charge(level, target, attacker, StormArcs.STATIC_CHARGE_DURATION);
        }

        StormArcs.chainDischarge(level, attacker, target, jumps, arcRange, arcDamage);
        level.playSound(null, target.getX(), target.getY(), target.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            return stormstep(level, player, stack);
        }
        if (hasRecall(stack)) {
            // Recall: a tap still calls lightning (on release); a held press throws the hammer.
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        return callLightning(level, player, hand, stack);
    }

    public static boolean hasRecall(ItemStack stack) {
        return ModEnchantments.level(stack, ModEnchantments.RECALL) > 0;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return hasRecall(stack) ? RECALL_USE_DURATION : 0;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return hasRecall(stack) ? UseAnim.SPEAR : UseAnim.NONE;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player) || !hasRecall(stack)) {
            return;
        }
        if (getUseDuration(stack, entity) - timeLeft >= THROW_THRESHOLD) {
            throwWeapon(level, player, stack);
        } else {
            callLightning(level, player, entity.getUsedItemHand(), stack);
        }
    }

    /**
     * Recall: throws the weapon; it strikes, calls a bolt with one charge, and flies back. Like a trident, it stays in the
     * hand when the throw would break it.
     */
    protected void throwWeapon(Level level, Player player, ItemStack stack) {
        if (stack.getDamageValue() >= stack.getMaxDamage() - 1) {
            return;
        }
        if (!level.isClientSide) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
            ThrownStormHammer thrown = new ThrownStormHammer(level, player, stack);
            thrown.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, THROW_POWER, 1.0F);
            if (player.hasInfiniteMaterials()) {
                thrown.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            }
            level.addFreshEntity(thrown);
            level.playSound(null, thrown, SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1.0F, 0.7F);
            if (!player.hasInfiniteMaterials()) {
                player.getInventory().removeItem(stack);
            }
        }
        player.awardStat(Stats.ITEM_USED.get(this));
    }

    /** Spends {@link #CALL_LIGHTNING_COST} charge to call a bolt where the player aims (or on a painted target). */
    protected InteractionResultHolder<ItemStack> callLightning(Level level, Player player, InteractionHand hand, ItemStack stack) {
        if (StormCharge.get(stack) < CALL_LIGHTNING_COST) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("item.stormcatcher.stormcaller_hammer.insufficient_charge",
                        CALL_LIGHTNING_COST).withStyle(ChatFormatting.RED), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        Vec3 strike = strikeTarget(level, player, StormcatcherConfig.HAMMER_CALL_RANGE.get());
        if (strike == null) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("item.stormcatcher.stormcaller_hammer.no_target")
                        .withStyle(ChatFormatting.GRAY), true);
            }
            return InteractionResultHolder.fail(stack);
        }

        if (level instanceof ServerLevel serverLevel) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
            if (bolt != null) {
                bolt.moveTo(strike);
                bolt.setCause(player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
                bolt.addTag(LightningEvents.ARTIFICIAL_BOLT_TAG);
                serverLevel.addFreshEntity(bolt);
            }
            StormArcs.drawArc(serverLevel, player.getEyePosition().subtract(0.0, 0.3, 0.0), strike.add(0.0, 0.5, 0.0));
            StormCharge.extract(stack, CALL_LIGHTNING_COST);
            stack.hurtAndBreak(2, player, LivingEntity.getSlotForHand(hand));
        }
        player.getCooldowns().addCooldown(this, CALL_LIGHTNING_COOLDOWN);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /**
     * Stormstep: a short dash along the look direction with a riptide spin (whatever it touches takes a hammer blow).
     * Both sides apply the dash, because the client owns its player's movement; the server spends the charge.
     */
    private InteractionResultHolder<ItemStack> stormstep(Level level, Player player, ItemStack stack) {
        if (StormCharge.get(stack) < STORMSTEP_COST) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("item.stormcatcher.stormcaller_hammer.insufficient_charge",
                        STORMSTEP_COST).withStyle(ChatFormatting.RED), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(look.x * STORMSTEP_SPEED, Math.max(-0.3, Math.min(0.6, look.y * STORMSTEP_SPEED)), look.z * STORMSTEP_SPEED);
        player.startAutoSpinAttack(STORMSTEP_SPIN_TICKS, STORMSTEP_SPIN_DAMAGE, stack);
        player.hasImpulse = true;
        if (level instanceof ServerLevel serverLevel) {
            StormCharge.extract(stack, STORMSTEP_COST);
            StormArcs.burst(serverLevel, player.position().add(0.0, 1.0, 0.0), 30, 0.5);
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RIPTIDE_2, SoundSource.PLAYERS, 1.0F, 1.3F);
        }
        player.getCooldowns().addCooldown(this, STORMSTEP_COOLDOWN);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Where call-lightning lands: on the creature painted through a Stormglass Spyglass, at any range, or where aimed. */
    @Nullable
    public static Vec3 strikeTarget(Level level, Player player, double range) {
        LivingEntity painted = StormglassSpyglassItem.painted(level, player);
        return painted != null ? painted.position() : findStrikePosition(level, player, range);
    }

    /** The entity under the crosshair if there is one, otherwise the block face looked at; null when nothing is in reach. */
    @Nullable
    protected static Vec3 findStrikePosition(Level level, Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 reach = eye.add(look.scale(range));

        BlockHitResult blockHit = level.clip(new ClipContext(eye, reach, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Vec3 end = blockHit.getType() == HitResult.Type.MISS ? reach : blockHit.getLocation();

        AABB searchBox = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(player, eye, end, searchBox,
                entity -> entity instanceof LivingEntity && entity.isPickable() && !entity.isSpectator(), eye.distanceToSqr(end));
        if (entityHit != null) {
            return entityHit.getEntity().position();
        }
        return blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : null;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slotId, boolean isSelected) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) {
            return;
        }
        boolean held = isSelected || player.getOffhandItem() == stack;
        if (!held || StormCharge.space(stack) <= 0) {
            return;
        }

        // Carried Leyden Jars act as a spare magazine.
        if (player.tickCount % JAR_REFILL_INTERVAL == 0) {
            int drawn = StormCharge.drawFromJars(player, StormCharge.space(stack));
            if (drawn > 0) {
                StormCharge.insert(stack, drawn);
                serverLevel.playSound(null, player.blockPosition(), ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.PLAYERS, 0.4F, 1.8F);
                return;
            }
        }

        if (!serverLevel.isThundering() || !DryStorms.reaches(serverLevel, BlockPos.containing(player.getEyePosition()))) {
            return;
        }
        if (serverLevel.getRandom().nextInt(StormFront.tier(serverLevel).scaledChance(StormcatcherConfig.HAMMER_STORM_CHARGE_CHANCE.get())) == 0) {
            StormCharge.insert(stack, 1);
            StormArcs.burst(serverLevel, player.position().add(0.0, 1.0, 0.0), 10, 0.3);
            serverLevel.playSound(null, player.blockPosition(), ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.PLAYERS, 0.5F, 1.6F);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int charge = StormCharge.get(stack);
        MutableComponent pips = Component.empty();
        for (int i = 0; i < StormCharge.capacity(stack); i++) {
            pips.append(Component.literal(i < charge ? "⚡" : "·").withStyle(i < charge ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("item.stormcatcher.stormcaller_hammer.charge", pips).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.stormcatcher.stormcaller_hammer.tooltip.strike").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.stormcaller_hammer.tooltip.overload").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.stormcaller_hammer.tooltip.call", CALL_LIGHTNING_COST).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.stormcaller_hammer.tooltip.stormstep", STORMSTEP_COST).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.stormcaller_hammer.tooltip.thunderclap").withStyle(ChatFormatting.GRAY));
        if (hasRecall(stack)) {
            tooltip.add(Component.translatable("item.stormcatcher.stormcaller_hammer.tooltip.recall").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.stormcatcher.stormcaller_hammer.tooltip.recharge").withStyle(ChatFormatting.DARK_AQUA));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return StormCharge.get(stack) > 0 || super.isFoil(stack);
    }

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        return ENCHANTMENT_VALUE;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(ModItems.FULGURITE_SHARD.get());
    }

    /** Gaining or spending charge (or durability) should not replay the equip animation. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }
}
