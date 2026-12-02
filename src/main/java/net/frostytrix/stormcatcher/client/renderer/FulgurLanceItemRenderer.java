package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.frostytrix.stormcatcher.client.ModModelLayers;
import net.frostytrix.stormcatcher.client.model.FulgurLanceModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws a held Fulgur Lance in 3D, the way a held trident is drawn: the thrown lance's model ({@link FulgurLanceModel}),
 * flipped upright, placed by the hand transforms of {@code models/item/fulgur_lance.json} (the vanilla trident's, raised
 * while winding up a throw). That item model keeps the flat icon for the inventory, the ground and item frames.
 */
public class FulgurLanceItemRenderer extends BlockEntityWithoutLevelRenderer {
    private FulgurLanceModel model;

    public FulgurLanceItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        model = new FulgurLanceModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModModelLayers.FULGUR_LANCE));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext displayContext, PoseStack poseStack, MultiBufferSource buffer,
                             int packedLight, int packedOverlay) {
        if (model == null) {
            model = new FulgurLanceModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModModelLayers.FULGUR_LANCE));
        }
        poseStack.pushPose();
        poseStack.scale(1.0F, -1.0F, -1.0F);
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(buffer, model.renderType(FulgurLanceRenderer.TEXTURE), false, stack.hasFoil());
        model.renderToBuffer(poseStack, consumer, packedLight, packedOverlay);
        poseStack.popPose();
    }
}
