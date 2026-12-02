package net.frostytrix.stormcatcher.event;

import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.frostytrix.stormcatcher.weather.FaradayCage;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

/**
 * Game-bus rules for being grounded, by Grounded boots or the Grounded effect (see {@link ConductiveStrikes#isGrounded}),
 * insulated by leather, or shielded by a {@link FaradayCage}. Enchantment data handles the boots' damage protection;
 * these hooks cover what JSON effects cannot express.
 */
public final class GroundingEvents {
    private static final float GROUNDED_STATIC_DAMAGE = 0.5F;

    private GroundingEvents() {
    }

    /**
     * Grounded and caged entities shed Static Charge before it can take hold; each insulating piece worn gives a
     * {@link ConductiveStrikes#INSULATION_PER_PIECE} chance to shrug a stack off.
     */
    public static void onMobEffectApplicable(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().is(ModEffects.STATIC_CHARGE) && resistsStatic(event.getEntity())) {
            event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    public static boolean resistsStatic(LivingEntity entity) {
        if (ConductiveStrikes.isGrounded(entity) || FaradayCage.isShielded(entity)) {
            return true;
        }
        int insulation = ConductiveStrikes.insulation(entity);
        return insulation > 0 && entity.getRandom().nextFloat() < insulation * ConductiveStrikes.INSULATION_PER_PIECE;
    }

    /** The Grounded effect halves static damage. */
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().is(ModTags.IS_STATIC) && event.getEntity().hasEffect(ModEffects.GROUNDED)) {
            event.setAmount(event.getAmount() * GROUNDED_STATIC_DAMAGE);
        }
    }
}
