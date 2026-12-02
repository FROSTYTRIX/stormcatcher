package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.entity.ArcWraith;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** The wraith's body at more than twice its size, in storm-dark violet and white. */
public class TempestElementalRenderer extends ArcWraithRenderer {
    private static final ResourceLocation TEXTURE = Stormcatcher.id("textures/entity/tempest_elemental.png");
    private static final float SCALE = 3.6F;

    public TempestElementalRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 1.2F;
    }

    @Override
    public ResourceLocation getTextureLocation(ArcWraith entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(ArcWraith entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }
}
