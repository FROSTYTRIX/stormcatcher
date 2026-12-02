package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.frostytrix.stormcatcher.block.StormAnvilBlock;
import net.frostytrix.stormcatcher.block.entity.StormAnvilBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the gear lying flat on the anvil's face, lit up while the anvil glows. */
public class StormAnvilRenderer implements BlockEntityRenderer<StormAnvilBlockEntity> {
    private final ItemRenderer itemRenderer;

    public StormAnvilRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(StormAnvilBlockEntity anvil, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ItemStack item = anvil.getItem();
        if (item.isEmpty()) {
            return;
        }
        boolean glowing = anvil.getBlockState().hasProperty(StormAnvilBlock.GLOWING) && anvil.getBlockState().getValue(StormAnvilBlock.GLOWING);
        poseStack.pushPose();
        poseStack.translate(0.5, 1.01, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(-anvil.getBlockState().getValue(StormAnvilBlock.FACING).toYRot()));
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.scale(0.6F, 0.6F, 0.6F);
        itemRenderer.renderStatic(item, ItemDisplayContext.FIXED, glowing ? LightTexture.FULL_BRIGHT : packedLight, packedOverlay,
                poseStack, buffer, anvil.getLevel(), 0);
        poseStack.popPose();
    }
}
