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
import net.frostytrix.stormcatcher.recipe.LightningTransmutationRecipe;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** JEI page for {@code stormcatcher:lightning_transmutation}: input, a bolt, output, then chance and conditions. */
public class LightningTransmutationCategory implements IRecipeCategory<LightningTransmutationRecipe> {
    public static final RecipeType<LightningTransmutationRecipe> TYPE =
            new RecipeType<>(Stormcatcher.id("lightning_transmutation"), LightningTransmutationRecipe.class);

    private static final int WIDTH = 116;
    private static final int HEIGHT = 62;
    private static final int TEXT_COLOR = 0xFF606060;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawableStatic bolt;
    private final IDrawableStatic slot;

    public LightningTransmutationCategory(IGuiHelper helper) {
        this.background = helper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = helper.createDrawableItemStack(new ItemStack(Items.LIGHTNING_ROD));
        this.bolt = helper.drawableBuilder(Stormcatcher.id("textures/mob_effect/static_charge.png"), 0, 0, 18, 18)
                .setTextureSize(18, 18)
                .build();
        this.slot = helper.getSlotDrawable();
    }

    @Override
    public RecipeType<LightningTransmutationRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.stormcatcher.lightning_transmutation");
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
    public void setRecipe(IRecipeLayoutBuilder builder, LightningTransmutationRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 20, 8)
                .setBackground(slot, -1, -1)
                .addIngredients(recipe.ingredient());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 80, 8)
                .setBackground(slot, -1, -1)
                .addItemStack(recipe.result());
    }

    @Override
    public void draw(LightningTransmutationRecipe recipe, IRecipeSlotsView slotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        bolt.draw(graphics, (WIDTH - 18) / 2, 7);
        Font font = Minecraft.getInstance().font;
        int line = 30;
        if (recipe.chance() < 1.0F) {
            drawCentered(graphics, font, Component.translatable("jei.stormcatcher.lightning_transmutation.chance",
                    Math.round(recipe.chance() * 100.0F)), line);
            line += 10;
        }
        if (recipe.naturalOnly()) {
            drawCentered(graphics, font, Component.translatable("jei.stormcatcher.lightning_transmutation.natural_only"), line);
            line += 10;
        }
        if (recipe.minTier() != StormTier.NONE) {
            drawCentered(graphics, font, Component.translatable("jei.stormcatcher.lightning_transmutation.min_tier", recipe.minTier().displayName()), line);
        }
    }

    private static void drawCentered(GuiGraphics graphics, Font font, Component text, int y) {
        graphics.drawString(font, text, (WIDTH - font.width(text)) / 2, y, TEXT_COLOR, false);
    }
}
