package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.recipe.ArcSmeltingRecipe;
import net.frostytrix.stormcatcher.recipe.GalvanizingRecipe;
import net.frostytrix.stormcatcher.recipe.InsulatingRecipe;
import net.frostytrix.stormcatcher.recipe.LightningTransmutationRecipe;
import net.frostytrix.stormcatcher.recipe.StormRocketRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Stormcatcher.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Stormcatcher.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<LightningTransmutationRecipe>> LIGHTNING_TRANSMUTATION =
            RECIPE_TYPES.register("lightning_transmutation", () -> RecipeType.simple(Stormcatcher.id("lightning_transmutation")));

    public static final DeferredHolder<RecipeSerializer<?>, LightningTransmutationRecipe.Serializer> LIGHTNING_TRANSMUTATION_SERIALIZER =
            RECIPE_SERIALIZERS.register("lightning_transmutation", LightningTransmutationRecipe.Serializer::new);

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<StormRocketRecipe>> STORM_ROCKET_SERIALIZER =
            RECIPE_SERIALIZERS.register("storm_rocket", () -> new SimpleCraftingRecipeSerializer<>(StormRocketRecipe::new));

    public static final DeferredHolder<RecipeType<?>, RecipeType<ArcSmeltingRecipe>> ARC_SMELTING =
            RECIPE_TYPES.register("arc_smelting", () -> RecipeType.simple(Stormcatcher.id("arc_smelting")));

    public static final DeferredHolder<RecipeSerializer<?>, ArcSmeltingRecipe.Serializer> ARC_SMELTING_SERIALIZER =
            RECIPE_SERIALIZERS.register("arc_smelting", ArcSmeltingRecipe.Serializer::new);

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<GalvanizingRecipe>> GALVANIZING_SERIALIZER =
            RECIPE_SERIALIZERS.register("galvanizing", () -> new SimpleCraftingRecipeSerializer<>(GalvanizingRecipe::new));

    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<InsulatingRecipe>> INSULATING_SERIALIZER =
            RECIPE_SERIALIZERS.register("insulating", () -> new SimpleCraftingRecipeSerializer<>(InsulatingRecipe::new));

    private ModRecipes() {
    }
}
