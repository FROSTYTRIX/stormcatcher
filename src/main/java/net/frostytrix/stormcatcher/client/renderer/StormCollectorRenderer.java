package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.frostytrix.stormcatcher.block.StormCollectorBlock;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Floats a spinning fulgurite shard above a charged collector; the fuller it is, the faster the shard spins. */
public class StormCollectorRenderer implements BlockEntityRenderer<StormCollectorBlockEntity> {
    private final ItemRenderer itemRenderer;
    private ItemStack shard = ItemStack.EMPTY;

    public StormCollectorRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(StormCollectorBlockEntity collector, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        Level level = collector.getLevel();
        BlockState state = collector.getBlockState();
        if (level == null || !state.hasProperty(StormCollectorBlock.LEVEL)) {
            return;
        }
        int displayLevel = state.getValue(StormCollectorBlock.LEVEL);
        if (displayLevel == 0) {
            return;
        }
        if (shard.isEmpty()) {
            shard = new ItemStack(ModItems.FULGURITE_SHARD.get());
        }

        float time = level.getGameTime() + partialTick;
        poseStack.pushPose();
        poseStack.translate(0.5, 1.15 + Mth.sin(time * 0.1F) * 0.05, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * (2.0F + displayLevel * 2.5F)));
        poseStack.scale(0.6F, 0.6F, 0.6F);
        itemRenderer.renderStatic(shard, ItemDisplayContext.GROUND, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                poseStack, buffer, level, (int) collector.getBlockPos().asLong());
        poseStack.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(StormCollectorBlockEntity collector) {
        BlockPos pos = collector.getBlockPos();
        return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0, pos.getY() + 2.0, pos.getZ() + 1.0);
    }
}
