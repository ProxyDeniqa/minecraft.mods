package com.newyear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.newyear.NewYear;
import com.newyear.entity.Sled;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class SledRenderer extends EntityRenderer<Sled> {
    private static final ResourceLocation TEXTURE = NewYear.id("textures/entity/sled.png");
    private final ModelPart model;

    public SledRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = context.bakeLayer(ClientSetup.SLED);
        this.shadowRadius = 0.7F;
    }

    @Override
    public void render(Sled sled, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        float hurt = sled.getHurtTime() - partial;
        if (hurt > 0.0F) pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(hurt) * hurt * Math.max(sled.getDamage() - partial, 0.0F) / 10.0F * sled.getHurtDir()));
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.501F, 0.0F);
        this.model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(sled, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Sled sled) {
        return TEXTURE;
    }
}
