package net.frostytrix.stormcatcher.block.entity;

import java.util.ArrayList;
import java.util.List;
import net.frostytrix.stormcatcher.block.LeydenJarBlock;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Up to {@link LeydenJarBlock#MAX_JARS} Leyden Jars set down on a shelf or floor. The jars themselves are kept (with their
 * enchantments and charge), and together they act as one charge buffer: charge fills the first jar first and drains
 * from the last. Jars are insulated, so their charge never leaks.
 */
public class LeydenJarBlockEntity extends BlockEntity implements ChargeBuffer {
    private static final String TAG_JARS = "Jars";

    private final List<ItemStack> jars = new ArrayList<>();

    public LeydenJarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LEYDEN_JAR.get(), pos, state);
    }

    public int jarCount() {
        return jars.size();
    }

    public List<ItemStack> getJars() {
        return List.copyOf(jars);
    }

    /** Sets one more jar down. False when the spot is full. */
    public boolean addJar(ItemStack jar) {
        if (jars.size() >= LeydenJarBlock.MAX_JARS || !StormCharge.holdsCharge(jar)) {
            return false;
        }
        jars.add(jar.copyWithCount(1));
        changed();
        return true;
    }

    /** Takes the last jar back, its charge with it; empty when there are none left. */
    public ItemStack removeJar() {
        if (jars.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack jar = jars.remove(jars.size() - 1);
        changed();
        return jar;
    }

    @Override
    public int getCharge() {
        return jars.stream().mapToInt(StormCharge::get).sum();
    }

    @Override
    public int getCapacity() {
        return jars.stream().mapToInt(StormCharge::capacity).sum();
    }

    @Override
    public void setCharge(int charge) {
        int remaining = Math.max(0, charge);
        for (ItemStack jar : jars) {
            int share = Math.min(remaining, StormCharge.capacity(jar));
            StormCharge.set(jar, share);
            remaining -= share;
        }
        changed();
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide) {
            return;
        }
        BlockState state = getBlockState();
        if (!(state.getBlock() instanceof LeydenJarBlock) || jars.isEmpty()) {
            return;
        }
        BlockState updated = state.setValue(LeydenJarBlock.JARS, jars.size()).setValue(LeydenJarBlock.CHARGED, getCharge() > 0);
        if (updated != state) {
            level.setBlock(worldPosition, updated, Block.UPDATE_ALL);
        }
        level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (ItemStack jar : jars) {
            list.add(jar.save(registries));
        }
        tag.put(TAG_JARS, list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        jars.clear();
        ListTag list = tag.getList(TAG_JARS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size() && jars.size() < LeydenJarBlock.MAX_JARS; i++) {
            ItemStack.parse(registries, list.getCompound(i)).ifPresent(jars::add);
        }
    }
}
