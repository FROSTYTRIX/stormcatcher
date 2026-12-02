package net.frostytrix.stormcatcher.block.entity;

import net.frostytrix.stormcatcher.block.RainCondenserBlock;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * The water a Rain Condenser has gathered, up to {@link #CAPACITY} millibuckets. Once a second it adds
 * {@link #RAIN_RATE} while rain falls on it, or {@link #DEW_RATE} on a clear night under open sky (so it works in a
 * desert too). Nothing condenses in the Nether's heat. Pipes may drain it on any side; nothing can fill it.
 */
public class RainCondenserBlockEntity extends BlockEntity {
    public static final int CAPACITY = 4000;
    public static final int RAIN_RATE = 50;
    public static final int DEW_RATE = 5;
    public static final int COLLECT_INTERVAL = 20;
    private static final String TAG_WATER = "Water";

    private int water;

    private final IFluidHandler fluidHandler = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return water > 0 ? new FluidStack(Fluids.WATER, water) : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.is(Fluids.WATER);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return resource.is(Fluids.WATER) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            int drained = Math.min(maxDrain, water);
            if (drained <= 0) {
                return FluidStack.EMPTY;
            }
            if (action.execute()) {
                setWater(water - drained);
            }
            return new FluidStack(Fluids.WATER, drained);
        }
    };

    public RainCondenserBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RAIN_CONDENSER.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RainCondenserBlockEntity condenser) {
        if (Math.floorMod(level.getGameTime() + pos.asLong(), COLLECT_INTERVAL) == 0) {
            condenser.collect(rate(level, pos));
        }
    }

    /** Millibuckets per second at {@code pos} right now. */
    public static int rate(Level level, BlockPos pos) {
        if (level.dimensionType().ultraWarm()) {
            return 0;
        }
        if (level.isRainingAt(pos.above())) {
            return RAIN_RATE;
        }
        return !level.isDay() && level.canSeeSky(pos.above()) ? DEW_RATE : 0;
    }

    /** Adds up to {@code amount} millibuckets; returns how much fit. */
    public int collect(int amount) {
        int added = Math.max(0, Math.min(amount, CAPACITY - water));
        if (added > 0) {
            setWater(water + added);
        }
        return added;
    }

    public int getWater() {
        return water;
    }

    public void setWater(int amount) {
        int clamped = Mth.clamp(amount, 0, CAPACITY);
        if (clamped == water) {
            return;
        }
        water = clamped;
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            int fill = water == 0 ? 0 : Mth.ceil(water * (float) RainCondenserBlock.MAX_LEVEL / CAPACITY);
            if (state.hasProperty(RainCondenserBlock.LEVEL) && state.getValue(RainCondenserBlock.LEVEL) != fill) {
                level.setBlock(worldPosition, state.setValue(RainCondenserBlock.LEVEL, fill), Block.UPDATE_ALL);
            }
            level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
        }
    }

    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_WATER, water);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        water = Mth.clamp(tag.getInt(TAG_WATER), 0, CAPACITY);
    }
}
