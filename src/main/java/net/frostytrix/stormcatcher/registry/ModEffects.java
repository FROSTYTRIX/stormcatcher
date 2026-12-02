package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.effect.ConductiveEffect;
import net.frostytrix.stormcatcher.effect.GroundedEffect;
import net.frostytrix.stormcatcher.effect.StaticChargeEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, Stormcatcher.MOD_ID);

    /** Crackling charge: slows, shorts out in water and rain, jumps between neighbours, and overloads under the hammer. */
    public static final DeferredHolder<MobEffect, MobEffect> STATIC_CHARGE = MOB_EFFECTS.register("static_charge",
            () -> new StaticChargeEffect().addAttributeModifier(
                    Attributes.MOVEMENT_SPEED,
                    Stormcatcher.id("effect.static_charge"),
                    -0.12,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /** Brewed protection against static and lightning attraction; see {@link GroundedEffect}. */
    public static final DeferredHolder<MobEffect, MobEffect> GROUNDED = MOB_EFFECTS.register("grounded", GroundedEffect::new);

    /** Speed and Haste with a catch: lightning and Ball Lightning seek you out; see {@link ConductiveEffect}. */
    public static final DeferredHolder<MobEffect, MobEffect> CONDUCTIVE = MOB_EFFECTS.register("conductive",
            () -> new ConductiveEffect()
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, Stormcatcher.id("effect.conductive.speed"),
                            0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, Stormcatcher.id("effect.conductive.mining"),
                            0.2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));

    private ModEffects() {
    }
}
