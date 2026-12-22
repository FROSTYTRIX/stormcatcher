package net.frostytrix.stormcatcher.recipe;

import java.util.List;
import java.util.Optional;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.registry.ModRecipes;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.phys.AABB;

/** Applies {@link LightningTransmutationRecipe}s to item entities around a fresh lightning strike. */
public final class LightningTransmutation {
    /** Marks freshly transmuted items; they are briefly shielded from the very strike (and fire) that made them. */
    public static final String TRANSMUTED_ITEM_TAG = Stormcatcher.MOD_ID + ".transmuted";
    /** How long, in ticks, a transmuted item ignores lightning and fire damage. */
    public static final int PROTECTION_TICKS = 1200;

    private LightningTransmutation() {
    }

    /**
     * Transmutes items within the configured radius of {@code bolt}, up to the per-strike item budget.
     * Must run before the bolt first ticks (i.e. while it joins the level), or vanilla burns the items first.
     */
    public static void transmuteAround(ServerLevel level, LightningBolt bolt, boolean natural) {
        double radius = StormcatcherConfig.TRANSMUTATION_RADIUS.get();
        int budget = StormcatcherConfig.TRANSMUTATION_LIMIT.get();
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(bolt.blockPosition()).inflate(radius),
                item -> item.isAlive() && !item.getItem().isEmpty() && !item.getTags().contains(TRANSMUTED_ITEM_TAG));

        for (ItemEntity item : items) {
            if (budget <= 0) {
                return;
            }
            budget -= transmute(level, item, natural, budget);
        }
    }

    /** @return how many items of the budget this entity used up */
    private static int transmute(ServerLevel level, ItemEntity item, boolean natural, int budget) {
        ItemStack stack = item.getItem();
        SingleRecipeInput input = new SingleRecipeInput(stack);
        Optional<RecipeHolder<LightningTransmutationRecipe>> match =
                level.getRecipeManager().getRecipeFor(ModRecipes.LIGHTNING_TRANSMUTATION.get(), input, level);
        if (match.isEmpty() || (match.get().value().naturalOnly() && !natural) || !StormFront.tier(level).atLeast(match.get().value().minTier())) {
            return 0;
        }

        LightningTransmutationRecipe recipe = match.get().value();
        RandomSource random = level.getRandom();
        int attempts = Math.min(stack.getCount(), budget);
        int successes = 0;
        for (int i = 0; i < attempts; i++) {
            if (random.nextFloat() < recipe.chance()) {
                successes++;
            }
        }

        ItemStack template = recipe.assemble(input, level.registryAccess());
        int leftover = stack.getCount() - attempts;
        if (leftover <= 0) {
            item.discard();
        } else {
            // A fresh stack, so the synced entity data registers the change.
            item.setItem(stack.copyWithCount(leftover));
        }

        int total = successes * template.getCount();
        while (total > 0) {
            int count = Math.min(total, template.getMaxStackSize());
            ItemEntity result = new ItemEntity(level, item.getX(), item.getY(), item.getZ(), template.copyWithCount(count));
            result.setDefaultPickUpDelay();
            result.addTag(TRANSMUTED_ITEM_TAG);
            level.addFreshEntity(result);
            total -= count;
        }

        StormArcs.burst(level, item.position().add(0.0, 0.25, 0.0), 10, 0.2);
        level.playSound(null, item.getX(), item.getY(), item.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.4F);
        return attempts;
    }

    /** True for a transmuted item that is still inside its protection window. */
    public static boolean isProtected(ItemEntity item) {
        return item.tickCount < PROTECTION_TICKS && item.getTags().contains(TRANSMUTED_ITEM_TAG);
    }
}
