package net.frostytrix.stormcatcher.client.model;

import net.frostytrix.stormcatcher.entity.Thunderhead;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A lumpy storm cloud: a flat main body with a puff on each side and one on top. It bobs gently and turns to face its
 * target. Texture: 64x64.
 */
public class ThunderheadModel extends HierarchicalModel<Thunderhead> {
    private static final float BODY_Y = 14.0F;

    private final ModelPart root;
    private final ModelPart body;

    public ThunderheadModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-8.0F, -4.0F, -6.0F, 16.0F, 8.0F, 12.0F)
                        .texOffs(0, 20).addBox(-12.0F, -2.0F, -4.0F, 4.0F, 6.0F, 8.0F)
                        .texOffs(24, 20).addBox(8.0F, -2.0F, -4.0F, 4.0F, 6.0F, 8.0F)
                        .texOffs(0, 34).addBox(-5.0F, -9.0F, -4.0F, 10.0F, 5.0F, 8.0F),
                PartPose.offset(0.0F, BODY_Y, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(Thunderhead entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.body.y = BODY_Y + Mth.sin(ageInTicks * 0.08F) * 1.2F;
        this.body.yRot = netHeadYaw * Mth.DEG_TO_RAD;
    }
}
