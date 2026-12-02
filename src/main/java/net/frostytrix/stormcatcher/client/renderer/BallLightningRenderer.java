package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.entity.BallLightning;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Ball Lightning has no body, only light: two full-bright, camera-facing sprites spinning in opposite directions,
 * pulsing, and shrinking away while it dies.
 */
public class BallLightningRenderer extends EntityRenderer<BallLightning> {
    private static final ResourceLocation TEXTURE = Stormcatcher.id("textures/entity/ball_lightning.png");
    private static final float SIZE = 1.1F;
    private static final float DEATH_TICKS = 20.0F;

    public BallLightningRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(BallLightning ball, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float time = ball.tickCount + partialTick;
        float scale = SIZE * (1.0F + Mth.sin(time * 0.6F) * 0.08F);
        if (ball.deathTime > 0) {
            scale *= Math.max(0.0F, 1.0F - (ball.deathTime + partialTick) / DEATH_TICKS);
        }
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(TEXTURE));

        poseStack.pushPose();
        poseStack.translate(0.0F, ball.getBbHeight() * 0.5F, 0.0F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.pushPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(time * 9.0F));
        poseStack.scale(scale, scale, scale);
        sprite(consumer, poseStack.last(), 0xFFFFFFFF);
        poseStack.popPose();
        poseStack.mulPose(Axis.ZP.rotationDegrees(-time * 14.0F));
        poseStack.scale(scale * 0.7F, scale * 0.7F, scale * 0.7F);
        sprite(consumer, poseStack.last(), 0xC0FFFFFF);
        poseStack.popPose();

        super.render(ball, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    private static void sprite(VertexConsumer consumer, PoseStack.Pose pose, int color) {
        vertex(consumer, pose, color, -0.5F, -0.5F, 0.0F, 1.0F);
        vertex(consumer, pose, color, 0.5F, -0.5F, 1.0F, 1.0F);
        vertex(consumer, pose, color, 0.5F, 0.5F, 1.0F, 0.0F);
        vertex(consumer, pose, color, -0.5F, 0.5F, 0.0F, 0.0F);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, int color, float x, float y, float u, float v) {
        consumer.addVertex(pose, x, y, 0.0F)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(BallLightning ball) {
        return TEXTURE;
    }
}
