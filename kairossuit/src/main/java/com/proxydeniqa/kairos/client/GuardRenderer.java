package com.proxydeniqa.kairos.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.proxydeniqa.kairos.SuitGuard;
import com.proxydeniqa.kairos.client.SuitGeometry.Part;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Рисует пустой костюм той же моделью и позами, что и на игроке. */
public class GuardRenderer extends EntityRenderer<SuitGuard> {
    public GuardRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
    }

    @Override
    public ResourceLocation getTextureLocation(SuitGuard guard) {
        return SuitLayer.TEXTURE;
    }

    @Override
    public void render(SuitGuard guard, float entityYaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int packedLight) {
        SuitGeometry.Look look = SuitLayer.look(SuitFx.motion(guard), partialTick, guard.tickCount + partialTick);
        SuitRig.Stance here = SuitFx.stance(guard, partialTick);
        SuitRig.Stance s = new SuitRig.Stance(here.angles(), here.root(), here.yaw(), new double[3]);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(SuitLayer.TEXTURE));
        PoseStack.Pose pose = stack.last();
        int block = LightTexture.block(packedLight);
        int sky = LightTexture.sky(packedLight);
        int overlay = OverlayTexture.pack(0, guard.hurtTime > 0);
        for (Part part : Part.values()) {
            SuitGeometry.build(part, SuitRig.gap(part), look, (xyz, uv, nx, ny, nz, shade, glow) -> {
                double[] n = s.way(part, nx, ny, nz);
                int light = LightTexture.pack(Math.round(Mth.lerp(glow, block, 15)), sky);
                int c = Math.min(255, Math.round(shade * 255));
                for (int i = 0; i < 4; i++) {
                    double[] p = s.at(part, xyz[i * 3], xyz[i * 3 + 1], xyz[i * 3 + 2]);
                    buffer.addVertex(pose, (float) p[0], (float) p[1], (float) p[2])
                            .setColor(c, c, c, 255)
                            .setUv(uv[i * 2], uv[i * 2 + 1])
                            .setOverlay(overlay)
                            .setLight(light)
                            .setNormal(pose, (float) n[0], (float) n[1], (float) n[2]);
                }
            });
        }
        super.render(guard, entityYaw, partialTick, stack, buffers, packedLight);
    }
}
