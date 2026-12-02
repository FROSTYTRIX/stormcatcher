package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A copper fence that, while powered by redstone, zaps and throws back every monster that comes up against it, every
 * {@link #ZAP_INTERVAL} ticks: base defence that leaves the animals in your pens alone. Joins other shock fences and
 * nether brick fences.
 */
public class ShockFenceBlock extends FenceBlock {
    public static final MapCodec<ShockFenceBlock> CODEC = simpleCodec(ShockFenceBlock::new);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final int ZAP_INTERVAL = 10;
    public static final float DAMAGE = 2.0F;
    private static final double KNOCKBACK = 0.6;

    public ShockFenceBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(POWERED, false));
    }

    /**
     * {@link FenceBlock#codec()} is typed to {@code FenceBlock} itself, so a subclass can only return its own codec
     * through an unchecked cast. The codec is only used to identify the block type.
     */
    @Override
    @SuppressWarnings("unchecked")
    public MapCodec<FenceBlock> codec() {
        return (MapCodec<FenceBlock>) (MapCodec<? extends FenceBlock>) CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return super.getStateForPlacement(context).setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (state.getValue(POWERED)) {
            level.scheduleTick(pos, this, ZAP_INTERVAL);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        boolean powered = level.hasNeighborSignal(pos);
        if (!level.isClientSide && powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
            if (powered) {
                level.scheduleTick(pos, this, ZAP_INTERVAL);
            }
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED)) {
            zap(level, pos);
            level.scheduleTick(pos, this, ZAP_INTERVAL);
        }
    }

    /** Shocks and throws back every monster touching this fence post. Returns how many were hit. */
    public static int zap(ServerLevel level, BlockPos pos) {
        return zapMonsters(level, new AABB(pos).inflate(0.3, 0.0, 0.3).expandTowards(0.0, 0.5, 0.0), Vec3.atCenterOf(pos), pos);
    }

    /** Shocks every monster inside {@code reach} from {@code post}, as a shock fence does. Returns how many. */
    public static int zapMonsters(ServerLevel level, AABB reach, Vec3 post, BlockPos soundPos) {
        List<LivingEntity> monsters = level.getEntitiesOfClass(LivingEntity.class, reach, entity -> entity instanceof Enemy && entity.isAlive());
        for (LivingEntity monster : monsters) {
            StormArcs.drawArc(level, post, StormArcs.center(monster));
            monster.hurt(ModDamageTypes.staticShock(level), DAMAGE);
            monster.knockback(KNOCKBACK, post.x - monster.getX(), post.z - monster.getZ());
            if (monster.isAlive()) {
                StormArcs.charge(level, monster, null, StormArcs.STATIC_CHARGE_DURATION);
            }
        }
        if (!monsters.isEmpty()) {
            level.playSound(null, soundPos, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, 0.6F, 1.6F);
        }
        return monsters.size();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(POWERED) && random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.3,
                    pos.getY() + random.nextDouble(), pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.3, 0.0, 0.0, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.shock_fence.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
