package net.frostytrix.stormcatcher.event;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.List;
import java.util.Optional;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModVillagers;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Trades of the Meteorologist and the wandering trader's storm wares.
 * <ul>
 *     <li>Novice: buys copper, sells Storm Barometers.</li>
 *     <li>Apprentice: buys fulgurite shards, sells Storm Kites.</li>
 *     <li>Journeyman: buys Static Essence, sells Bottled Lightning and Lightning Detectors.</li>
 *     <li>Expert: sells Leyden Jars and Grounding Rods.</li>
 *     <li>Master: sells a random storm enchantment on a book.</li>
 * </ul>
 */
public final class VillagerEvents {
    private static final float LOW_MULTIPLIER = 0.05F;
    private static final float HIGH_MULTIPLIER = 0.2F;
    private static final List<ResourceKey<Enchantment>> MASTER_BOOKS = List.of(
            ModEnchantments.ARCING, ModEnchantments.CONDUCTIVITY, ModEnchantments.GROUNDED,
            ModEnchantments.CAPACITANCE, ModEnchantments.THUNDEROUS, ModEnchantments.STORMBORN);

    private VillagerEvents() {
    }

    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != ModVillagers.METEOROLOGIST.get()) {
            return;
        }
        Int2ObjectMap<List<VillagerTrades.ItemListing>> trades = event.getTrades();
        trades.get(1).add(buys(Items.COPPER_INGOT, 10, 16, 2));
        trades.get(1).add(sells(ModItems.STORM_BAROMETER.get(), 1, 4, 12, 1));
        trades.get(2).add(buys(ModItems.FULGURITE_SHARD.get(), 6, 16, 10));
        trades.get(2).add(sells(ModItems.STORM_KITE.get(), 1, 6, 8, 5));
        trades.get(2).add(sells(ModItems.STRIKE_COMPASS.get(), 1, 5, 12, 5));
        trades.get(3).add(buys(ModItems.STATIC_ESSENCE.get(), 2, 12, 20));
        trades.get(3).add(sells(ModItems.BOTTLED_LIGHTNING.get(), 2, 7, 8, 10));
        trades.get(3).add(sells(ModItems.LIGHTNING_DETECTOR.get(), 1, 8, 8, 10));
        trades.get(4).add(sells(ModItems.LEYDEN_JAR.get(), 1, 12, 6, 15));
        trades.get(4).add(sells(ModItems.GROUNDING_ROD.get(), 1, 6, 8, 15));
        trades.get(5).add(VillagerEvents::stormBook);
    }

    /** The wandering trader sometimes carries a Storm Kite, and rarely a Bottled Lightning. */
    public static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(sells(ModItems.STORM_KITE.get(), 1, 5, 4, 1));
        event.getRareTrades().add(sells(ModItems.BOTTLED_LIGHTNING.get(), 1, 8, 2, 1));
    }

    /** The villager pays an emerald for {@code count} of the item. */
    private static VillagerTrades.ItemListing buys(ItemLike item, int count, int maxUses, int xp) {
        return (trader, random) -> new MerchantOffer(new ItemCost(item, count), new ItemStack(Items.EMERALD), maxUses, xp, LOW_MULTIPLIER);
    }

    /** The villager sells {@code count} of the item for {@code emeralds}. */
    private static VillagerTrades.ItemListing sells(Item item, int count, int emeralds, int maxUses, int xp) {
        return (trader, random) -> new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(item, count), maxUses, xp,
                LOW_MULTIPLIER);
    }

    /** A random storm enchantment at a random level; priced like a librarian's book, plus a book. */
    @Nullable
    private static MerchantOffer stormBook(Entity trader, RandomSource random) {
        ResourceKey<Enchantment> key = MASTER_BOOKS.get(random.nextInt(MASTER_BOOKS.size()));
        Holder<Enchantment> enchantment = trader.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key).orElse(null);
        if (enchantment == null) {
            // A datapack removed it: this slot simply offers nothing.
            return null;
        }
        int level = 1 + random.nextInt(enchantment.value().getMaxLevel());
        int price = Math.min(64, 8 + level * 6 + random.nextInt(6));
        ItemStack book = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, level));
        return new MerchantOffer(new ItemCost(Items.EMERALD, price), Optional.of(new ItemCost(Items.BOOK)), book, 12, 30,
                HIGH_MULTIPLIER);
    }
}
