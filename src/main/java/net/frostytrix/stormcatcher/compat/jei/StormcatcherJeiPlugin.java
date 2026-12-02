package net.frostytrix.stormcatcher.compat.jei;

import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.recipe.LightningTransmutationRecipe;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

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
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(Items.LIGHTNING_ROD), LightningTransmutationCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.BOTTLED_LIGHTNING.get()), LightningTransmutationCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.STORM_KITE.get()), LightningTransmutationCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.ARC_FURNACE.get()), ArcSmeltingCategory.TYPE, RecipeTypes.SMELTING);
    }
}
