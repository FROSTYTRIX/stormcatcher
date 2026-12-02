package net.frostytrix.stormcatcher.client.renderer;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.client.ModModelLayers;
import net.frostytrix.stormcatcher.client.model.GlasscrabModel;
import net.frostytrix.stormcatcher.entity.Glasscrab;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GlasscrabRenderer extends MobRenderer<Glasscrab, GlasscrabModel> {
    private static final ResourceLocation TEXTURE = Stormcatcher.id("textures/entity/glasscrab.png");

    public GlasscrabRenderer(EntityRendererProvider.Context context) {
        super(context, new GlasscrabModel(context.bakeLayer(ModModelLayers.GLASSCRAB)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(Glasscrab entity) {
        return TEXTURE;
    }
}
