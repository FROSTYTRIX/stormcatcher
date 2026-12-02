package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.client.ModModelLayers;
import net.frostytrix.stormcatcher.client.model.StormWispModel;
import net.frostytrix.stormcatcher.entity.ArcWraith;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** The wisp body, half again as big, in violet. */
public class ArcWraithRenderer extends MobRenderer<ArcWraith, StormWispModel<ArcWraith>> {
    private static final ResourceLocation TEXTURE = Stormcatcher.id("textures/entity/arc_wraith.png");
    private static final float SCALE = 1.6F;

    public ArcWraithRenderer(EntityRendererProvider.Context context) {
        super(context, new StormWispModel<>(context.bakeLayer(ModModelLayers.STORM_WISP)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(ArcWraith entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(ArcWraith entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    protected int getBlockLightLevel(ArcWraith entity, BlockPos pos) {
        return 15;
    }
}
