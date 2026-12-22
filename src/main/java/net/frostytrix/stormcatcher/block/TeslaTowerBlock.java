package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.frostytrix.stormcatcher.block.entity.TeslaReceiverBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TeslaTowerBlockEntity;
import net.frostytrix.stormcatcher.item.TuningForkItem;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A copper mast crowned with a fulgurite sphere that beams charge to a Tesla Receiver (see
 * {@link TeslaTowerBlockEntity}). Ring a Tuning Fork on the tower and on the receiver, in either order, to link them.
 * Use it with an empty hand for a status report.
 */
public class TeslaTowerBlock extends BaseEntityBlock {
    public static final MapCodec<TeslaTowerBlock> CODEC = simpleCodec(TeslaTowerBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(2.0, 0.0, 2.0, 14.0, 2.0, 14.0),
            Block.box(4.0, 2.0, 4.0, 12.0, 10.0, 12.0),
            Block.box(3.0, 10.0, 3.0, 13.0, 16.0, 13.0));

    public TeslaTowerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TeslaTowerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.TESLA_TOWER.get(), TeslaTowerBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        return ringFork(stack, level, pos, player);
    }

    /** Shared by the tower and the receiver: a Tuning Fork links them. */
    static ItemInteractionResult ringFork(ItemStack stack, Level level, BlockPos pos, Player player) {
        if (!(stack.getItem() instanceof TuningForkItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel serverLevel) {
            String result = tune(serverLevel, pos, stack);
            player.displayClientMessage(Component.translatable("block.stormcatcher.tesla_tower." + result).withStyle(ChatFormatting.AQUA), true);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Rings {@code fork} on the tower or receiver at {@code pos}. If the fork remembers the other half of a pair in this
     * dimension, the tower is linked to the receiver ({@code linked}, or {@code too_far} beyond the beam's range);
     * otherwise the fork remembers this block ({@code tuned}).
     */
    public static String tune(ServerLevel level, BlockPos pos, ItemStack fork) {
        GlobalPos remembered = fork.get(ModDataComponents.BEACON_LINK.get());
        BlockEntity clicked = level.getBlockEntity(pos);
        if (remembered != null && remembered.dimension().equals(level.dimension()) && !remembered.pos().equals(pos)) {
            BlockEntity other = level.getBlockEntity(remembered.pos());
            TeslaTowerBlockEntity tower = clicked instanceof TeslaTowerBlockEntity here ? here
                    : other instanceof TeslaTowerBlockEntity there ? there : null;
            TeslaReceiverBlockEntity receiver = clicked instanceof TeslaReceiverBlockEntity here ? here
                    : other instanceof TeslaReceiverBlockEntity there ? there : null;
            if (tower != null && receiver != null) {
                fork.remove(ModDataComponents.BEACON_LINK.get());
                if (tower.getBlockPos().distSqr(receiver.getBlockPos()) > TeslaTowerBlockEntity.RANGE * TeslaTowerBlockEntity.RANGE) {
                    return "too_far";
                }
                tower.setLink(GlobalPos.of(level.dimension(), receiver.getBlockPos()));
                return "linked";
            }
        }
        fork.set(ModDataComponents.BEACON_LINK.get(), GlobalPos.of(level.dimension(), pos.immutable()));
        return "tuned";
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof TeslaTowerBlockEntity tower) {
            boolean reaching = tower.receiver(serverLevel) != null;
            String key = reaching ? "block.stormcatcher.tesla_tower.status" : "block.stormcatcher.tesla_tower.unlinked";
            player.displayClientMessage(Component.translatable(key, tower.getCharge(), tower.getCapacity())
                    .withStyle(reaching ? ChatFormatting.AQUA : ChatFormatting.GRAY), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TeslaTowerBlockEntity tower ? Mth.ceil(tower.getCharge() * 15.0F / tower.getCapacity()) : 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 1.0,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.06, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.tesla_tower.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
