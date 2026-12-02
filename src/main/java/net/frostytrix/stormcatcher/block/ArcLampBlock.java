package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.entity.ChargeBuffer;
import net.frostytrix.stormcatcher.item.ChargeStorageItem;
import net.frostytrix.stormcatcher.registry.ModPoiTypes;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;

/**
 * A lamp that burns storm charge: light level 15 while it has any, and no monster spawns naturally within
 * {@code arcLampRadius} of a lit lamp. It holds up to {@link #MAX_CHARGE} charge and burns one every
 * {@code arcLampBurnTicks}; it tops itself up from any {@link ChargeBuffer} it touches (Storm Collector, Capacitor Bank,
 * Van de Graaff Generator), or from a Leyden Jar (or hammer) used on it.
 */
public class ArcLampBlock extends Block {
    public static final MapCodec<ArcLampBlock> CODEC = simpleCodec(ArcLampBlock::new);
    public static final int MAX_CHARGE = 8;
    public static final IntegerProperty CHARGE = IntegerProperty.create("charge", 0, MAX_CHARGE);

    public ArcLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CHARGE, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHARGE);
    }

    public static boolean isLit(BlockState state) {
        return state.getValue(CHARGE) > 0;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) {
            level.scheduleTick(pos, this, StormcatcherConfig.ARC_LAMP_BURN_TICKS.get());
        }
    }

    /** Burns one charge, then refuels from touching charge buffers. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int charge = Math.max(0, state.getValue(CHARGE) - 1);
        charge += ChargeBuffer.drawFromNeighbours(level, pos, MAX_CHARGE - charge, buffer -> true);
        if (charge != state.getValue(CHARGE)) {
            level.setBlock(pos, state.setValue(CHARGE, charge), Block.UPDATE_ALL);
        }
        level.scheduleTick(pos, this, StormcatcherConfig.ARC_LAMP_BURN_TICKS.get());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        if (!(stack.getItem() instanceof ChargeStorageItem) || StormCharge.get(stack) <= 0 || state.getValue(CHARGE) >= MAX_CHARGE) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel serverLevel) {
            int moved = StormCharge.extract(stack, MAX_CHARGE - state.getValue(CHARGE));
            serverLevel.setBlock(pos, state.setValue(CHARGE, state.getValue(CHARGE) + moved), Block.UPDATE_ALL);
            serverLevel.playSound(null, pos, ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.BLOCKS, 0.6F, 1.6F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return Mth.ceil(state.getValue(CHARGE) * 15.0F / MAX_CHARGE);
    }

    /** True when a lit Arc Lamp is close enough to {@code pos} to keep monsters away. */
    public static boolean suppressesSpawnsAt(ServerLevel level, BlockPos pos) {
        return level.getPoiManager()
                .getInRange(type -> type.is(ModPoiTypes.ARC_LAMP.getKey()), pos, StormcatcherConfig.ARC_LAMP_RADIUS.get(), PoiManager.Occupancy.ANY)
                .anyMatch(record -> {
                    BlockState lamp = level.getBlockState(record.getPos());
                    return lamp.getBlock() instanceof ArcLampBlock && isLit(lamp);
                });
    }

    /** Natural monster spawns fail near a lit lamp. Spawners, eggs and other deliberate spawns are untouched. */
    public static void onSpawnPositionCheck(MobSpawnEvent.PositionCheck event) {
        if (event.getSpawnType() == MobSpawnType.NATURAL && event.getEntity() instanceof Enemy
                && suppressesSpawnsAt(event.getLevel().getLevel(), event.getEntity().blockPosition())) {
            event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (isLit(state) && random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                    pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.arc_lamp.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
