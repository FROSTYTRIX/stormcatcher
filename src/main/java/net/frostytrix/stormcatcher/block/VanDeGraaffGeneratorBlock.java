package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.frostytrix.stormcatcher.block.entity.VanDeGraaffBlockEntity;
import net.frostytrix.stormcatcher.item.ChargeStorageItem;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A hand-cranked static generator: use it (empty-handed, or with anything that doesn't store charge) to turn the belt.
 * Use a charge-storing item to take the charge off the dome; touching lamps, coils and banks draw from it too. See
 * {@link VanDeGraaffBlockEntity} for the cost of cranking.
 */
public class VanDeGraaffGeneratorBlock extends BaseEntityBlock {
    public static final MapCodec<VanDeGraaffGeneratorBlock> CODEC = simpleCodec(VanDeGraaffGeneratorBlock::new);
    public static final BooleanProperty CHARGED = BooleanProperty.create("charged");

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(3.0, 0.0, 3.0, 13.0, 2.0, 13.0),
            Block.box(6.0, 2.0, 6.0, 10.0, 6.0, 10.0),
            Block.box(3.0, 6.0, 3.0, 13.0, 16.0, 13.0),
            Block.box(13.0, 0.0, 7.0, 16.0, 5.0, 9.0));

    public VanDeGraaffGeneratorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CHARGED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHARGED);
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
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        if (!(stack.getItem() instanceof ChargeStorageItem) || !(level.getBlockEntity(pos) instanceof VanDeGraaffBlockEntity generator)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int transfer = Math.min(StormCharge.space(stack), generator.getCharge());
        if (transfer <= 0) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel serverLevel) {
            generator.extractCharge(transfer);
            StormCharge.insert(stack, transfer);
            serverLevel.playSound(null, pos, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, 0.8F, 1.3F);
            StormArcs.drawArc(serverLevel, generator.dome(), player.getEyePosition().subtract(0.0, 0.4, 0.0));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Turns the crank. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof VanDeGraaffBlockEntity generator) {
            VanDeGraaffBlockEntity.CrankResult result = generator.crank(serverLevel, player, level.getGameTime());
            switch (result) {
                case FULL -> player.displayClientMessage(Component.translatable("block.stormcatcher.van_de_graaff_generator.full")
                        .withStyle(ChatFormatting.GRAY), true);
                case EXHAUSTED -> player.displayClientMessage(Component.translatable("block.stormcatcher.van_de_graaff_generator.exhausted")
                        .withStyle(ChatFormatting.RED), true);
                case TURNED, CHARGED -> player.displayClientMessage(Component.translatable("block.stormcatcher.van_de_graaff_generator.status",
                        generator.getCharge(), generator.getCapacity(), generator.progressPercent()).withStyle(ChatFormatting.AQUA), true);
                case TOO_SOON -> {
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof VanDeGraaffBlockEntity generator
                ? generator.getCharge() * 15 / VanDeGraaffBlockEntity.CAPACITY : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VanDeGraaffBlockEntity(pos, state);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(CHARGED) && random.nextInt(2) == 0) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5 + Math.cos(angle) * 0.4, pos.getY() + 0.65 + random.nextDouble() * 0.35,
                    pos.getZ() + 0.5 + Math.sin(angle) * 0.4, Math.cos(angle) * 0.05, 0.0, Math.sin(angle) * 0.05);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.stormcatcher.van_de_graaff_generator.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
