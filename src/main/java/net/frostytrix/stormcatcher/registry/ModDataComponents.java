package net.frostytrix.stormcatcher.registry;

import com.mojang.serialization.Codec;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Unit;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Stormcatcher.MOD_ID);

    /**
     * Stored storm charge. Carried by every {@code ChargeStorageItem} (Stormcaller Hammer, Leyden Jar; read it through
     * {@code StormCharge}, which clamps to capacity) and by a mined Storm Collector, so its charge survives pickup.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STORM_CHARGE =
            DATA_COMPONENTS.registerComponentType("storm_charge", builder -> builder
                    .persistent(ExtraCodecs.NON_NEGATIVE_INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Where a Strike Compass points: the most recent strike nearby. Recomputed on the server, synced for the needle. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> STRIKE_TARGET =
            DATA_COMPONENTS.registerComponentType("strike_target", builder -> builder
                    .persistent(GlobalPos.CODEC)
                    .networkSynchronized(GlobalPos.STREAM_CODEC));

    /** An Electromagnet that is switched on. Absent means off. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> MAGNET_ACTIVE =
            DATA_COMPONENTS.registerComponentType("magnet_active", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    /** A firework rocket wired with Static Essence: it calls lightning where it bursts. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> STORM_ROCKET =
            DATA_COMPONENTS.registerComponentType("storm_rocket", builder -> builder
                    .persistent(Unit.CODEC)
                    .networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** The storm trait a Storm Anvil forged into this gear (its attribute bonus lives in the item's modifiers). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> THUNDERFORGED =
            DATA_COMPONENTS.registerComponentType("thunderforged", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    /**
     * The last in-game day (game time / 24000) this charged item spent in a player's inventory. Charge leaks for every
     * full day away from one (see {@code ChargeLeakage}).
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> CHARGE_STAMP =
            DATA_COMPONENTS.registerComponentType("charge_stamp", builder -> builder
                    .persistent(Codec.LONG)
                    .networkSynchronized(ByteBufCodecs.VAR_LONG));

    /** Zinc-coated metal gear (see {@code GalvanizingRecipe}): it no longer draws lightning. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> GALVANIZED =
            DATA_COMPONENTS.registerComponentType("galvanized", builder -> builder
                    .persistent(Unit.CODEC)
                    .networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** A Strike Compass tuned with a fulgurite shard: it points at the nearest fulgurite instead of the latest strike. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> COMPASS_TUNED =
            DATA_COMPONENTS.registerComponentType("compass_tuned", builder -> builder
                    .persistent(Unit.CODEC)
                    .networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** The Bolt Beacon a Tuning Fork last rang against, waiting to be linked to a second one. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> BEACON_LINK =
            DATA_COMPONENTS.registerComponentType("beacon_link", builder -> builder
                    .persistent(GlobalPos.CODEC)
                    .networkSynchronized(GlobalPos.STREAM_CODEC));

    /** Charged gear lined with fulgurite glass (see {@code InsulatingRecipe}): its charge never leaks while stored. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> INSULATED =
            DATA_COMPONENTS.registerComponentType("insulated", builder -> builder
                    .persistent(Unit.CODEC)
                    .networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    private ModDataComponents() {
    }
}
