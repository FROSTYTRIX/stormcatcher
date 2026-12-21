package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.entity.ConductiveArrow;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** The game's own arrow, with a copper head and a current that runs up the shaft drawn over it. */
public class ConductiveArrowRenderer extends ArrowRenderer<ConductiveArrow> {
    private static final ResourceLocation ARROW = ResourceLocation.withDefaultNamespace("textures/entity/projectiles/arrow.png");
    private static final RenderType HEAD = RenderType.entityCutout(Stormcatcher.id("textures/entity/projectiles/conductive_arrow.png"));
    private static final RenderType[] CURRENT = new RenderType[6];
    /** Ticks between two runs of the current, and ticks each of its pictures shows. */
    private static final int PERIOD = 40;
    private static final int FRAME = 2;

    static {
        for (int i = 0; i < CURRENT.length; i++) {
            CURRENT[i] = RenderType.entityCutout(Stormcatcher.id("textures/entity/projectiles/conductive_arrow_current_" + i + ".png"));
        }
    }

    public ConductiveArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ConductiveArrow arrow, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(arrow, yaw, partialTick, poseStack, buffer, packedLight);
        super.render(arrow, yaw, partialTick, poseStack, instead(buffer, HEAD), packedLight);
        int frame = Math.floorMod(arrow.tickCount + arrow.getId() * 7, PERIOD) / FRAME;
        if (frame < CURRENT.length) {
            super.render(arrow, yaw, partialTick, poseStack, instead(buffer, CURRENT[frame]), LightTexture.FULL_BRIGHT);
        }
    }

    /** Draws the arrow's shape again with another texture. */
    private static MultiBufferSource instead(MultiBufferSource buffer, RenderType overlay) {
        RenderType arrow = RenderType.entityCutout(ARROW);
        return type -> buffer.getBuffer(type == arrow ? overlay : type);
    }

    @Override
    public ResourceLocation getTextureLocation(ConductiveArrow entity) {
        return ARROW;
    }
}
