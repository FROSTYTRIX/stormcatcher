package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.frostytrix.stormcatcher.block.entity.WeatherVaneBlockEntity;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.weather.Wind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A copper weather vane. Under open sky its arrow swings to point where the {@link Wind} blows from ({@link #DIRECTION},
 * 16 compass points), it gives off a redstone signal as strong as the wind ({@link #POWER}, 0-15) and a comparator reads
 * the heading on an 8-point compass: 1 north, 3 north-east, 5 east, 7 south-east, 9 south, 11 south-west, 13 west,
 * 15 north-west. It reads the wind once a second. Use it to hear the wind read aloud.
 * <p>
 * The block is the post; {@link WeatherVaneBlockEntity} swings the arrow on it.
 */
public class WeatherVaneBlock extends BaseEntityBlock {
    public static final MapCodec<WeatherVaneBlock> CODEC = simpleCodec(WeatherVaneBlock::new);
    public static final IntegerProperty DIRECTION = IntegerProperty.create("direction", 0, 15);
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    public static final int READ_INTERVAL = 20;
    private static final VoxelShape SHAPE = Block.box(6.0, 0.0, 6.0, 10.0, 16.0, 10.0);

    public WeatherVaneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DIRECTION, 0).setValue(POWER, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DIRECTION, POWER);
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
        return new WeatherVaneBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? createTickerHelper(type, ModBlockEntities.WEATHER_VANE.get(), WeatherVaneBlockEntity::clientTick) : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        read(level, pos, state);
        level.scheduleTick(pos, this, READ_INTERVAL);
    }

    /** Points the vane and sets its signal from the wind over it. Returns the new state. */
    public static BlockState read(ServerLevel level, BlockPos pos, BlockState state) {
        Wind.State wind = Wind.current(level);
        BlockState read = level.canSeeSky(pos.above())
                ? state.setValue(DIRECTION, wind.compass16()).setValue(POWER, Math.round(wind.strength() * 15.0F))
                : state.setValue(POWER, 0);
        if (read != state) {
            level.setBlock(pos, read, Block.UPDATE_ALL);
        }
        return read;
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWER);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** 1, 3, 5... 15 for north, north-east, east... north-west; 0 when the air is still or the vane is sheltered. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(POWER) > 0 ? compassSignal(state.getValue(DIRECTION)) : 0;
    }

    public static int compassSignal(int direction16) {
        return 1 + 2 * Math.floorMod(Math.round(direction16 / 2.0F), 8);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide) {
            Wind.State wind = Wind.current(level);
            Component message = state.getValue(POWER) == 0
                    ? Component.translatable("block.stormcatcher.weather_vane.still")
                    : Component.translatable("block.stormcatcher.weather_vane.reading", wind.directionName(), Math.round(wind.strength() * 100.0F));
            player.displayClientMessage(message.copy().withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.weather_vane.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
