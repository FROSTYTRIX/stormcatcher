package net.frostytrix.stormcatcher.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Conductive: copper in the blood. Faster on your feet and with your tools (attribute modifiers added at registration),
 * but each level counts as {@link #CONDUCTIVITY_PER_LEVEL} extra pieces of metal gear for lightning and Ball Lightning
 * looking for a target; see {@link net.frostytrix.stormcatcher.weather.ConductiveStrikes#conductivity}.
 */
public class ConductiveEffect extends MobEffect {
    public static final int CONDUCTIVITY_PER_LEVEL = 2;

    public ConductiveEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xE0844C);
    }
}
