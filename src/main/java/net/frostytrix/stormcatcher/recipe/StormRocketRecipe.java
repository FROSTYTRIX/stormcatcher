package net.frostytrix.stormcatcher.recipe;

import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Firework Rocket + Static Essence, anywhere in the grid: the same rocket (flight time and stars kept) wired as a Storm
 * Rocket, which calls lightning where it bursts. A rocket can only be wired once.
 */
public class StormRocketRecipe extends CustomRecipe {
    public StormRocketRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !findRocket(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack rocket = findRocket(input);
        if (rocket.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack result = rocket.copyWithCount(1);
        result.set(ModDataComponents.STORM_ROCKET.get(), Unit.INSTANCE);
        return result;
    }

    /** The unwired rocket, if the grid holds exactly one rocket and one Static Essence and nothing else. */
    private static ItemStack findRocket(CraftingInput input) {
        ItemStack rocket = ItemStack.EMPTY;
        int essence = 0;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(Items.FIREWORK_ROCKET) && rocket.isEmpty() && !stack.has(ModDataComponents.STORM_ROCKET.get())) {
                rocket = stack;
            } else if (stack.is(ModItems.STATIC_ESSENCE.get())) {
                essence++;
            } else {
                return ItemStack.EMPTY;
            }
        }
        return essence == 1 ? rocket : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.STORM_ROCKET_SERIALIZER.get();
    }
}
