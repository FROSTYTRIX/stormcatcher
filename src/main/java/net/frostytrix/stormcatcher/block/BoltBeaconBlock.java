package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.frostytrix.stormcatcher.block.entity.BoltBeaconBlockEntity;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.item.TuningForkItem;
import net.frostytrix.stormcatcher.progression.StormAdvancements;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.weather.DryStorms;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The Bolt Network: a pair of linked beacons you ride a lightning bolt between. Ring a Tuning Fork on one beacon, then on
 * another in the same dimension, to link them. Standing on or beside a beacon, use it to travel to its partner: the trip
 * costs one charge per {@link #BLOCKS_PER_CHARGE} blocks (at least one), drawn from the beacon, but rides free on a
 * thundering sky when the beacon stands in the open. Each rider waits {@link #COOLDOWN} ticks between trips.
 */
public class BoltBeaconBlock extends BaseEntityBlock {
    public static final MapCodec<BoltBeaconBlock> CODEC = simpleCodec(BoltBeaconBlock::new);
    public static final int BLOCKS_PER_CHARGE = 64;
    public static final int COOLDOWN = 40;
    public static final double REACH = 2.5;
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 8.0, 16.0);
    private static final Map<Player, Long> LAST_TRIP = new WeakHashMap<>();

    /** How a trip went. */
    public enum Travel {
        SENT, NO_LINK, BROKEN_LINK, TOO_FAR, COOLING_DOWN, NO_CHARGE
    }

    public BoltBeaconBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BoltBeaconBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.BOLT_BEACON.get(), BoltBeaconBlockEntity::serverTick);
    }

    /** A Tuning Fork links beacons. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        if (!(stack.getItem() instanceof TuningForkItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel serverLevel) {
            String result = tune(serverLevel, pos, stack);
            player.displayClientMessage(Component.translatable("block.stormcatcher.bolt_beacon." + result).withStyle(ChatFormatting.AQUA), true);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.5F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Rings {@code fork} on the beacon at {@code pos}: remembers it, or links it to the remembered one. Returns the message
     * key: {@code tuned}, {@code linked}, {@code same} or {@code elsewhere}.
     */
    public static String tune(ServerLevel level, BlockPos pos, ItemStack fork) {
        GlobalPos here = GlobalPos.of(level.dimension(), pos.immutable());
        GlobalPos first = fork.get(ModDataComponents.BEACON_LINK.get());
        if (first == null || !(level.getBlockEntity(first.pos()) instanceof BoltBeaconBlockEntity firstBeacon)
                || !first.dimension().equals(level.dimension())) {
            if (first != null && !first.dimension().equals(level.dimension())) {
                fork.remove(ModDataComponents.BEACON_LINK.get());
                return "elsewhere";
            }
            fork.set(ModDataComponents.BEACON_LINK.get(), here);
            return "tuned";
        }
        if (first.pos().equals(pos)) {
            return "same";
        }
        if (level.getBlockEntity(pos) instanceof BoltBeaconBlockEntity secondBeacon) {
            firstBeacon.setLink(here);
            secondBeacon.setLink(first);
        }
        fork.remove(ModDataComponents.BEACON_LINK.get());
        return "linked";
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level instanceof ServerLevel serverLevel) {
            Travel result = travel(serverLevel, pos, player);
            if (result != Travel.SENT) {
                player.displayClientMessage(Component.translatable("block.stormcatcher.bolt_beacon.travel." + result.name().toLowerCase(Locale.ROOT),
                        cost(serverLevel, pos)).withStyle(ChatFormatting.GRAY), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Charge a trip from the beacon at {@code origin} costs right now (0 on a thundering open sky), or -1 with no partner. */
    public static int cost(ServerLevel level, BlockPos origin) {
        if (!(level.getBlockEntity(origin) instanceof BoltBeaconBlockEntity beacon) || beacon.getLink().isEmpty()) {
            return -1;
        }
        if (level.isThundering() && DryStorms.reaches(level, origin.above())) {
            return 0;
        }
        double distance = Math.sqrt(beacon.getLink().get().pos().distSqr(origin));
        return Math.max(1, Mth.ceil(distance / BLOCKS_PER_CHARGE));
    }

    /** Sends {@code player} from the beacon at {@code origin} to its partner. */
    public static Travel travel(ServerLevel level, BlockPos origin, Player player) {
        if (!(level.getBlockEntity(origin) instanceof BoltBeaconBlockEntity beacon) || beacon.getLink().isEmpty()) {
            return Travel.NO_LINK;
        }
        GlobalPos link = beacon.getLink().get();
        if (!link.dimension().equals(level.dimension()) || !(level.getBlockState(link.pos()).getBlock() instanceof BoltBeaconBlock)) {
            return Travel.BROKEN_LINK;
        }
        if (player.position().distanceToSqr(Vec3.atBottomCenterOf(origin)) > REACH * REACH) {
            return Travel.TOO_FAR;
        }
        long now = level.getGameTime();
        if (now - LAST_TRIP.getOrDefault(player, Long.MIN_VALUE / 2) < COOLDOWN) {
            return Travel.COOLING_DOWN;
        }
        int cost = cost(level, origin);
        if (beacon.getCharge() < cost) {
            return Travel.NO_CHARGE;
        }
        beacon.extractCharge(cost);
        LAST_TRIP.put(player, now);
        flash(level, origin);
        Vec3 arrival = Vec3.atBottomCenterOf(link.pos()).add(0.0, 0.5, 0.0);
        player.teleportTo(arrival.x, arrival.y, arrival.z);
        player.resetFallDistance();
        flash(level, link.pos());
        StormAdvancements.award(player, StormAdvancements.LIGHTNING_EXPRESS);
        return Travel.SENT;
    }

    /** A harmless bolt and a thunderclap on a beacon. */
    private static void flash(ServerLevel level, BlockPos pos) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(Vec3.atBottomCenterOf(pos.above()));
            bolt.setVisualOnly(true);
            bolt.addTag(LightningEvents.COSMETIC_BOLT_TAG);
            level.addFreshEntity(bolt);
        }
        StormArcs.burst(level, Vec3.atCenterOf(pos).add(0.0, 0.5, 0.0), 30, 0.5);
        level.playSound(null, pos, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, 1.0F, 0.7F);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + random.nextDouble(), pos.getY() + 0.55, pos.getZ() + random.nextDouble(),
                    0.0, 0.05, 0.0);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BoltBeaconBlockEntity beacon
                ? Mth.ceil(beacon.getCharge() * 15.0F / beacon.getCapacity()) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.bolt_beacon.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
