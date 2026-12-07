package net.frostytrix.stormcatcher.block.entity;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.frostytrix.stormcatcher.block.CopperCableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Storm Grid: charge drawn through Copper Cable. A machine touching a cable sees every charge source along the
 * connected run (up to {@link #MAX_CABLES} cables), nearest first. Oxidation is resistance: each unit of charge has a
 * {@link #lossChance} of fizzling out on the way, from 0 on fresh or waxed copper up to {@link #MAX_LOSS} when every
 * cable is fully oxidized.
 */
public final class ChargeNetwork {
    public static final int MAX_CABLES = 128;
    public static final float MAX_LOSS = 0.75F;

    private ChargeNetwork() {
    }

    /** A cable run and the charge buffers touching it, in the order they were reached. */
    public record Run(List<BlockPos> cables, List<ChargeBuffer> buffers, int oxidation) {
        public float lossChance() {
            return cables.isEmpty() ? 0.0F : MAX_LOSS * oxidation / (float) (CopperCableBlock.MAX_OXIDATION * cables.size());
        }
    }

    /** Walks the cables touching {@code machine}, collecting the charge buffers along them (never the machine itself). */
    public static Run trace(Level level, BlockPos machine) {
        List<BlockPos> cables = new ArrayList<>();
        Map<BlockPos, ChargeBuffer> buffers = new LinkedHashMap<>();
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        seen.add(machine);
        for (Direction direction : Direction.values()) {
            BlockPos next = machine.relative(direction);
            if (isCable(level.getBlockState(next)) && seen.add(next)) {
                queue.add(next);
            }
        }
        int oxidation = 0;
        while (!queue.isEmpty() && cables.size() < MAX_CABLES) {
            BlockPos cable = queue.poll();
            BlockState state = level.getBlockState(cable);
            cables.add(cable);
            oxidation += state.getValue(CopperCableBlock.WAXED) ? 0 : state.getValue(CopperCableBlock.OXIDATION);
            for (Direction direction : Direction.values()) {
                BlockPos next = cable.relative(direction);
                if (next.equals(machine) || !level.isLoaded(next)) {
                    continue;
                }
                if (isCable(level.getBlockState(next))) {
                    if (seen.add(next)) {
                        queue.add(next);
                    }
                } else if (!buffers.containsKey(next) && level.getBlockEntity(next) instanceof ChargeBuffer buffer) {
                    buffers.put(next.immutable(), buffer);
                }
            }
        }
        return new Run(cables, new ArrayList<>(buffers.values()), oxidation);
    }

    /**
     * The share of each charge lost along the line {@code cable} belongs to: {@link Run#lossChance} as a machine on it would
     * see it. Reads only block states, so it works on the client too (Jade).
     */
    public static float lineLoss(Level level, BlockPos cable) {
        Run others = trace(level, cable);
        BlockState state = level.getBlockState(cable);
        int own = isCable(state) && !state.getValue(CopperCableBlock.WAXED) ? state.getValue(CopperCableBlock.OXIDATION) : 0;
        return MAX_LOSS * (others.oxidation() + own) / (float) (CopperCableBlock.MAX_OXIDATION * (others.cables().size() + 1));
    }

    /**
     * Draws up to {@code amount} charge through the cables touching {@code machine}. Returns the charge that arrived,
     * after oxidation losses.
     */
    public static int draw(Level level, BlockPos machine, int amount, Predicate<ChargeBuffer> accept) {
        if (amount <= 0) {
            return 0;
        }
        Run run = trace(level, machine);
        if (run.cables().isEmpty()) {
            return 0;
        }
        int taken = 0;
        for (ChargeBuffer buffer : run.buffers()) {
            if (taken >= amount) {
                break;
            }
            if (buffer.canSupply() && accept.test(buffer)) {
                taken += buffer.extractCharge(amount - taken);
            }
        }
        if (taken <= 0) {
            return 0;
        }
        RandomSource random = level.getRandom();
        float loss = run.lossChance();
        int arrived = 0;
        for (int i = 0; i < taken; i++) {
            if (random.nextFloat() >= loss) {
                arrived++;
            }
        }
        if (level instanceof ServerLevel serverLevel) {
            BlockPos spark = run.cables().get(random.nextInt(run.cables().size()));
            serverLevel.sendParticles(arrived < taken ? ParticleTypes.SMOKE : ParticleTypes.ELECTRIC_SPARK,
                    spark.getX() + 0.5, spark.getY() + 0.5, spark.getZ() + 0.5, 3, 0.1, 0.1, 0.1, 0.02);
        }
        return arrived;
    }

    private static boolean isCable(BlockState state) {
        return state.getBlock() instanceof CopperCableBlock;
    }
}
