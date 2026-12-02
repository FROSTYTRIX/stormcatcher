package net.frostytrix.stormcatcher.compat.jei;

import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.item.LeydenJarItem;
import net.frostytrix.stormcatcher.recipe.LightningTransmutationRecipe;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModRecipes;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/**
 * Optional JEI integration. JEI discovers this class through {@link JeiPlugin}; nothing else references it, so the mod
 * runs fine without JEI installed.
 */
@JeiPlugin
public class StormcatcherJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = Stormcatcher.id("jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new LightningTransmutationCategory(registration.getJeiHelpers().getGuiHelper()));
        registration.addRecipeCategories(new ArcSmeltingCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        List<LightningTransmutationRecipe> recipes = level.getRecipeManager()
                .getAllRecipesFor(ModRecipes.LIGHTNING_TRANSMUTATION.get())
                .stream()
                .map(RecipeHolder::value)
                .toList();
        registration.addRecipes(LightningTransmutationCategory.TYPE, recipes);
        registration.addRecipes(ArcSmeltingCategory.TYPE, level.getRecipeManager()
                .getAllRecipesFor(ModRecipes.ARC_SMELTING.get())
                .stream()
                .map(RecipeHolder::value)
                .toList());
        registration.addRecipes(RecipeTypes.CRAFTING, specialCraftingExamples());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(Items.LIGHTNING_ROD), LightningTransmutationCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.BOTTLED_LIGHTNING.get()), LightningTransmutationCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.STORM_KITE.get()), LightningTransmutationCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.ARC_FURNACE.get()), ArcSmeltingCategory.TYPE, RecipeTypes.SMELTING);
    }

    /**
     * Galvanizing, insulating and storm rockets are special recipes, which JEI leaves out. Each is shown here as one plain
     * recipe per item it works on, the way JEI shows tipped arrows. Galvanizing covers other mods' metal gear too.
     */
    private static List<RecipeHolder<CraftingRecipe>> specialCraftingExamples() {
        List<RecipeHolder<CraftingRecipe>> examples = new ArrayList<>();
        ItemStack ingot = new ItemStack(ModItems.GALVANIZED_IRON_INGOT.get());
        ItemStack pane = new ItemStack(ModItems.FULGURITE_GLASS_PANE.get());
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack gear = new ItemStack(item);
            if (gear.isEmpty()) {
                continue;
            }
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
            String path = key.getNamespace() + "/" + key.getPath();
            if (ConductiveStrikes.isMetal(gear)) {
                examples.add(example("galvanizing/" + path, gear, ingot, ModDataComponents.GALVANIZED.get()));
            }
            if (StormCharge.holdsCharge(gear) && !(item instanceof LeydenJarItem)) {
                examples.add(example("insulating/" + path, gear, pane, ModDataComponents.INSULATED.get()));
            }
        }
        examples.add(example("storm_rocket", new ItemStack(Items.FIREWORK_ROCKET), new ItemStack(ModItems.STATIC_ESSENCE.get()),
                ModDataComponents.STORM_ROCKET.get()));
        return examples;
    }

    /** {@code base} and {@code addition} anywhere in the grid give {@code base} marked with {@code mark}. */
    private static RecipeHolder<CraftingRecipe> example(String name, ItemStack base, ItemStack addition, DataComponentType<Unit> mark) {
        ItemStack result = base.copyWithCount(1);
        result.set(mark, Unit.INSTANCE);
        NonNullList<Ingredient> ingredients = NonNullList.of(Ingredient.EMPTY, Ingredient.of(base), Ingredient.of(addition));
        return new RecipeHolder<>(Stormcatcher.id("jei/" + name),
                new ShapelessRecipe("", CraftingBookCategory.EQUIPMENT, result, ingredients));
    }
}
