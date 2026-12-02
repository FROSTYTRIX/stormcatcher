package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Farmland a strike has filled with nitrogen (lightning really does fix nitrogen into the soil). It behaves like
 * farmland in every way (moisture, trampling, drying out), and on each of its random ticks the crop on top grows one
 * extra stage, spending one {@link #NITROGEN}. Once spent, it is ordinary farmland again.
 */
public class StormTilledSoilBlock extends FarmBlock {
    public static final MapCodec<StormTilledSoilBlock> CODEC = simpleCodec(StormTilledSoilBlock::new);
    public static final int MAX_NITROGEN = 8;
    public static final IntegerProperty NITROGEN = IntegerProperty.create("nitrogen", 1, MAX_NITROGEN);

    public StormTilledSoilBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(NITROGEN, MAX_NITROGEN));
    }

    /**
     * {@link FarmBlock#codec()} is typed to {@code FarmBlock} itself, so a subclass can only return its own codec
     * through an unchecked cast. The codec is only used to identify the block type.
     */
    @Override
    @SuppressWarnings("unchecked")
    public MapCodec<FarmBlock> codec() {
        return (MapCodec<FarmBlock>) (MapCodec<? extends FarmBlock>) CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(NITROGEN);
    }

    /** Turns every farmland block around a strike into storm-tilled soil (same moisture). Returns how many changed. */
    public static int tillAround(ServerLevel level, BlockPos strikePos) {
        int radius = StormcatcherConfig.CROP_RADIUS.get();
        if (radius <= 0) {
            return 0;
        }
        int changed = 0;
        for (BlockPos pos : BlockPos.betweenClosed(strikePos.offset(-radius, -2, -radius), strikePos.offset(radius, 1, radius))) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.FARMLAND)) {
                level.setBlock(pos, ModBlocks.STORM_TILLED_SOIL.get().defaultBlockState().setValue(MOISTURE, state.getValue(MOISTURE)),
                        Block.UPDATE_ALL);
                changed++;
            }
        }
        return changed;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.randomTick(state, level, pos, random);
        BlockState current = level.getBlockState(pos);
        if (current.is(this)) {
            feedCrop(level, pos, current, random);
        }
    }

    /** Grows the crop above by one stage and spends one nitrogen. Returns true if the crop grew. */
    public static boolean feedCrop(ServerLevel level, BlockPos pos, BlockState soil, RandomSource random) {
        BlockPos above = pos.above();
        BlockState crop = level.getBlockState(above);
        if (crop.getBlock() instanceof CropBlock cropBlock) {
            if (cropBlock.isMaxAge(crop)) {
                return false;
            }
            level.setBlock(above, cropBlock.getStateForAge(cropBlock.getAge(crop) + 1), Block.UPDATE_CLIENTS);
        } else if (crop.isRandomlyTicking()) {
            // Stems, torchflowers and pitcher pods get one extra growth roll instead.
            crop.randomTick(level, above, random);
        } else {
            return false;
        }
        level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, above, 4);
        int nitrogen = soil.getValue(NITROGEN);
        BlockState spent = nitrogen <= 1
                ? Blocks.FARMLAND.defaultBlockState().setValue(MOISTURE, soil.getValue(MOISTURE))
                : soil.setValue(NITROGEN, nitrogen - 1);
        level.setBlock(pos, spent, Block.UPDATE_CLIENTS);
        return true;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + random.nextDouble(), pos.getY() + 0.95, pos.getZ() + random.nextDouble(),
                    0.0, 0.02, 0.0);
        }
    }
}
