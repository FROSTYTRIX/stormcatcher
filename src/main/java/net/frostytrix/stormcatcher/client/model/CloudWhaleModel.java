package net.frostytrix.stormcatcher.client.model;

import net.frostytrix.stormcatcher.entity.CloudWhale;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** A whale of cloud: a long body, a tail stock with flukes that beat slowly, and two side fins. Texture 128x64. */
public class CloudWhaleModel<T extends CloudWhale> extends HierarchicalModel<T> {
    private final ModelPart root;
    private final ModelPart tail;
    private final ModelPart flukes;
    private final ModelPart leftFin;
    private final ModelPart rightFin;

    public CloudWhaleModel(ModelPart root) {
        this.root = root;
        ModelPart body = root.getChild("body");
        this.tail = body.getChild("tail");
        this.flukes = tail.getChild("flukes");
        this.leftFin = body.getChild("left_fin");
        this.rightFin = body.getChild("right_fin");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -6.0F, -16.0F, 16.0F, 12.0F, 32.0F),
                PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 44).addBox(-4.0F, -3.0F, 0.0F, 8.0F, 6.0F, 10.0F),
                PartPose.offset(0.0F, -1.0F, 16.0F));
        tail.addOrReplaceChild("flukes", CubeListBuilder.create().texOffs(44, 44).addBox(-10.0F, -1.0F, 0.0F, 20.0F, 2.0F, 8.0F),
                PartPose.offset(0.0F, 0.0F, 10.0F));
        body.addOrReplaceChild("left_fin", CubeListBuilder.create().texOffs(96, 0).addBox(0.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F),
                PartPose.offset(8.0F, 3.0F, -6.0F));
        body.addOrReplaceChild("right_fin", CubeListBuilder.create().texOffs(96, 8).mirror().addBox(-8.0F, -0.5F, -3.0F, 8.0F, 1.0F, 6.0F),
                PartPose.offset(-8.0F, 3.0F, -6.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(T whale, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float beat = ageInTicks * 0.08F;
        this.tail.xRot = Mth.sin(beat) * 0.15F;
        this.flukes.xRot = Mth.sin(beat - 0.6F) * 0.3F;
        this.leftFin.zRot = 0.25F + Mth.sin(beat) * 0.1F;
        this.rightFin.zRot = -0.25F - Mth.sin(beat) * 0.1F;
    }
}
