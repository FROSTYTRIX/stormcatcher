package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.block.entity.WeatherVaneBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Draws a Weather Vane's arrow on its post, turned the way the wind blows it. */
public class WeatherVaneRenderer implements BlockEntityRenderer<WeatherVaneBlockEntity> {
    public static final ModelResourceLocation ARROW = ModelResourceLocation.standalone(Stormcatcher.id("block/weather_vane_arrow"));
    private final BlockRenderDispatcher blocks;

    public WeatherVaneRenderer(BlockEntityRendererProvider.Context context) {
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(WeatherVaneBlockEntity vane, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        poseStack.pushPose();
        poseStack.rotateAround(Axis.YN.rotationDegrees(vane.getAngle(partialTick)), 0.5F, 0.0F, 0.5F);
        blocks.getModelRenderer().renderModel(poseStack.last(), buffer.getBuffer(Sheets.cutoutBlockSheet()), null,
                Minecraft.getInstance().getModelManager().getModel(ARROW), 1.0F, 1.0F, 1.0F, packedLight, packedOverlay, ModelData.EMPTY, null);
        poseStack.popPose();
    }

    /** Vanes stand on roofs, to be read from afar. */
    @Override
    public int getViewDistance() {
        return 128;
    }
}
