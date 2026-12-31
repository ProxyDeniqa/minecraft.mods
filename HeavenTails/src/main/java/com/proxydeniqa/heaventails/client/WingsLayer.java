package com.proxydeniqa.heaventails.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.proxydeniqa.heaventails.HeavenTailsMod;
import com.proxydeniqa.heaventails.race.Race;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

public class WingsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation ANGEL = HeavenTailsMod.id("textures/entity/wings.png");
    private static final ResourceLocation DEVIL = HeavenTailsMod.id("textures/entity/devil_wings.png");
    /** Крылья чуть светятся: темнее этого уровня света они не бывают. */
    private static final int MIN_LIGHT = 7;

    public WingsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player,
            float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        if (player.isInvisible() || ClientFlight.state(player).size(partialTick) < 0.02F) {
            return;
        }
        stack.pushPose();
        getParentModel().body.translateAndRotate(stack);
        if (player.hasItemInSlot(EquipmentSlot.CHEST)) {
            stack.translate(0.0F, 0.0F, 1.0F / 16.0F); // поверх нагрудника
        }
        draw(stack, buffers, packedLight, player, partialTick, age);
        stack.popPose();
    }

    /** Рисует оба крыла. Начало координат: шея, Y вниз, лицо в сторону -Z. */
    static void draw(PoseStack stack, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player,
            float partialTick, float age) {
        int block = Math.max(MIN_LIGHT, LightTexture.block(packedLight));
        int sky = LightTexture.sky(packedLight);
        WingState state = ClientFlight.state(player);
        boolean devil = state.kind() == Race.DEVIL;
        float size = state.size(partialTick);
        WingPose pose = state.pose(partialTick, age);
        float radiance = state.radiance(partialTick);
        float flash = state.flash(partialTick);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(devil ? DEVIL : ANGEL));
        PoseStack.Pose last = stack.last();
        int[] side = {1};
        // Крыло растёт из точки крепления на лопатке.
        WingBuilder.Sink sink = (xyz, uv, nx, ny, nz, shade, glow) -> {
            int light = LightTexture.pack(Math.round(Mth.lerp(Math.max(glow * radiance, flash), block, 15)), sky);
            int c = Math.min(255, Math.round(shade * 255));
            for (int i = 0; i < 4; i++) {
                float root = 2 * side[0];
                buffer.addVertex(last, (root + (xyz[i * 3] - root) * size) / 16F,
                                (4.4F + (xyz[i * 3 + 1] - 4.4F) * size) / 16F, (3 + (xyz[i * 3 + 2] - 3) * size) / 16F)
                        .setColor(c, c, c, 255)
                        .setUv(uv[i * 2], uv[i * 2 + 1])
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(last, nx, ny, nz);
            }
        };
        for (side[0] = -1; side[0] <= 1; side[0] += 2) {
            if (devil) {
                DevilWingGeometry.build(side[0], pose, sink);
            } else {
                AngelWingGeometry.build(side[0], pose, sink);
            }
        }
    }
}
