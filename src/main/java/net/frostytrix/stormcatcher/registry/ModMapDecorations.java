package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Map markers. Their sprites live in {@code textures/map/decorations/}. */
public final class ModMapDecorations {
    public static final DeferredRegister<MapDecorationType> MAP_DECORATIONS = DeferredRegister.create(Registries.MAP_DECORATION_TYPE,
            Stormcatcher.MOD_ID);

    /** A recent lightning strike, drawn on maps held in the hand. */
    public static final DeferredHolder<MapDecorationType, MapDecorationType> STRIKE = MAP_DECORATIONS.register("strike",
            () -> new MapDecorationType(Stormcatcher.id("strike"), false, MapDecorationType.NO_MAP_COLOR, false, false));

    private ModMapDecorations() {
    }
}
