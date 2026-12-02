package net.frostytrix.stormcatcher.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.progression.LichtenbergMarks;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a player's Lichtenberg scars over their skin. The scar textures use the player skin layout (painted on the
 * jacket and sleeve layers, so they show over any skin) and spread further at 1, 3, 5 and 7 marks. During thunderstorms
 * the scars glow.
 */
public class LichtenbergLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation[] TEXTURES = {
            Stormcatcher.id("textures/entity/lichtenberg/marks_1.png"),
            Stormcatcher.id("textures/entity/lichtenberg/marks_3.png"),
            Stormcatcher.id("textures/entity/lichtenberg/marks_5.png"),
            Stormcatcher.id("textures/entity/lichtenberg/marks_7.png")
    };

    public LichtenbergLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, AbstractClientPlayer player, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        int marks = LichtenbergMarks.count(player);
        if (marks <= 0 || player.isInvisible()) {
            return;
        }
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityTranslucent(texture(marks)));
        int light = player.level().isThundering() ? LightTexture.FULL_BRIGHT : packedLight;
        getParentModel().renderToBuffer(poseStack, consumer, light, LivingEntityRenderer.getOverlayCoords(player, 0.0F));
    }

    /** One texture per unlock tier: 1-2, 3-4, 5-6 and 7 marks. */
    public static ResourceLocation texture(int marks) {
        int tier = marks >= LichtenbergMarks.ARCING_FISTS ? 3
                : marks >= LichtenbergMarks.STATIC_AURA ? 2
                : marks >= LichtenbergMarks.LIGHTNING_PROOF ? 1 : 0;
        return TEXTURES[tier];
    }
}
