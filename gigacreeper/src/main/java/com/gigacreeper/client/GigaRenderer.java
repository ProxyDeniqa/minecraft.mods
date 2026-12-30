package com.gigacreeper.client;

import com.gigacreeper.GigaCreeper;
import com.gigacreeper.entity.BossState;
import com.gigacreeper.entity.GigaBoss;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

public class GigaRenderer extends MobRenderer<GigaBoss, GigaModel> {
    public static final ResourceLocation TEXTURE = GigaCreeper.id("textures/entity/gigacreeper.png");
    public static final ResourceLocation GLOW = GigaCreeper.id("textures/entity/gigacreeper_glow.png");
    public static final ResourceLocation VEIN = GigaCreeper.id("textures/entity/gigacreeper_vein.png");
    public static final float SCALE = 0.9F;

    public GigaRenderer(EntityRendererProvider.Context context) {
        super(context, new GigaModel(context.bakeLayer(GigaModel.LAYER)), 1.3F);
        this.addLayer(new Glow(this));
    }

    @Override
    public ResourceLocation getTextureLocation(GigaBoss boss) {
        return TEXTURE;
    }

    @Override
    protected void scale(GigaBoss boss, PoseStack pose, float partial) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    /** Свечение мечей и кристаллов, а со второй фазы ещё вен и глаз. */
    private static class Glow extends RenderLayer<GigaBoss, GigaModel> {
        Glow(RenderLayerParent<GigaBoss, GigaModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, GigaBoss boss, float walkPos, float walkAmount,
                           float partial, float age, float headYaw, float headPitch) {
            boolean angry = boss.getSwords() > 0;
            boolean finale = boss.getState() == BossState.FINALE;
            float pulse = 0.5F + 0.5F * Mth.sin(age * (finale ? 0.9F : 0.3F));
            this.pass(pose, buffers, GLOW, (angry ? 0.65F : 0.35F) + pulse * 0.25F);
            if (angry) this.pass(pose, buffers, VEIN, 0.6F + pulse * 0.4F);
        }

        private void pass(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture, float power) {
            int c = Mth.clamp((int) (power * 255.0F), 0, 255);
            this.getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(texture)),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, c, c, c));
        }
    }
}
