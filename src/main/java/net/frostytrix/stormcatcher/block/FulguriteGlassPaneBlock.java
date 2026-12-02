package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** A fulgurite glass pane; it flickers with nearby lightning like the glass (see {@link FulguriteGlassBlock}). */
public class FulguriteGlassPaneBlock extends IronBarsBlock {
    public static final MapCodec<FulguriteGlassPaneBlock> CODEC = simpleCodec(FulguriteGlassPaneBlock::new);

    public FulguriteGlassPaneBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FulguriteGlassBlock.FLICKER, false));
    }

    @Override
    public MapCodec<? extends IronBarsBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FulguriteGlassBlock.FLICKER);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        FulguriteGlassBlock.endFlicker(level, pos, state);
    }
}
