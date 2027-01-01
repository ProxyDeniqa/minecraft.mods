package com.proxydeniqa.kairos.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.player.Player;

/** Вызывается из миксинов: меняет обычную позу игрока на позу костюма. */
public final class SuitPose {
    private static final float RAD = (float) Math.PI / 180;

    public static void limbs(HumanoidModel<?> model, Player player, float age, float headYaw, float headPitch) {
        // Возраст ровно 0 игра передаёт только для руки от первого лица.
        if (age == 0 || SuitFx.progress(player, 1) <= 0) {
            return;
        }
        SuitMotion m = SuitFx.motion(player);
        ModelPart[] parts = {model.head, model.body, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
        for (int i = 0; i < 6; i++) {
            m.live[i][0] = parts[i].xRot;
            m.live[i][1] = parts[i].yRot;
            m.live[i][2] = parts[i].zRot;
        }
        if (!player.isPassenger() && !player.isSleeping()) {
            float t = Math.max(0, Math.min(1, age - player.tickCount));
            m.pose(m.live, t, age, headYaw * RAD, headPitch * RAD, model.attackTime > 0);
            for (int i = 0; i < 6; i++) {
                parts[i].xRot = m.live[i][0];
                parts[i].yRot = m.live[i][1];
                parts[i].zRot = m.live[i][2];
            }
            model.hat.copyFrom(model.head);
        }
        m.liveAge = age;
    }

    /** Наклон всего тела. Стек уже повёрнут по направлению тела, ось Y вверх, лицо в сторону -Z. */
    public static void body(Player player, PoseStack stack, float t) {
        if (SuitFx.progress(player, 1) <= 0 || player.isPassenger() || player.isSleeping()) {
            return;
        }
        float[] root = SuitFx.motion(player).root(t);
        if (Math.abs(root[0]) + Math.abs(root[1]) + Math.abs(root[2]) < 0.01F) {
            return;
        }
        stack.translate(0, SuitMotion.PIVOT, 0);
        stack.mulPose(Axis.XP.rotationDegrees(-root[0]));
        stack.mulPose(Axis.ZP.rotationDegrees(root[1]));
        stack.translate(0, -SuitMotion.PIVOT - root[2] / 16, 0);
    }

    private SuitPose() {}
}
