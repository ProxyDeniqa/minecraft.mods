package com.proxydeniqa.mechforge.client.fx;

import java.util.ArrayList;
import java.util.List;

/**
 * Физика твёрдых тел: детали робота отрываются, летят, кувыркаются, бьются о блоки, ложатся кучей и собираются обратно.
 * Не зависит от Minecraft. Блоки и тики. Каждое тело - коробка, к которой приклеены её грани модели.
 */
public final class Bodies {
    public static final double GRAVITY = 0.08;
    private static final int STEPS = 4;
    private static final double BOUNCE = 0.18;
    private static final double RUB = 0.62;

    public static final class Body {
        /** Какая это деталь: номер даёт тот, кто создал. */
        public int part;
        public final double[] at = new double[3];
        public final double[] move = new double[3];
        /** Поворот (x, y, z, w) и вращение в мире, радиан за тик. */
        public final double[] turn = {0, 0, 0, 1};
        public final double[] spin = new double[3];
        public final double[] half = new double[3];
        public double mass = 1;
        /** Грани вокруг середины тела: по 12 чисел. Остальное про грань хранит владелец в том же порядке. */
        public final List<float[]> faces = new ArrayList<>();
        /** Куда вернуться при сборке. */
        public final double[] home = new double[3];
        public final double[] homeTurn = {0, 0, 0, 1};
        public boolean rests;
        private int calm;
        private final double[] atWas = new double[3];
        private final double[] turnWas = {0, 0, 0, 1};
        private final double[] calledAt = new double[3];
        private final double[] calledTurn = new double[4];

        /** Точка тела в мире с плавностью между тиками. */
        public double[] world(double x, double y, double z, float t) {
            double[] q = blend(turnWas, turn, t);
            double[] r = rotate(q, x, y, z);
            for (int i = 0; i < 3; i++) {
                r[i] += atWas[i] + (at[i] - atWas[i]) * t;
            }
            return r;
        }

        /** Поворот (x, y, z, w) с плавностью между тиками. */
        public double[] turned(float t) {
            return blend(turnWas, turn, t);
        }

        /** Переносит тело сразу, без следа между тиками. */
        public void put(double x, double y, double z) {
            at[0] = atWas[0] = x;
            at[1] = atWas[1] = y;
            at[2] = atWas[2] = z;
        }

        public double speed() {
            return Math.sqrt(dot(move, move));
        }
    }

    public final List<Body> all = new ArrayList<>();
    /** Удары о землю в этом тике: x, y, z, сила. По ним владелец даёт звук, пыль и тряску. */
    public final List<double[]> hits = new ArrayList<>();
    private float call = -1;

    /** Делает тело из граней в мире: коробка и масса получаются сами. */
    public Body add(int part, List<float[]> world, double density) {
        double[] low = {1e9, 1e9, 1e9};
        double[] high = {-1e9, -1e9, -1e9};
        for (float[] face : world) {
            for (int i = 0; i < 12; i++) {
                low[i % 3] = Math.min(low[i % 3], face[i]);
                high[i % 3] = Math.max(high[i % 3], face[i]);
            }
        }
        Body body = new Body();
        body.part = part;
        double volume = 8;
        for (int i = 0; i < 3; i++) {
            body.at[i] = body.atWas[i] = body.home[i] = (low[i] + high[i]) / 2;
            // Коробка чуть меньше модели: шипы и рога не держат деталь в воздухе.
            body.half[i] = Math.max(0.15, (high[i] - low[i]) / 2 * 0.86);
            volume *= body.half[i];
        }
        body.mass = Math.max(0.2, volume * density);
        for (float[] face : world) {
            float[] local = new float[12];
            for (int i = 0; i < 12; i++) {
                local[i] = (float) (face[i] - body.at[i % 3]);
            }
            body.faces.add(local);
        }
        all.add(body);
        return body;
    }

    /** Взрыв изнутри: лёгкое летит дальше тяжёлого. */
    public void burst(double[] from, double force) {
        for (Body body : all) {
            double[] d = sub(body.at, from);
            double far = Math.max(0.6, Math.sqrt(dot(d, d)));
            double k = force / (1 + 0.25 * far) / Math.cbrt(body.mass);
            double seed = body.part * 12.9898;
            for (int i = 0; i < 3; i++) {
                body.move[i] += d[i] / far * k + (i == 1 ? k * 0.75 : 0);
                body.spin[i] += Math.sin(seed + i * 4.1) * k * 0.45;
            }
            wake(body);
        }
    }

    /** Толчок в точку: край детали закрутит её. */
    public void push(Body body, double[] point, double[] impulse) {
        hit(body, sub(point, body.at), impulse);
        wake(body);
    }

    /** Магнитная сборка: 0 = только начали, 1 = всё на месте. -1 = обычная физика. */
    public void assemble(float progress) {
        if (call < 0 && progress >= 0) {
            for (Body body : all) {
                System.arraycopy(body.at, 0, body.calledAt, 0, 3);
                System.arraycopy(body.turn, 0, body.calledTurn, 0, 4);
            }
        }
        call = progress;
    }

    public void clear() {
        all.clear();
        hits.clear();
        call = -1;
    }

    public void tick(Chips.Solid solid) {
        hits.clear();
        for (Body body : all) {
            System.arraycopy(body.at, 0, body.atWas, 0, 3);
            System.arraycopy(body.turn, 0, body.turnWas, 0, 4);
        }
        if (call >= 0) {
            gather();
            return;
        }
        for (int step = 0; step < STEPS; step++) {
            for (Body body : all) {
                if (!body.rests) {
                    fly(body, 1.0 / STEPS, solid);
                }
            }
            part();
        }
        for (Body body : all) {
            double quiet = dot(body.move, body.move) + dot(body.spin, body.spin) * 0.5;
            body.calm = quiet < 0.0016 ? body.calm + 1 : 0;
            if (body.calm > 14 && !body.rests) {
                body.rests = true;
                java.util.Arrays.fill(body.move, 0);
                java.util.Arrays.fill(body.spin, 0);
            }
        }
    }

    /** Детали слетаются по дуге, тяжёлые первыми, на месте чуть проскакивают и встают. */
    private void gather() {
        int n = Math.max(1, all.size() - 1);
        for (int i = 0; i < all.size(); i++) {
            Body body = all.get(i);
            double late = 0.45 * i / n;
            double t = Math.max(0, Math.min(1, (call - late) / 0.55));
            double k = t * t * (3 - 2 * t);
            double over = k + 0.06 * Math.sin(Math.PI * Math.min(1, Math.max(0, (t - 0.7) / 0.3)));
            double arc = Math.sin(Math.PI * k) * (1.6 + 0.3 * (i % 3));
            double around = (1 - k) * k * 5 * (i % 2 == 0 ? 1 : -1);
            double dx = body.home[0] - body.calledAt[0];
            double dz = body.home[2] - body.calledAt[2];
            double l = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
            for (int a = 0; a < 3; a++) {
                body.at[a] = body.calledAt[a] + (body.home[a] - body.calledAt[a]) * over;
                body.move[a] = 0;
                body.spin[a] = 0;
            }
            body.at[0] += -dz / l * around;
            body.at[1] += arc;
            body.at[2] += dx / l * around;
            double[] q = blend(body.calledTurn, body.homeTurn, k);
            System.arraycopy(q, 0, body.turn, 0, 4);
            body.rests = false;
            body.calm = 0;
        }
    }

    private void fly(Body body, double dt, Chips.Solid solid) {
        body.move[1] -= GRAVITY * dt;
        for (int i = 0; i < 3; i++) {
            body.move[i] *= 1 - 0.008 * dt;
            body.spin[i] *= 1 - 0.02 * dt;
            body.at[i] += body.move[i] * dt;
        }
        turn(body, dt);
        // Углы и середины рёбер коробки щупают блоки. Собираем все касания и гасим их вместе.
        double[] lift = new double[3];
        for (int c = 0; c < 20; c++) {
            double[] r = rotate(body.turn, PROBES[c][0] * body.half[0], PROBES[c][1] * body.half[1], PROBES[c][2] * body.half[2]);
            double x = body.at[0] + r[0];
            double y = body.at[1] + r[1];
            double z = body.at[2] + r[2];
            if (!solid.at(x, y, z)) {
                continue;
            }
            double[] n = {0, 1, 0};
            double deep = Math.floor(y) + 1 - y;
            if (solid.at(x, y + deep + 0.01, z)) { // это не пол, а стена: ближайшая свободная сторона
                deep = 9;
                double fx = x - Math.floor(x);
                double fz = z - Math.floor(z);
                double[][] ways = {{-1, 0, 0, fx}, {1, 0, 0, 1 - fx}, {0, 0, -1, fz}, {0, 0, 1, 1 - fz}};
                for (double[] w : ways) {
                    if (w[3] < deep && !solid.at(x + w[0] * (w[3] + 0.01), y, z + w[2] * (w[3] + 0.01))) {
                        deep = w[3];
                        n = new double[] {w[0], 0, w[2]};
                    }
                }
                if (deep > 8) {
                    deep = 0.2;
                }
            }
            for (int i = 0; i < 3; i++) {
                lift[i] = Math.abs(n[i] * deep) > Math.abs(lift[i]) ? n[i] * deep : lift[i];
            }
            bounce(body, r, n);
        }
        for (int i = 0; i < 3; i++) {
            body.at[i] += Math.max(-0.4, Math.min(0.4, lift[i])) * 0.7;
        }
    }

    private static final double[][] PROBES = new double[20][];

    static {
        int n = 0;
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if ((x == 0 ? 1 : 0) + (y == 0 ? 1 : 0) + (z == 0 ? 1 : 0) <= 1) {
                        PROBES[n++] = new double[] {x, y, z};
                    }
                }
            }
        }
    }

    private void bounce(Body body, double[] r, double[] n) {
        double[] v = pointSpeed(body, r);
        double in = dot(v, n);
        if (in >= 0) {
            return;
        }
        double e = in < -0.16 ? BOUNCE : 0; // слабые касания не подпрыгивают, иначе куча дрожит
        double j = -(1 + e) * in / give(body, r, n);
        hit(body, r, new double[] {n[0] * j, n[1] * j, n[2] * j});
        v = pointSpeed(body, r);
        double k = dot(v, n);
        double[] slide = {v[0] - n[0] * k, v[1] - n[1] * k, v[2] - n[2] * k};
        double l = Math.sqrt(dot(slide, slide));
        if (l > 1e-6) {
            double[] s = {slide[0] / l, slide[1] / l, slide[2] / l};
            double f = -Math.min(RUB * j, l / give(body, r, s));
            hit(body, r, new double[] {s[0] * f, s[1] * f, s[2] * f});
        }
        if (in < -0.28) {
            hits.add(new double[] {body.at[0] + r[0], body.at[1] + r[1], body.at[2] + r[2], Math.min(1, -in * Math.cbrt(body.mass) * 0.5)});
        }
    }

    /** Детали не проходят друг сквозь друга: грубо, шарами. Куче этого хватает. */
    private void part() {
        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                Body a = all.get(i);
                Body b = all.get(j);
                if (a.rests && b.rests) {
                    continue;
                }
                double[] d = sub(b.at, a.at);
                double l = Math.max(1e-3, Math.sqrt(dot(d, d)));
                double near = 0.62 * (size(a) + size(b)) - l;
                if (near <= 0) {
                    continue;
                }
                double share = b.mass / (a.mass + b.mass);
                double k = Math.min(0.04, near * 0.10);
                for (int c = 0; c < 3; c++) {
                    double n = d[c] / l;
                    a.move[c] -= n * k * share;
                    b.move[c] += n * k * (1 - share);
                }
                if (k > 0.012) {
                    wake(a);
                    wake(b);
                }
            }
        }
    }

    private static double size(Body b) {
        return (b.half[0] + b.half[1] + b.half[2]) / 3;
    }

    private static void wake(Body body) {
        body.rests = false;
        body.calm = 0;
    }

    // ---------- Математика ----------

    private static double[] pointSpeed(Body b, double[] r) {
        double[] c = cross(b.spin, r);
        return new double[] {b.move[0] + c[0], b.move[1] + c[1], b.move[2] + c[2]};
    }

    /** Момент инерции коробки: считаем в её осях и поворачиваем обратно. */
    private static double[] twist(Body b, double[] torque) {
        double[] q = b.turn;
        double[] l = rotate(new double[] {-q[0], -q[1], -q[2], q[3]}, torque[0], torque[1], torque[2]);
        double x = b.half[0] * b.half[0];
        double y = b.half[1] * b.half[1];
        double z = b.half[2] * b.half[2];
        double m = b.mass / 3;
        return rotate(q, l[0] / (m * (y + z)), l[1] / (m * (x + z)), l[2] / (m * (x + y)));
    }

    /** Насколько легко сдвинуть эту точку вдоль n. */
    private static double give(Body b, double[] r, double[] n) {
        return 1 / b.mass + dot(cross(twist(b, cross(r, n)), r), n);
    }

    private static void hit(Body b, double[] r, double[] impulse) {
        double[] w = twist(b, cross(r, impulse));
        for (int i = 0; i < 3; i++) {
            b.move[i] += impulse[i] / b.mass;
            b.spin[i] = Math.max(-0.9, Math.min(0.9, b.spin[i] + w[i]));
        }
    }

    private static void turn(Body b, double dt) {
        double[] q = b.turn;
        double x = b.spin[0] * dt / 2;
        double y = b.spin[1] * dt / 2;
        double z = b.spin[2] * dt / 2;
        double[] p = {q[0] + x * q[3] + y * q[2] - z * q[1], q[1] + y * q[3] + z * q[0] - x * q[2], q[2] + z * q[3] + x * q[1] - y * q[0], q[3] - x * q[0] - y * q[1] - z * q[2]};
        double l = Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2] + p[3] * p[3]);
        for (int i = 0; i < 4; i++) {
            q[i] = p[i] / l;
        }
    }

    private static double[] blend(double[] a, double[] b, double t) {
        double near = a[0] * b[0] + a[1] * b[1] + a[2] * b[2] + a[3] * b[3] < 0 ? -1 : 1;
        double[] q = new double[4];
        double l = 0;
        for (int i = 0; i < 4; i++) {
            q[i] = a[i] * (1 - t) + b[i] * near * t;
            l += q[i] * q[i];
        }
        l = Math.sqrt(Math.max(1e-9, l));
        for (int i = 0; i < 4; i++) {
            q[i] /= l;
        }
        return q;
    }

    private static double[] rotate(double[] q, double x, double y, double z) {
        double tx = 2 * (q[1] * z - q[2] * y);
        double ty = 2 * (q[2] * x - q[0] * z);
        double tz = 2 * (q[0] * y - q[1] * x);
        return new double[] {x + q[3] * tx + q[1] * tz - q[2] * ty, y + q[3] * ty + q[2] * tx - q[0] * tz, z + q[3] * tz + q[0] * ty - q[1] * tx};
    }

    private static double[] sub(double[] a, double[] b) {
        return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }
}
