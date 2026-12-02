package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import net.frostytrix.stormcatcher.block.entity.LeydenJarBlockEntity;
import net.frostytrix.stormcatcher.item.LeydenJarItem;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Leyden Jars set down as a block, one to {@link #MAX_JARS} of them, like candles: sneak-use a jar on the ground to set it
 * down, or on a jar block to add it. Together they are a charge buffer machines and cables draw from (and a sneaking
 * player can pour into). Use a jar on them to fill it from the others; use with an empty hand to pick the last one up.
 * Breaking the block drops every jar with its charge.
 */
public class LeydenJarBlock extends BaseEntityBlock {
    public static final MapCodec<LeydenJarBlock> CODEC = simpleCodec(LeydenJarBlock::new);
    public static final int MAX_JARS = 4;
    public static final IntegerProperty JARS = IntegerProperty.create("jars", 1, MAX_JARS);
    public static final BooleanProperty CHARGED = BooleanProperty.create("charged");
    private static final VoxelShape ONE = Block.box(5.0, 0.0, 5.0, 11.0, 12.0, 11.0);
    private static final VoxelShape MANY = Block.box(2.0, 0.0, 2.0, 14.0, 12.0, 14.0);

    public LeydenJarBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(JARS, 1).setValue(CHARGED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(JARS, CHARGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(JARS) == 1 ? ONE : MANY;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
                                     BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LeydenJarBlockEntity(pos, state);
    }

    /** Holding a jar: top it up from the jars on the block. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        if (!(stack.getItem() instanceof LeydenJarItem) || !(level.getBlockEntity(pos) instanceof LeydenJarBlockEntity jars)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int moved = Math.min(StormCharge.space(stack), jars.getCharge());
        if (moved <= 0) {
            return ItemInteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            jars.extractCharge(moved);
            StormCharge.insert(stack, moved);
            level.playSound(null, pos, ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.BLOCKS, 0.7F, 1.5F);
            player.displayClientMessage(Component.translatable("block.stormcatcher.leyden_jar.filled", moved).withStyle(ChatFormatting.AQUA), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** An empty hand picks the last jar back up; the block goes with the last one. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LeydenJarBlockEntity jars) {
            ItemStack jar = jars.removeJar();
            if (!jar.isEmpty()) {
                player.getInventory().placeItemBackInInventory(jar);
                level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.8F, 1.2F);
            }
            if (jars.jarCount() == 0) {
                level.removeBlock(pos, false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof LeydenJarBlockEntity jars) {
            for (ItemStack jar : jars.getJars()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), jar);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return new ItemStack(ModItems.LEYDEN_JAR.get());
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof LeydenJarBlockEntity jars && jars.getCapacity() > 0
                ? Mth.ceil(jars.getCharge() * 15.0F / jars.getCapacity()) : 0;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(CHARGED) && random.nextInt(5) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.7,
                    pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0.0, 0.02, 0.0);
        }
    }
}
