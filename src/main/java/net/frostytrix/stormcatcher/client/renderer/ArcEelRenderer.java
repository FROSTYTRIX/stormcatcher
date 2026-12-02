package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.entity.ArcEel;
import net.minecraft.client.model.SalmonModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** The salmon's long body with the eel's skin, swimming with the same tail-led wiggle; it glows faintly. */
public class ArcEelRenderer extends MobRenderer<ArcEel, SalmonModel<ArcEel>> {
    private static final ResourceLocation TEXTURE = Stormcatcher.id("textures/entity/arc_eel.png");
    private static final int MIN_LIGHT = 6;

    public ArcEelRenderer(EntityRendererProvider.Context context) {
        super(context, new SalmonModel<>(context.bakeLayer(ModelLayers.SALMON)), 0.4F);
    }

    @Override
    public ResourceLocation getTextureLocation(ArcEel entity) {
        return TEXTURE;
    }

    @Override
    protected int getBlockLightLevel(ArcEel entity, BlockPos pos) {
        return Math.max(MIN_LIGHT, super.getBlockLightLevel(entity, pos));
    }

    @Override
    protected void setupRotations(ArcEel entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(entity, poseStack, bob, yBodyRot, partialTick, scale);
        boolean inWater = entity.isInWater();
        float wiggle = (inWater ? 1.0F : 1.3F) * 4.3F * Mth.sin((inWater ? 1.0F : 1.7F) * 0.6F * bob);
        poseStack.mulPose(Axis.YP.rotationDegrees(wiggle));
        poseStack.translate(0.0F, 0.0F, -0.4F);
        if (!inWater) {
            poseStack.translate(0.2F, 0.1F, 0.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(90.0F));
        }
    }
}
