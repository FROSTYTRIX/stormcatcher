package net.frostytrix.stormcatcher.block.entity;

import net.frostytrix.stormcatcher.block.CapacitorBankBlock;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bulk storage for storm charge. Every {@link #TRANSFER_INTERVAL} ticks a bank:
 * <ol>
 *     <li>draws up to {@link #INTAKE} charge from touching collectors and generators (never from other banks);</li>
 *     <li>lets up to {@link #TOWER_FLOW} charge settle into the bank directly below it, so a tower fills from the bottom
 *     up and any bank in it can feed a lamp or a coil.</li>
 * </ol>
 * A redstone signal locks the bank: it neither moves nor supplies charge. Mined, it keeps its charge.
 */
public class CapacitorBankBlockEntity extends BlockEntity implements ChargeBuffer {
    public static final int CAPACITY = 64;
    public static final int INTAKE = 2;
    public static final int TOWER_FLOW = 8;
    public static final int TRANSFER_INTERVAL = 10;
    private static final String TAG_CHARGE = "Charge";

    private int charge;

    public CapacitorBankBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.CAPACITOR_BANK.get(), pos, state);
    }

    /** For bigger banks that behave the same (the Ionized Capacitor). */
    protected CapacitorBankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CapacitorBankBlockEntity bank) {
        // Banks are staggered across the interval so a tower doesn't all move on the same tick.
        if (level.getGameTime() % TRANSFER_INTERVAL == Math.floorMod(pos.asLong(), TRANSFER_INTERVAL)) {
            bank.transfer(level);
        }
    }

    /** One transfer step: intake from collectors and generators, then settle into the bank below. */
    public void transfer(Level level) {
        if (isLocked()) {
            return;
        }
        if (space() > 0) {
            insertCharge(ChargeBuffer.drawFromNeighbours(level, worldPosition, Math.min(INTAKE, space()),
                    buffer -> !(buffer instanceof CapacitorBankBlockEntity)));
        }
        if (charge > 0 && level.getBlockEntity(worldPosition.below()) instanceof CapacitorBankBlockEntity below && !below.isLocked()) {
            below.insertCharge(extractCharge(Math.min(towerFlow(), below.space())));
        }
    }

    public boolean isLocked() {
        BlockState state = getBlockState();
        return state.hasProperty(CapacitorBankBlock.POWERED) && state.getValue(CapacitorBankBlock.POWERED);
    }

    @Override
    public boolean canSupply() {
        return !isLocked();
    }

    @Override
    public int getCharge() {
        return charge;
    }

    @Override
    public int getCapacity() {
        return CAPACITY;
    }

    /** How much settles into the bank below per step; bigger banks flow faster. */
    protected int towerFlow() {
        return TOWER_FLOW;
    }

    @Override
    public void setCharge(int value) {
        int clamped = Mth.clamp(value, 0, getCapacity());
        if (clamped == charge) {
            return;
        }
        charge = clamped;
        setChanged();
        refreshLevelState();
    }

    /** Mirrors the charge into the block state (fill gauge) and refreshes comparators. */
    public void refreshLevelState() {
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(CapacitorBankBlock.LEVEL)) {
            return;
        }
        int display = charge <= 0 ? 0 : Mth.clamp(Math.round(charge * 4.0F / getCapacity()), 1, 4);
        if (state.getValue(CapacitorBankBlock.LEVEL) != display) {
            level.setBlock(worldPosition, state.setValue(CapacitorBankBlock.LEVEL, display), Block.UPDATE_ALL);
        } else {
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    public int getComparatorSignal() {
        return charge <= 0 ? 0 : Mth.clamp(1 + Math.round(charge * 14.0F / getCapacity()), 1, 15);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_CHARGE, charge);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge = Mth.clamp(tag.getInt(TAG_CHARGE), 0, getCapacity());
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);
        charge = Mth.clamp(componentInput.getOrDefault(ModDataComponents.STORM_CHARGE.get(), 0), 0, getCapacity());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (charge > 0) {
            components.set(ModDataComponents.STORM_CHARGE.get(), charge);
        }
    }

    @Override
    @SuppressWarnings("deprecation") // Still the vanilla hook for stripping component-backed data from saved item NBT.
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove(TAG_CHARGE);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
