package com.gigacreeper.client;

import com.gigacreeper.entity.BossMinion;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.CreeperModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** Прислужники берут модель и текстуру из самой игры и перекрашиваются под свой вид. */
public class MinionRenderer extends MobRenderer<BossMinion, MinionRenderer.Tinted> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/entity/creeper/creeper.png");

    public MinionRenderer(EntityRendererProvider.Context context) {
        super(context, new Tinted(context.bakeLayer(ModelLayers.CREEPER)), 0.4F);
    }

    @Override
    public ResourceLocation getTextureLocation(BossMinion minion) {
        return TEXTURE;
    }

    @Override
    protected void scale(BossMinion minion, PoseStack pose, float partial) {
        float f = Mth.clamp(minion.getSwelling(partial), 0.0F, 1.0F);
        float wobble = 1.0F + Mth.sin(f * 100.0F) * f * 0.01F;
        f = f * f * f;
        float s = minion.visualScale();
        pose.scale(s * (1.0F + f * 0.4F) * wobble, s * (1.0F + f * 0.1F) / wobble, s * (1.0F + f * 0.4F) * wobble);
    }

    @Override
    protected float getWhiteOverlayProgress(BossMinion minion, float partial) {
        float f = minion.getSwelling(partial);
        return (int) (f * 10.0F) % 2 == 0 ? 0.0F : Mth.clamp(f, 0.5F, 1.0F);
    }

    public static class Tinted extends CreeperModel<BossMinion> {
        private int tint = -1;

        public Tinted(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(BossMinion minion, float walkPos, float walkAmount, float age, float headYaw, float headPitch) {
            super.setupAnim(minion, walkPos, walkAmount, age, headYaw, headPitch);
            this.tint = minion.tint();
        }

        @Override
        public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
            super.renderToBuffer(pose, buffer, light, overlay, FastColor.ARGB32.multiply(color, this.tint));
        }
    }
}
