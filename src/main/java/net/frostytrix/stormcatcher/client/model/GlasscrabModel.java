package net.frostytrix.stormcatcher.client.model;

import net.frostytrix.stormcatcher.entity.Glasscrab;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A low crab: flat body, a glassy fulgurite shell on top, two claws in front and three legs on each side that scuttle
 * as it walks. Texture: 64x32.
 */
public class GlasscrabModel extends HierarchicalModel<Glasscrab> {
    private static final int LEGS_PER_SIDE = 3;

    private final ModelPart root;
    private final ModelPart leftClaw;
    private final ModelPart rightClaw;
    private final ModelPart[] leftLegs = new ModelPart[LEGS_PER_SIDE];
    private final ModelPart[] rightLegs = new ModelPart[LEGS_PER_SIDE];

    public GlasscrabModel(ModelPart root) {
        this.root = root;
        ModelPart body = root.getChild("body");
        this.leftClaw = body.getChild("left_claw");
        this.rightClaw = body.getChild("right_claw");
        for (int i = 0; i < LEGS_PER_SIDE; i++) {
            this.leftLegs[i] = body.getChild("left_leg_" + i);
            this.rightLegs[i] = body.getChild("right_leg_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -3.0F, -3.0F, 8.0F, 3.0F, 6.0F)
                        .texOffs(0, 9).addBox(-3.5F, -5.0F, -2.5F, 7.0F, 2.0F, 5.0F),
                PartPose.offset(0.0F, 22.0F, 0.0F));
        body.addOrReplaceChild("left_claw", CubeListBuilder.create().texOffs(28, 0).addBox(-1.5F, -1.0F, -3.0F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(2.5F, -1.5F, -3.0F));
        body.addOrReplaceChild("right_claw", CubeListBuilder.create().texOffs(28, 0).mirror().addBox(-1.5F, -1.0F, -3.0F, 3.0F, 2.0F, 3.0F),
                PartPose.offset(-2.5F, -1.5F, -3.0F));
        for (int i = 0; i < LEGS_PER_SIDE; i++) {
            float z = -1.5F + i * 1.5F;
            body.addOrReplaceChild("left_leg_" + i, CubeListBuilder.create().texOffs(28, 5).addBox(0.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(4.0F, -1.0F, z, 0.0F, 0.0F, 0.6F));
            body.addOrReplaceChild("right_leg_" + i, CubeListBuilder.create().texOffs(28, 5).mirror().addBox(-4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F),
                    PartPose.offsetAndRotation(-4.0F, -1.0F, z, 0.0F, 0.0F, -0.6F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(Glasscrab entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        for (int i = 0; i < LEGS_PER_SIDE; i++) {
            float phase = limbSwing * 1.6F + i * Mth.PI * 0.66F;
            this.leftLegs[i].yRot = Mth.cos(phase) * 0.5F * limbSwingAmount;
            this.rightLegs[i].yRot = -Mth.cos(phase + Mth.PI) * 0.5F * limbSwingAmount;
        }
        float snip = Mth.sin(ageInTicks * 0.15F) * 0.15F;
        this.leftClaw.yRot = -0.2F + snip;
        this.rightClaw.yRot = 0.2F - snip;
    }
}
