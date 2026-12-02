package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import net.frostytrix.stormcatcher.item.ChargeStorageItem;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A water cauldron that natural lightning struck within {@link #ELECTRIFY_RADIUS} blocks. Every level of its charged
 * water can be spent on one dip:
 * <ul>
 *     <li>a Leyden Jar or Stormcaller Hammer gains {@link #CHARGE_PER_LEVEL} charge;</li>
 *     <li>a copper ingot comes out a Charged Copper Ingot.</li>
 * </ul>
 * Anything that climbs in gets Static Charged. Left alone, the charge leaks away (random ticks) and it is plain water
 * again. A bucket takes the water back out of a full cauldron.
 */
public class ElectrifiedCauldronBlock extends AbstractCauldronBlock {
    public static final MapCodec<ElectrifiedCauldronBlock> CODEC = simpleCodec(ElectrifiedCauldronBlock::new);
    public static final IntegerProperty LEVEL = LayeredCauldronBlock.LEVEL;
    public static final CauldronInteraction.InteractionMap INTERACTIONS = createInteractions();
    public static final int ELECTRIFY_RADIUS = 2;
    public static final int CHARGE_PER_LEVEL = 2;
    private static final int LEAK_CHANCE = 6;
    private static final int SHOCK_INTERVAL = 20;

    public ElectrifiedCauldronBlock(Properties properties) {
        super(properties, INTERACTIONS);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, LayeredCauldronBlock.MAX_FILL_LEVEL));
    }

    /** Only the bucket lives in the map; dips are handled in {@link #useItemOn}, since they depend on the item's class. */
    private static CauldronInteraction.InteractionMap createInteractions() {
        CauldronInteraction.InteractionMap map = CauldronInteraction.newInteractionMap("stormcatcher_electrified");
        map.map().put(Items.BUCKET, (state, level, pos, player, hand, stack) -> CauldronInteraction.fillBucket(state, level, pos, player, hand,
                stack, new ItemStack(Items.WATER_BUCKET), filled -> filled.getValue(LEVEL) == LayeredCauldronBlock.MAX_FILL_LEVEL,
                SoundEvents.BUCKET_FILL));
        return map;
    }

    @Override
    protected MapCodec<? extends AbstractCauldronBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    public boolean isFull(BlockState state) {
        return state.getValue(LEVEL) == LayeredCauldronBlock.MAX_FILL_LEVEL;
    }

    @Override
    protected double getContentHeight(BlockState state) {
        return (6.0 + state.getValue(LEVEL) * 3.0) / 16.0;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(LEVEL);
    }

    /** Electrifies every water cauldron around a natural strike, keeping its water level. Returns how many changed. */
    public static int electrifyAround(ServerLevel level, BlockPos strikePos) {
        int changed = 0;
        for (BlockPos pos : BlockPos.betweenClosed(strikePos.offset(-ELECTRIFY_RADIUS, -ELECTRIFY_RADIUS, -ELECTRIFY_RADIUS),
                strikePos.offset(ELECTRIFY_RADIUS, ELECTRIFY_RADIUS, ELECTRIFY_RADIUS))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Blocks.WATER_CAULDRON)) {
                level.setBlockAndUpdate(pos, ModBlocks.ELECTRIFIED_CAULDRON.get().defaultBlockState()
                        .setValue(LEVEL, state.getValue(LayeredCauldronBlock.LEVEL)));
                StormArcs.burst(level, pos.getCenter().add(0.0, 0.4, 0.0), 16, 0.3);
                changed++;
            }
        }
        if (changed > 0) {
            level.playSound(null, strikePos, ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        return changed;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        if (stack.getItem() instanceof ChargeStorageItem) {
            if (StormCharge.space(stack) <= 0) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide) {
                StormCharge.insert(stack, CHARGE_PER_LEVEL);
                spendLevel(state, level, pos, player, stack);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(Items.COPPER_INGOT)) {
            if (!level.isClientSide) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(ModItems.CHARGED_COPPER_INGOT.get())));
                spendLevel(state, level, pos, player, stack);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    /** One level of charged water is used up; the last one leaves an empty cauldron. */
    private static void spendLevel(BlockState state, Level level, BlockPos pos, Player player, ItemStack stack) {
        player.awardStat(Stats.USE_CAULDRON);
        player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        int remaining = state.getValue(LEVEL) - 1;
        BlockState next = remaining <= 0 ? Blocks.CAULDRON.defaultBlockState() : state.setValue(LEVEL, remaining);
        level.setBlockAndUpdate(pos, next);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(next));
        level.playSound(null, pos, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, 0.7F, 1.5F);
        if (level instanceof ServerLevel serverLevel) {
            StormArcs.burst(serverLevel, pos.getCenter().add(0.0, 0.4, 0.0), 12, 0.25);
        }
    }

    /** Climbing in douses fire, like water, and stacks Static Charge once a second on the ungrounded. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !isEntityInsideContent(state, pos, entity)) {
            return;
        }
        if (entity.isOnFire()) {
            entity.clearFire();
        }
        if (entity instanceof LivingEntity living && living.tickCount % SHOCK_INTERVAL == 0 && !ConductiveStrikes.isGrounded(living)) {
            StormArcs.charge(serverLevel, living, null, StormArcs.STATIC_CHARGE_DURATION);
            serverLevel.playSound(null, pos, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, 0.4F, 1.8F);
        }
    }

    /** The charge leaks away: back to an ordinary water cauldron of the same level. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(LEAK_CHANCE) == 0) {
            level.setBlockAndUpdate(pos, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, state.getValue(LEVEL)));
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(2) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + getContentHeight(state) + 0.05,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, 0.04, 0.0);
        }
    }

    /** Pick-block gives a plain cauldron, as for the vanilla filled cauldrons. */
    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return new ItemStack(Items.CAULDRON);
    }
}
