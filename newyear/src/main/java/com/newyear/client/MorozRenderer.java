package com.newyear.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.newyear.NewYear;
import com.newyear.entity.DedMoroz;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;

public class MorozRenderer extends MobRenderer<DedMoroz, HumanoidModel<DedMoroz>> {
    private static final ResourceLocation TEXTURE = NewYear.id("textures/entity/moroz.png");

    public MorozRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ClientSetup.MOROZ)), 0.5F);
        this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    protected void scale(DedMoroz moroz, PoseStack pose, float partial) {
        pose.scale(1.08F, 1.08F, 1.08F);
    }

    @Override
    public ResourceLocation getTextureLocation(DedMoroz moroz) {
        return TEXTURE;
    }
}
