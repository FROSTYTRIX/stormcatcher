package net.frostytrix.stormcatcher.client.renderer;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.entity.StaticMite;
import net.minecraft.client.model.SilverfishModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** The vanilla silverfish body with the mite's own texture; it glows faintly with the charge it has eaten. */
public class StaticMiteRenderer extends MobRenderer<StaticMite, SilverfishModel<StaticMite>> {
    private static final ResourceLocation TEXTURE = Stormcatcher.id("textures/entity/static_mite.png");
    private static final int MIN_LIGHT = 7;

    public StaticMiteRenderer(EntityRendererProvider.Context context) {
        super(context, new SilverfishModel<>(context.bakeLayer(ModelLayers.SILVERFISH)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(StaticMite entity) {
        return TEXTURE;
    }

    @Override
    protected int getBlockLightLevel(StaticMite entity, BlockPos pos) {
        return Math.max(MIN_LIGHT, super.getBlockLightLevel(entity, pos));
    }

    @Override
    protected float getFlipDegrees(StaticMite entity) {
        return 180.0F;
    }
}
