package net.frostytrix.stormcatcher.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.recipe.ArcSmeltingRecipe;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** JEI page for {@code stormcatcher:arc_smelting}: input, an arc, output, and the cost in sparks. */
public class ArcSmeltingCategory implements IRecipeCategory<ArcSmeltingRecipe> {
    public static final RecipeType<ArcSmeltingRecipe> TYPE = new RecipeType<>(Stormcatcher.id("arc_smelting"), ArcSmeltingRecipe.class);

    private static final int WIDTH = 116;
    private static final int HEIGHT = 42;
    private static final int TEXT_COLOR = 0xFF606060;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawableStatic bolt;
    private final IDrawableStatic slot;

    public ArcSmeltingCategory(IGuiHelper helper) {
        this.background = helper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = helper.createDrawableItemStack(new ItemStack(ModItems.ARC_FURNACE.get()));
        this.bolt = helper.drawableBuilder(Stormcatcher.id("textures/mob_effect/static_charge.png"), 0, 0, 18, 18)
                .setTextureSize(18, 18)
                .build();
        this.slot = helper.getSlotDrawable();
    }

    @Override
    public RecipeType<ArcSmeltingRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.stormcatcher.arc_smelting");
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ArcSmeltingRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 20, 8)
                .setBackground(slot, -1, -1)
                .addIngredients(recipe.ingredient());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 80, 8)
                .setBackground(slot, -1, -1)
                .addItemStack(recipe.result());
    }

    @Override
    public void draw(ArcSmeltingRecipe recipe, IRecipeSlotsView slotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        bolt.draw(graphics, (WIDTH - 18) / 2, 7);
        Font font = Minecraft.getInstance().font;
        Component cost = Component.translatable("jei.stormcatcher.arc_smelting.sparks", recipe.sparks());
        graphics.drawString(font, cost, (WIDTH - font.width(cost)) / 2, 30, TEXT_COLOR, false);
    }
}
