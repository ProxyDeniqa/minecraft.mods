package com.proxydeniqa.mechforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.proxydeniqa.mechforge.Build;
import com.proxydeniqa.mechforge.Mech;
import com.proxydeniqa.mechforge.MechForgeMod;
import com.proxydeniqa.mechforge.MechTuning;
import com.proxydeniqa.mechforge.client.fx.Chips;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Рисует и роботов игроков, и диких титанов: модель у них одна. */
public class MechRenderer extends EntityRenderer<Mech> {
    /** Дальше стольких блоков пластины рисуются проще, дальше второго числа пропадает мелочь. В лёгкой графике вдвое ближе. */
    private static final double NEAR = 26;
    private static final double DISTANT = 60;
    static final ResourceLocation TEXTURE = MechForgeMod.id("textures/entity/mech.png");

    public MechRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 1.6F;
    }

    @Override
    protected float getShadowRadius(Mech mech) {
        return super.getShadowRadius(mech) * mech.build().torsoPart().leg * 0.6F;
    }

    @Override
    public ResourceLocation getTextureLocation(Mech mech) {
        return TEXTURE;
    }

    @Override
    public void render(Mech mech, float entityYaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int packedLight) {
        stack.pushPose();
        stack.translate(0, mech.climb(partialTick), 0);
        stack.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partialTick, mech.yRotO, mech.getYRot())));
        Build build = mech.shown();
        stack.scale(Build.PIXEL, Build.PIXEL, Build.PIXEL);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        Rig.Sink sink = sink(buffer, stack.last(), MechGeometry.palette(build, mech.grafts()), packedLight, mech.hurtTime > 0, mech.mode(Mech.PHANTOM, partialTick));
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.getCameraType().isFirstPerson() && minecraft.player != null && minecraft.getCameraEntity() == minecraft.player && mech.isInside(minecraft.player)) {
            MechGeometry.inside(build, mech.pose(partialTick), sink);
        } else {
            MechPose pose = mech.pose(partialTick);
            double far = minecraft.gameRenderer.getMainCamera().getPosition().distanceTo(mech.position()) * (Chips.light ? 2 : 1);
            pose.far = far < NEAR ? 0 : far < DISTANT ? 1 : 2;
            MechGeometry.build(build, pose, sink);
        }
        stack.popPose();
        super.render(mech, entityYaw, partialTick, stack, buffers, packedLight);
    }

    /**
     * Отдаёт грани модели в буфер Minecraft и красит их. Неон светится сам: полный свет и нормаль вверх,
     * чтобы боковые грани не темнели.
     * gone 0..1 - призрак: броня осыпается пластина за пластиной, остаётся один неон.
     */
    static Rig.Sink sink(VertexConsumer buffer, PoseStack.Pose pose, int[] paints, int packedLight, boolean hurt, float gone) {
        int block = LightTexture.block(packedLight);
        int sky = LightTexture.sky(packedLight);
        int overlay = OverlayTexture.pack(0, hurt);
        int[] number = {0};
        return (xyz, uv, nx, ny, nz, shade, glow, paint) -> {
            if (gone > 0 && glow < 0.6F && (++number[0] * 0.618034F) % 1 < gone) {
                return;
            }
            int light = LightTexture.pack(Math.round(Mth.lerp(Math.min(1, glow), block, 15)), sky);
            int color = paints[paint];
            int r = Math.min(255, Math.round((color >> 16 & 255) * shade));
            int g = Math.min(255, Math.round((color >> 8 & 255) * shade));
            int b = Math.min(255, Math.round((color & 255) * shade));
            boolean lit = glow > 0.5F;
            for (int i = 0; i < 4; i++) {
                buffer.addVertex(pose, xyz[i * 3], xyz[i * 3 + 1], xyz[i * 3 + 2])
                        .setColor(r, g, b, 255)
                        .setUv(uv[i * 2], uv[i * 2 + 1])
                        .setOverlay(overlay)
                        .setLight(light)
                        .setNormal(pose, lit ? 0 : nx, lit ? 1 : ny, lit ? 0 : nz);
            }
        };
    }
}
