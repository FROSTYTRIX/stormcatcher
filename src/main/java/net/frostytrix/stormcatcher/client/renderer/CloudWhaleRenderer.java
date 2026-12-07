package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.client.ModModelLayers;
import net.frostytrix.stormcatcher.client.model.CloudWhaleModel;
import net.frostytrix.stormcatcher.entity.CloudWhale;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** The Cloud Whale, drawn twelve blocks long; a sheared one shows its thinned, grey-blue back. */
public class CloudWhaleRenderer extends MobRenderer<CloudWhale, CloudWhaleModel<CloudWhale>> {
    private static final ResourceLocation TEXTURE = Stormcatcher.id("textures/entity/cloud_whale/cloud_whale.png");
    private static final ResourceLocation SHEARED = Stormcatcher.id("textures/entity/cloud_whale/cloud_whale_sheared.png");
    private static final float SCALE = 4.0F;

    public CloudWhaleRenderer(EntityRendererProvider.Context context) {
        super(context, new CloudWhaleModel<>(context.bakeLayer(ModModelLayers.CLOUD_WHALE)), 3.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(CloudWhale whale) {
        return whale.isSheared() ? SHEARED : TEXTURE;
    }

    @Override
    protected void scale(CloudWhale whale, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }
}
