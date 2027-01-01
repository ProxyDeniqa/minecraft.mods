package com.proxydeniqa.mechforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.proxydeniqa.mechforge.HurledBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** Обычный блок в руках магнитов: рисует его сама игра, здесь только вращение. */
public class HurledRenderer extends EntityRenderer<HurledBlock> {
    public HurledRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
    }

    @Override
    public ResourceLocation getTextureLocation(HurledBlock block) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(HurledBlock block, float entityYaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int packedLight) {
        float time = block.tickCount + partialTick + block.getId() * 7;
        stack.pushPose();
        stack.translate(0, 0.5, 0);
        stack.mulPose(Axis.YP.rotationDegrees(time * 7));
        stack.mulPose(Axis.XP.rotationDegrees(time * (block.thrown() ? 19 : 3)));
        stack.translate(-0.5, -0.5, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.state(), stack, buffers, packedLight, OverlayTexture.NO_OVERLAY);
        stack.popPose();
        super.render(block, entityYaw, partialTick, stack, buffers, packedLight);
    }
}
