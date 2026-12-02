package net.frostytrix.stormcatcher.block.entity;

import java.util.Optional;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Wireless charge, Wardenclyffe style. A Tesla Tower draws up to {@link #INTAKE} charge a second from touching sources and
 * Copper Cable ({@link #CAPACITY} max) and beams up to {@link #BEAM_RATE} a second to its linked Tesla Receiver, if that
 * is loaded, in the same dimension and within {@link #RANGE} blocks. The air takes its toll: each charge has a
 * {@link #LOSS} chance to fizzle on the way.
 */
public class TeslaTowerBlockEntity extends BlockEntity implements ChargeBuffer {
    public static final int CAPACITY = 16;
    public static final int INTAKE = 4;
    public static final int BEAM_RATE = 4;
    public static final double RANGE = 256.0;
    public static final float LOSS = 0.25F;
    public static final int INTERVAL = 20;
    private static final String TAG_CHARGE = "Charge";
    private static final String TAG_LINK = "Link";

    private int charge;
    @Nullable
    private GlobalPos link;

    public TeslaTowerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TESLA_TOWER.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TeslaTowerBlockEntity tower) {
        if (!(level instanceof ServerLevel serverLevel) || Math.floorMod(level.getGameTime() + pos.asLong(), INTERVAL) != 0) {
            return;
        }
        if (tower.space() > 0) {
            tower.insertCharge(ChargeBuffer.drawFromNeighbours(level, pos, Math.min(INTAKE, tower.space()),
                    buffer -> !(buffer instanceof TeslaTowerBlockEntity) && !(buffer instanceof TeslaReceiverBlockEntity)));
        }
        tower.beam(serverLevel);
    }

    /** Sends what it can to the receiver. Returns the charge that arrived (0 when the beam can't reach). */
    public int beam(ServerLevel level) {
        TeslaReceiverBlockEntity receiver = receiver(level);
        if (receiver == null || charge <= 0) {
            return 0;
        }
        int sent = Math.min(Math.min(BEAM_RATE, charge), receiver.space());
        if (sent <= 0) {
            return 0;
        }
        extractCharge(sent);
        RandomSource random = level.getRandom();
        int arrived = 0;
        for (int i = 0; i < sent; i++) {
            if (random.nextFloat() >= LOSS) {
                arrived++;
            }
        }
        receiver.insertCharge(arrived);
        Vec3 top = Vec3.atCenterOf(worldPosition).add(0.0, 0.6, 0.0);
        Vec3 dish = Vec3.atCenterOf(receiver.getBlockPos()).add(0.0, 0.4, 0.0);
        StormArcs.burst(level, top, 6, 0.3);
        StormArcs.burst(level, dish, 6, 0.3);
        return arrived;
    }

    /** The linked receiver, if the beam can reach it right now. */
    @Nullable
    public TeslaReceiverBlockEntity receiver(ServerLevel level) {
        if (link == null || !link.dimension().equals(level.dimension()) || link.pos().distSqr(worldPosition) > RANGE * RANGE
                || !level.isLoaded(link.pos())) {
            return null;
        }
        return level.getBlockEntity(link.pos()) instanceof TeslaReceiverBlockEntity receiver ? receiver : null;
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

    /** It beams its charge away; machines can't drain it. */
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
