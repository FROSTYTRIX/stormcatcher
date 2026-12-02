package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * Copper Cable, the Storm Grid. Cables join each other and every charge machine
 * ({@code #stormcatcher:cable_connectable}); machines then draw charge through them as if the source were touching
 * (see {@link net.frostytrix.stormcatcher.block.entity.ChargeNetwork}). Bare copper oxidizes over time
 * ({@link #OXIDATION} 0-3), and oxidized cable leaks charge on the way. Honeycomb waxes a cable (it never ages), an axe
 * scrapes one stage of oxidation off or the wax away, and lightning striking nearby cleans bare cable back to new.
 */
public class CopperCableBlock extends Block {
    public static final MapCodec<CopperCableBlock> CODEC = simpleCodec(CopperCableBlock::new);
    public static final int MAX_OXIDATION = 3;
    public static final IntegerProperty OXIDATION = IntegerProperty.create("oxidation", 0, MAX_OXIDATION);
    public static final BooleanProperty WAXED = BooleanProperty.create("waxed");
    /** Lightning within this many blocks cleans bare cable. */
    public static final int CLEAN_RADIUS = 8;
    /** Chance per random tick that bare cable ages a stage (about 45 minutes per stage on average). */
    private static final float OXIDIZE_CHANCE = 1.0F / 40.0F;

    private static final VoxelShape CORE = Block.box(6.0, 6.0, 6.0, 10.0, 10.0, 10.0);
    private static final Map<Direction, VoxelShape> ARMS = Map.of(
            Direction.NORTH, Block.box(6.0, 6.0, 0.0, 10.0, 10.0, 6.0),
            Direction.SOUTH, Block.box(6.0, 6.0, 10.0, 10.0, 10.0, 16.0),
            Direction.WEST, Block.box(0.0, 6.0, 6.0, 6.0, 10.0, 10.0),
            Direction.EAST, Block.box(10.0, 6.0, 6.0, 16.0, 10.0, 10.0),
            Direction.UP, Block.box(6.0, 10.0, 6.0, 10.0, 16.0, 10.0),
            Direction.DOWN, Block.box(6.0, 0.0, 6.0, 10.0, 6.0, 10.0));
    private final Map<BlockState, VoxelShape> shapes = new HashMap<>();

    public CopperCableBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(OXIDATION, 0).setValue(WAXED, false);
        for (BooleanProperty side : PipeBlock.PROPERTY_BY_DIRECTION.values()) {
            state = state.setValue(side, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PipeBlock.NORTH, PipeBlock.EAST, PipeBlock.SOUTH, PipeBlock.WEST, PipeBlock.UP, PipeBlock.DOWN, OXIDATION, WAXED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.computeIfAbsent(state, key -> {
            VoxelShape shape = CORE;
            for (Direction direction : Direction.values()) {
                if (key.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction))) {
                    shape = Shapes.or(shape, ARMS.get(direction));
                }
            }
            return shape;
        });
    }

    /** Cables join other cables and every block in {@code #stormcatcher:cable_connectable}. */
    public static boolean connectsTo(BlockState neighbour) {
        return neighbour.getBlock() instanceof CopperCableBlock || neighbour.is(ModTags.CABLE_CONNECTABLE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction direction : Direction.values()) {
            BlockState neighbour = context.getLevel().getBlockState(context.getClickedPos().relative(direction));
            state = state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction), connectsTo(neighbour));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
                                     BlockPos neighborPos) {
        return state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(direction), connectsTo(neighborState));
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(WAXED) && state.getValue(OXIDATION) < MAX_OXIDATION;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < OXIDIZE_CHANCE) {
            level.setBlockAndUpdate(pos, state.setValue(OXIDATION, state.getValue(OXIDATION) + 1));
        }
    }

    /** Honeycomb waxes; an axe takes the wax off, or scrapes one stage of oxidation. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        BlockState next = null;
        int event = 0;
        if (stack.is(Items.HONEYCOMB) && !state.getValue(WAXED)) {
            next = state.setValue(WAXED, true);
            event = LevelEvent.PARTICLES_AND_SOUND_WAX_ON;
        } else if (stack.canPerformAction(ItemAbilities.AXE_WAX_OFF) && state.getValue(WAXED)) {
            next = state.setValue(WAXED, false);
            event = LevelEvent.PARTICLES_WAX_OFF;
        } else if (stack.canPerformAction(ItemAbilities.AXE_SCRAPE) && state.getValue(OXIDATION) > 0) {
            next = state.setValue(OXIDATION, state.getValue(OXIDATION) - 1);
            event = LevelEvent.PARTICLES_SCRAPE;
        }
        if (next == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            level.setBlockAndUpdate(pos, next);
            level.levelEvent(player, event, pos, 0);
            if (stack.is(Items.HONEYCOMB)) {
                stack.consume(1, player);
            } else {
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Lightning burns the patina off bare cable around a strike. Returns how many cables were cleaned. */
    public static int cleanAround(ServerLevel level, BlockPos strikePos) {
        int cleaned = 0;
        for (BlockPos pos : BlockPos.betweenClosed(strikePos.offset(-CLEAN_RADIUS, -CLEAN_RADIUS, -CLEAN_RADIUS),
                strikePos.offset(CLEAN_RADIUS, CLEAN_RADIUS, CLEAN_RADIUS))) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof CopperCableBlock && !state.getValue(WAXED) && state.getValue(OXIDATION) > 0) {
                level.setBlockAndUpdate(pos, state.setValue(OXIDATION, 0));
                cleaned++;
            }
        }
        return cleaned;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.copper_cable.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
