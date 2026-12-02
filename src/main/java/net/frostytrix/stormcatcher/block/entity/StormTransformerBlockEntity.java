package net.frostytrix.stormcatcher.block.entity;

import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Bridges storm charge to NeoForge Energy (FE), the energy every tech mod speaks. Every {@link #DRAW_INTERVAL} ticks,
 * while its buffer has room, it draws one storm charge from a touching charge source and turns it into
 * {@code transformerFePerCharge} FE. Each tick it pushes up to {@link #MAX_OUTPUT} FE into touching machines that accept
 * energy, and any cable or machine can also pull from it (extract-only, on every side).
 */
public class StormTransformerBlockEntity extends BlockEntity {
    public static final int CAPACITY = 200_000;
    public static final int MAX_OUTPUT = 1_000;
    public static final int DRAW_INTERVAL = 10;
    private static final String TAG_ENERGY = "Energy";

    private final Battery energy = new Battery();

    public StormTransformerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STORM_TRANSFORMER.get(), pos, state);
    }

    /** Extract-only FE storage; the transformer fills it itself. */
    public final class Battery extends EnergyStorage {
        private Battery() {
            super(CAPACITY, 0, MAX_OUTPUT);
        }

        void generate(int amount) {
            int before = this.energy;
            this.energy = Math.min(this.capacity, this.energy + amount);
            if (this.energy != before) {
                setChanged();
            }
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            int extracted = super.extractEnergy(toExtract, simulate);
            if (extracted > 0 && !simulate) {
                setChanged();
            }
            return extracted;
        }
    }

    public IEnergyStorage getEnergyStorage() {
        return energy;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, StormTransformerBlockEntity transformer) {
        if (level.getGameTime() % DRAW_INTERVAL == 0) {
            transformer.convert(level);
        }
        transformer.push(level);
    }

    /** Turns one storm charge into FE if there is room for it. Returns the FE made. */
    public int convert(Level level) {
        int fePerCharge = StormcatcherConfig.TRANSFORMER_FE_PER_CHARGE.get();
        if (energy.getMaxEnergyStored() - energy.getEnergyStored() < fePerCharge) {
            return 0;
        }
        if (ChargeBuffer.drawFromNeighbours(level, worldPosition, 1, buffer -> true) <= 0) {
            return 0;
        }
        energy.generate(fePerCharge);
        level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        return fePerCharge;
    }

    /** Offers energy to every touching block that accepts it. Returns the FE sent. */
    public int push(Level level) {
        int sent = 0;
        for (Direction direction : Direction.values()) {
            if (energy.getEnergyStored() <= 0) {
                break;
            }
            IEnergyStorage target = level.getCapability(Capabilities.EnergyStorage.BLOCK, worldPosition.relative(direction), direction.getOpposite());
            if (target == null || !target.canReceive()) {
                continue;
            }
            int accepted = target.receiveEnergy(energy.extractEnergy(MAX_OUTPUT, true), false);
            if (accepted > 0) {
                energy.extractEnergy(accepted, false);
                sent += accepted;
            }
        }
        return sent;
    }

    public int getComparatorSignal() {
        int stored = energy.getEnergyStored();
        return stored <= 0 ? 0 : 1 + (int) (14L * stored / CAPACITY);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(TAG_ENERGY, energy.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_ENERGY)) {
            energy.deserializeNBT(registries, tag.get(TAG_ENERGY));
        }
    }
}
