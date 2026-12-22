package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.frostytrix.stormcatcher.block.entity.TempestEngineBlockEntity;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** Hangs the Tempest Core between the engine's pylons, always facing the camera, as a ball looks the same from every side. */
public class TempestEngineRenderer implements BlockEntityRenderer<TempestEngineBlockEntity> {
    private static final float SIZE = 1.25F;
    /** How far the item model sits above its origin when it is drawn as lying on the ground. */
    private static final double GROUND_OFFSET = 0.125;
    private final ItemRenderer itemRenderer;
    private final EntityRenderDispatcher entities;
    private ItemStack core = ItemStack.EMPTY;

    public TempestEngineRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
        this.entities = context.getEntityRenderer();
    }

    @Override
    public void render(TempestEngineBlockEntity engine, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        Level level = engine.getLevel();
        if (level == null) {
            return;
        }
        if (core.isEmpty()) {
            core = new ItemStack(ModItems.TEMPEST_CORE.get());
        }
        poseStack.pushPose();
        poseStack.translate(0.5, 1.07 + Mth.sin((level.getGameTime() + partialTick) * 0.06F) * 0.03, 0.5);
        poseStack.mulPose(entities.cameraOrientation());
        poseStack.scale(SIZE, SIZE, SIZE);
        poseStack.translate(0.0, -GROUND_OFFSET, 0.0);
        itemRenderer.renderStatic(core, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, poseStack, buffer,
                level, 0);
        poseStack.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(TempestEngineBlockEntity engine) {
        BlockPos pos = engine.getBlockPos();
        return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0, pos.getY() + 2.0, pos.getZ() + 1.0);
    }
}
