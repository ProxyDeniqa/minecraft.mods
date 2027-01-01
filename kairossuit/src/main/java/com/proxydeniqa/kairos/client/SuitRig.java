package com.proxydeniqa.kairos.client;

import com.proxydeniqa.kairos.client.SuitGeometry.Part;
import com.proxydeniqa.kairos.client.fx.SuitScene;
import java.util.List;

/** Где у позы сопла, ствол, кольцо щита и ранец. Точки берутся из той же позы, что и модель. Не зависит от Minecraft. */
public final class SuitRig {
    /** Поза одного игрока в одном кадре. */
    public record Stance(float[][] angles, float[] root, float yaw, double[] feet) {
        public double[] at(Part part, float x, float y, float z) {
            double[] p = SuitMotion.point(part, angles[part.ordinal()], root, yaw, x, y, z, false);
            return new double[] {feet[0] + p[0], feet[1] + p[1], feet[2] + p[2]};
        }

        public double[] way(Part part, float x, float y, float z) {
            double[] p = SuitMotion.point(part, angles[part.ordinal()], root, yaw, x, y, z, true);
            double l = Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
            return new double[] {p[0] / l, p[1] / l, p[2] / l};
        }

        public double[] muzzle(float recoil) {
            return at(Part.RIGHT_ARM, -1, 15.6F - 2.2F * recoil, 0);
        }

        public double[] palm() {
            return at(Part.RIGHT_ARM, -1, 11, 0);
        }

        public double[] ring() {
            return at(Part.LEFT_ARM, 5.4F, 6.5F, 0);
        }

        public double[] pack() {
            return at(Part.BODY, 0, 4, 6.5F);
        }
    }

    /** Сопла: две ступни, два ранцевых, две ладони. Порядок постоянный, по нему идут следы. */
    public static void jets(SuitMotion m, Stance s, double[] speed, float t, List<SuitScene.Jet> out) {
        float push = m.thrust(t);
        if (m.progress(t) < 1 || push < 0.03F) {
            return;
        }
        float open = Math.max(0, m.open(t));
        for (int i = -1; i <= 1; i += 2) {
            Part leg = i < 0 ? Part.RIGHT_LEG : Part.LEFT_LEG;
            add(out, s, leg, new float[] {0, 12.1F, 0}, new float[] {0, 1, 0}, 0.30F + 0.95F * push, 0.095F + 0.03F * push, Math.min(1.35F, 0.25F + push), speed, 0.3F + i);
        }
        for (int i = -1; i <= 1; i += 2) {
            float[] at = SuitGeometry.boosterAt(i);
            float[] turn = SuitGeometry.boosterTurn(i, m.open(t));
            add(out, s, Part.BODY, SuitGeometry.place(at, turn, 0.5F, 9, 1.5F), SuitGeometry.place(new float[3], turn, 0, 1, 0),
                    0.25F + 1.65F * push * open, 0.09F + 0.05F * open, push * SuitMotion.clamp(open * 1.6F - 0.25F, 0, 1.2F), speed, 1.7F + i);
        }
        for (int i = -1; i <= 1; i += 2) {
            float busy = i < 0 ? m.aiming(t) : m.shield(t);
            Part arm = i < 0 ? Part.RIGHT_ARM : Part.LEFT_ARM;
            add(out, s, arm, new float[] {i, 10.2F, 0}, new float[] {0, 1, 0}, 0.22F + 0.38F * push, 0.055F, 0.75F * push * SuitMotion.clamp(1 - busy * 1.5F, 0, 1), speed, 3.1F + i);
        }
    }

    private static void add(List<SuitScene.Jet> out, Stance s, Part part, float[] p, float[] d, float length, float radius, float power, double[] speed, float seed) {
        SuitScene.Jet j = new SuitScene.Jet();
        j.at = s.at(part, p[0], p[1], p[2]);
        j.dir = s.way(part, d[0], d[1], d[2]);
        j.length = length;
        j.radius = radius;
        j.power = power;
        j.seed = seed;
        // Ветер сдувает хвост назад, но только поперёк струи.
        double along = speed[0] * j.dir[0] + speed[1] * j.dir[1] + speed[2] * j.dir[2];
        double k = -0.55 * length;
        for (int i = 0; i < 3; i++) {
            j.drag[i] = Math.max(-0.7 * length, Math.min(0.7 * length, (speed[i] - along * j.dir[i]) * k));
        }
        out.add(j);
    }

    /** Застывшая оболочка костюма в мире: по 12 чисел на грань. Из неё делаются остаточные образы. */
    public static float[] shell(Stance s, SuitGeometry.Look look) {
        float[][] all = {new float[12 * 1024]};
        int[] n = {0};
        for (Part part : Part.values()) {
            SuitGeometry.build(part, gap(part), look, (xyz, uv, nx, ny, nz, shade, glow) -> {
                if (n[0] + 12 > all[0].length) {
                    all[0] = java.util.Arrays.copyOf(all[0], all[0].length * 2);
                }
                for (int i = 0; i < 4; i++) {
                    double[] p = s.at(part, xyz[i * 3], xyz[i * 3 + 1], xyz[i * 3 + 2]);
                    for (int k = 0; k < 3; k++) {
                        all[0][n[0]++] = (float) (p[k] - s.feet()[k]);
                    }
                }
            });
        }
        return java.util.Arrays.copyOf(all[0], n[0]);
    }

    /** Зазор между телом и бронёй у каждой части. */
    public static float gap(Part part) {
        return switch (part) {
            case HEAD -> 0.6F;
            case BODY -> 0.38F;
            case RIGHT_ARM, LEFT_ARM -> 0.3F;
            default -> 0.28F;
        };
    }

    private SuitRig() {}
}
