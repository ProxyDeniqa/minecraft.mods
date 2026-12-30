package com.gigacreeper.client;

import com.gigacreeper.GigaCreeper;
import com.gigacreeper.entity.Dynamite;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public class DynamiteRenderer extends EntityRenderer<Dynamite> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(GigaCreeper.id("dynamite"), "main");
    private static final ResourceLocation TEXTURE = GigaCreeper.id("textures/entity/dynamite.png");
    private final ModelPart model;

    public DynamiteRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = context.bakeLayer(LAYER);
        this.shadowRadius = 0.2F;
    }

    public static LayerDefinition geometry() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("stick", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.5F, -4.0F, -1.5F, 3, 8, 3)
                .texOffs(12, 0).addBox(-0.5F, -7.0F, -0.5F, 1, 3, 1), PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 16);
    }

    @Override
    public void render(Dynamite d, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.0D, 0.25D, 0.0D);
        if (d.isLanded()) {
            pose.mulPose(Axis.YP.rotationDegrees(d.getId() * 37.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(100.0F));
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(d.getId() * 37.0F));
            pose.mulPose(Axis.XP.rotationDegrees((d.tickCount + partial) * 32.0F));
        }
        boolean flash = d.isLanded() && d.tickCount % 6 < 3;
        this.model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light,
                flash ? OverlayTexture.pack(OverlayTexture.u(0.8F), 10) : OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(d, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Dynamite d) {
        return TEXTURE;
    }
}
