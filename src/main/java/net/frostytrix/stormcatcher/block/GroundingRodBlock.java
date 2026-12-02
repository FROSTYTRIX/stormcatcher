package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Optional;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModPoiTypes;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Protects an area from the storm. Natural lightning within {@code groundingRadius} is drawn onto the rod as a
 * harmless bolt (no fire, no damage); a Storm Collector touching the rod banks the strike, and the grounded current
 * charges any fulgurite geode nearby. The rod also bleeds Static Charge out of nearby creatures every second.
 */
public class GroundingRodBlock extends Block {
    public static final MapCodec<GroundingRodBlock> CODEC = simpleCodec(GroundingRodBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(5.0, 0.0, 5.0, 11.0, 2.0, 11.0),
            Block.box(7.0, 2.0, 7.0, 9.0, 13.0, 9.0),
            Block.box(6.0, 13.0, 6.0, 10.0, 16.0, 10.0));
    private static final int DRAIN_INTERVAL = 20;

    public GroundingRodBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) {
            level.scheduleTick(pos, this, DRAIN_INTERVAL);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        drainStatic(level, pos);
        level.scheduleTick(pos, this, DRAIN_INTERVAL);
    }

    private static void drainStatic(ServerLevel level, BlockPos pos) {
        AABB area = new AABB(pos).inflate(StormcatcherConfig.STATIC_DRAIN_RADIUS.get());
        List<LivingEntity> charged = level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity.hasEffect(ModEffects.STATIC_CHARGE));
        Vec3 tip = tip(pos);
        for (LivingEntity entity : charged) {
            entity.removeEffect(ModEffects.STATIC_CHARGE);
            StormArcs.drawArc(level, StormArcs.center(entity), tip);
        }
        if (!charged.isEmpty()) {
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 0.6F);
        }
    }

    /**
     * Called for every natural bolt as it joins the level. If a Grounding Rod is in range, a harmless stand-in bolt hits
     * the rod instead, any collector touching the rod is charged, and this returns true so the real bolt is cancelled.
     */
    public static boolean intercept(ServerLevel level, LightningBolt bolt) {
        BlockPos strike = bolt.blockPosition();
        Optional<BlockPos> found = level.getPoiManager().findClosest(type -> type.is(ModPoiTypes.GROUNDING_ROD.getKey()), strike,
                StormcatcherConfig.GROUNDING_RADIUS.get(), PoiManager.Occupancy.ANY);
        if (found.isEmpty() || !level.isLoaded(found.get()) || !(level.getBlockState(found.get()).getBlock() instanceof GroundingRodBlock)) {
            return false;
        }

        BlockPos rod = found.get();
        LightningBolt standIn = EntityType.LIGHTNING_BOLT.create(level);
        if (standIn != null) {
            standIn.moveTo(Vec3.atBottomCenterOf(rod.above()));
            standIn.setVisualOnly(true);
            standIn.addTag(LightningEvents.COSMETIC_BOLT_TAG);
            level.addFreshEntity(standIn);
        }
        // The grounded current still runs into the earth below, where it feeds any fulgurite geode.
        BuddingFulguriteBlock.chargeGeodes(level, rod);
        for (Direction direction : Direction.values()) {
            if (level.getBlockEntity(rod.relative(direction)) instanceof StormCollectorBlockEntity collector) {
                collector.receiveStrike(level);
                return true;
            }
        }
        // No collector attached: the charge simply runs into the ground.
        StormArcs.burst(level, Vec3.atBottomCenterOf(rod), 20, 0.4);
        return true;
    }

    private static Vec3 tip(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos).add(0.0, 0.9, 0.0);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.isThundering() && random.nextInt(6) == 0) {
            Vec3 tip = tip(pos);
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, tip.x, tip.y, tip.z,
                    (random.nextDouble() - 0.5) * 0.1, random.nextDouble() * 0.1, (random.nextDouble() - 0.5) * 0.1);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.grounding_rod.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
