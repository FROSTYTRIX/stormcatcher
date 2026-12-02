package net.frostytrix.stormcatcher.block;

import com.mojang.serialization.MapCodec;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * A decorative glass globe full of violet filaments. They wander on their own, and reach for the nearest player within
 * {@link #REACH} blocks; touching the globe (use) makes it crackle and arc to your hand. It needs no charge.
 */
public class PlasmaGlobeBlock extends Block {
    public static final MapCodec<PlasmaGlobeBlock> CODEC = simpleCodec(PlasmaGlobeBlock::new);
    public static final double REACH = 4.0;
    private static final DustParticleOptions FILAMENT = new DustParticleOptions(new Vector3f(0.78F, 0.45F, 1.0F), 0.6F);
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(4.0, 0.0, 4.0, 12.0, 3.0, 12.0),
            Block.box(4.5, 3.0, 4.5, 11.5, 10.0, 11.5));

    public PlasmaGlobeBlock(Properties properties) {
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

    public static Vec3 core(BlockPos pos) {
        return Vec3.atLowerCornerOf(pos).add(0.5, 0.42, 0.5);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level instanceof ServerLevel serverLevel) {
            StormArcs.drawArc(serverLevel, core(pos), player.getEyePosition().subtract(0.0, 0.5, 0.0));
            serverLevel.playSound(null, pos, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, 0.4F, 1.8F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Filaments: from the core to a random point on the glass, or toward the nearest player's hand. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Vec3 core = core(pos);
        Vec3 target;
        Player player = level.getNearestPlayer(core.x, core.y, core.z, REACH, false);
        if (player != null && random.nextBoolean()) {
            target = player.getEyePosition().subtract(0.0, 0.6, 0.0);
            Vec3 toward = target.subtract(core);
            target = core.add(toward.normalize().scale(Math.min(0.3, toward.length())));
        } else {
            double yaw = random.nextDouble() * Math.PI * 2.0;
            double pitch = (random.nextDouble() - 0.3) * Math.PI * 0.5;
            target = core.add(Math.cos(yaw) * Math.cos(pitch) * 0.3, Math.sin(pitch) * 0.3, Math.sin(yaw) * Math.cos(pitch) * 0.3);
        }
        for (int i = 0; i <= 4; i++) {
            double t = i / 4.0;
            level.addParticle(FILAMENT, core.x + (target.x - core.x) * t + (random.nextDouble() - 0.5) * 0.04,
                    core.y + (target.y - core.y) * t + (random.nextDouble() - 0.5) * 0.04,
                    core.z + (target.z - core.z) * t + (random.nextDouble() - 0.5) * 0.04, 0.0, 0.0, 0.0);
        }
    }
}
