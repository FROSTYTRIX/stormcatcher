package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.client.ModModelLayers;
import net.frostytrix.stormcatcher.client.model.StormWispModel;
import net.frostytrix.stormcatcher.entity.Spark;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** A Spark is a half-size, golden Storm Wisp: same model and animation, its own texture. */
public class SparkRenderer extends MobRenderer<Spark, StormWispModel<Spark>> {
    private static final ResourceLocation TEXTURE = Stormcatcher.id("textures/entity/spark.png");
    private static final float SCALE = 0.5F;

    public SparkRenderer(EntityRendererProvider.Context context) {
        super(context, new StormWispModel<>(context.bakeLayer(ModModelLayers.STORM_WISP)), 0.15F);
    }

    @Override
    protected void scale(Spark spark, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(Spark spark) {
        return TEXTURE;
    }

    @Override
    protected int getBlockLightLevel(Spark spark, BlockPos pos) {
        return 15;
    }
}
