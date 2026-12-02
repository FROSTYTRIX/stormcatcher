package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sound events. Their audio is defined in {@code assets/stormcatcher/sounds.json} as re-pitched vanilla events. */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, Stormcatcher.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_WISP_AMBIENT = register("entity.storm_wisp.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_WISP_HURT = register("entity.storm_wisp.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_WISP_DEATH = register("entity.storm_wisp.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_WISP_SHOOT = register("entity.storm_wisp.shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_COLLECTOR_CHARGE = register("block.storm_collector.charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIGHTNING_ARC = register("item.stormcaller_hammer.arc");
    /** Metal gear crackling just before lightning finds its wearer. */
    public static final DeferredHolder<SoundEvent, SoundEvent> METAL_CRACKLE = register("entity.player.metal_crackle");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(Stormcatcher.id(name)));
    }

    private ModSounds() {
    }
}
