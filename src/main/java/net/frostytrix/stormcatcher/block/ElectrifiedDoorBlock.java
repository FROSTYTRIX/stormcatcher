package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A copper door wired with charged copper. It opens by hand like any copper door, but redstone doesn't open it: it
 * electrifies it ({@link #POWERED}), and then every {@link ShockFenceBlock#ZAP_INTERVAL} ticks it shocks the monsters
 * pressing against it, like a Shock Fence, open or shut. Players, villagers and animals pass unharmed.
 */
public class ElectrifiedDoorBlock extends DoorBlock {
    public static final MapCodec<ElectrifiedDoorBlock> CODEC = simpleCodec(ElectrifiedDoorBlock::new);
    private static final double REACH = 0.3;

    public ElectrifiedDoorBlock(Properties properties) {
        super(BlockSetType.COPPER, properties);
    }

    @Override
    public MapCodec<? extends DoorBlock> codec() {
        return CODEC;
    }

    /** Placed beside a signal, it starts electrified, but shut. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(OPEN, false);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (state.getValue(POWERED) && state.getValue(HALF) == DoubleBlockHalf.LOWER) {
            level.scheduleTick(pos, this, ShockFenceBlock.ZAP_INTERVAL);
        }
    }

    /** Redstone electrifies instead of opening. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        boolean lower = state.getValue(HALF) == DoubleBlockHalf.LOWER;
        boolean powered = level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.relative(lower ? Direction.UP : Direction.DOWN));
        if (!defaultBlockState().is(block) && powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
            if (powered && lower) {
                level.scheduleTick(pos, this, ShockFenceBlock.ZAP_INTERVAL);
            }
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED) && state.getValue(HALF) == DoubleBlockHalf.LOWER) {
            zap(level, pos);
            level.scheduleTick(pos, this, ShockFenceBlock.ZAP_INTERVAL);
        }
    }

    /** Shocks the monsters touching the door whose lower half is at {@code lower}. Returns how many. */
    public static int zap(ServerLevel level, BlockPos lower) {
        AABB reach = new AABB(lower).expandTowards(0.0, 1.0, 0.0).inflate(REACH, 0.0, REACH);
        return ShockFenceBlock.zapMonsters(level, reach, Vec3.atCenterOf(lower.above()), lower);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED) && random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(),
                    pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.electrified_copper_door.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
