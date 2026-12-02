package net.frostytrix.stormcatcher.client.model;

import net.frostytrix.stormcatcher.entity.StormSpirit;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A bright core that watches its target, wrapped in a slowly tumbling translucent shell, with four fulgurite shards
 * orbiting around it. Texture: 64x32. Shared by every storm spirit that looks like a wisp (Storm Wisp, Spark).
 */
public class StormWispModel<T extends StormSpirit> extends HierarchicalModel<T> {
    private static final int SHARD_COUNT = 4;
    private static final float ORBIT_RADIUS = 7.0F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart core;
    private final ModelPart shell;
    private final ModelPart orbit;

    public StormWispModel(ModelPart root) {
        super(RenderType::entityTranslucent);
        this.root = root;
        this.body = root.getChild("body");
        this.core = this.body.getChild("core");
        this.shell = this.body.getChild("shell");
        this.orbit = this.body.getChild("orbit");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 18.0F, 0.0F));

        body.addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 6.0F, 6.0F), PartPose.ZERO);
        body.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 12).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);

        PartDefinition orbit = body.addOrReplaceChild("orbit", CubeListBuilder.create(), PartPose.ZERO);
        for (int i = 0; i < SHARD_COUNT; i++) {
            float angle = i * Mth.TWO_PI / SHARD_COUNT;
            orbit.addOrReplaceChild("shard_" + i, CubeListBuilder.create()
                            .texOffs(24, 0).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                    PartPose.offsetAndRotation(Mth.cos(angle) * ORBIT_RADIUS, 0.0F, Mth.sin(angle) * ORBIT_RADIUS, 0.0F, -angle, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.body.y += Mth.sin(ageInTicks * 0.12F) * 1.2F;
        this.core.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.core.xRot = headPitch * Mth.DEG_TO_RAD;
        this.shell.yRot = ageInTicks * 0.05F;
        this.shell.zRot = Mth.sin(ageInTicks * 0.03F) * 0.25F;
        this.orbit.yRot = ageInTicks * 0.22F;
        this.orbit.xRot = Mth.sin(ageInTicks * 0.07F) * 0.35F;
    }
}
