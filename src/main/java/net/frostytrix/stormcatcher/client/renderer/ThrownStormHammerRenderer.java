package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.frostytrix.stormcatcher.entity.ThrownStormHammer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;

/** A thrown hammer or maul: the item itself, tumbling end over end along its flight. */
public class ThrownStormHammerRenderer extends EntityRenderer<ThrownStormHammer> {
    private static final float SPIN_DEGREES_PER_TICK = 40.0F;
    private static final float SIZE = 1.4F;
    private final ItemRenderer itemRenderer;

    public ThrownStormHammerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ThrownStormHammer hammer, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, hammer.yRotO, hammer.getYRot()) - 90.0F));
        if (!hammer.isNoPhysics() && hammer.getDeltaMovement().lengthSqr() > 1.0E-3) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(-(hammer.tickCount + partialTicks) * SPIN_DEGREES_PER_TICK));
        }
        poseStack.scale(SIZE, SIZE, SIZE);
        itemRenderer.renderStatic(hammer.getDisplayItem(), ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer,
                hammer.level(), hammer.getId());
        poseStack.popPose();
        super.render(hammer, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownStormHammer hammer) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
