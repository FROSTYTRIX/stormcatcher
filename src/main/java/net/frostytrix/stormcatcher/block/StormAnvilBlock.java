package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Optional;
import net.frostytrix.stormcatcher.block.entity.StormAnvilBlockEntity;
import net.frostytrix.stormcatcher.item.StormcallerHammerItem;
import net.frostytrix.stormcatcher.item.ThunderforgedTraits;
import net.frostytrix.stormcatcher.registry.ModPoiTypes;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A skill forge. Lay a weapon, a tool or a piece of armour on it (use). When natural lightning strikes within
 * {@link #GLOW_RANGE} blocks, the anvil glows for {@link #GLOW_TICKS} ticks; strike it with a Stormcaller Hammer (or
 * Tempest Maul) inside that window and the gear is Thunderforged with a random storm trait. Each item takes one trait.
 * A lightning rod nearby helps the storm find the anvil. Use with an empty hand to take the gear back.
 */
public class StormAnvilBlock extends BaseEntityBlock {
    public static final MapCodec<StormAnvilBlock> CODEC = simpleCodec(StormAnvilBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty GLOWING = BooleanProperty.create("glowing");
    public static final int GLOW_RANGE = 16;
    public static final int GLOW_TICKS = 40;

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(2.0, 0.0, 2.0, 14.0, 4.0, 14.0),
            Block.box(4.0, 4.0, 4.0, 12.0, 10.0, 12.0),
            Block.box(0.0, 10.0, 0.0, 16.0, 16.0, 16.0));

    public StormAnvilBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(GLOWING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, GLOWING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getClockWise());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Natural lightning makes every anvil within {@link #GLOW_RANGE} glow. Returns how many lit up. */
    public static int onStrike(ServerLevel level, BlockPos strike) {
        List<BlockPos> anvils = level.getPoiManager()
                .getInRange(type -> type.is(ModPoiTypes.STORM_ANVIL.getKey()), strike, GLOW_RANGE, PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos)
                .toList();
        int lit = 0;
        for (BlockPos pos : anvils) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof StormAnvilBlock anvil) {
                level.setBlock(pos, state.setValue(GLOWING, true), Block.UPDATE_ALL);
                level.scheduleTick(pos, anvil, GLOW_TICKS);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.6F);
                lit++;
            }
        }
        return lit;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(GLOWING)) {
            level.setBlock(pos, state.setValue(GLOWING, false), Block.UPDATE_ALL);
        }
    }

    /** Lays gear on an empty anvil. A hammer is never laid down: it is what strikes the anvil. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        if (stack.getItem() instanceof StormcallerHammerItem || !(level.getBlockEntity(pos) instanceof StormAnvilBlockEntity anvil)
                || !anvil.getItem().isEmpty() || ThunderforgedTraits.kindOf(stack).isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            anvil.setItem(stack.copyWithCount(1));
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.3F, 1.6F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StormAnvilBlockEntity anvil && !anvil.getItem().isEmpty()) {
            player.getInventory().placeItemBackInInventory(anvil.removeItem());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Left-clicking the anvil with a hammer: forges while it glows, otherwise just rings. */
    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel serverLevel && player.getMainHandItem().getItem() instanceof StormcallerHammerItem) {
            strike(serverLevel, pos, state, player);
        }
    }

    /** One hammer blow. Returns the trait forged, if any. */
    public static Optional<ThunderforgedTraits.Trait> strike(ServerLevel level, BlockPos pos, BlockState state, Player player) {
        if (!(level.getBlockEntity(pos) instanceof StormAnvilBlockEntity anvil) || anvil.getItem().isEmpty()) {
            return Optional.empty();
        }
        if (!state.getValue(GLOWING)) {
            level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.4F, 1.4F);
            player.displayClientMessage(Component.translatable("block.stormcatcher.storm_anvil.cold").withStyle(ChatFormatting.GRAY), true);
            return Optional.empty();
        }
        ItemStack gear = anvil.getItem().copy();
        Optional<ThunderforgedTraits.Trait> trait = ThunderforgedTraits.forge(gear, level.getRandom());
        if (trait.isEmpty()) {
            player.displayClientMessage(Component.translatable("block.stormcatcher.storm_anvil.already_forged").withStyle(ChatFormatting.GRAY), true);
            return Optional.empty();
        }
        anvil.setItem(gear);
        level.setBlock(pos, state.setValue(GLOWING, false), Block.UPDATE_ALL);
        Vec3 face = Vec3.atCenterOf(pos).add(0.0, 0.55, 0.0);
        level.sendParticles(ParticleTypes.FLASH, face.x, face.y, face.z, 1, 0.0, 0.0, 0.0, 0.0);
        StormArcs.burst(level, face, 40, 0.4);
        level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.playSound(null, pos, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        player.displayClientMessage(Component.translatable("block.stormcatcher.storm_anvil.forged", trait.get().displayName())
                .withStyle(ChatFormatting.GOLD), true);
        return trait;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof StormAnvilBlockEntity anvil) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), anvil.getItem());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StormAnvilBlockEntity(pos, state);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(GLOWING)) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + random.nextDouble(), pos.getY() + 1.05, pos.getZ() + random.nextDouble(),
                    0.0, 0.08, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.storm_anvil.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
