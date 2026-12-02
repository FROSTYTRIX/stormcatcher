package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Fulgurite glass remembers the lightning that made it: when a bolt falls within {@link #FLICKER_RADIUS} blocks, the
 * glass and panes around it {@link #FLICKER} with light for a moment, each pane on its own timer, then go dark again.
 */
public class FulguriteGlassBlock extends TransparentBlock {
    public static final MapCodec<FulguriteGlassBlock> CODEC = simpleCodec(FulguriteGlassBlock::new);
    public static final BooleanProperty FLICKER = BooleanProperty.create("flicker");
    public static final int FLICKER_RADIUS = 8;
    public static final int MAX_FLICKERS = 64;
    public static final int FLICKER_LIGHT = 9;
    private static final int MIN_FLICKER_TICKS = 4;
    private static final int EXTRA_FLICKER_TICKS = 12;

    public FulguriteGlassBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FLICKER, false));
    }

    @Override
    protected MapCodec<? extends TransparentBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FLICKER);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        endFlicker(level, pos, state);
    }

    /** Lights up the fulgurite glass and panes around a strike. Returns how many flickered. */
    public static int flickerAround(ServerLevel level, BlockPos strike) {
        RandomSource random = level.getRandom();
        int lit = 0;
        for (BlockPos pos : BlockPos.betweenClosed(strike.offset(-FLICKER_RADIUS, -FLICKER_RADIUS, -FLICKER_RADIUS),
                strike.offset(FLICKER_RADIUS, FLICKER_RADIUS, FLICKER_RADIUS))) {
            if (lit >= MAX_FLICKERS) {
                break;
            }
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if ((state.getBlock() instanceof FulguriteGlassBlock || state.getBlock() instanceof FulguriteGlassPaneBlock)
                    && !state.getValue(FLICKER)) {
                level.setBlock(pos, state.setValue(FLICKER, true), Block.UPDATE_CLIENTS);
                level.scheduleTick(pos.immutable(), state.getBlock(), MIN_FLICKER_TICKS + random.nextInt(EXTRA_FLICKER_TICKS));
                lit++;
            }
        }
        return lit;
    }

    static void endFlicker(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.getValue(FLICKER)) {
            level.setBlock(pos, state.setValue(FLICKER, false), Block.UPDATE_CLIENTS);
        }
    }
}
