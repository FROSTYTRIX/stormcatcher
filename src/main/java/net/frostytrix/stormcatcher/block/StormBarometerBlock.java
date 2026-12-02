package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.StrikeLog;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A weather sensor in the spirit of the daylight detector.
 * <ul>
 *     <li>Redstone power: 0 / 7 / 15 for clear, rain and thunder.</li>
 *     <li>Comparator: barometric pressure, from 15 (settled fair weather) falling as rain approaches, down to 1 under
 *     a Tempest. See {@link #pressure}.</li>
 *     <li>Right-click: the forecast, read straight from the world's weather timers, naming the storm's tier.</li>
 *     <li>Sneak-right-click: how far away and how long ago the last lightning strike within {@link #STRIKE_REPORT_RANGE}
 *     blocks fell.</li>
 * </ul>
 */
public class StormBarometerBlock extends Block {
    public static final MapCodec<StormBarometerBlock> CODEC = simpleCodec(StormBarometerBlock::new);
    public static final EnumProperty<WeatherState> WEATHER = EnumProperty.create("weather", WeatherState.class);

    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 6.0, 16.0);
    private static final int UPDATE_INTERVAL = 20;
    private static final int TICKS_PER_MINUTE = 1200;
    private static final int MAX_PRESSURE = 15;
    private static final int MIN_FAIR_PRESSURE = 8;
    /** In fair weather, pressure rises one step for every two minutes until the next rain. */
    private static final int TICKS_PER_PRESSURE_STEP = 2400;
    public static final double STRIKE_REPORT_RANGE = 256.0;

    public StormBarometerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WEATHER, WeatherState.CLEAR));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WEATHER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(WEATHER, WeatherState.of(context.getLevel()));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) {
            level.scheduleTick(pos, this, UPDATE_INTERVAL);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        WeatherState weather = WeatherState.of(level);
        if (state.getValue(WEATHER) != weather) {
            level.setBlock(pos, state.setValue(WEATHER, weather), Block.UPDATE_ALL);
        }
        // Pressure drifts continuously, so comparators have to be told to re-read it.
        level.updateNeighbourForOutputSignal(pos, this);
        level.scheduleTick(pos, this, UPDATE_INTERVAL);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(WEATHER).signal();
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level instanceof ServerLevel serverLevel ? pressure(serverLevel) : 0;
    }

    /**
     * Barometric pressure, 0..15: 0 where there is no weather; 15 in settled fair weather; 8..15 in fair weather, lower
     * the sooner rain comes; 6 in rain, 5 once thunder is building; and 4 to 1 under a Squall, Thunderstorm, Supercell or
     * Tempest.
     */
    public static int pressure(ServerLevel level) {
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) {
            return 0;
        }
        ServerLevelData weather = level.getServer().getWorldData().overworldData();
        boolean cycling = level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE);
        if (weather.isRaining() && weather.isThundering()) {
            return StormFront.tier(level).pressure();
        }
        if (weather.isRaining()) {
            return cycling && weather.getThunderTime() < weather.getRainTime() ? 5 : 6;
        }
        if (!cycling || weather.getClearWeatherTime() > 0) {
            return MAX_PRESSURE;
        }
        return Mth.clamp(MIN_FAIR_PRESSURE + weather.getRainTime() / TICKS_PER_PRESSURE_STEP, MIN_FAIR_PRESSURE, MAX_PRESSURE);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level instanceof ServerLevel serverLevel) {
            player.displayClientMessage(player.isSecondaryUseActive() ? strikeReport(serverLevel, pos)
                    : Component.translatable("block.stormcatcher.storm_barometer.reading", pressure(serverLevel), forecast(serverLevel)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.storm_barometer.tooltip").withStyle(ChatFormatting.GRAY));
    }

    /** "Last strike: N blocks away, M ago", from the {@link StrikeLog}. */
    public static Component strikeReport(ServerLevel level, BlockPos pos) {
        return StrikeLog.latestStrikeNear(level, pos, STRIKE_REPORT_RANGE)
                .map(strike -> message("strike", ChatFormatting.YELLOW, (int) Math.round(Math.sqrt(strike.pos().distSqr(pos))),
                        duration((int) Math.max(0L, level.getGameTime() - strike.gameTime()))))
                .orElseGet(() -> message("no_strike", ChatFormatting.GRAY));
    }

    /** The forecast line, read from the world's weather timers (also used by the Storm Chart). */
    public static Component forecast(ServerLevel level) {
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) {
            return message("forecast.none", ChatFormatting.GRAY);
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE)) {
            return message("forecast.frozen", ChatFormatting.GRAY);
        }

        ServerLevelData weather = level.getServer().getWorldData().overworldData();
        if (weather.getClearWeatherTime() > 0) {
            return message("forecast.settled", ChatFormatting.YELLOW, duration(weather.getClearWeatherTime()));
        }

        boolean raining = weather.isRaining();
        if (raining && weather.isThundering()) {
            int remaining = Math.min(weather.getRainTime(), weather.getThunderTime());
            return message("forecast.storm", ChatFormatting.LIGHT_PURPLE, StormFront.tier(level).displayName(), duration(remaining));
        }
        if (raining) {
            if (weather.getThunderTime() < weather.getRainTime()) {
                return message("forecast.rain_thunder", ChatFormatting.AQUA, duration(weather.getThunderTime()));
            }
            return message("forecast.rain", ChatFormatting.BLUE, duration(weather.getRainTime()));
        }
        return message("forecast.fair", ChatFormatting.YELLOW, duration(weather.getRainTime()));
    }

    private static Component duration(int ticks) {
        int minutes = ticks / TICKS_PER_MINUTE;
        if (minutes < 1) {
            return Component.translatable("block.stormcatcher.storm_barometer.duration.soon");
        }
        if (minutes >= 60) {
            return Component.translatable("block.stormcatcher.storm_barometer.duration.hours", minutes / 60, minutes % 60);
        }
        return Component.translatable("block.stormcatcher.storm_barometer.duration.minutes", minutes);
    }

    private static Component message(String key, ChatFormatting color, Object... args) {
        return Component.translatable("block.stormcatcher.storm_barometer." + key, args).withStyle(color);
    }
}
