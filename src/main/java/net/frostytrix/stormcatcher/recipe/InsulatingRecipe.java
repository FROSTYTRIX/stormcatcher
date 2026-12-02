package net.frostytrix.stormcatcher.recipe;

import net.frostytrix.stormcatcher.item.LeydenJarItem;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModRecipes;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.core.HolderLookup;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Insulating: one piece of charged gear (anything that stores charge but a Leyden Jar, which is insulated already) and
 * one Fulgurite Glass Pane in a crafting grid line the gear with fulgurite glass ({@code stormcatcher:insulated}), and
 * its charge no longer leaks while it is stored.
 */
public class InsulatingRecipe extends CustomRecipe {
    public InsulatingRecipe(CraftingBookCategory category) {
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
        ItemStack insulated = gear.copyWithCount(1);
        insulated.set(ModDataComponents.INSULATED.get(), Unit.INSTANCE);
        return insulated;
    }

    /** The single uninsulated charged gear in a grid that otherwise holds exactly one Fulgurite Glass Pane, or empty. */
    private static ItemStack gear(CraftingInput input) {
        ItemStack gear = ItemStack.EMPTY;
        int panes = 0;
        for (int slot = 0; slot < input.size(); slot++) {
            ItemStack stack = input.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(ModItems.FULGURITE_GLASS_PANE.get())) {
                panes++;
            } else if (StormCharge.holdsCharge(stack) && !(stack.getItem() instanceof LeydenJarItem)
                    && !stack.has(ModDataComponents.INSULATED.get()) && gear.isEmpty()) {
                gear = stack;
            } else {
                return ItemStack.EMPTY;
            }
        }
        return panes == 1 ? gear : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.INSULATING_SERIALIZER.get();
    }
}
