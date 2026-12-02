package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.client.ModModelLayers;
import net.frostytrix.stormcatcher.client.model.FulgurLanceModel;
import net.frostytrix.stormcatcher.entity.ThrownFulgurLance;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** A thrown Fulgur Lance ({@link FulgurLanceModel}, skinned by {@code textures/entity/fulgur_lance.png}), tip first along its flight. */
public class FulgurLanceRenderer extends EntityRenderer<ThrownFulgurLance> {
    public static final ResourceLocation TEXTURE = Stormcatcher.id("textures/entity/fulgur_lance.png");
    private final FulgurLanceModel model;

    public FulgurLanceRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new FulgurLanceModel(context.bakeLayer(ModModelLayers.FULGUR_LANCE));
    }

    @Override
    public void render(ThrownFulgurLance lance, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, lance.yRotO, lance.getYRot()) - 90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTicks, lance.xRotO, lance.getXRot()) + 90.0F));
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(buffer, this.model.renderType(getTextureLocation(lance)), false,
                lance.getLance().hasFoil());
        this.model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(lance, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownFulgurLance lance) {
        return TEXTURE;
    }
}
