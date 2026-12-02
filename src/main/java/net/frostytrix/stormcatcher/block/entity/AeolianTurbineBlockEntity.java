package net.frostytrix.stormcatcher.block.entity;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.AeolianTurbineBlock;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.util.OpenSky;
import net.frostytrix.stormcatcher.weather.Wind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Charge from the wind, slowly. Once a second the turbine adds its {@link #output} to its progress, and every
 * {@code turbineSecondsPerCharge} points of progress make one charge (it holds {@link #CAPACITY}). Output is the wind's
 * strength, times how high it stands (a tenth at y = 56, full at y = 128), halved for each other turbine within
 * {@link #WAKE_RADIUS} blocks stealing its wind, and nothing at all without open sky above.
 */
public class AeolianTurbineBlockEntity extends BlockEntity implements ChargeBuffer {
    public static final int CAPACITY = 8;
    public static final int SPIN_INTERVAL = 20;
    public static final int WAKE_RADIUS = 4;
    private static final float SPINNING_OUTPUT = 0.05F;
    private static final String TAG_CHARGE = "Charge";
    private static final String TAG_PROGRESS = "Progress";

    private int charge;
    private float progress;

    public AeolianTurbineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.AEOLIAN_TURBINE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AeolianTurbineBlockEntity turbine) {
        if (level instanceof ServerLevel serverLevel && Math.floorMod(level.getGameTime() + pos.asLong(), SPIN_INTERVAL) == 0) {
            turbine.spin(serverLevel, output(serverLevel, pos));
        }
    }

    /** One second of turning at {@code output}: progress, maybe a charge, and the blades' look. */
    public void spin(ServerLevel level, float output) {
        if (charge < CAPACITY && output > 0.0F) {
            progress += output;
            int perCharge = StormcatcherConfig.TURBINE_SECONDS_PER_CHARGE.get();
            if (progress >= perCharge) {
                progress -= perCharge;
                insertCharge(1);
            }
            setChanged();
        }
        BlockState state = getBlockState();
        boolean spinning = output >= SPINNING_OUTPUT;
        if (state.hasProperty(AeolianTurbineBlock.SPINNING) && state.getValue(AeolianTurbineBlock.SPINNING) != spinning) {
            level.setBlock(worldPosition, state.setValue(AeolianTurbineBlock.SPINNING, spinning), Block.UPDATE_ALL);
        }
    }

    /** Progress per second for a turbine at {@code pos}: wind x height x wake, or 0 under cover. */
    public static float output(ServerLevel level, BlockPos pos) {
        if (!OpenSky.above(level, pos.above())) {
            return 0.0F;
        }
        return Wind.current(level).strength() * heightFactor(pos.getY()) / (1 << Math.min(8, neighbours(level, pos)));
    }

    public static float heightFactor(int y) {
        return Mth.clamp((y - 48) / 80.0F, 0.1F, 1.0F);
    }

    /** Other turbines within {@link #WAKE_RADIUS} blocks. */
    public static int neighbours(Level level, BlockPos pos) {
        int count = 0;
        for (BlockPos other : BlockPos.betweenClosed(pos.offset(-WAKE_RADIUS, -WAKE_RADIUS, -WAKE_RADIUS),
                pos.offset(WAKE_RADIUS, WAKE_RADIUS, WAKE_RADIUS))) {
            if (!other.equals(pos) && level.getBlockState(other).getBlock() instanceof AeolianTurbineBlock) {
                count++;
            }
        }
        return count;
    }

    public float getProgress() {
        return progress;
    }

    @Override
    public int getCharge() {
        return charge;
    }

    @Override
    public int getCapacity() {
        return CAPACITY;
    }

    @Override
    public void setCharge(int value) {
        int clamped = Mth.clamp(value, 0, CAPACITY);
        if (clamped == charge) {
            return;
        }
        charge = clamped;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_CHARGE, charge);
        tag.putFloat(TAG_PROGRESS, progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge = Mth.clamp(tag.getInt(TAG_CHARGE), 0, CAPACITY);
        progress = Math.max(0.0F, tag.getFloat(TAG_PROGRESS));
    }
}
