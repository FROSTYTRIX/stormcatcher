package net.frostytrix.stormcatcher.item;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * An iron-tier pickaxe wired with charged copper. Mining an ore ({@code #c:ores}) while it holds charge sends the
 * current along the vein: up to {@link #MAX_VEIN} more connected blocks of the same ore break with it, for one charge per
 * vein (each block still wears the pickaxe as usual). Sneak to mine a single block. Charge it like a Leyden Jar.
 */
public class GalvanicPickaxeItem extends PickaxeItem implements ChargeStorageItem {
    public static final int CAPACITY = 16;
    public static final int MAX_VEIN = 32;
    /** The extra blocks are broken through the normal mining path, which calls back into {@link #mineBlock}. */
    private static final ThreadLocal<Boolean> VEIN_MINING = ThreadLocal.withInitial(() -> false);

    public GalvanicPickaxeItem(Properties properties) {
        super(Tiers.IRON, properties);
    }

    public static Item.Properties createProperties() {
        return new Item.Properties()
                .rarity(Rarity.UNCOMMON)
                .attributes(DiggerItem.createAttributes(Tiers.IRON, 1.0F, -2.8F));
    }

    @Override
    public int getCapacity(ItemStack stack) {
        return CAPACITY;
    }

    /** Called before the mined block is removed; breaks the rest of its vein. */
    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        boolean result = super.mineBlock(stack, level, state, pos, miner);
        if (level instanceof ServerLevel serverLevel && miner instanceof ServerPlayer player && canVeinMine(stack, state, player)) {
            veinMine(serverLevel, player, stack, pos, state.getBlock());
        }
        return result;
    }

    public static boolean canVeinMine(ItemStack stack, BlockState state, LivingEntity miner) {
        return !VEIN_MINING.get() && !miner.isShiftKeyDown() && state.is(Tags.Blocks.ORES) && StormCharge.get(stack) > 0;
    }

    private static void veinMine(ServerLevel level, ServerPlayer player, ItemStack stack, BlockPos origin, Block ore) {
        List<BlockPos> vein = findVein(level, origin, ore, MAX_VEIN);
        if (vein.isEmpty()) {
            return;
        }
        StormCharge.extract(stack, 1);
        VEIN_MINING.set(true);
        try {
            Vec3 previous = Vec3.atCenterOf(origin);
            for (BlockPos pos : vein) {
                if (stack.isEmpty() || player.getMainHandItem() != stack) {
                    break;
                }
                Vec3 next = Vec3.atCenterOf(pos);
                StormArcs.drawArc(level, previous, next);
                player.gameMode.destroyBlock(pos);
                previous = next;
            }
        } finally {
            VEIN_MINING.set(false);
        }
        level.playSound(null, origin, ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 0.8F, 1.4F);
    }

    /**
     * The blocks of {@code ore} connected to {@code origin} (touching on faces, edges or corners), nearest first,
     * not counting {@code origin} itself and at most {@code limit} of them.
     */
    public static List<BlockPos> findVein(BlockGetter level, BlockPos origin, Block ore, int limit) {
        List<BlockPos> vein = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        seen.add(origin);
        queue.add(origin);
        while (!queue.isEmpty() && vein.size() < limit) {
            BlockPos current = queue.poll();
            for (BlockPos neighbour : BlockPos.betweenClosed(current.offset(-1, -1, -1), current.offset(1, 1, 1))) {
                if (vein.size() >= limit) {
                    break;
                }
                BlockPos candidate = neighbour.immutable();
                if (seen.add(candidate) && level.getBlockState(candidate).is(ore)) {
                    vein.add(candidate);
                    queue.add(candidate);
                }
            }
        }
        return vein;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.leyden_jar.charge", StormCharge.get(stack), StormCharge.capacity(stack))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.stormcatcher.galvanic_pickaxe.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
