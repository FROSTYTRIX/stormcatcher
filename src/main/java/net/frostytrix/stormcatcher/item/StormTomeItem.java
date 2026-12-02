package net.frostytrix.stormcatcher.item;

import java.util.List;
import java.util.Optional;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;

/**
 * A Static Tome (a book bound with Static Essence) struck by natural lightning becomes a Storm Tome. Reading it (use)
 * crackles it into an enchanted book holding one random enchantment from {@code #stormcatcher:storm_tome}, at a random
 * level.
 */
public class StormTomeItem extends Item {
    public StormTomeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack tome = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResultHolder.success(tome);
        }
        Optional<ItemStack> book = read(serverLevel, serverLevel.getRandom());
        if (book.isEmpty()) {
            return InteractionResultHolder.fail(tome);
        }
        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 1.3F);
        return InteractionResultHolder.consume(ItemUtils.createFilledResult(tome, player, book.get()));
    }

    /** An enchanted book with a random storm enchantment, or empty if the tag lists none. */
    public static Optional<ItemStack> read(ServerLevel level, RandomSource random) {
        Optional<HolderSet.Named<Enchantment>> pool = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(ModTags.STORM_TOME_ENCHANTMENTS);
        if (pool.isEmpty() || pool.get().size() == 0) {
            return Optional.empty();
        }
        Holder<Enchantment> enchantment = pool.get().get(random.nextInt(pool.get().size()));
        int enchantLevel = 1 + random.nextInt(enchantment.value().getMaxLevel());
        return Optional.of(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, enchantLevel)));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.storm_tome.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
