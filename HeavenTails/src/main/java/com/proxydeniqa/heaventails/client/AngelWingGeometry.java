package com.proxydeniqa.heaventails.client;

import static com.proxydeniqa.heaventails.client.WingPose.cos;
import static com.proxydeniqa.heaventails.client.WingPose.lerp;
import static com.proxydeniqa.heaventails.client.WingPose.sin;

/**
 * Ангельское крыло: три кости с суставами, на них отдельные перья-бруски в несколько слоёв.
 * Каждое перо поворачивается само, поэтому крыло складывается веером, как у птицы.
 * Не зависит от Minecraft. Координаты в пикселях скина относительно шеи: X в сторону, Y вниз, Z назад.
 */
public final class AngelWingGeometry extends WingBuilder {
    /** Длины костей: плечо, предплечье, кисть. */
    private static final float[] BONES = {9.0F, 9.5F, 7.0F};
    /** Толщина костей. */
    private static final float[] THICK = {1.7F, 1.4F, 1.0F};
    /** Углы костей в плоскости крыла: минус = вверх, 90 = вниз. */
    private static final float[] FOLDED = {-64, 26, 82};
    private static final float[] OPEN = {-46, -16, 14};

    private final float[][] joints = new float[4][];
    private final float[] lift = new float[3];
    private final float[] turn = new float[3];

    private AngelWingGeometry(int side, WingPose pose, Sink sink) {
        super(side, pose, sink);
    }

    /** @param side 1 = левое крыло игрока, -1 = правое */
    public static void build(int side, WingPose pose, Sink sink) {
        new AngelWingGeometry(side, pose, sink).build();
    }

    private void build() {
        float open = pose.spread();
        lift[0] = pose.shoulder();
        lift[1] = lift[0] + pose.elbow();
        lift[2] = lift[1] + pose.wrist();
        joints[0] = new float[] {2.0F, 4.4F, 3.0F};
        for (int i = 0; i < 3; i++) {
            turn[i] = lerp(FOLDED[i], OPEN[i], open) - pose.raise();
            float[] d = direction(turn[i], lift[i]);
            joints[i + 1] = add(joints[i], d, BONES[i]);
        }
        for (int i = 0; i < 3; i++) {
            bone(i);
        }
        shoulderBlade();
        longFeathers(14);
        // Два яруса кроющих перьев с обеих сторон: средние и малые.
        for (int face = -1; face <= 1; face += 2) {
            coverts(8, 8.2F, 4.2F, 0.3F, face * 0.5F, face, 12, 10);
            coverts(8, 4.4F, 4.0F, -0.4F, face * 0.8F, face, 16, 8);
        }
        crest(7);
        thumb();
    }

    /** Мантия из перьев на лопатке: крыло вырастает из спины, а не висит рядом. */
    private void shoulderBlade() {
        float[] down = {0, 1, 0};
        float[] out = {1, 0, 0};
        float[] back = {0, 0, 1};
        box(new float[] {2.3F, 2.4F, 2.6F}, down, out, back, 3.6F, 2.6F, 1.4F, 20, 0, 8, 8, 1.0F, 0, true);
        plume(new float[] {2.9F, 4.2F, 2.7F}, tilt(down, out, 10), tilt(out, down, -10), back, 5.6F, 2.8F, 0.5F, 12, 10, 0.98F);
        plume(new float[] {1.6F, 3.4F, 2.9F}, tilt(down, out, -4), tilt(out, down, 4), back, 4.6F, 2.6F, 0.5F, 16, 8, 1.0F);
    }

    /** Мягкий верхний край: короткие перья, уложенные вдоль костей к кончику. */
    private void crest(int count) {
        for (int i = 0; i < count; i++) {
            float t = (i + 0.2F) / count * 0.92F;
            float theta = liftAt(t);
            float angle = turnAt(t) + 9;
            float[] d = direction(angle, theta);
            float[] w = across(angle, theta);
            float[] p = add(add(along(t), w, -lerp(0.7F, 0.4F, t)), d, -1);
            plume(p, d, normal(theta), w, 6.6F * lerp(1, 0.75F, t) * lerp(0.6F, 1, pose.spread()), lerp(1.9F, 1.2F, t), 0.6F, 16, 8, 1.0F);
        }
    }

    /** «Большой палец» птицы: пара перьев на запястье, раскрывается вместе с крылом. */
    private void thumb() {
        for (int i = 0; i < 2; i++) {
            float angle = turn[2] - lerp(-4, 16 - i * 9, pose.spread());
            float[] d = direction(angle, lift[2]);
            float[] n = normal(lift[2]);
            plume(add(joints[2], n, 0.25F - i * 0.5F), d, across(angle, lift[2]), n, 7.5F - i * 1.5F, 2.0F, 0.4F, 12, 10, 1.0F);
        }
    }

    private void bone(int i) {
        float[] d = direction(turn[i], lift[i]);
        float[] w = across(turn[i], lift[i]);
        float[] n = normal(lift[i]);
        float thick = THICK[i];
        // Небольшой запас по краям закрывает сустав при сгибе.
        box(add(joints[i], d, -thick * 0.35F), d, w, n, BONES[i] + thick * 0.7F, thick, thick * 0.95F, 20, 0, 8, 8, 1.0F, 0, true);
    }

    private void longFeathers(int count) {
        float open = pose.spread();
        for (int i = 0; i < count; i++) {
            float t = (i + 0.6F) / count;
            float grow = Math.min(1, 0.55F + t * 1.5F);
            float length = (t < 0.6F ? lerp(10, 13.5F, t / 0.6F) : 13.5F + 12.0F * sin((t - 0.6F) / 0.4F * 2.3F))
                    * grow * lerp(0.66F, 1, open) * lerp(1, 0.86F, pose.wrap());
            float opened = t < 0.6F ? lerp(100, 68, t / 0.6F) : lerp(68, -6, (t - 0.6F) / 0.4F);
            // В сложенном виде кончики сходятся за ногами, получается силуэт сердца.
            float closed = lerp(92, 101, t);
            // Щит: перья свисают плотной завесой и перекрывают просвет посередине.
            float angle = lerp(lerp(closed, opened, open), lerp(94, 66, t), pose.wrap()) - pose.raise();
            float layer = (i % 2 == 0 ? -0.16F : 0.16F) + (t - 0.5F) * 0.2F;
            int gold = t < 0.5F ? 0 : t < 0.75F ? 1 : 2;
            feather(t, length, lerp(3.7F, 3.0F, t), angle, layer, gold, i % 2 == 0 ? 1.0F : 0.97F);
        }
    }

    private void coverts(int count, float length, float width, float back, float layer, int face, int u, int rows) {
        for (int i = 0; i < count; i++) {
            float t = (i + 0.6F) / count * 0.96F;
            float grow = Math.min(1, 0.6F + t * 2) * lerp(1, 0.82F, t);
            float opened = t < 0.6F ? lerp(98, 66, t / 0.6F) : lerp(66, 14, (t - 0.6F) / 0.4F);
            float angle = lerp(lerp(lerp(94, 98, t), opened, pose.spread()), lerp(94, 70, t), pose.wrap()) - pose.raise();
            float theta = liftAt(t);
            float[] flat = direction(angle, theta);
            float[] up = normal(theta);
            float[] p = add(add(along(t), flat, back), up, layer + face * i * 0.02F);
            // Каждое перо чуть повёрнуто и ложится краем на соседнее, поэтому ряд гладкий.
            float[] w = across(angle, theta);
            float[] n = tilt(up, w, -face * 5);
            w = tilt(w, up, face * 5);
            plume(p, tilt(flat, n, face * 3), w, tilt(n, flat, -face * 3), length * grow, width, 0.4F, u, rows, 1.0F);
        }
    }

    /** Малое перо: брусок и более узкий конец, чтобы край читался круглым. */
    private void plume(float[] p, float[] d, float[] w, float[] n, float length, float width, float thick,
            int u, int rows, float shade) {
        float body = length * 0.8F;
        box(p, d, w, n, body, width, thick, u, 0, 4, rows - 2, shade, 0, false);
        box(add(p, d, body - 0.1F), d, w, n, length - body + 0.1F, width * 0.62F, thick * 0.9F, u + 1, rows - 2, 2, 2,
                shade, 0, false);
    }

    /** Маховое перо из четырёх брусков: гнётся посередине и сужается ступеньками к светящемуся кончику. */
    private void feather(float t, float length, float width, float angle, float layer, int gold, float shade) {
        float theta = liftAt(t);
        float[] flatAcross = across(angle, theta);
        float[] n = tilt(normal(theta), flatAcross, -5);
        float[] d = direction(angle, theta);
        float[] w = tilt(flatAcross, normal(theta), 5);
        float[] p = add(along(t), normal(theta), layer);
        float bend = pose.flex() * lerp(25, 80, t);
        float curl = pose.spread() * lerp(1, 8, t);
        float light = gold * 0.5F;
        int u = gold * 4;
        box(p, d, w, n, length * 0.5F + 0.2F, width, 0.45F, u, 0, 4, 12, shade, 0, false);
        p = add(p, d, length * 0.5F);
        float[] d2 = tilt(tilt(d, n, bend), w, curl);
        float[] n2 = tilt(n, d, -bend);
        float[] w2 = tilt(w, d, -curl);
        box(p, d2, w2, n2, length * 0.3F + 0.1F, width, 0.42F, u, 12, 4, 7, shade, light * 0.35F, false);
        p = add(p, d2, length * 0.3F);
        float[] d3 = tilt(d2, n2, bend * 0.6F);
        float[] n3 = tilt(n2, d2, -bend * 0.6F);
        box(p, d3, w2, n3, length * 0.12F + 0.1F, width * 0.8F, 0.38F, u, 19, 4, 3, shade, light * 0.8F, false);
        box(add(p, d3, length * 0.12F), d3, w2, n3, length * 0.08F, width * 0.48F, 0.34F, u + 1, 22, 2, 2, shade, light, false);
    }

    private float turnAt(float t) {
        float s = Math.max(0, Math.min(2, t * 3 - 0.5F));
        int i = Math.min(1, (int) s);
        return lerp(turn[i], turn[i + 1], s - i);
    }

    /** Точка на костях: t идёт от плеча (0) до кончика (1). */
    private float[] along(float t) {
        float s = Math.min(t * 3, 2.9999F);
        int i = (int) s;
        return add(joints[i], direction(turn[i], lift[i]), BONES[i] * (s - i));
    }

    private float liftAt(float t) {
        float s = Math.max(0, Math.min(2, t * 3 - 0.5F));
        int i = Math.min(1, (int) s);
        return lerp(lift[i], lift[i + 1], s - i);
    }
}
