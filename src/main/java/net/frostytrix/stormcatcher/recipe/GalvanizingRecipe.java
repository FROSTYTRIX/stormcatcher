package net.frostytrix.stormcatcher.recipe;

import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModRecipes;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.minecraft.core.HolderLookup;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Galvanizing: one piece of metal gear ({@code #stormcatcher:conductive_gear}) and one Galvanized Iron Ingot in a crafting
 * grid give the same gear zinc-coated ({@code stormcatcher:galvanized}). Galvanized gear no longer draws lightning.
 */
public class GalvanizingRecipe extends CustomRecipe {
    public GalvanizingRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !gear(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack gear = gear(input);
        if (gear.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack galvanized = gear.copyWithCount(1);
        galvanized.set(ModDataComponents.GALVANIZED.get(), Unit.INSTANCE);
        return galvanized;
    }

    /** The single ungalvanized gear in a grid that otherwise holds exactly one Galvanized Iron Ingot, or empty. */
    private static ItemStack gear(CraftingInput input) {
        ItemStack gear = ItemStack.EMPTY;
        int ingots = 0;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ModItems.GALVANIZED_IRON_INGOT.get())) {
                ingots++;
            } else if (ConductiveStrikes.isMetal(stack) && !stack.has(ModDataComponents.GALVANIZED.get()) && gear.isEmpty()) {
                gear = stack;
            } else {
                return ItemStack.EMPTY;
            }
        }
        return ingots == 1 ? gear : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.GALVANIZING_SERIALIZER.get();
    }
}
