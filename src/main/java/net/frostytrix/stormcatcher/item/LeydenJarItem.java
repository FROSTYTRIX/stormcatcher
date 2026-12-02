package net.frostytrix.stormcatcher.item;

import java.util.Comparator;
import java.util.List;
import net.frostytrix.stormcatcher.block.LeydenJarBlock;
import net.frostytrix.stormcatcher.block.entity.ChargeBuffer;
import net.frostytrix.stormcatcher.block.entity.LeydenJarBlockEntity;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A portable storm battery.
 * <ul>
 *     <li>Use on a Storm Collector or Capacitor Bank to fill it; sneak-use to pour it into any charge buffer.</li>
 *     <li>Sneak-use on the ground to set it down as a block, up to four jars to a block.</li>
 *     <li>Carried in the inventory, it tops up a held Stormcaller Hammer and catches charge from a Storm Kite.</li>
 *     <li>Use in the air to discharge into nearby hostiles, 1 charge per target.</li>
 * </ul>
 */
public class LeydenJarItem extends Item implements ChargeStorageItem {
    public static final int BASE_CAPACITY = 16;
    public static final int CAPACITY_PER_CAPACITANCE_LEVEL = 8;
    private static final double DISCHARGE_RADIUS = 5.0;
    private static final float DISCHARGE_DAMAGE = 4.0F;
    private static final int DISCHARGE_COOLDOWN = 30;

    public LeydenJarItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getCapacity(ItemStack stack) {
        return BASE_CAPACITY + CAPACITY_PER_CAPACITANCE_LEVEL * ModEnchantments.level(stack, ModEnchantments.CAPACITANCE);
    }

    /**
     * Sneak-use: on a Leyden Jar block, sets this jar down with the others; on any other charge buffer, pours the jar into
     * it; on anything else, sets the jar down as a block. Plain use is handled by the blocks themselves.
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        Level level = context.getLevel();
        if (player == null || !player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        BlockEntity clicked = level.getBlockEntity(context.getClickedPos());
        if (clicked instanceof LeydenJarBlockEntity jars) {
            if (jars.jarCount() >= LeydenJarBlock.MAX_JARS) {
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide) {
                jars.addJar(stack);
                stack.consume(1, player);
                level.playSound(null, context.getClickedPos(), SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.8F, 1.3F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (clicked instanceof ChargeBuffer buffer) {
            return pour(context, player, stack, buffer);
        }
        return setDown(context, player, stack);
    }

    private InteractionResult pour(UseOnContext context, Player player, ItemStack stack, ChargeBuffer buffer) {
        Level level = context.getLevel();
        if (StormCharge.get(stack) <= 0) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            int poured = Math.min(StormCharge.get(stack), buffer.space());
            if (poured <= 0) {
                return InteractionResult.FAIL;
            }
            StormCharge.extract(stack, poured);
            buffer.insertCharge(poured);
            serverLevel.playSound(null, context.getClickedPos(), ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.BLOCKS, 0.8F, 1.3F);
            StormArcs.drawArc(serverLevel, player.getEyePosition().subtract(0.0, 0.4, 0.0), Vec3.atCenterOf(context.getClickedPos()));
            player.displayClientMessage(Component.translatable("item.stormcatcher.leyden_jar.emptied", poured).withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Places this jar as a Leyden Jar block on the clicked face. */
    private InteractionResult setDown(UseOnContext context, Player player, ItemStack stack) {
        Level level = context.getLevel();
        BlockPlaceContext place = new BlockPlaceContext(context);
        BlockPos pos = place.getClickedPos();
        BlockState state = ModBlocks.LEYDEN_JAR.get().defaultBlockState();
        if (!place.canPlace() || !state.canSurvive(level, pos)) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state, Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof LeydenJarBlockEntity jars) {
                jars.addJar(stack);
            }
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int charge = StormCharge.get(stack);
        if (charge <= 0) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel serverLevel) {
            List<LivingEntity> targets = serverLevel.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(DISCHARGE_RADIUS),
                            candidate -> StormArcs.isHostileTo(candidate, player))
                    .stream()
                    .sorted(Comparator.comparingDouble(candidate -> candidate.distanceToSqr(player)))
                    .limit(charge)
                    .toList();
            if (targets.isEmpty()) {
                player.displayClientMessage(Component.translatable("item.stormcatcher.leyden_jar.no_targets").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(stack);
            }
            Vec3 origin = player.getEyePosition().subtract(0.0, 0.4, 0.0);
            for (LivingEntity target : targets) {
                StormArcs.drawArc(serverLevel, origin, StormArcs.center(target));
                target.hurt(ModDamageTypes.staticArc(serverLevel, player, player), DISCHARGE_DAMAGE);
                if (target.isAlive()) {
                    StormArcs.charge(serverLevel, target, player, StormArcs.STATIC_CHARGE_DURATION);
                }
            }
            StormCharge.extract(stack, targets.size());
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.LIGHTNING_ARC.get(), SoundSource.PLAYERS, 1.0F, 1.1F);
        }
        player.getCooldowns().addCooldown(this, DISCHARGE_COOLDOWN);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.leyden_jar.charge", StormCharge.get(stack), StormCharge.capacity(stack))
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.stormcatcher.leyden_jar.tooltip.fill").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.leyden_jar.tooltip.feed").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.stormcatcher.leyden_jar.tooltip.discharge").withStyle(ChatFormatting.GRAY));
    }
}
