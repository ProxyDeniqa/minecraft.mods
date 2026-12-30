package com.gigacreeper.client;

import com.gigacreeper.entity.ThrownSword;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class ThrownSwordRenderer extends EntityRenderer<ThrownSword> {
    private final ModelPart model;

    public ThrownSwordRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = context.bakeLayer(GigaModel.SWORD_LAYER);
        this.shadowRadius = 0.5F;
    }

    @Override
    public void render(ThrownSword sword, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        // без поворота клинок смотрит вниз: так меч и торчит из земли
        if (sword.isStuck()) {
            float k = (sword.getStuckTicks() + partial) / 40.0F;
            pose.translate(0.0D, 2.1D, 0.0D);
            pose.mulPose(Axis.ZP.rotationDegrees(9.0F + (float) Math.sin(sword.tickCount * 2.4F) * k * 3.0F));
            float s = 0.9F + k * 0.12F;
            pose.scale(s, s, s);
        } else {
            Vec3 v = sword.getDeltaMovement();
            if (v.lengthSqr() > 1.0E-4D) {
                v = v.normalize();
                pose.mulPose(new Quaternionf().rotationTo(0.0F, -1.0F, 0.0F, (float) v.x, (float) v.y, (float) v.z));
            }
            pose.scale(0.9F, 0.9F, 0.9F);
        }
        int overlay = sword.isStuck() && sword.tickCount % 6 < 3 ? OverlayTexture.pack(OverlayTexture.u(0.6F), 10) : OverlayTexture.NO_OVERLAY;
        this.model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(GigaRenderer.TEXTURE)), light, overlay);
        this.model.render(pose, buffers.getBuffer(RenderType.eyes(GigaRenderer.GLOW)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(sword, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownSword sword) {
        return GigaRenderer.TEXTURE;
    }
}
