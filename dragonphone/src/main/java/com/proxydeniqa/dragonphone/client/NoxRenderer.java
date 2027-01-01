package com.proxydeniqa.dragonphone.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.proxydeniqa.dragonphone.DragonPhoneMod;
import com.proxydeniqa.dragonphone.Nox;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class NoxRenderer extends EntityRenderer<Nox> {
    private static final ResourceLocation TEXTURE = DragonPhoneMod.id("textures/entity/nox.png");

    public NoxRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 2.1F;
    }

    @Override
    public ResourceLocation getTextureLocation(Nox dragon) {
        return TEXTURE;
    }

    @Override
    public void render(Nox dragon, float entityYaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int packedLight) {
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partialTick, dragon.yRotO, dragon.getYRot())));
        float scale = dragon.bulk() / 16;
        stack.scale(-scale, -scale, scale);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(dragon)));
        PoseStack.Pose pose = stack.last();
        int block = LightTexture.block(packedLight);
        int sky = LightTexture.sky(packedLight);
        int overlay = OverlayTexture.pack(0, dragon.hurtTime > 0);
        BoxBuilder.Sink sink = (xyz, uv, nx, ny, nz, shade, glow) -> {
            int light = LightTexture.pack(Math.round(Mth.lerp(Math.min(1, glow), block, 15)), sky);
            int c = Math.min(255, Math.round(shade * 255));
            for (int i = 0; i < 4; i++) {
                buffer.addVertex(pose, xyz[i * 3], xyz[i * 3 + 1], xyz[i * 3 + 2])
                        .setColor(c, c, c, 255)
                        .setUv(uv[i * 2], uv[i * 2 + 1])
                        .setOverlay(overlay)
                        .setLight(light)
                        .setNormal(pose, nx, ny, nz);
            }
        };
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.getCameraType().isFirstPerson() && minecraft.player != null && minecraft.getCameraEntity() == minecraft.player && dragon.isInside(minecraft.player)) {
            CyberGeometry.inside(dragon.pose(partialTick), sink);
        } else {
            CyberGeometry.build(dragon.pose(partialTick), sink);
        }
        stack.popPose();
        super.render(dragon, entityYaw, partialTick, stack, buffers, packedLight);
    }
}
