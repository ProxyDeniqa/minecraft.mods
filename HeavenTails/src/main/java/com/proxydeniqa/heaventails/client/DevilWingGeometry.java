package com.proxydeniqa.heaventails.client;

import static com.proxydeniqa.heaventails.client.WingPose.lerp;
import static com.proxydeniqa.heaventails.client.WingPose.sin;

/**
 * Дьявольское крыло: рука, четыре костяных пальца с когтями и тонкая перепонка между ними.
 * При взмахе перепонка надувается, а в покое пальцы собираются вместе, как у летучей мыши.
 */
public final class DevilWingGeometry extends WingBuilder {
    private static final float[] BONES = {8.0F, 11.0F};
    private static final float[] FOLDED = {-66, -4};
    private static final float[] OPEN = {-50, -20};
    private static final float[] FINGER_LENGTH = {27, 25, 21, 16.5F};
    private static final float[] FINGER_OPEN = {-14, 16, 46, 76};
    private static final float[] FINGER_FOLDED = {83, 89, 95, 101};
    private static final float[] FINGER_SHIELD = {40, 62, 84, 106};
    /** Точка на пояснице, к которой крепится перепонка. */
    private static final float[] HIP = {1.6F, 12.0F, 2.5F};
    /** Глубина вырезов между пальцами. */
    private static final float SCALLOP = 0.27F;

    private final float[] lift = new float[2];
    private final float[] turn = new float[2];
    private final float[][] joints = new float[3][];
    /** Каждый палец как ломаная: запястье, сустав, кончик. */
    private final float[][][] fingers = new float[4][3][];

    private DevilWingGeometry(int side, WingPose pose, Sink sink) {
        super(side, pose, sink);
    }

    /** @param side 1 = левое крыло игрока, -1 = правое */
    public static void build(int side, WingPose pose, Sink sink) {
        new DevilWingGeometry(side, pose, sink).build();
    }

    private void build() {
        float open = pose.spread();
        lift[0] = pose.shoulder();
        lift[1] = lift[0] + pose.elbow();
        joints[0] = new float[] {2.0F, 4.2F, 2.8F};
        for (int i = 0; i < 2; i++) {
            turn[i] = lerp(FOLDED[i], OPEN[i], open) - pose.raise();
            joints[i + 1] = add(joints[i], direction(turn[i], lift[i]), BONES[i]);
        }
        box(new float[] {2.2F, 2.6F, 2.5F}, new float[] {0, 1, 0}, new float[] {1, 0, 0}, new float[] {0, 0, 1},
                3.4F, 2.4F, 1.4F, 0, 0, 4, 8, 1, 0, true);
        arm(0, 1.9F);
        arm(1, 1.5F);
        for (int k = 0; k < 4; k++) {
            finger(k);
        }
        for (int k = 0; k < 3; k++) {
            membrane(k);
        }
        innerMembrane();
        // Коготь на запястье и шип на локте.
        claw(joints[2], turn[1] - lerp(20, 62, open), lift[1], 5.2F, 1.3F, 22);
        claw(joints[1], turn[0] - 28, lift[0], 3.0F, 1.1F, 14);
    }

    private void arm(int i, float thick) {
        box(add(joints[i], direction(turn[i], lift[i]), -thick * 0.35F), direction(turn[i], lift[i]),
                across(turn[i], lift[i]), normal(lift[i]), BONES[i] + thick * 0.7F, thick, thick, 0, 0, 4, 12, 1, 0, true);
    }

    private void finger(int k) {
        float open = pose.spread();
        float theta = lift[1] + pose.wrist() * (1 - k * 0.22F);
        float angle = lerp(lerp(FINGER_FOLDED[k], FINGER_OPEN[k], open), FINGER_SHIELD[k], pose.wrap()) - pose.raise();
        float length = FINGER_LENGTH[k] * lerp(0.84F, 1, open) * lerp(1, 0.88F, pose.wrap());
        float[] n = normal(theta);
        float[] d = direction(angle, theta);
        float[] w = across(angle, theta);
        // Сложенные пальцы лежат рядом, а не друг в друге.
        float[] p = add(joints[2], n, (k - 1.5F) * 0.45F * (1 - open));
        fingers[k][0] = p;
        box(p, d, w, n, length * 0.45F + 0.3F, 1.0F, 1.0F, 0, 0, 4, 12, 1, 0, false);
        p = add(p, d, length * 0.45F);
        fingers[k][1] = p;
        // Сустав заметен узелком.
        box(add(p, d, -0.6F), d, w, n, 1.2F, 1.4F, 1.4F, 0, 12, 4, 2, 1, 0, true);
        float bend = pose.flex() * 45;
        float curl = lerp(3, 12 - k * 3, open);
        float[] d2 = tilt(tilt(d, n, bend), w, curl);
        float[] n2 = tilt(n, d, -bend);
        float[] w2 = tilt(w, d, -curl);
        box(p, d2, w2, n2, length * 0.47F, 0.75F, 0.75F, 0, 14, 4, 10, 1, 0, false);
        p = add(p, d2, length * 0.45F);
        fingers[k][2] = p;
        box(p, d2, w2, n2, length * 0.06F + 0.4F, 0.8F, 0.7F, 8, 0, 4, 4, 1, 0.5F, false);
        box(add(p, d2, length * 0.06F + 0.3F), tilt(d2, w2, 14), tilt(w2, d2, -14), n2, 1.6F, 0.5F, 0.45F, 8, 4, 4, 4, 1, 1, false);
    }

    /** Изогнутый коготь из трёх сужающихся брусков, кончик тлеет. */
    private void claw(float[] p, float angle, float theta, float length, float thick, float hook) {
        float[] n = normal(theta);
        for (int i = 0; i < 3; i++) {
            float a = angle + hook * i;
            float size = thick * (1 - i * 0.28F);
            float[] d = direction(a, theta);
            box(p, d, across(a, theta), n, length / 3 + 0.2F, size, size, 8, i * 2.5F, 4, 3, 1, i * 0.5F, i == 0);
            p = add(p, d, length / 3);
        }
    }

    /** Перепонка между соседними пальцами k и k + 1. */
    private void membrane(int k) {
        int columns = 4;
        int rows = 6;
        float[] facing = normal(lift[1]);
        float[][] previous = null;
        for (int r = 0; r <= rows; r++) {
            float[][] line = new float[columns + 1][];
            for (int c = 0; c <= columns; c++) {
                float u = (float) c / columns;
                float v = (float) r / rows * (1 - SCALLOP * sin(u * (float) Math.PI));
                line[c] = add(mix(fingerAt(k, v), fingerAt(k + 1, v), u), facing, billow(u, v, k));
            }
            if (previous != null) {
                strip(previous, line, facing, 16, r, rows, 4);
            }
            previous = line;
        }
    }

    /** Большая перепонка от руки и последнего пальца к пояснице. */
    private void innerMembrane() {
        int columns = 6;
        int rows = 6;
        float[] facing = normal(lift[0]);
        float[][] previous = null;
        for (int r = 0; r <= rows; r++) {
            float[][] line = new float[columns + 1][];
            for (int c = 0; c <= columns; c++) {
                float u = (float) c / columns;
                float v = (float) r / rows * (1 - SCALLOP * sin(u * (float) Math.PI));
                float[] top = u < 0.5F ? mix(joints[2], joints[1], u * 2) : mix(joints[1], joints[0], u * 2 - 1);
                float[] bottom = mix(fingers[3][2], HIP, u);
                line[c] = add(mix(top, bottom, v), facing, billow(u, v, 1));
            }
            if (previous != null) {
                strip(previous, line, facing, 32, r, rows, 4);
            }
            previous = line;
        }
    }

    private void strip(float[][] a, float[][] b, float[] facing, int u, int row, int rows, int step) {
        float glow = row == rows ? 0.9F : row == rows - 1 ? 0.3F : 0;
        for (int c = 0; c < a.length - 1; c++) {
            sheet(a[c], a[c + 1], b[c + 1], b[c], facing, u + c * step, (row - 1) * 4, u + (c + 1) * step, row * 4, 1, glow);
        }
    }

    /** Насколько перепонку надувает воздухом; в сложенном виде она ложится складками. */
    private float billow(float u, float v, int k) {
        float open = pose.spread();
        float arch = sin(u * (float) Math.PI) * sin(Math.min(1, v * 1.2F) * (float) Math.PI * 0.6F);
        float fold = (k % 2 == 0 ? 1.3F : -1.3F) * (1 - open);
        return arch * (open * 0.9F + pose.flex() * 9 + fold);
    }

    private float[] fingerAt(int k, float v) {
        return v < 0.5F ? mix(fingers[k][0], fingers[k][1], v * 2) : mix(fingers[k][1], fingers[k][2], v * 2 - 1);
    }

    private static float[] mix(float[] a, float[] b, float t) {
        return new float[] {lerp(a[0], b[0], t), lerp(a[1], b[1], t), lerp(a[2], b[2], t)};
    }
}
