package net.frostytrix.stormcatcher.block.entity;

import java.util.Optional;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * A Bolt Beacon's partner and its charge ({@link #CAPACITY}, drawn {@link #INTAKE} a second from touching sources and
 * Copper Cable). It keeps the charge for trips and gives none back.
 */
public class BoltBeaconBlockEntity extends BlockEntity implements ChargeBuffer {
    public static final int CAPACITY = 32;
    public static final int INTAKE = 4;
    public static final int INTAKE_INTERVAL = 20;
    private static final String TAG_CHARGE = "Charge";
    private static final String TAG_LINK = "Link";

    private int charge;
    @Nullable
    private GlobalPos link;

    public BoltBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BOLT_BEACON.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BoltBeaconBlockEntity beacon) {
        if (Math.floorMod(level.getGameTime() + pos.asLong(), INTAKE_INTERVAL) == 0 && beacon.space() > 0) {
            beacon.insertCharge(ChargeBuffer.drawFromNeighbours(level, pos, Math.min(INTAKE, beacon.space()),
                    buffer -> !(buffer instanceof BoltBeaconBlockEntity)));
        }
    }

    public Optional<GlobalPos> getLink() {
        return Optional.ofNullable(link);
    }

    public void setLink(@Nullable GlobalPos target) {
        link = target;
        setChanged();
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
    public boolean canSupply() {
        return false;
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
        if (link != null) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, link).result().ifPresent(encoded -> tag.put(TAG_LINK, encoded));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge = Mth.clamp(tag.getInt(TAG_CHARGE), 0, CAPACITY);
        link = tag.contains(TAG_LINK) ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get(TAG_LINK)).result().orElse(null) : null;
    }
}
