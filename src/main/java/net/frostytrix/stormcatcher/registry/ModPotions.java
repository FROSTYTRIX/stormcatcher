package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Storm potions. The first argument of each {@link Potion} is its base name, shared by the long and strong variants,
 * which keys its translations ({@code item.minecraft.potion.effect.<name>}, splash, lingering and tipped arrow).
 */
public final class ModPotions {
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(Registries.POTION, Stormcatcher.MOD_ID);

    public static final DeferredHolder<Potion, Potion> GROUNDING = POTIONS.register("grounding",
            () -> new Potion("grounding", new MobEffectInstance(ModEffects.GROUNDED, 3600)));

    public static final DeferredHolder<Potion, Potion> LONG_GROUNDING = POTIONS.register("long_grounding",
            () -> new Potion("grounding", new MobEffectInstance(ModEffects.GROUNDED, 9600)));

    /** Harmful: meant for splash and lingering potions and tipped arrows. */
    public static final DeferredHolder<Potion, Potion> STATIC_CHARGE = POTIONS.register("static_charge",
            () -> new Potion("static_charge", new MobEffectInstance(ModEffects.STATIC_CHARGE, 600)));

    public static final DeferredHolder<Potion, Potion> STRONG_STATIC_CHARGE = POTIONS.register("strong_static_charge",
            () -> new Potion("static_charge", new MobEffectInstance(ModEffects.STATIC_CHARGE, 300, 1)));

    /** Beneficial, with a risk: see {@link net.frostytrix.stormcatcher.effect.ConductiveEffect}. */
    public static final DeferredHolder<Potion, Potion> CONDUCTIVITY = POTIONS.register("conductivity",
            () -> new Potion("conductivity", new MobEffectInstance(ModEffects.CONDUCTIVE, 3600)));

    public static final DeferredHolder<Potion, Potion> LONG_CONDUCTIVITY = POTIONS.register("long_conductivity",
            () -> new Potion("conductivity", new MobEffectInstance(ModEffects.CONDUCTIVE, 9600)));

    public static final DeferredHolder<Potion, Potion> STRONG_CONDUCTIVITY = POTIONS.register("strong_conductivity",
            () -> new Potion("conductivity", new MobEffectInstance(ModEffects.CONDUCTIVE, 1800, 1)));

    private ModPotions() {
    }

    /**
     * Awkward + Fulgurite Shard: Grounding (redstone: longer).
     * Awkward + Static Essence: Static Charge (glowstone: stronger).
     * Awkward + Charged Copper Ingot: Conductivity (redstone: longer, glowstone: stronger).
     */
    public static void onRegisterBrewingRecipes(RegisterBrewingRecipesEvent event) {
        PotionBrewing.Builder builder = event.getBuilder();
        builder.addMix(Potions.AWKWARD, ModItems.FULGURITE_SHARD.get(), GROUNDING);
        builder.addMix(GROUNDING, Items.REDSTONE, LONG_GROUNDING);
        builder.addMix(Potions.AWKWARD, ModItems.STATIC_ESSENCE.get(), STATIC_CHARGE);
        builder.addMix(STATIC_CHARGE, Items.GLOWSTONE_DUST, STRONG_STATIC_CHARGE);
        builder.addMix(Potions.AWKWARD, ModItems.CHARGED_COPPER_INGOT.get(), CONDUCTIVITY);
        builder.addMix(CONDUCTIVITY, Items.REDSTONE, LONG_CONDUCTIVITY);
        builder.addMix(CONDUCTIVITY, Items.GLOWSTONE_DUST, STRONG_CONDUCTIVITY);
    }
}
