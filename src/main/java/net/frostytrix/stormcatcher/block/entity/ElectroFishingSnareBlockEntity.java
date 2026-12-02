package net.frostytrix.stormcatcher.block.entity;

import java.util.List;
import net.frostytrix.stormcatcher.block.ElectroFishingSnareBlock;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Stores the snare's charge (it is a consumer: neighbours can't draw from it) and runs the catch cycle. Every
 * {@link #CATCH_INTERVAL} ticks, submerged and charged, it spends one charge on a pulse: one roll of the fishing "fish"
 * table floats up as items, and every creature in the water within {@link #SHOCK_RADIUS} blocks that isn't a fish gets
 * Static Charged.
 */
public class ElectroFishingSnareBlockEntity extends BlockEntity implements ChargeBuffer {
    public static final int CAPACITY = 8;
    public static final int CATCH_INTERVAL = 600;
    public static final double SHOCK_RADIUS = 3.0;
    private static final int REFUEL_INTERVAL = 20;
    private static final String TAG_CHARGE = "Charge";
    private static final String TAG_TIMER = "Timer";

    private int charge;
    private int timer;

    public ElectroFishingSnareBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELECTRO_FISHING_SNARE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ElectroFishingSnareBlockEntity snare) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (level.getGameTime() % REFUEL_INTERVAL == 0 && snare.space() > 0) {
            snare.insertCharge(ChargeBuffer.drawFromNeighbours(level, pos, snare.space(), buffer -> true));
        }
        if (++snare.timer >= CATCH_INTERVAL) {
            snare.timer = 0;
            snare.pulse(serverLevel);
        }
    }

    /** One pulse: returns the items caught (empty if it is dry or out of charge). */
    public List<ItemStack> pulse(ServerLevel level) {
        BlockState state = getBlockState();
        if (charge <= 0 || !state.hasProperty(ElectroFishingSnareBlock.WATERLOGGED) || !state.getValue(ElectroFishingSnareBlock.WATERLOGGED)) {
            return List.of();
        }
        extractCharge(1);
        Vec3 center = Vec3.atCenterOf(worldPosition);
        LootTable fish = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING_FISH);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, center)
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .create(LootContextParamSets.FISHING);
        List<ItemStack> caught = fish.getRandomItems(params);
        for (ItemStack stack : caught) {
            ItemEntity item = new ItemEntity(level, center.x, center.y + 0.6, center.z, stack);
            item.setDeltaMovement(0.0, 0.25, 0.0);
            level.addFreshEntity(item);
        }
        for (LivingEntity creature : level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(SHOCK_RADIUS),
                entity -> entity.isInWater() && !(entity instanceof WaterAnimal) && !entity.isSpectator())) {
            StormArcs.drawArc(level, center, StormArcs.center(creature));
            StormArcs.charge(level, creature, null, StormArcs.STATIC_CHARGE_DURATION);
        }
        level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, center.x, center.y, center.z, 20, 0.4, 0.2, 0.4, 0.05);
        StormArcs.burst(level, center, 20, 0.5);
        level.playSound(null, worldPosition, ModSounds.LIGHTNING_ARC.get(), SoundSource.BLOCKS, 0.8F, 0.9F);
        return caught;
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
            BlockState state = getBlockState();
            if (state.hasProperty(ElectroFishingSnareBlock.CHARGED) && state.getValue(ElectroFishingSnareBlock.CHARGED) != (charge > 0)) {
                level.setBlock(worldPosition, state.setValue(ElectroFishingSnareBlock.CHARGED, charge > 0), Block.UPDATE_CLIENTS);
            }
            level.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_CHARGE, charge);
        tag.putInt(TAG_TIMER, timer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge = Mth.clamp(tag.getInt(TAG_CHARGE), 0, CAPACITY);
        timer = Math.max(0, tag.getInt(TAG_TIMER));
    }
}
