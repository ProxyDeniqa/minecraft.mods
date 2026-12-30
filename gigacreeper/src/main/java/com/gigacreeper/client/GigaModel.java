package com.gigacreeper.client;

import com.gigacreeper.GigaCreeper;
import com.gigacreeper.entity.BossState;
import com.gigacreeper.entity.GigaBoss;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

public class GigaModel extends HierarchicalModel<GigaBoss> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(GigaCreeper.id("giga_boss"), "main");
    public static final ModelLayerLocation SWORD_LAYER = new ModelLayerLocation(GigaCreeper.id("giga_sword"), "main");

    private final ModelPart root, body, torso, chest, head;
    private final ModelPart legR, legL, kneeR, kneeL, armR, armL, foreR, foreL;
    private final ModelPart swordBackR, swordBackL, swordHandR, swordHandL, swordGround;
    private final ModelPart[] grenades = new ModelPart[GigaBoss.MAX_GRENADES];
    /** Кубы тела в случайном порядке: по нему босс рассыпается в пепел в финале. */
    private final List<ModelPart> ashes = new ArrayList<>();
    private int tint = -1;

    public GigaModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        legR = body.getChild("legR");
        legL = body.getChild("legL");
        kneeR = legR.getChild("kneeR");
        kneeL = legL.getChild("kneeL");
        torso = body.getChild("torso");
        chest = torso.getChild("chest");
        head = chest.getChild("head");
        armR = chest.getChild("armR");
        armL = chest.getChild("armL");
        foreR = armR.getChild("foreR");
        foreL = armL.getChild("foreL");
        swordBackR = chest.getChild("swordBackR");
        swordBackL = chest.getChild("swordBackL");
        swordHandR = foreR.getChild("swordHandR");
        swordHandL = foreL.getChild("swordHandL");
        swordGround = root.getChild("swordGround");
        for (int i = 0; i < grenades.length; i++) {
            grenades[i] = (i < 7 ? chest : body).getChild("grenade" + i);
        }
        collect(body, 4);
        collect(torso, 9);
        collect(chest, 28);
        collect(head, 27);
        for (ModelPart leg : new ModelPart[]{legR, legL}) collect(leg, 2);
        for (ModelPart knee : new ModelPart[]{kneeR, kneeL}) collect(knee, 11);
        collect(armR, 9);
        collect(armL, 5);
        collect(foreR, 11);
        collect(foreL, 11);
        RandomSource rnd = RandomSource.create(1337L);
        for (int i = ashes.size() - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            ModelPart tmp = ashes.get(i);
            ashes.set(i, ashes.get(j));
            ashes.set(j, tmp);
        }
    }

    private void collect(ModelPart parent, int count) {
        for (int i = 0; i < count; i++) ashes.add(parent.getChild("b" + i));
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(GigaBoss boss, float walkPos, float walkAmount, float age, float headYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float t = boss.getStateTime(age - boss.tickCount);
        int swords = boss.getSwords();
        int count = boss.getGrenades();
        for (int i = 0; i < grenades.length; i++) grenades[i].visible = i < count;
        animate(boss.getState(), t, age, walkPos, walkAmount, headYaw * Mth.DEG_TO_RAD, headPitch * Mth.DEG_TO_RAD, swords);

        // финал: тело чернеет, потом рассыпается по кубику
        float burn = boss.getState() == BossState.FINALE ? Mth.clamp((t - 45.0F) / 135.0F, 0.0F, 1.0F) : 0.0F;
        float gone = Mth.clamp((burn - 0.25F) / 0.7F, 0.0F, 1.0F) * ashes.size();
        for (int i = 0; i < ashes.size(); i++) ashes.get(i).visible = i >= gone;
        if (burn > 0.0F) for (ModelPart g : grenades) g.visible = false;
        float dark = 1.0F - burn * 0.85F;
        tint = burn <= 0.0F ? -1 : FastColor.ARGB32.colorFromFloat(1.0F, Math.min(1.0F, dark * 1.25F), dark * 0.8F, dark * 0.7F);
    }

    /** Меч горит всё ярче, а тело темнеет, поэтому они красятся по отдельности. */
    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        boolean sword = swordGround.visible;
        swordGround.visible = false;
        root.render(pose, buffer, light, overlay, tint == -1 ? color : FastColor.ARGB32.multiply(color, tint));
        swordGround.visible = sword;
        if (sword) swordGround.render(pose, buffer, light, overlay, color);
    }

    private static float sin(float v) { return Mth.sin(v); }
    private static float cos(float v) { return Mth.cos(v); }
    private static float max(float a, float b) { return Math.max(a, b); }

    /** Кривая по ключам: время, значение, время, значение... со сглаживанием. */
    private static float kf(float t, float... k) {
        if (t <= k[0]) return k[1];
        for (int i = 2; i < k.length; i += 2) {
            if (t < k[i]) {
                float p = (t - k[i - 2]) / (k[i] - k[i - 2]);
                p = p * p * (3.0F - 2.0F * p);
                return k[i - 1] + (k[i + 1] - k[i - 1]) * p;
            }
        }
        return k[k.length - 1];
    }

    private void animate(int state, float t, float age, float walkPos, float walkAmount, float yaw, float pitch, int swords) {
        // ANIM-BEGIN
        boolean armedR = swords >= 1 && swords <= 2;
        boolean armedL = swords == 2;
        swordBackR.visible = swords == 0;
        swordBackL.visible = swords == 0;
        swordHandR.visible = armedR;
        swordHandL.visible = armedL;
        swordGround.visible = swords == 3;
        armR.xScale = 1.22F; armR.yScale = 1.22F; armR.zScale = 1.22F;
        swordHandR.xScale = 0.82F; swordHandR.yScale = 0.82F; swordHandR.zScale = 0.82F;

        // стойка и дыхание
        float br = sin(age * 0.1F);
        chest.y -= br * 0.35F;
        float lean = 0.2F;
        float twist = sin(age * 0.045F) * 0.03F;
        float side = 0.0F;
        float headX = pitch - 0.2F;
        float drop = 0.0F;
        float legRx = 0.0F, legLx = 0.0F, kneeRx = 0.08F, kneeLx = 0.08F, spread = 0.09F;
        float aRx = -0.15F + br * 0.03F, aRy = 0.0F, aRz = 0.42F, fRx = armedR ? -1.0F : -0.45F;
        float aLx = -0.15F + br * 0.03F, aLy = 0.0F, aLz = -0.42F, fLx = armedL ? -1.0F : -0.45F;

        // ходьба
        float w = cos(walkPos * 0.45F) * walkAmount;
        legRx += w * 0.75F;
        legLx -= w * 0.75F;
        kneeRx += max(0.0F, -sin(walkPos * 0.45F)) * walkAmount * 0.9F;
        kneeLx += max(0.0F, sin(walkPos * 0.45F)) * walkAmount * 0.9F;
        aRx -= w * 0.4F;
        aLx += w * 0.4F;
        twist += w * 0.12F;
        lean += walkAmount * 0.08F;

        if (state == BossState.THROW) {
            aRx = kf(t, 0F, aRx, 6F, -0.75F, 8F, -0.75F, 12F, -2.7F, 15F, -0.9F, 22F, aRx);
            aRy = kf(t, 0F, 0F, 6F, -0.75F, 8F, -0.75F, 12F, 0.3F, 15F, -0.4F, 22F, 0F);
            aRz = kf(t, 0F, aRz, 6F, 0.1F, 12F, 0.35F, 22F, aRz);
            fRx = kf(t, 0F, fRx, 6F, -1.75F, 8F, -1.75F, 12F, -1.0F, 15F, -0.2F, 22F, fRx);
            twist += kf(t, 0F, 0F, 6F, 0.1F, 12F, 0.45F, 15F, -0.45F, 22F, 0F);
            lean += kf(t, 0F, 0F, 12F, -0.2F, 15F, 0.3F, 22F, 0F);
        } else if (state == BossState.FAN) {
            aRx = kf(t, 0F, aRx, 8F, -0.8F, 12F, -0.8F, 18F, -2.5F, 23F, -1.2F, 34F, aRx);
            aLx = kf(t, 0F, aLx, 8F, -0.8F, 12F, -0.8F, 18F, -2.5F, 23F, -1.2F, 34F, aLx);
            aRy = kf(t, 0F, 0F, 8F, -0.75F, 12F, -0.75F, 18F, 0F);
            aLy = kf(t, 0F, 0F, 8F, 0.75F, 12F, 0.75F, 18F, 0F);
            aRz = kf(t, 0F, aRz, 8F, 0.1F, 18F, 0.7F, 23F, 1.15F, 34F, aRz);
            aLz = kf(t, 0F, aLz, 8F, -0.1F, 18F, -0.7F, 23F, -1.15F, 34F, aLz);
            fRx = kf(t, 0F, fRx, 8F, -1.75F, 12F, -1.75F, 18F, -1.0F, 23F, -0.1F, 34F, fRx);
            fLx = kf(t, 0F, fLx, 8F, -1.75F, 12F, -1.75F, 18F, -1.0F, 23F, -0.1F, 34F, fLx);
            lean += kf(t, 0F, 0F, 18F, -0.35F, 23F, 0.35F, 34F, 0F);
        } else if (state == BossState.PUNCH) {
            aRx = kf(t, 0F, aRx, 6F, 0.5F, 9F, -1.6F, 18F, aRx);
            aRz = kf(t, 0F, aRz, 6F, 0.6F, 9F, 0.0F, 18F, aRz);
            fRx = kf(t, 0F, fRx, 6F, -1.9F, 9F, -0.05F, 18F, fRx);
            twist += kf(t, 0F, 0F, 6F, 0.6F, 9F, -0.7F, 18F, 0F);
            lean += kf(t, 0F, 0F, 9F, 0.25F, 18F, 0F);
        } else if (state == BossState.LEAP) {
            drop = kf(t, 0F, 0F, 8F, 7F, 12F, 0F);
            legRx = kf(t, 0F, 0F, 8F, -0.9F, 12F, 0.3F, 20F, -0.7F);
            legLx = kf(t, 0F, 0F, 8F, -0.9F, 12F, 0.1F, 20F, -0.4F);
            kneeRx = kf(t, 0F, 0F, 8F, 1.6F, 12F, 0.3F, 20F, 1.3F);
            kneeLx = kf(t, 0F, 0F, 8F, 1.6F, 12F, 0.3F, 20F, 0.9F);
            aRx = kf(t, 0F, aRx, 8F, 0.7F, 14F, -2.9F);
            aLx = kf(t, 0F, aLx, 8F, 0.7F, 14F, -2.9F);
            lean += kf(t, 0F, 0F, 8F, 0.4F, 14F, -0.3F);
        } else if (state == BossState.SLAM) {
            drop = kf(t, 0F, 8F, 6F, 8F, 16F, 0F);
            legRx = kf(t, 0F, -1.1F, 6F, -1.1F, 16F, 0F);
            legLx = kf(t, 0F, -0.9F, 6F, -0.9F, 16F, 0F);
            kneeRx = kf(t, 0F, 1.8F, 6F, 1.8F, 16F, 0F);
            kneeLx = kf(t, 0F, 1.6F, 6F, 1.6F, 16F, 0F);
            aRx = kf(t, 0F, -1.2F, 6F, -0.9F, 16F, aRx);
            aLx = kf(t, 0F, -1.2F, 6F, -0.9F, 16F, aLx);
            fRx = kf(t, 0F, -0.1F, 16F, fRx);
            fLx = kf(t, 0F, -0.1F, 16F, fLx);
            lean += kf(t, 0F, 0.7F, 6F, 0.6F, 16F, 0F);
        } else if (state == BossState.REGROW) {
            // выдохся: опускается на колено, шашки отрастают
            drop = kf(t, 0F, 0F, 8F, 9F, 50F, 9F, 60F, 0F);
            legRx = kf(t, 0F, 0F, 8F, 0.1F, 50F, 0.1F, 60F, 0F);
            kneeRx = kf(t, 0F, 0F, 8F, 1.45F, 50F, 1.45F, 60F, 0F);
            legLx = kf(t, 0F, 0F, 8F, -1.35F, 50F, -1.35F, 60F, 0F);
            kneeLx = kf(t, 0F, 0F, 8F, 1.35F, 50F, 1.35F, 60F, 0F);
            lean += kf(t, 0F, 0F, 8F, 0.35F, 50F, 0.35F, 60F, 0F) + sin(age * 0.45F) * 0.04F;
            aLx = kf(t, 0F, aLx, 8F, -0.9F, 50F, -0.9F, 60F, aLx);
            headX += kf(t, 0F, 0F, 8F, 0.35F, 50F, 0.35F, 60F, 0F);
        } else if (state == BossState.TRANSITION) {
            // тянется за спину, выхватывает мечи, ревёт
            aRx = kf(t, 0F, aRx, 14F, -3.0F, 22F, -3.0F, 30F, -1.7F, 38F, -0.5F, 60F, -0.5F, 70F, aRx);
            aLx = kf(t, 0F, aLx, 14F, -3.0F, 22F, -3.0F, 30F, -1.7F, 38F, -0.5F, 60F, -0.5F, 70F, aLx);
            aRz = kf(t, 0F, aRz, 14F, 0.15F, 22F, 0.15F, 30F, 0.8F, 38F, 1.15F, 60F, 1.15F, 70F, aRz);
            aLz = kf(t, 0F, aLz, 14F, -0.15F, 22F, -0.15F, 30F, -0.8F, 38F, -1.15F, 60F, -1.15F, 70F, aLz);
            fRx = kf(t, 0F, fRx, 14F, -1.9F, 22F, -1.9F, 30F, -0.6F, 38F, -1.0F);
            fLx = kf(t, 0F, fLx, 14F, -1.9F, 22F, -1.9F, 30F, -0.6F, 38F, -1.0F);
            lean += kf(t, 0F, 0F, 14F, 0.25F, 30F, 0.1F, 40F, -0.4F, 60F, -0.4F, 70F, 0F);
            headX += kf(t, 30F, 0F, 40F, -0.35F, 60F, -0.35F, 70F, 0F);
            side = kf(t, 36F, 0F, 40F, 1F, 60F, 1F, 64F, 0F) * sin(age * 2.2F) * 0.03F;
        } else if (state == BossState.COMBO) {
            aRx = kf(t, 0F, aRx, 6F, -1.4F, 10F, -1.3F, 16F, aRx);
            aRy = kf(t, 0F, 0F, 6F, 0.9F, 10F, -1.0F, 16F, 0F);
            fRx = kf(t, 0F, fRx, 6F, -0.6F, 10F, -0.2F, 16F, fRx);
            if (armedL) {
                aLx = kf(t, 10F, aLx, 16F, -1.4F, 20F, -1.3F, 28F, aLx);
                aLy = kf(t, 10F, 0F, 16F, -0.9F, 20F, 1.0F, 28F, 0F);
                fLx = kf(t, 10F, fLx, 16F, -0.6F, 20F, -0.2F, 28F, fLx);
                twist += kf(t, 0F, 0F, 6F, 0.6F, 10F, -0.6F, 16F, -0.7F, 20F, 0.6F, 28F, 0F);
            } else {
                aRx = kf(t, 0F, aRx, 6F, -1.4F, 10F, -1.3F, 16F, -2.6F, 20F, -0.9F, 28F, aRx);
                aRy = kf(t, 0F, 0F, 6F, 0.9F, 10F, -1.0F, 16F, 0F);
                twist += kf(t, 0F, 0F, 6F, 0.6F, 10F, -0.6F, 16F, 0.3F, 20F, -0.3F, 28F, 0F);
            }
            lean += kf(t, 0F, 0F, 10F, 0.2F, 20F, 0.2F, 28F, 0F);
        } else if (state == BossState.CLEAVE) {
            aRx = kf(t, 0F, aRx, 11F, -2.9F, 13F, -2.9F, 16F, -0.8F, 22F, -0.8F, 30F, aRx);
            aRz = kf(t, 0F, aRz, 11F, 0.15F, 22F, 0.15F, 30F, aRz);
            fRx = kf(t, 0F, fRx, 11F, -0.7F, 13F, -0.7F, 16F, -0.05F, 22F, -0.05F, 30F, fRx);
            if (armedL) {
                aLx = kf(t, 0F, aLx, 11F, -2.9F, 13F, -2.9F, 16F, -0.8F, 22F, -0.8F, 30F, aLx);
                aLz = kf(t, 0F, aLz, 11F, -0.15F, 22F, -0.15F, 30F, aLz);
                fLx = kf(t, 0F, fLx, 11F, -0.7F, 13F, -0.7F, 16F, -0.05F, 22F, -0.05F, 30F, fLx);
            }
            lean += kf(t, 0F, 0F, 13F, -0.35F, 16F, 0.55F, 22F, 0.5F, 30F, 0F);
            drop = kf(t, 13F, 0F, 16F, 3F, 22F, 3F, 30F, 0F);
            legRx = kf(t, 13F, 0F, 16F, 0.5F, 22F, 0.5F, 30F, 0F);
            legLx = kf(t, 13F, 0F, 16F, -0.6F, 22F, -0.6F, 30F, 0F);
            kneeLx = kf(t, 13F, 0F, 16F, 0.7F, 22F, 0.7F, 30F, 0F);
        } else if (state == BossState.BACKSTAB) {
            aRx = kf(t, 0F, -2.6F, 12F, -2.8F, 15F, -0.9F, 24F, aRx);
            aRy = kf(t, 0F, 0.5F, 12F, 0.6F, 15F, -0.6F, 24F, 0F);
            fRx = kf(t, 0F, -1.2F, 12F, -1.2F, 15F, -0.1F, 24F, fRx);
            twist += kf(t, 0F, 0.5F, 12F, 0.55F, 15F, -0.6F, 24F, 0F);
            lean += kf(t, 12F, 0F, 15F, 0.35F, 24F, 0F);
        } else if (state == BossState.SUMMON) {
            aRx = kf(t, 0F, aRx, 12F, -2.6F, 20F, -2.6F, 30F, aRx);
            aLx = kf(t, 0F, aLx, 12F, -2.6F, 20F, -2.6F, 30F, aLx);
            aRz = kf(t, 0F, aRz, 12F, 0.6F, 20F, 0.6F, 30F, aRz);
            aLz = kf(t, 0F, aLz, 12F, -0.6F, 20F, -0.6F, 30F, aLz);
            fRx = kf(t, 0F, fRx, 12F, -0.5F, 20F, -0.5F, 30F, fRx);
            fLx = kf(t, 0F, fLx, 12F, -0.5F, 20F, -0.5F, 30F, fLx);
            lean += kf(t, 0F, 0F, 12F, -0.3F, 20F, -0.3F, 30F, 0F);
            headX += kf(t, 0F, 0F, 12F, -0.4F, 20F, -0.4F, 30F, 0F);
        } else if (state == BossState.SWORD_THROW) {
            aLx = kf(t, 0F, aLx, 14F, -2.9F, 24F, -3.0F, 27F, -0.9F, 40F, aLx);
            aLz = kf(t, 0F, aLz, 14F, -0.5F, 24F, -0.5F, 27F, 0.1F, 40F, aLz);
            fLx = kf(t, 0F, fLx, 14F, -1.0F, 24F, -1.1F, 27F, -0.1F, 40F, fLx);
            twist += kf(t, 0F, 0F, 14F, -0.55F, 24F, -0.6F, 27F, 0.6F, 40F, 0F);
            lean += kf(t, 0F, 0F, 14F, -0.3F, 24F, -0.35F, 27F, 0.45F, 40F, 0F);
            legLx = kf(t, 0F, 0F, 14F, 0.4F, 27F, -0.5F, 40F, 0F);
            legRx = kf(t, 0F, 0F, 14F, -0.4F, 27F, 0.4F, 40F, 0F);
        } else if (state == BossState.FINALE) {
            // падает на колени, вонзает меч перед собой и отдаёт ему тело
            float k = kf(t, 0F, 0F, 14F, 1F);
            drop = 9.5F * k;
            legRx = 0.05F * k; legLx = 0.05F * k;
            kneeRx = 1.52F * k; kneeLx = 1.52F * k;
            spread = 0.09F + 0.1F * k;
            twist = 0.0F;
            lean = kf(t, 0F, 0.2F, 14F, -0.1F, 24F, -0.25F, 30F, 0.42F, 60F, 0.35F, 120F, 0.5F);
            headX = kf(t, 0F, -0.2F, 24F, -0.5F, 30F, 0.3F, 60F, 0.45F);
            yaw = 0.0F;
            aRx = kf(t, 0F, -0.2F, 24F, -2.6F, 30F, -1.25F, 60F, -1.2F);
            aLx = kf(t, 0F, -0.2F, 24F, -2.6F, 30F, -1.3F, 60F, -1.25F);
            aRy = kf(t, 0F, 0F, 24F, -0.35F, 30F, -0.55F);
            aLy = kf(t, 0F, 0F, 24F, 0.4F, 30F, 0.75F);
            aRz = kf(t, 0F, 0.42F, 24F, 0.1F, 30F, 0.05F);
            aLz = kf(t, 0F, -0.42F, 24F, -0.1F, 30F, -0.05F);
            fRx = kf(t, 0F, -1.0F, 24F, -0.9F, 30F, -0.35F);
            fLx = kf(t, 0F, -0.4F, 24F, -0.9F, 30F, -0.35F);
            float power = kf(t, 50F, 0F, 200F, 1F);
            side = power * sin(age * 2.6F) * 0.03F;
            float s = 1.0F + power * 0.25F + power * sin(t * t * 0.004F) * 0.06F;
            swordGround.xScale = s; swordGround.zScale = s;
            swordGround.yScale = 1.0F + power * 0.08F;
        }

        body.y += drop;
        body.zRot = side;
        torso.xRot = lean;
        torso.yRot = twist;
        head.xRot = headX - max(0.0F, lean - 0.2F) * 0.5F;
        head.yRot = yaw - twist;
        legR.xRot = legRx; legR.zRot = spread; kneeR.xRot = kneeRx;
        legL.xRot = legLx; legL.zRot = -spread; kneeL.xRot = kneeLx;
        armR.xRot = aRx - lean * 0.5F; armR.yRot = aRy; armR.zRot = aRz; foreR.xRot = fRx;
        armL.xRot = aLx - lean * 0.5F; armL.yRot = aLy; armL.zRot = aLz; foreL.xRot = fLx;
        // ANIM-END
    }
}
