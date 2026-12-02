package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.entity.StormKite;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Draws the kite as a tilted, double-sided textured diamond, plus a sagging string down to its owner's hand. */
public class StormKiteRenderer extends EntityRenderer<StormKite> {
    private static final ResourceLocation TEXTURE = Stormcatcher.id("textures/entity/storm_kite.png");
    private static final float HALF_WIDTH = 0.6F;
    private static final float HALF_HEIGHT = 0.8F;
    private static final int STRING_SEGMENTS = 24;
    private static final int STRING_COLOR = 0xFFE8E2D0;

    public StormKiteRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(StormKite kite, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float time = kite.tickCount + partialTick;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partialTick, kite.yRotO, kite.getYRot())));
        poseStack.mulPose(Axis.XP.rotationDegrees(-30.0F + Mth.sin(time * 0.15F) * 6.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.09F) * 10.0F));
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer body = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        vertex(body, pose, packedLight, -HALF_WIDTH, -HALF_HEIGHT, 0.0F, 1.0F);
        vertex(body, pose, packedLight, HALF_WIDTH, -HALF_HEIGHT, 1.0F, 1.0F);
        vertex(body, pose, packedLight, HALF_WIDTH, HALF_HEIGHT, 1.0F, 0.0F);
        vertex(body, pose, packedLight, -HALF_WIDTH, HALF_HEIGHT, 0.0F, 0.0F);
        poseStack.popPose();

        Player owner = kite.getOwner();
        if (owner != null) {
            renderString(kite, owner, partialTick, poseStack, buffer);
        }
        super.render(kite, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /** A sagging line from the kite (the render origin) to the owner's hand, like a leash or fishing line. */
    private static void renderString(StormKite kite, Player owner, float partialTick, PoseStack poseStack, MultiBufferSource buffer) {
        Vec3 hand = owner.getRopeHoldPosition(partialTick);
        Vec3 kitePos = kite.getPosition(partialTick);
        float dx = (float) (hand.x - kitePos.x);
        float dy = (float) (hand.y - kitePos.y);
        float dz = (float) (hand.z - kitePos.z);
        float sag = Mth.sqrt(dx * dx + dy * dy + dz * dz) * 0.06F;

        VertexConsumer line = buffer.getBuffer(RenderType.lineStrip());
        PoseStack.Pose pose = poseStack.last();
        for (int i = 0; i <= STRING_SEGMENTS; i++) {
            float t = i / (float) STRING_SEGMENTS;
            float next = Math.min(1.0F, (i + 1) / (float) STRING_SEGMENTS);
            float x = dx * t;
            float y = dy * t - Mth.sin(t * Mth.PI) * sag;
            float z = dz * t;
            float nx = dx * next - x;
            float ny = dy * next - Mth.sin(next * Mth.PI) * sag - y;
            float nz = dz * next - z;
            float length = Math.max(1.0E-4F, Mth.sqrt(nx * nx + ny * ny + nz * nz));
            line.addVertex(pose, x, y, z).setColor(STRING_COLOR).setNormal(pose, nx / length, ny / length, nz / length);
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, int light, float x, float y, float u, float v) {
        consumer.addVertex(pose, x, y, 0.0F)
                .setColor(0xFFFFFFFF)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(StormKite kite) {
        return TEXTURE;
    }
}
