package net.frostytrix.stormcatcher.client.renderer;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.client.ModModelLayers;
import net.frostytrix.stormcatcher.client.model.StormWispModel;
import net.frostytrix.stormcatcher.entity.StormWisp;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public class StormWispRenderer extends MobRenderer<StormWisp, StormWispModel<StormWisp>> {
    private static final ResourceLocation TEXTURE = Stormcatcher.id("textures/entity/storm_wisp.png");

    public StormWispRenderer(EntityRendererProvider.Context context) {
        super(context, new StormWispModel<>(context.bakeLayer(ModModelLayers.STORM_WISP)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(StormWisp entity) {
        return TEXTURE;
    }

    /** Wisps are made of light: always rendered full-bright. */
    @Override
    protected int getBlockLightLevel(StormWisp entity, BlockPos pos) {
        return 15;
    }
}
