package net.frostytrix.stormcatcher.client.renderer;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.entity.ConductiveArrow;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class ConductiveArrowRenderer extends ArrowRenderer<ConductiveArrow> {
    private static final ResourceLocation TEXTURE = Stormcatcher.id("textures/entity/projectiles/conductive_arrow.png");

    public ConductiveArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(ConductiveArrow entity) {
        return TEXTURE;
    }
}
