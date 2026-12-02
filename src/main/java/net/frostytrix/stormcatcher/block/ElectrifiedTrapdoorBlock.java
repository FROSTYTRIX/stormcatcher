package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The trapdoor partner of the {@link ElectrifiedDoorBlock}: it opens by hand, and redstone electrifies it instead of
 * opening it. Electrified, it shocks every monster standing on or against it each {@link ShockFenceBlock#ZAP_INTERVAL}
 * ticks, which makes a fine floor for a mob trap or a hatch nothing hostile climbs through.
 */
public class ElectrifiedTrapdoorBlock extends TrapDoorBlock {
    public static final MapCodec<ElectrifiedTrapdoorBlock> CODEC = simpleCodec(ElectrifiedTrapdoorBlock::new);
    private static final double REACH = 0.3;

    public ElectrifiedTrapdoorBlock(Properties properties) {
        super(BlockSetType.COPPER, properties);
    }

    @Override
    public MapCodec<? extends TrapDoorBlock> codec() {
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
        if (state.getValue(POWERED)) {
            level.scheduleTick(pos, this, ShockFenceBlock.ZAP_INTERVAL);
        }
    }

    /** Redstone electrifies instead of opening. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
            if (state.getValue(WATERLOGGED)) {
                level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            }
            if (powered) {
                level.scheduleTick(pos, this, ShockFenceBlock.ZAP_INTERVAL);
            }
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED)) {
            zap(level, pos);
            level.scheduleTick(pos, this, ShockFenceBlock.ZAP_INTERVAL);
        }
    }

    /** Shocks the monsters on or against the trapdoor at {@code pos}. Returns how many. */
    public static int zap(ServerLevel level, BlockPos pos) {
        AABB reach = new AABB(pos).inflate(REACH, 0.0, REACH).expandTowards(0.0, 0.5, 0.0);
        return ShockFenceBlock.zapMonsters(level, reach, Vec3.atCenterOf(pos), pos);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED) && random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + random.nextDouble(), pos.getY() + 0.25 + random.nextDouble() * 0.5,
                    pos.getZ() + random.nextDouble(), 0.0, 0.0, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.electrified_copper_trapdoor.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
