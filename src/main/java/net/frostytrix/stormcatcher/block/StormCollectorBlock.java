package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.item.ChargeStorageItem;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.DryStorms;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A copper lightning catcher. Charge is stored in {@link StormCollectorBlockEntity}; the {@link #LEVEL} property only
 * mirrors it (0-4) for the model, the light level and client-side effects.
 */
public class StormCollectorBlock extends BaseEntityBlock {
    public static final MapCodec<StormCollectorBlock> CODEC = simpleCodec(StormCollectorBlock::new);
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 4);

    /** Charge granted by feeding the collector one Static Essence. */
    public static final int ESSENCE_CHARGE = 2;

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0, 0.0, 1.0, 15.0, 3.0, 15.0),
            Block.box(5.0, 3.0, 5.0, 11.0, 9.0, 11.0),
            Block.box(6.0, 9.0, 6.0, 10.0, 13.0, 10.0),
            Block.box(2.0, 3.0, 2.0, 4.0, 16.0, 4.0),
            Block.box(12.0, 3.0, 2.0, 14.0, 16.0, 4.0),
            Block.box(2.0, 3.0, 12.0, 4.0, 16.0, 14.0),
            Block.box(12.0, 3.0, 12.0, 14.0, 16.0, 14.0));

    public StormCollectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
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
        return new StormCollectorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.STORM_COLLECTOR.get(), StormCollectorBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        // Charge restored from the item's components has to be reflected in the block state.
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StormCollectorBlockEntity collector) {
            collector.refreshLevelState();
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof StormCollectorBlockEntity collector)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (stack.is(Items.GLASS_BOTTLE)) {
            if (collector.getCharge() < 1) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (level instanceof ServerLevel serverLevel) {
                collector.removeCharge(1);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ModItems.BOTTLED_LIGHTNING.get())));
                player.awardStat(Stats.ITEM_USED.get(Items.GLASS_BOTTLE));
                serverLevel.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                serverLevel.playSound(null, pos, ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.BLOCKS, 0.6F, 1.8F);
                serverLevel.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
                StormArcs.drawArc(serverLevel, collector.coreCenter(), player.getEyePosition().subtract(0.0, 0.4, 0.0));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        // Stormcaller Hammer, Leyden Jar: anything that stores charge fills up from the collector.
        if (stack.getItem() instanceof ChargeStorageItem) {
            int transfer = Math.min(StormCharge.space(stack), collector.getCharge());
            if (transfer <= 0) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (level instanceof ServerLevel serverLevel) {
                collector.removeCharge(transfer);
                StormCharge.insert(stack, transfer);
                serverLevel.playSound(null, pos, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, 0.8F, 1.2F);
                StormArcs.drawArc(serverLevel, collector.coreCenter(), player.getEyePosition().subtract(0.0, 0.4, 0.0));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (stack.is(ModItems.STATIC_ESSENCE.get())) {
            if (level instanceof ServerLevel serverLevel) {
                if (collector.getCharge() >= collector.getCapacity()) {
                    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }
                collector.addCharge(ESSENCE_CHARGE);
                stack.consume(1, player);
                serverLevel.playSound(null, pos, ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                StormArcs.burst(serverLevel, collector.coreCenter(), 12, 0.25);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StormCollectorBlockEntity collector) {
            MutableComponent status = Component.translatable("block.stormcatcher.storm_collector.status",
                    collector.getCharge(), collector.getCapacity()).withStyle(ChatFormatting.AQUA);
            String problem = problem(level, pos.above());
            if (problem != null && collector.getCharge() < collector.getCapacity()) {
                status.append(Component.translatable("block.stormcatcher.storm_collector." + problem).withStyle(ChatFormatting.YELLOW));
            }
            player.displayClientMessage(status, true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Why the sky above a collector gives it little or nothing, as the end of a language key; null when all is well. */
    @Nullable
    public static String problem(Level level, BlockPos above) {
        if (level.dimension() != Level.OVERWORLD) {
            return null;
        }
        if (!level.canSeeSky(above) || level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, above).getY() > above.getY()) {
            return "no_sky";
        }
        return switch (level.getBiome(above).value().getPrecipitationAt(above)) {
            case RAIN -> null;
            case SNOW -> "snow";
            case NONE -> DryStorms.isDry(level, above) ? "dry_storms" : "dry";
        };
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof StormCollectorBlockEntity collector ? collector.getComparatorSignal() : 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0 && StormArray.isComplete(level, pos)) {
            // A complete array hums: sparks gather under the lens.
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6, pos.getY() + 1.05,
                    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6, 0.0, -0.05, 0.0);
        }
        int charge = state.getValue(LEVEL);
        if (charge == 0 || random.nextInt(6 - charge) != 0) {
            return;
        }
        Vec3 core = Vec3.atLowerCornerOf(pos).add(0.5, 0.7, 0.5);
        level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                core.x + (random.nextDouble() - 0.5) * 0.5,
                core.y + random.nextDouble() * 0.5,
                core.z + (random.nextDouble() - 0.5) * 0.5,
                (random.nextDouble() - 0.5) * 0.1, random.nextDouble() * 0.08, (random.nextDouble() - 0.5) * 0.1);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int stored = stack.getOrDefault(ModDataComponents.STORM_CHARGE.get(), 0);
        if (stored > 0) {
            tooltip.add(Component.translatable("block.stormcatcher.storm_collector.stored_charge", stored).withStyle(ChatFormatting.AQUA));
        }
        tooltip.add(Component.translatable("block.stormcatcher.storm_collector.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
