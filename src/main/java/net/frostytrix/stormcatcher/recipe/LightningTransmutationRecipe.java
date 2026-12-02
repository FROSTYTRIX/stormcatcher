package net.frostytrix.stormcatcher.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.frostytrix.stormcatcher.registry.ModRecipes;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * {@code stormcatcher:lightning_transmutation}: dropped items struck by lightning turn into {@code result}.
 *
 * <pre>{@code
 * {
 *   "type": "stormcatcher:lightning_transmutation",
 *   "ingredient": { "item": "minecraft:copper_ingot" },
 *   "result": { "id": "stormcatcher:charged_copper_ingot", "count": 1 },
 *   "chance": 1.0,          // optional: per-item success chance; failed items are burnt away
 *   "natural_only": false,  // optional: only the sky's own lightning works, not bolts made from stored charge
 *   "min_tier": "supercell" // optional: only while the storm overhead is at least this tier
 * }
 * }</pre>
 */
public record LightningTransmutationRecipe(Ingredient ingredient, ItemStack result, float chance, boolean naturalOnly, StormTier minTier)
        implements Recipe<SingleRecipeInput> {

    public static final MapCodec<LightningTransmutationRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(LightningTransmutationRecipe::ingredient),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(LightningTransmutationRecipe::result),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("chance", 1.0F).forGetter(LightningTransmutationRecipe::chance),
            Codec.BOOL.optionalFieldOf("natural_only", false).forGetter(LightningTransmutationRecipe::naturalOnly),
            StormTier.CODEC.optionalFieldOf("min_tier", StormTier.NONE).forGetter(LightningTransmutationRecipe::minTier)
    ).apply(instance, LightningTransmutationRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, LightningTransmutationRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, LightningTransmutationRecipe::ingredient,
            ItemStack.STREAM_CODEC, LightningTransmutationRecipe::result,
            ByteBufCodecs.FLOAT, LightningTransmutationRecipe::chance,
            ByteBufCodecs.BOOL, LightningTransmutationRecipe::naturalOnly,
            StormTier.STREAM_CODEC, LightningTransmutationRecipe::minTier,
            LightningTransmutationRecipe::new);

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
        return new ItemStack(Items.LIGHTNING_ROD);
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.LIGHTNING_TRANSMUTATION_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.LIGHTNING_TRANSMUTATION.get();
    }

    public static final class Serializer implements RecipeSerializer<LightningTransmutationRecipe> {
        @Override
        public MapCodec<LightningTransmutationRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, LightningTransmutationRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
