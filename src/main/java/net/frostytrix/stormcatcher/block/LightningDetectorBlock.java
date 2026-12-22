package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.registry.ModPoiTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A sculk sensor for the sky: every strike within {@code detectorRange} makes it emit a one-second redstone pulse,
 * from 15 for a strike right beside it down to 1 at the edge of its range.
 */
public class LightningDetectorBlock extends Block {
    public static final MapCodec<LightningDetectorBlock> CODEC = simpleCodec(LightningDetectorBlock::new);
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    /** The box and the crystal on it. */
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0, 0.0, 1.0, 15.0, 9.0, 15.0),
            Block.box(6.0, 9.0, 6.0, 10.0, 16.0, 10.0));
    private static final int PULSE_TICKS = 20;

    public LightningDetectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWER, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Called for every lightning strike; pulses each detector in range. */
    public static void onStrike(ServerLevel level, BlockPos strike) {
        int range = StormcatcherConfig.DETECTOR_RANGE.get();
        List<BlockPos> detectors = level.getPoiManager()
                .getInRange(type -> type.is(ModPoiTypes.LIGHTNING_DETECTOR.getKey()), strike, range, PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos)
                .toList();
        for (BlockPos pos : detectors) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof LightningDetectorBlock detector)) {
                continue;
            }
            int power = Mth.clamp(15 - (int) (Math.sqrt(pos.distSqr(strike)) * 14.0 / range), 1, 15);
            if (power > state.getValue(POWER)) {
                level.setBlock(pos, state.setValue(POWER, power), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.6F, 0.6F + power * 0.08F);
            }
            level.scheduleTick(pos, detector, PULSE_TICKS);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWER) > 0) {
            level.setBlock(pos, state.setValue(POWER, 0), Block.UPDATE_ALL);
        }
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
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWER) > 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.65 + random.nextDouble() * 0.4,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, 0.05, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.lightning_detector.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
