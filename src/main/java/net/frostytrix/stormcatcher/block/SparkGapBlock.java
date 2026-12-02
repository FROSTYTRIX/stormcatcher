package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.Comparator;
import java.util.List;
import net.frostytrix.stormcatcher.block.entity.ChargeBuffer;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Two copper electrodes with a gap between them: the Capacitor Bank's discharge pulse. On a rising redstone edge it pulls
 * charge from touching sources (or through Copper Cable) and dumps it all at once: one arc per charge into the nearest
 * monsters within {@link #RADIUS} blocks (up to {@link #MAX_TARGETS}), each for {@link #DAMAGE} damage and Static Charge.
 * With no monster in reach it only sparks and spends nothing.
 */
public class SparkGapBlock extends Block {
    public static final MapCodec<SparkGapBlock> CODEC = simpleCodec(SparkGapBlock::new);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final double RADIUS = 6.0;
    public static final int MAX_TARGETS = 8;
    public static final float DAMAGE = 6.0F;
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 10.0, 13.0);

    public SparkGapBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED)) {
            return;
        }
        level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        if (powered && level instanceof ServerLevel serverLevel) {
            discharge(serverLevel, pos);
        }
    }

    /** One discharge pulse. Returns how many monsters it struck (and so how much charge it spent). */
    public static int discharge(ServerLevel level, BlockPos pos) {
        Vec3 gap = Vec3.atCenterOf(pos).add(0.0, 0.1, 0.0);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(RADIUS),
                        entity -> entity instanceof Enemy && entity.isAlive() && entity.distanceToSqr(gap) <= RADIUS * RADIUS)
                .stream()
                .sorted(Comparator.comparingDouble(entity -> entity.distanceToSqr(gap)))
                .limit(MAX_TARGETS)
                .toList();
        int charge = targets.isEmpty() ? 0 : ChargeBuffer.drawFromNeighbours(level, pos, targets.size(), buffer -> true);
        for (int i = 0; i < charge; i++) {
            LivingEntity target = targets.get(i);
            StormArcs.drawArc(level, gap, StormArcs.center(target));
            target.hurt(ModDamageTypes.staticShock(level), DAMAGE);
            if (target.isAlive()) {
                StormArcs.charge(level, target, null, StormArcs.STATIC_CHARGE_DURATION);
            }
        }
        StormArcs.burst(level, gap, 10 + charge * 6, 0.3);
        level.playSound(null, pos, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, charge > 0 ? 1.2F : 0.4F, charge > 0 ? 0.8F : 1.8F);
        return charge;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.spark_gap.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
