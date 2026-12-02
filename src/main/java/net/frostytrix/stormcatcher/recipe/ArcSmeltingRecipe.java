package net.frostytrix.stormcatcher.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * {@code stormcatcher:arc_smelting}: what only the Arc Furnace can make. Checked before ordinary smelting recipes.
 *
 * <pre>{@code
 * {
 *   "type": "stormcatcher:arc_smelting",
 *   "ingredient": { "item": "minecraft:sand" },
 *   "result": { "id": "stormcatcher:fulgurite_glass", "count": 1 },
 *   "sparks": 2   // optional: the furnace's cost, where one storm charge is 8 sparks and plain smelting costs 1
 * }
 * }</pre>
 */
public record ArcSmeltingRecipe(Ingredient ingredient, ItemStack result, int sparks) implements Recipe<SingleRecipeInput> {
    public static final MapCodec<ArcSmeltingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ArcSmeltingRecipe::ingredient),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(ArcSmeltingRecipe::result),
            Codec.intRange(1, 64).optionalFieldOf("sparks", 1).forGetter(ArcSmeltingRecipe::sparks)
    ).apply(instance, ArcSmeltingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ArcSmeltingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, ArcSmeltingRecipe::ingredient,
            ItemStack.STREAM_CODEC, ArcSmeltingRecipe::result,
            ByteBufCodecs.VAR_INT, ArcSmeltingRecipe::sparks,
            ArcSmeltingRecipe::new);

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, ingredient);
    }

    /** Keeps the recipe out of the vanilla recipe book, which has no category for it. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack getToastSymbol() {
        return new ItemStack(ModItems.ARC_FURNACE.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ARC_SMELTING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.ARC_SMELTING.get();
    }

    public static final class Serializer implements RecipeSerializer<ArcSmeltingRecipe> {
        @Override
        public MapCodec<ArcSmeltingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ArcSmeltingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
