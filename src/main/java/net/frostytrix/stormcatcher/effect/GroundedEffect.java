package net.frostytrix.stormcatcher.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Grounded: the potion version of Grounded boots. While it lasts, Static Charge cannot take hold, lightning is not drawn
 * to your metal gear, and static damage is halved. It has no per-tick behaviour; the rules live in
 * {@link net.frostytrix.stormcatcher.weather.ConductiveStrikes#isGrounded} and
 * {@link net.frostytrix.stormcatcher.event.GroundingEvents}.
 */
public class GroundedEffect extends MobEffect {
    public GroundedEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xC46A47);
    }
}
