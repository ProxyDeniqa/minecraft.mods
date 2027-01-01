package com.proxydeniqa.deepwell.client;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import com.proxydeniqa.deepwell.Beast;
import com.proxydeniqa.deepwell.DeepwellMod;
import com.proxydeniqa.mechforge.client.Rig;
import com.proxydeniqa.mechforge.client.fx.Chips;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Рисует любого зверя: тело из файла, поза из Gait. */
final class BeastRenderer extends EntityRenderer<Beast> {
    private static final Map<String, Anatomy> BODIES = new HashMap<>();

    BeastRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.8F;
        BODIES.clear(); // F3+T перечитывает тела
    }

    static Anatomy body(String name) {
        return BODIES.computeIfAbsent(name, one -> {
            ResourceLocation file = DeepwellMod.id("bodies/" + one + ".json");
            try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
                return Anatomy.read(new Gson().fromJson(reader, Map.class));
            } catch (Exception e) {
                LogUtils.getLogger().error("deepwell: body {} did not load", file, e);
                return new Anatomy();
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(Beast beast) {
        return DeepwellMod.id("textures/entity/" + beast.nature.name() + ".png");
    }

    @Override
    public void render(Beast beast, float entityYaw, float t, PoseStack stack, MultiBufferSource buffers, int packedLight) {
        if (!(beast.motion instanceof Gait gait)) {
            return;
        }
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(t, beast.yBodyRotO, beast.yBodyRot)));
        stack.scale(0.125F, 0.125F, 0.125F);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(beast)));
        double far = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceTo(beast.position()) * (Chips.light ? 2 : 1);
        Flesh.draw(body(beast.nature.name()), gait.pose(t), beast.getBbWidth() / 2, far < 26 ? 0 : far < 60 ? 1 : 2, sink(buffer, stack.last(), packedLight, beast.hurtTime > 0 && beast.isAlive()));
        stack.popPose();
        super.render(beast, entityYaw, t, stack, buffers, packedLight);
    }

    private static Rig.Sink sink(VertexConsumer buffer, PoseStack.Pose pose, int packedLight, boolean hurt) {
        int block = LightTexture.block(packedLight), sky = LightTexture.sky(packedLight);
        int overlay = OverlayTexture.pack(0, hurt);
        return (xyz, uv, nx, ny, nz, shade, glow, paint) -> {
            boolean lit = glow > 0.05F;
            int light = lit ? LightTexture.pack(Math.round(Mth.lerp(Math.min(1, glow), block, 15)), sky) : packedLight;
            int c = Math.min(255, Math.round(255 * (lit ? 0.35F + 0.65F * Math.min(1, shade) : shade)));
            for (int i = 0; i < 4; i++) {
                buffer.addVertex(pose, xyz[i * 3], xyz[i * 3 + 1], xyz[i * 3 + 2]).setColor(c, c, c, 255).setUv(uv[i * 2], uv[i * 2 + 1]).setOverlay(overlay).setLight(light)
                        .setNormal(pose, lit ? 0 : nx, lit ? 1 : ny, lit ? 0 : nz);
            }
        };
    }
}
