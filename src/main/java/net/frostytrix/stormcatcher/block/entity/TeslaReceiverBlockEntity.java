package net.frostytrix.stormcatcher.block.entity;

import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What a Tesla Tower beams across: up to {@link #CAPACITY} charge, which touching machines and cables draw as usual. */
public class TeslaReceiverBlockEntity extends BlockEntity implements ChargeBuffer {
    public static final int CAPACITY = 16;
    private static final String TAG_CHARGE = "Charge";

    private int charge;

    public TeslaReceiverBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TESLA_RECEIVER.get(), pos, state);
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
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge = Mth.clamp(tag.getInt(TAG_CHARGE), 0, CAPACITY);
    }
}
