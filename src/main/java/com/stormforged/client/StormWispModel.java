package com.stormforged.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.stormforged.Stormforged;
import com.stormforged.entity.StormWisp;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Custom Storm Wisp model: a glowing core inside a flat storm cloud, four lightning shards orbiting it, and a
 * tapering tail that sways underneath. Everything is animated in {@link #setupAnim}.
 */
public class StormWispModel extends EntityModel<StormWisp> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(Stormforged.MODID, "storm_wisp"), "main");

    private static final int SHARDS = 4;

    private final ModelPart root;
    private final ModelPart core;
    private final ModelPart cloud;
    private final ModelPart[] shards = new ModelPart[SHARDS];
    private final ModelPart tail1;
    private final ModelPart tail2;

    public StormWispModel(ModelPart root) {
        this.root = root;
        this.core = root.getChild("core");
        this.cloud = root.getChild("cloud");
        for (int i = 0; i < SHARDS; i++) {
            this.shards[i] = root.getChild("shard" + i);
        }
        this.tail1 = root.getChild("tail1");
        this.tail2 = root.getChild("tail2");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();
        part.addOrReplaceChild("core",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 8.0F, 8.0F),
                PartPose.offset(0.0F, 12.0F, 0.0F));
        part.addOrReplaceChild("cloud",
                CubeListBuilder.create().texOffs(0, 16).addBox(-6.0F, -3.0F, -6.0F, 12.0F, 6.0F, 12.0F),
                PartPose.offset(0.0F, 20.0F, 0.0F));
        for (int i = 0; i < SHARDS; i++) {
            part.addOrReplaceChild("shard" + i,
                    CubeListBuilder.create().texOffs(0, 36).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 8.0F, 2.0F),
                    PartPose.offset(0.0F, 14.0F, 0.0F));
        }
        part.addOrReplaceChild("tail1",
                CubeListBuilder.create().texOffs(32, 36).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 5.0F, 5.0F),
                PartPose.offset(0.0F, 27.0F, 0.0F));
        part.addOrReplaceChild("tail2",
                CubeListBuilder.create().texOffs(32, 48).addBox(-1.5F, -1.5F, -1.5F, 3.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, 32.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(StormWisp wisp, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        float bob = Mth.sin(ageInTicks * 0.1F) * 1.5F;

        core.y = 12.0F + bob;
        core.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        core.xRot = headPitch * Mth.DEG_TO_RAD;

        cloud.y = 20.0F + bob * 0.6F;
        cloud.yRot = Mth.sin(ageInTicks * 0.05F) * 0.25F;

        for (int i = 0; i < SHARDS; i++) {
            float angle = ageInTicks * 0.12F + i * Mth.HALF_PI;
            shards[i].x = Mth.cos(angle) * 11.0F;
            shards[i].z = Mth.sin(angle) * 11.0F;
            shards[i].y = 14.0F + bob + Mth.sin(ageInTicks * 0.2F + i * 1.7F) * 3.0F;
            shards[i].yRot = -angle;
            shards[i].zRot = 0.4F * Mth.sin(ageInTicks * 0.3F + i);
        }

        tail1.y = 27.0F + bob * 0.4F;
        tail1.x = Mth.sin(ageInTicks * 0.12F) * 1.5F;
        tail2.y = 32.0F + bob * 0.2F;
        tail2.x = Mth.sin(ageInTicks * 0.12F - 0.8F) * 3.0F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
