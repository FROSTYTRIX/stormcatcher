package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sound events. {@code assets/stormcatcher/sounds.json} gives their audio, which {@code tools/generate_sounds.py} makes. */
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
    public static final DeferredHolder<SoundEvent, SoundEvent> TESLA_COIL_HUM = register("block.tesla_coil.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> GENERATOR_CRANK = register("block.van_de_graaff_generator.crank");
    public static final DeferredHolder<SoundEvent, SoundEvent> BALL_LIGHTNING_AMBIENT = register("entity.ball_lightning.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOUD_WHALE_AMBIENT = register("entity.cloud_whale.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOUD_WHALE_HURT = register("entity.cloud_whale.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOUD_WHALE_DEATH = register("entity.cloud_whale.death");

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(Stormcatcher.id(name)));
    }

    private ModSounds() {
    }
}
