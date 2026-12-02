package net.frostytrix.stormcatcher.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * The Fulgur Lance, held, thrown or stuck in the ground: a long copper shaft with an insulated grip just behind a small
 * crossguard, a copper socket, a butt cap, and a fulgurite crystal head turned 45 degrees so it shows a diamond's edge.
 * Built along the trident model's axis (tip toward -Y, 4 pixels past the origin) so it flies, sticks and sits in the hand
 * the same way. 32x32 texture.
 */
public class FulgurLanceModel extends Model {
    private final ModelPart root;

    public FulgurLanceModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("shaft", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5F, 6.0F, -0.5F, 1.0F, 24.0F, 1.0F), PartPose.ZERO);
        // Where the hand holds it (the trident's hand transforms grip 9 pixels behind the tip's origin), just behind the guard.
        root.addOrReplaceChild("grip", CubeListBuilder.create().texOffs(4, 10).addBox(-1.0F, 9.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("butt", CubeListBuilder.create().texOffs(12, 10).addBox(-1.0F, 30.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("guard", CubeListBuilder.create().texOffs(20, 6).addBox(-2.5F, 6.0F, -0.5F, 5.0F, 1.0F, 1.0F), PartPose.ZERO);
        root.addOrReplaceChild("socket", CubeListBuilder.create().texOffs(12, 6).addBox(-1.0F, 4.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(4, 0).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 2.0F, 1.0F)
                        .texOffs(4, 3).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                        .texOffs(12, 0).addBox(-1.5F, 1.0F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.rotation(0.0F, Mth.PI / 4.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
