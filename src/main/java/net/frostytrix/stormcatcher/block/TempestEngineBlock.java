package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
import net.frostytrix.stormcatcher.block.entity.TempestEngineBlockEntity;
import net.frostytrix.stormcatcher.progression.StormAdvancements;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Late-game weather control, built around a Tempest Core. Use it to pick a {@link Mode} (sneak-use goes back), feed it
 * charge through touching sources or Copper Cable, then give it a redstone pulse: it spends the mode's cost to clear the
 * sky, bring rain or call a storm of the chosen tier. It needs open sky above, only works in the overworld, and after it
 * fires every Tempest Engine on the server rests for {@code tempestEngineCooldown} ticks (a day by default).
 */
public class TempestEngineBlock extends BaseEntityBlock {
    public static final MapCodec<TempestEngineBlock> CODEC = simpleCodec(TempestEngineBlock::new);
    public static final EnumProperty<Mode> MODE = EnumProperty.create("mode", Mode.class);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** The pedestal and its four pylons; the core floats above. */
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0),
            Block.box(1.0, 2.0, 1.0, 15.0, 7.0, 15.0),
            Block.box(0.0, 7.0, 0.0, 16.0, 11.0, 16.0),
            Block.box(0.0, 11.0, 0.0, 4.0, 16.0, 4.0),
            Block.box(12.0, 11.0, 0.0, 16.0, 16.0, 4.0),
            Block.box(0.0, 11.0, 12.0, 4.0, 16.0, 16.0),
            Block.box(12.0, 11.0, 12.0, 16.0, 16.0, 16.0));
    private static final double MESSAGE_RANGE = 32.0;

    /** What the engine does to the sky, and what it costs. */
    public enum Mode implements StringRepresentable {
        CLEAR(16, StormTier.NONE),
        RAIN(8, StormTier.NONE),
        THUNDERSTORM(32, StormTier.THUNDERSTORM),
        SUPERCELL(64, StormTier.SUPERCELL),
        TEMPEST(128, StormTier.TEMPEST);

        private final int cost;
        private final StormTier tier;

        Mode(int cost, StormTier tier) {
            this.cost = cost;
            this.tier = tier;
        }

        public int cost() {
            return cost;
        }

        public StormTier tier() {
            return tier;
        }

        public Mode next(boolean backwards) {
            Mode[] modes = values();
            return modes[Math.floorMod(ordinal() + (backwards ? -1 : 1), modes.length)];
        }

        public Component displayName() {
            return Component.translatable("block.stormcatcher.tempest_engine.mode." + getSerializedName());
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public TempestEngineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MODE, Mode.CLEAR).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MODE, POWERED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return MachineShapes.STURDY_SIDES;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TempestEngineBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.TEMPEST_ENGINE.get(), TempestEngineBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide) {
            Mode mode = state.getValue(MODE).next(player.isSecondaryUseActive());
            level.setBlock(pos, state.setValue(MODE, mode), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.6F, 0.8F);
            int charge = level.getBlockEntity(pos) instanceof TempestEngineBlockEntity engine ? engine.getCharge() : 0;
            player.displayClientMessage(Component.translatable("block.stormcatcher.tempest_engine.selected", mode.displayName(), mode.cost(),
                    charge).withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** A rising redstone edge fires the engine. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED)) {
            return;
        }
        level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        if (powered && level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof TempestEngineBlockEntity engine) {
            Mode mode = state.getValue(MODE);
            TempestEngineBlockEntity.Result result = engine.fire(serverLevel, mode);
            Component message = Component.translatable("block.stormcatcher.tempest_engine.result."
                    + result.name().toLowerCase(Locale.ROOT), mode.displayName(), mode.cost())
                    .withStyle(result == TempestEngineBlockEntity.Result.FIRED ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GRAY);
            for (ServerPlayer player : serverLevel.players()) {
                if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= MESSAGE_RANGE * MESSAGE_RANGE) {
                    player.displayClientMessage(message, true);
                    if (result == TempestEngineBlockEntity.Result.FIRED && mode == Mode.TEMPEST) {
                        StormAdvancements.award(player, StormAdvancements.WEATHER_MAKER);
                    }
                }
            }
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TempestEngineBlockEntity engine
                ? Mth.ceil(engine.getCharge() * 15.0F / engine.getCapacity()) : 0;
    }

    /** Wisps of cloud rise around the core, never in front of its middle. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(6) == 0) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.5 + Mth.cos(angle) * 0.45, pos.getY() + 0.8, pos.getZ() + 0.5 + Mth.sin(angle) * 0.45,
                    0.0, 0.02, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.tempest_engine.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
