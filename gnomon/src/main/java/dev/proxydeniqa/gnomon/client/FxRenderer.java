package dev.proxydeniqa.gnomon.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.proxydeniqa.gnomon.boss.FxEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class FxRenderer extends EntityRenderer<FxEntity> {
    FxRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FxEntity fx, float entityYaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        Mesh mesh = GnomonClient.mesh("fx_" + fx.model());
        if (mesh == null) return;
        float age = fx.tickCount + partial;
        float left = fx.life() - age;
        float size = fx.size();
        float rise = 1;
        float alpha = Mth.clamp(left / 5, 0, 1);
        stack.pushPose();
        switch (fx.mode()) {
            case FxEntity.ERUPTION -> {
                float t = age - fx.delay();
                if (t < -1) {
                    stack.popPose();
                    return;
                }
                rise = Mth.clamp((t + 1) / 3.5F, 0, 1);
                rise = rise * (1.25F - 0.25F * rise) * Mth.clamp(left / 6, 0, 1);
                alpha = 1;
            }
            case FxEntity.RING -> size = Math.max(0.1F, age * size);
            case FxEntity.PROJECTILE -> alpha = 1;
            default -> {
                if (!fx.model().equals("target")) size *= 0.82F + 0.18F * Math.min(1, age / 4);
            }
        }
        stack.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, fx.yRotO, fx.getYRot())));
        float s = size / 16;
        // rings and waves widen but keep their height
        stack.scale(s, fx.mode() == FxEntity.RING ? 0.1F : s * rise, s);
        int colour = (int) (alpha * 255) << 24 | 0xFFFFFF;
        mesh.draw(stack, buffers.getBuffer(RenderType.entityTranslucentEmissive(mesh.texture)), mesh.sample("idle", age), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, colour);
        stack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(FxEntity fx) {
        return dev.proxydeniqa.gnomon.Gnomon.id("textures/mesh/fx_" + fx.model() + ".png");
    }
}
