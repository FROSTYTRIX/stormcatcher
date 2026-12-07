package net.frostytrix.stormcatcher.compat.jei;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.item.ChargeStorageItem;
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
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.ItemLike;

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

    /** A charged hammer or jar is listed apart from an empty one; recipes don't mind how full it is. */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof ChargeStorageItem) {
                registration.registerSubtypeInterpreter(item, ChargeSubtype.INSTANCE);
            }
        }
    }

    private enum ChargeSubtype implements ISubtypeInterpreter<ItemStack> {
        INSTANCE;

        @Override
        @Nullable
        public Object getSubtypeData(ItemStack stack, UidContext context) {
            return context == UidContext.Ingredient && StormCharge.get(stack) > 0 ? "charged" : null;
        }

        @Override
        @SuppressWarnings("deprecation") // Still abstract, so it has to be here.
        public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
            return getSubtypeData(stack, context) == null ? "" : "charged";
        }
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
        registerInfo(registration);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(Items.LIGHTNING_ROD), LightningTransmutationCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.BOTTLED_LIGHTNING.get()), LightningTransmutationCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.STORM_KITE.get()), LightningTransmutationCategory.TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.ARC_FURNACE.get()), ArcSmeltingCategory.TYPE, RecipeTypes.SMELTING);
    }

    /** Where to find what no recipe makes, and how the storm machines that surprise people work. */
    private static void registerInfo(IRecipeRegistration registration) {
        info(registration, "fulgurite", ModItems.FULGURITE, ModItems.FULGURITE_SHARD);
        info(registration, "fulgurite_cluster", ModItems.BUDDING_FULGURITE, ModItems.FULGURITE_CLUSTER);
        info(registration, "static_essence", ModItems.STATIC_ESSENCE);
        info(registration, "bottled_lightning", ModItems.BOTTLED_LIGHTNING);
        info(registration, "tempest_core", ModItems.TEMPEST_CORE);
        info(registration, "ball_lightning_jar", ModItems.BALL_LIGHTNING_JAR);
        info(registration, "cloud_in_a_bottle", ModItems.CLOUD_IN_A_BOTTLE);
        info(registration, "nimbus", ModItems.NIMBUS);
        info(registration, "hailstone", ModItems.HAILSTONE);
        info(registration, "thunderstruck_log", ModItems.THUNDERSTRUCK_LOG);
        info(registration, "static_wool", ModItems.STATIC_WOOL);
        info(registration, "storm_armor_trim", ModItems.STORM_ARMOR_TRIM_SMITHING_TEMPLATE);
        info(registration, "arc_eel_bucket", ModItems.ARC_EEL_BUCKET);
        info(registration, "scorched_sand", ModItems.SCORCHED_SAND);
        info(registration, "storm_tilled_soil", ModItems.STORM_TILLED_SOIL);
        info(registration, "storm_anvil", ModItems.STORM_ANVIL);
        info(registration, "storm_kite", ModItems.STORM_KITE);
        info(registration, "electrified_cauldron", Items.CAULDRON, ModItems.CHARGED_COPPER_INGOT);
    }

    /** Every item in {@code items} shows the page {@code jei.stormcatcher.info.<page>}. */
    private static void info(IRecipeRegistration registration, String page, ItemLike... items) {
        registration.addIngredientInfo(Arrays.stream(items).map(ItemStack::new).toList(), VanillaTypes.ITEM_STACK,
                Component.translatable("jei.stormcatcher.info." + page));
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
