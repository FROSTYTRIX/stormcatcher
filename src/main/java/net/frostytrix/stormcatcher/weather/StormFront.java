package net.frostytrix.stormcatcher.weather;

import net.frostytrix.stormcatcher.network.StormTierPayload;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The current storm's tier, saved with the overworld (weather is shared by every dimension that has any), and the
 * Tempest Engines' shared cooldown. Clients only get the tier, as a {@link StormTierPayload}, for the strike-risk display.
 */
public class StormFront extends SavedData {
    private static final String NAME = "stormcatcher_storm_front";
    private static final String TAG_TIER = "Tier";
    private static final String TAG_ENGINE_READY = "EngineReadyAt";
    private static final SavedData.Factory<StormFront> FACTORY = new SavedData.Factory<>(StormFront::new, StormFront::load);

    private StormTier tier = StormTier.NONE;
    private static volatile StormTier clientTier = StormTier.NONE;
    private long engineReadyAt;

    public static StormFront get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    /** The tier of the storm over {@code level}, or {@link StormTier#NONE} on the client and in calm weather. */
    public static StormTier tier(Level level) {
        return level instanceof ServerLevel serverLevel ? get(serverLevel.getServer()).getTier() : StormTier.NONE;
    }

    /** The tier the server last announced; meaningful on the client only. */
    public static StormTier clientTier() {
        return clientTier;
    }

    public static void receive(StormTierPayload payload) {
        StormTier[] tiers = StormTier.values();
        clientTier = payload.tier() >= 0 && payload.tier() < tiers.length ? tiers[payload.tier()] : StormTier.NONE;
    }

    public StormTierPayload payload() {
        return new StormTierPayload(tier.ordinal());
    }

    /** A player joining learns the current tier. */
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, get(player.server).payload());
        }
    }

    public StormTier getTier() {
        return tier;
    }

    /** Sets the tier and tells every client. */
    public void setTier(StormTier tier) {
        if (this.tier != tier) {
            this.tier = tier;
            setDirty();
            PacketDistributor.sendToAllPlayers(payload());
        }
    }

    /** Game time from which a Tempest Engine may fire again (they share one cooldown, server-wide). */
    public long getEngineReadyAt() {
        return engineReadyAt;
    }

    public void setEngineReadyAt(long gameTime) {
        engineReadyAt = gameTime;
        setDirty();
    }

    private static StormFront load(CompoundTag tag, HolderLookup.Provider registries) {
        StormFront front = new StormFront();
        front.tier = StormTier.byName(tag.getString(TAG_TIER)).orElse(StormTier.NONE);
        front.engineReadyAt = tag.getLong(TAG_ENGINE_READY);
        return front;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putString(TAG_TIER, tier.getSerializedName());
        tag.putLong(TAG_ENGINE_READY, engineReadyAt);
        return tag;
    }
}
