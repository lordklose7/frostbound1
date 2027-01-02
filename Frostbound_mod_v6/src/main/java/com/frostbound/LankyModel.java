package com.frostbound;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

/** Тощая трёхблочная тварь с руками до колен. */
public class LankyModel extends EntityModel<LivingEntityRenderState> {
    private final ModelPart head, rightArm, leftArm, rightLeg, leftLeg;

    public LankyModel(ModelPart root) {
        super(root);
        head = root.getChild("head");
        rightArm = root.getChild("right_arm");
        leftArm = root.getChild("left_arm");
        rightLeg = root.getChild("right_leg");
        leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-8, -18, -8, 16, 20, 16),
            PartPose.offset(0, -14, -3));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-3.5f, -14, -1.5f, 7, 7, 3)
                .texOffs(88, 0).addBox(-1.5f, -7, -1, 3, 8, 2)
                .texOffs(100, 0).addBox(-2.5f, 0, -1.5f, 5, 3, 3),
            PartPose.offset(0, 0, 0));
        arm(root, "right_arm", -4.5f);
        arm(root, "left_arm", 4.5f);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(10, 40).addBox(-1, 0, -1, 2, 23, 2),
            PartPose.offset(-1.8f, 1, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(10, 40).addBox(-1, 0, -1, 2, 23, 2),
            PartPose.offset(1.8f, 1, 0));
        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Длинная рука с тремя изогнутыми пальцами из двух фаланг. */
    private static void arm(PartDefinition root, String name, float x) {
        PartDefinition arm = root.addOrReplaceChild(name,
            CubeListBuilder.create().texOffs(0, 40).addBox(-1, 0, -1, 2, 27, 2), PartPose.offset(x, -13, 0));
        for (int i = -1; i <= 1; i++) {
            PartDefinition finger = arm.addOrReplaceChild("finger" + (i + 1),
                CubeListBuilder.create().texOffs(24, 40).addBox(-0.5f, 0, -0.5f, 1, 5, 1),
                PartPose.offsetAndRotation(i * 0.9f, 26.5f, 0, -0.15f, 0, -i * 0.45f));
            finger.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(30, 40).addBox(-0.5f, 0, -0.5f, 1, 4, 1),
                PartPose.offsetAndRotation(0, 4.6f, 0, -0.4f, 0, i * 0.35f));
        }
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);
        head.xScale = 0.5f;
        head.yScale = 0.5f;
        head.zScale = 0.5f;
        float age = state.ageInTicks;
        // Голова склонена набок и иногда дёргается
        head.zRot = -0.3f + (Mth.sin(age * 0.07f) > 0.93f ? Mth.sin(age * 2.3f) * 0.25f : 0f);
        head.yRot = state.yRot * Mth.DEG_TO_RAD;
        float swing = Mth.cos(state.walkAnimationPos * 0.66f) * state.walkAnimationSpeed;
        rightLeg.xRot = swing;
        leftLeg.xRot = -swing;
        rightArm.xRot = -swing * 0.6f;
        leftArm.xRot = swing * 0.6f;
        rightArm.zRot = 0.08f + Mth.sin(age * 0.05f) * 0.03f;
        leftArm.zRot = -rightArm.zRot;
    }
}
