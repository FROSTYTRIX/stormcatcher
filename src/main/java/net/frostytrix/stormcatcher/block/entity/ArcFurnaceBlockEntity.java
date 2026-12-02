package net.frostytrix.stormcatcher.block.entity;

import java.util.Optional;
import net.frostytrix.stormcatcher.block.ArcFurnaceBlock;
import net.frostytrix.stormcatcher.recipe.ArcSmeltingRecipe;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

/**
 * The Arc Furnace's inside: an input slot, an output slot and a charge store. Every {@link #WORK_INTERVAL} ticks it
 * smelts one item with an electric arc. Ordinary smelting costs one spark, and one storm charge buys
 * {@link #SPARKS_PER_CHARGE} sparks; {@code stormcatcher:arc_smelting} recipes (checked first) may cost more. It tops
 * itself up from touching or cabled charge sources. Hoppers feed the input from the top and sides and take the output
 * from below.
 */
public class ArcFurnaceBlockEntity extends BlockEntity implements ChargeBuffer {
    public static final int CAPACITY = 16;
    public static final int SPARKS_PER_CHARGE = 8;
    public static final int WORK_INTERVAL = 10;
    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    private static final String TAG_ITEMS = "Items";
    private static final String TAG_CHARGE = "Charge";
    private static final String TAG_SPARKS = "Sparks";

    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (level != null) {
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }
    };
    private final IItemHandler inputView = new SlotView(INPUT, true, false);
    private final IItemHandler outputView = new SlotView(OUTPUT, false, true);
    private int charge;
    private int sparks;

    public ArcFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARC_FURNACE.get(), pos, state);
    }

    /** What a smelt of {@code stack} gives, and its cost in sparks; empty if the furnace can't smelt it. */
    public record Smelt(ItemStack result, int sparks) {
    }

    public static Optional<Smelt> findSmelt(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }
        SingleRecipeInput input = new SingleRecipeInput(stack);
        Optional<RecipeHolder<ArcSmeltingRecipe>> arc = level.getRecipeManager().getRecipeFor(ModRecipes.ARC_SMELTING.get(), input, level);
        if (arc.isPresent()) {
            return Optional.of(new Smelt(arc.get().value().assemble(input, level.registryAccess()), arc.get().value().sparks()));
        }
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level)
                .map(holder -> new Smelt(holder.value().assemble(input, level.registryAccess()), 1));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ArcFurnaceBlockEntity furnace) {
        if (level.getGameTime() % WORK_INTERVAL != Math.floorMod(pos.asLong(), WORK_INTERVAL)) {
            return;
        }
        if (furnace.space() > 0) {
            furnace.insertCharge(ChargeBuffer.drawFromNeighbours(level, pos, furnace.space(), buffer -> true));
        }
        boolean worked = furnace.work(level);
        if (state.getValue(ArcFurnaceBlock.LIT) != worked) {
            level.setBlock(pos, state.setValue(ArcFurnaceBlock.LIT, worked), Block.UPDATE_ALL);
        }
    }

    /** Smelts one item if it can. Returns true if it did. */
    public boolean work(Level level) {
        ItemStack input = items.getStackInSlot(INPUT);
        Optional<Smelt> smelt = findSmelt(level, input);
        if (smelt.isEmpty() || !fits(smelt.get().result())) {
            return false;
        }
        int cost = smelt.get().sparks();
        while (sparks < cost && charge > 0) {
            extractCharge(1);
            sparks += SPARKS_PER_CHARGE;
        }
        if (sparks < cost) {
            return false;
        }
        sparks -= cost;
        items.extractItem(INPUT, 1, false);
        items.insertItem(OUTPUT, smelt.get().result().copy(), false);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5, worldPosition.getY() + 1.05,
                    worldPosition.getZ() + 0.5, 6, 0.25, 0.05, 0.25, 0.05);
            serverLevel.playSound(null, worldPosition, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.6F, 1.6F);
        }
        setChanged();
        return true;
    }

    private boolean fits(ItemStack result) {
        ItemStack output = items.getStackInSlot(OUTPUT);
        return output.isEmpty() || (ItemStack.isSameItemSameComponents(output, result)
                && output.getCount() + result.getCount() <= output.getMaxStackSize());
    }

    public ItemStackHandler getItems() {
        return items;
    }

    /** Hoppers and pipes: the output from below, the input from every other side. */
    public IItemHandler getItemHandler(@Nullable Direction side) {
        return side == Direction.DOWN ? outputView : inputView;
    }

    public int getSparks() {
        return sparks;
    }

    @Override
    public int getCharge() {
        return charge;
    }

    @Override
    public int getCapacity() {
        return CAPACITY;
    }

    /** A furnace burns charge; nothing draws from it. */
    @Override
    public boolean canSupply() {
        return false;
    }

    @Override
    public void setCharge(int value) {
        int clamped = Mth.clamp(value, 0, CAPACITY);
        if (clamped != charge) {
            charge = clamped;
            setChanged();
        }
    }

    /** One slot of the furnace, seen from a hopper. Only smeltable items go in; only results come out. */
    private final class SlotView implements IItemHandler {
        private final int slot;
        private final boolean canInsert;
        private final boolean canExtract;

        private SlotView(int slot, boolean canInsert, boolean canExtract) {
            this.slot = slot;
            this.canInsert = canInsert;
            this.canExtract = canExtract;
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int index) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int index, ItemStack stack, boolean simulate) {
            return canInsert && isItemValid(index, stack) ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int index, int amount, boolean simulate) {
            return canExtract ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int index) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int index, ItemStack stack) {
            return canInsert && level != null && findSmelt(level, stack).isPresent();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(TAG_ITEMS, items.serializeNBT(registries));
        tag.putInt(TAG_CHARGE, charge);
        tag.putInt(TAG_SPARKS, sparks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound(TAG_ITEMS));
        charge = Mth.clamp(tag.getInt(TAG_CHARGE), 0, CAPACITY);
        sparks = Math.max(0, tag.getInt(TAG_SPARKS));
    }
}
