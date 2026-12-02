package net.frostytrix.stormcatcher.block.entity;

import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Ionized tier of storage: a Capacitor Bank built around a Plasma Core. It works exactly like a bank (it stacks into
 * towers with ordinary banks, locks with redstone and keeps its charge when mined) but holds {@link #CAPACITY} and lets
 * charge settle {@link #FLOW} at a time.
 */
public class IonizedCapacitorBlockEntity extends CapacitorBankBlockEntity {
    public static final int CAPACITY = 256;
    public static final int FLOW = 32;

    public IonizedCapacitorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.IONIZED_CAPACITOR.get(), pos, state);
    }

    @Override
    public int getCapacity() {
        return CAPACITY;
    }

    @Override
    protected int towerFlow() {
        return FLOW;
    }
}
