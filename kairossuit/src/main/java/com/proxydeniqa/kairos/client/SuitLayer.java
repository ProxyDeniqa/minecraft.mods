package com.proxydeniqa.kairos.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.proxydeniqa.kairos.KairosMod;
import com.proxydeniqa.kairos.client.SuitGeometry.Part;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.neoforge.client.event.RenderArmEvent;

/** Рисует наноброню поверх игрока, в том числе руку от первого лица. */
public class SuitLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    static final ResourceLocation TEXTURE = KairosMod.id("textures/entity/nanosuit.png");

    public SuitLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AbstractClientPlayer player,
            float limbSwing, float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        float progress = SuitFx.progress(player, partialTick);
        if (progress <= 0 || player.isInvisible()) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        float chest = player.hasItemInSlot(EquipmentSlot.CHEST) ? 0.85F : 0;
        float head = player.hasItemInSlot(EquipmentSlot.HEAD) ? 0.6F : 0;
        float legs = player.hasItemInSlot(EquipmentSlot.FEET) ? 0.85F
                : player.hasItemInSlot(EquipmentSlot.LEGS) ? 0.4F : 0;
        SuitGeometry.Look look = look(player, partialTick, age);
        draw(Part.HEAD, model.head, 0.6F + head, look, stack, buffers, light);
        draw(Part.BODY, model.body, 0.38F + chest, look, stack, buffers, light);
        draw(Part.RIGHT_ARM, model.rightArm, 0.3F + chest, look, stack, buffers, light);
        draw(Part.LEFT_ARM, model.leftArm, 0.3F + chest, look, stack, buffers, light);
        draw(Part.RIGHT_LEG, model.rightLeg, 0.28F + legs, look, stack, buffers, light);
        draw(Part.LEFT_LEG, model.leftLeg, 0.28F + legs, look, stack, buffers, light);
    }

    private static SuitGeometry.Look look(AbstractClientPlayer player, float t, float age) {
        SuitGeometry.Look look = look(SuitFx.motion(player), t, age);
        look.slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        return look;
    }

    static SuitGeometry.Look look(SuitMotion m, float t, float age) {
        SuitGeometry.Look look = new SuitGeometry.Look();
        look.progress = m.progress(t);
        look.blade = m.blade(t);
        look.time = age;
        look.open = m.open(t);
        look.cannon = m.cannon(t);
        look.recoil = m.recoil(t);
        look.ring = m.shield(t);
        look.spin = m.spin(t);
        look.wounds = m.wounds.toArray(new float[0][]);
        return look;
    }

    private static void draw(Part part, ModelPart bone, float grow, SuitGeometry.Look look,
            PoseStack stack, MultiBufferSource buffers, int light) {
        stack.pushPose();
        bone.translateAndRotate(stack);
        emit(part, grow, look, stack, buffers, light);
        stack.popPose();
    }

    private static void emit(Part part, float grow, SuitGeometry.Look look, PoseStack stack,
            MultiBufferSource buffers, int packedLight) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        PoseStack.Pose pose = stack.last();
        int block = LightTexture.block(packedLight);
        int sky = LightTexture.sky(packedLight);
        SuitGeometry.build(part, grow, look, (xyz, uv, nx, ny, nz, shade, glow) -> {
            int light = LightTexture.pack(Math.round(Mth.lerp(glow, block, 15)), sky);
            int c = Math.min(255, Math.round(shade * 255));
            for (int i = 0; i < 4; i++) {
                buffer.addVertex(pose, xyz[i * 3] / 16F, xyz[i * 3 + 1] / 16F, xyz[i * 3 + 2] / 16F)
                        .setColor(c, c, c, 255)
                        .setUv(uv[i * 2], uv[i * 2 + 1])
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(pose, nx, ny, nz);
            }
        });
    }

    static void renderFirstPersonArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        float progress = SuitFx.progress(player, 1);
        if (progress <= 0 || player.isInvisible()) {
            return;
        }
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        PoseStack stack = event.getPoseStack();
        float t = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        SuitGeometry.Look look = look(player, t, player.tickCount + t);
        stack.pushPose();
        // Отдача от выстрела видна и из глаз: рука дёргается назад.
        if (right) {
            stack.translate(0, -0.10F * look.recoil, 0);
        }
        // То же положение, в котором игра рисует обычную руку от первого лица.
        stack.translate((right ? -5 : 5) / 16.0F, (slim ? 2.5F : 2.0F) / 16.0F, 0.0F);
        stack.mulPose(Axis.ZP.rotation(right ? 0.1F : -0.1F));
        emit(right ? Part.RIGHT_ARM : Part.LEFT_ARM, 0.3F, look, stack, event.getMultiBufferSource(),
                event.getPackedLight());
        stack.popPose();
    }
}
