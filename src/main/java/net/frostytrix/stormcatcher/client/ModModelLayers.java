package net.frostytrix.stormcatcher.client;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.client.model.geom.ModelLayerLocation;

public final class ModModelLayers {
    public static final ModelLayerLocation STORM_WISP = new ModelLayerLocation(Stormcatcher.id("storm_wisp"), "main");
    public static final ModelLayerLocation THUNDERHEAD = new ModelLayerLocation(Stormcatcher.id("thunderhead"), "main");
    public static final ModelLayerLocation GLASSCRAB = new ModelLayerLocation(Stormcatcher.id("glasscrab"), "main");
    public static final ModelLayerLocation CLOUD_WHALE = new ModelLayerLocation(Stormcatcher.id("cloud_whale"), "main");
    public static final ModelLayerLocation FULGUR_LANCE = new ModelLayerLocation(Stormcatcher.id("fulgur_lance"), "main");

    private ModModelLayers() {
    }
}
