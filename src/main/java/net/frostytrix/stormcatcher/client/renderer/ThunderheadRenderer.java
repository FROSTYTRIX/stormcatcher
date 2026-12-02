package net.frostytrix.stormcatcher.client.renderer;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.client.ModModelLayers;
import net.frostytrix.stormcatcher.client.model.ThunderheadModel;
import net.frostytrix.stormcatcher.entity.Thunderhead;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** Lit from within: a Thunderhead never renders darker than light level 10. */
public class ThunderheadRenderer extends MobRenderer<Thunderhead, ThunderheadModel> {
    private static final ResourceLocation TEXTURE = Stormcatcher.id("textures/entity/thunderhead.png");
    private static final int MIN_LIGHT = 10;

    public ThunderheadRenderer(EntityRendererProvider.Context context) {
        super(context, new ThunderheadModel(context.bakeLayer(ModModelLayers.THUNDERHEAD)), 0.8F);
    }

    @Override
    public ResourceLocation getTextureLocation(Thunderhead entity) {
        return TEXTURE;
    }

    @Override
    protected int getBlockLightLevel(Thunderhead entity, BlockPos pos) {
        return Math.max(MIN_LIGHT, super.getBlockLightLevel(entity, pos));
    }
}
