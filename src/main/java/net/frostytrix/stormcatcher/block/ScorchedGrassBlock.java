package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Grass a strike has burnt in a branching Lichtenberg figure (see {@link net.frostytrix.stormcatcher.weather.LichtenbergScorch}).
 * Scorch marks left by lightning heal back into grass after a few random ticks. Blocks placed by hand are
 * {@link #PERSISTENT}, like player-placed leaves, so builders can keep them.
 */
public class ScorchedGrassBlock extends Block {
    public static final MapCodec<ScorchedGrassBlock> CODEC = simpleCodec(ScorchedGrassBlock::new);
    public static final BooleanProperty PERSISTENT = BlockStateProperties.PERSISTENT;
    /** One random tick in this many heals a natural scorch mark. */
    private static final int HEAL_ROLL = 6;

    public ScorchedGrassBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PERSISTENT, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PERSISTENT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(PERSISTENT, true);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(PERSISTENT);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(PERSISTENT) && random.nextInt(HEAL_ROLL) == 0) {
            level.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState());
        }
    }
}
