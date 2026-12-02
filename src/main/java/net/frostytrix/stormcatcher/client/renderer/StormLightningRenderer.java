package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LightningBoltRenderer;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;

/**
 * Vanilla lightning, recoloured where it falls in the End: the bolt's vertices are drawn through a buffer that swaps
 * their bluish white for void violet (alpha untouched). Everywhere else it is the vanilla bolt.
 */
public class StormLightningRenderer extends LightningBoltRenderer {
    private static final int VOID_RED = 170;
    private static final int VOID_GREEN = 90;
    private static final int VOID_BLUE = 230;

    public StormLightningRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(LightningBolt bolt, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (bolt.level().dimension() != Level.END) {
            super.render(bolt, entityYaw, partialTicks, poseStack, buffer, packedLight);
            return;
        }
        MultiBufferSource tinted = type -> type == RenderType.lightning()
                ? new TintedConsumer(buffer.getBuffer(type), VOID_RED, VOID_GREEN, VOID_BLUE)
                : buffer.getBuffer(type);
        super.render(bolt, entityYaw, partialTicks, poseStack, tinted, packedLight);
    }

    /** Passes every vertex through unchanged except for its colour, which becomes the given one. */
    private record TintedConsumer(VertexConsumer delegate, int red, int green, int blue) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            delegate.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            delegate.setColor(red, green, blue, a);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            delegate.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            delegate.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            delegate.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            delegate.setNormal(x, y, z);
            return this;
        }
    }
}
