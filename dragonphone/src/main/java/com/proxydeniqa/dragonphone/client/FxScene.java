package com.proxydeniqa.dragonphone.client;

import static com.proxydeniqa.dragonphone.client.Geo.*;

import com.proxydeniqa.dragonphone.Melt;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Режиссёр эффектов: хранит искры, дым, волны и свет, каждый кадр готовит вершины и числа для шейдеров.
 * Не зависит от Minecraft, поэтому ролик-превью рисуется этим же кодом.
 */
public final class FxScene {
    /** Луч одного дракона в этом кадре, координаты мира. */
    public static final class Beam {
        public double[] from;
        public double[] to;
        public float[] normal = {0, 1, 0};
        public boolean hit;
        /** 0..1 во время зарядки, иначе 0. */
        public float charge;
        public float power;
        /** Гига-луч 0..1. */
        public float giant;
        public float fade;
    }

    /** Электрошок одного дракона: копит заряд, потом держит купол. */
    public static final class Field {
        public double[] core;
        public float radius;
        /** 0..1 пока копит, иначе 0. */
        public float charge;
        public float power;
        /** Точки на теле дракона: рога, крылья, хвост. Между ними бегают разряды. */
        public double[][] body = {};
    }

    /** Кого бьёт током. */
    public static final class Victim {
        public double[] feet;
        public float wide;
        public float high;
    }

    /** Дракон падает метеором. */
    public static final class Comet {
        public double[] nose;
        /** Куда летит, длина 1. */
        public double[] dir;
        public float power;
    }

    private static final class Puff {
        private double x;
        private double y;
        private double z;
        private double xo;
        private double yo;
        private double zo;
        private double vx;
        private double vy;
        private double vz;
        private float size;
        private float grow;
        private float alpha;
        private float shade;
        private int seed;
        private int age;
        private int life;
    }

    private static final class Wave {
        private double[] at;
        private double[] move;
        private float size;
        private float strength;
        private float thick;
        private float kind;
        private float mix;
        private int age;
        private int life;
    }

    private static final class Flash {
        private double[] at;
        private float size;
        private float light;
        private float[] tint;
        private int age;
        private int life;
    }

    private static final class Arc {
        private double[] a;
        private double[] b;
        private float width;
        private float wild;
        private float[] tint;
        private float seed;
        private int age;
        private int life;
    }

    private static final float[] MAGENTA = {1, 0.16F, 0.72F};
    private static final float[] VIOLET = {0.5F, 0.14F, 1};
    private static final float[] CYAN = {0.2F, 0.8F, 1};
    private static final float[] EMBER = {1, 0.42F, 0.12F};
    private static final float[] SMOKE_FIRE = {1, 0.30F, 0.05F};
    private static final float TAU = PI * 2;

    /** Заполняются снаружи перед tick() и build(). */
    public final List<Field> fields = new ArrayList<>();
    public final List<Victim> victims = new ArrayList<>();
    public final List<Comet> comets = new ArrayList<>();

    public final Chips chips = new Chips();
    private final List<Puff> smoke = new ArrayList<>();
    private final List<Wave> waves = new ArrayList<>();
    private final List<Flash> flashes = new ArrayList<>();
    private final List<Arc> arcs = new ArrayList<>();
    private final Random random = new Random(11);

    // Готовый кадр
    public final FxMesh ribbons = new FxMesh();
    public final FxMesh balls = new FxMesh();
    public final FxMesh streaks = new FxMesh();
    public final FxMesh puffs = new FxMesh();
    public final FxMesh domes = new FxMesh();
    public final float[] lights = new float[16];
    public final float[] lightColors = new float[16];
    public final float[] shocks = new float[16];
    public final float[] shockInfo = new float[16];
    public final float[] smokeLight = new float[3];
    public final float[] smokeColor = new float[3];
    public float beamLight;
    public float dark;
    public float warp;
    private int lightCount;
    private float gloom;
    private float gloomWas;
    private double[] camera = new double[3];

    public void clear() {
        chips.clear();
        smoke.clear();
        waves.clear();
        flashes.clear();
        arcs.clear();
        fields.clear();
        victims.clear();
        comets.clear();
        gloom = gloomWas = 0;
    }

    /** Нечего рисовать - весь конвейер выключается и не стоит ни кадра. */
    public boolean quiet() {
        return fields.isEmpty() && victims.isEmpty() && comets.isEmpty() && smoke.isEmpty() && waves.isEmpty() && flashes.isEmpty() && arcs.isEmpty() && chips.sparks.isEmpty() && gloom < 0.004F && gloomWas < 0.004F;
    }

    private double spread() {
        return random.nextDouble() * 2 - 1;
    }

    // ---------- События ----------

    private void puff(double x, double y, double z, double vx, double vy, double vz, float size, float grow, float alpha, float shade, int life) {
        if (smoke.size() > 320) {
            smoke.remove(0);
        }
        Puff p = new Puff();
        p.x = p.xo = x;
        p.y = p.yo = y;
        p.z = p.zo = z;
        p.vx = vx;
        p.vy = vy;
        p.vz = vz;
        p.size = size;
        p.grow = grow;
        p.alpha = alpha;
        p.shade = shade;
        p.seed = random.nextInt(60);
        p.life = life;
        smoke.add(p);
    }

    private void wave(double[] at, double[] move, float size, float strength, float thick, float kind, float mix, int life, int delay) {
        Wave w = new Wave();
        w.at = at.clone();
        w.move = move;
        w.size = size;
        w.strength = strength;
        w.thick = thick;
        w.kind = kind;
        w.mix = mix;
        w.life = life;
        w.age = -delay;
        waves.add(w);
    }

    private void flash(double[] at, float size, float light, float[] tint, int life) {
        Flash f = new Flash();
        f.at = at.clone();
        f.size = size;
        f.light = light;
        f.tint = tint;
        f.life = life;
        flashes.add(f);
    }

    private void arc(double[] a, double[] b, float width, float wild, float[] tint, int life) {
        Arc c = new Arc();
        c.a = a;
        c.b = b;
        c.width = width;
        c.wild = wild;
        c.tint = tint;
        c.life = life;
        c.seed = random.nextInt(9000);
        arcs.add(c);
    }

    /** Выстрел: конус раздвигает воздух, из пасти вылетает кольцо дыма. */
    public void fire(double[] mouth, double[] dir) {
        wave(mouth, new double[] {dir[0] * 0.8, dir[1] * 0.8, dir[2] * 0.8}, 11, 1, 1.3F, 0, 0.3F, 9, 0);
        flash(mouth, 3.4F, 14, MAGENTA, 8);
        chips.spray(mouth[0], mouth[1], mouth[2], dir[0], dir[1], dir[2], 46, 1.6, -1);
        double[] side = sideways(dir);
        double[] up = {side[1] * dir[2] - side[2] * dir[1], side[2] * dir[0] - side[0] * dir[2], side[0] * dir[1] - side[1] * dir[0]};
        for (int i = 0; i < 18; i++) {
            double a = TAU * i / 18;
            double c = Math.cos(a);
            double s = Math.sin(a);
            double k = 0.42 + random.nextDouble() * 0.12;
            puff(mouth[0], mouth[1], mouth[2], (side[0] * c + up[0] * s) * k + dir[0] * 0.25, (side[1] * c + up[1] * s) * k + dir[1] * 0.25,
                    (side[2] * c + up[2] * s) * k + dir[2] * 0.25, 0.9F, 2.4F, 0.55F, 0.22F, 22 + random.nextInt(10));
        }
    }

    /** Перегрузка: сначала вспышка, потом две волны, огонь, разряды и столб дыма. out - направление наружу. */
    public void burst(double[] p, double[] out, double floor) {
        wave(p, null, 30, 1.25F, 2.6F, 0, 0.15F, 20, 0);
        wave(p, null, 44, 0.6F, 4.2F, 0, 0.8F, 30, 5);
        if (Math.abs(floor - p[1]) < 18) {
            wave(new double[] {p[0] + out[0] * 3, floor, p[2] + out[2] * 3}, null, 34, 1.2F, 1.7F, 1, 0.25F, 34, 2);
        }
        flash(p, 11, 46, MAGENTA, 13);
        flash(p, 3.5F, 22, EMBER, 50);
        chips.spray(p[0], p[1], p[2], out[0], out[1] + 0.3, out[2], 210, 2.1, -1);
        chips.spray(p[0], p[1], p[2], out[0] * 0.5, 0.8, out[2] * 0.5, 90, 1.0, 3);
        for (int i = 0; i < 14; i++) {
            double[] end = {p[0] + (out[0] + spread() * 1.3) * 12, p[1] + (out[1] + spread() * 1.1) * 9, p[2] + (out[2] + spread() * 1.3) * 12};
            arc(p, end, 0.34F, 0.34F, i % 3 == 0 ? CYAN : MAGENTA, 6 + random.nextInt(6));
        }
        for (int i = 0; i < 74; i++) {
            double k = 0.25 + random.nextDouble() * 0.85;
            boolean low = i % 3 == 0;
            puff(p[0] + spread() * 3, p[1] + spread() * 3, p[2] + spread() * 3, (out[0] + spread() * 0.8) * k, (out[1] + spread() * 0.6) * k + (low ? 0 : 0.10),
                    (out[2] + spread() * 0.8) * k, 2.2F + random.nextFloat() * 1.6F, 4.2F, 0.82F, 0.10F + random.nextFloat() * 0.10F, 46 + random.nextInt(50));
        }
    }

    public void roar(double[] mouth, double[] dir) {
        for (int i = 0; i < 3; i++) {
            wave(mouth, new double[] {dir[0] * 1.1, dir[1] * 1.1, dir[2] * 1.1}, 15 + i * 2, 0.62F - i * 0.12F, 1.2F + i * 0.3F, 0, i * 0.4F, 15, i * 5);
        }
        for (int i = 0; i < 16; i++) {
            double k = 0.5 + random.nextDouble() * 0.6;
            puff(mouth[0], mouth[1], mouth[2], dir[0] * k + spread() * 0.16, dir[1] * k + spread() * 0.12, dir[2] * k + spread() * 0.16, 0.8F, 2.2F, 0.35F, 0.45F, 20);
        }
    }

    /** Посадка и метеор. heavy = настоящий удар. */
    public void ground(double[] p, float size, boolean heavy) {
        wave(p, null, size * (heavy ? 1.9F : 1.3F), heavy ? 1.2F : 0.4F, heavy ? 1.5F : 1, 1, 0.3F, heavy ? 28 : 16, 0);
        if (heavy) {
            wave(new double[] {p[0], p[1] + 2, p[2]}, null, size * 1.7F, 1, 2.2F, 0, 0.2F, 16, 0);
            flash(new double[] {p[0], p[1] + 2, p[2]}, size * 0.7F, 22, MAGENTA, 14);
            chips.spray(p[0], p[1] + 1, p[2], 0, 1, 0, 130, 1.5, -1);
            for (int i = 0; i < 9; i++) {
                double a = TAU * i / 9 + spread() * 0.3;
                arc(new double[] {p[0], p[1] + 1, p[2]}, new double[] {p[0] + Math.cos(a) * size, p[1] + 0.3, p[2] + Math.sin(a) * size}, 0.24F, 0.3F, CYAN, 8);
            }
        }
        int count = heavy ? 54 : 30;
        for (int i = 0; i < count; i++) {
            double a = TAU * i / count;
            double k = (heavy ? 0.85 : 0.5) * (0.7 + random.nextDouble() * 0.6);
            puff(p[0] + Math.cos(a) * 2, p[1] + 0.6, p[2] + Math.sin(a) * 2, Math.cos(a) * k, 0.05 + random.nextDouble() * 0.12, Math.sin(a) * k,
                    1.5F, heavy ? 3.4F : 2.4F, heavy ? 0.75F : 0.5F, 0.34F + random.nextFloat() * 0.12F, 30 + random.nextInt(24));
        }
    }

    /** Разряд ЭМИ: слепящая вспышка, купол раскрывается, по земле бежит кольцо, от дракона во все стороны бьют молнии. */
    public void shock(double[] p, float radius, double floor) {
        wave(p, null, radius * 1.5F, 1.1F, 2.0F, 0, 1, 14, 0);
        wave(new double[] {p[0], floor, p[2]}, null, radius * 1.35F, 1.3F, 1.5F, 1, 1, 22, 0);
        flash(p, 9, 40, CYAN, 11);
        flash(p, 3, 16, VIOLET, 30);
        for (int i = 0; i < 16; i++) {
            double a = TAU * (i + random.nextDouble() * 0.6) / 16;
            double k = radius * (0.7 + 0.3 * random.nextDouble());
            arc(p.clone(), new double[] {p[0] + Math.cos(a) * k, i % 2 == 0 ? floor + 0.2 : p[1] + random.nextDouble() * radius * 0.7, p[2] + Math.sin(a) * k},
                    0.30F, 0.20F, i % 3 == 0 ? VIOLET : CYAN, 6 + random.nextInt(6));
        }
        chips.spray(p[0], p[1], p[2], 0, 0.2, 0, 120, 1.9, 0);
    }

    /** Луч раскалился ещё на ступень: кольцо по лучу и вспышка в пасти. */
    public void surge(double[] mouth, double[] dir, int stage) {
        for (int i = 0; i < 2; i++) {
            wave(mouth, new double[] {dir[0] * 2.2, dir[1] * 2.2, dir[2] * 2.2}, 5 + stage * 2, 0.75F, 0.9F, 0, i * 0.8F, 13, i * 3);
        }
        flash(mouth, 2 + 0.6F * stage, 10 + 3 * stage, stage > 2 ? EMBER : MAGENTA, 9);
        chips.spray(mouth[0], mouth[1], mouth[2], dir[0], dir[1], dir[2], 40, 1.9, stage > 2 ? 3 : -1);
    }

    /**
     * Удар метеора. Порядок важен: вспышка, волна по земле, столб огня и земли вверх,
     * потом стена пыли от центра и долгий дым над кратером.
     */
    public void impact(double[] p, float radius) {
        double[] low = {p[0], p[1] + 0.5, p[2]};
        double[] high = {p[0], p[1] + 3, p[2]};
        flash(high, radius * 1.15F, 60, EMBER, 12);
        flash(high, radius * 0.5F, 26, MAGENTA, 40);
        wave(high, null, radius * 4.2F, 1.3F, 2.8F, 2, 0.3F, 20, 0);
        wave(low, null, radius * 4.6F, 1.5F, 2.2F, 3, 0.15F, 34, 0);
        wave(low, null, radius * 3.4F, 0.9F, 1.5F, 1, 0.1F, 32, 6);
        chips.spray(low[0], low[1] + 1, low[2], 0, 1.5, 0, 150, 1.7, 3);
        chips.spray(low[0], low[1] + 1, low[2], 0, 0.5, 0, 110, 2.2, -1);
        // Столб: узкие быстрые струи.
        for (int i = 0; i < 46; i++) {
            double a = random.nextDouble() * TAU;
            double k = 0.10 + 0.16 * random.nextDouble();
            double up = 0.9 + 1.7 * random.nextDouble();
            puff(p[0] + spread() * 2, p[1] + 1, p[2] + spread() * 2, Math.cos(a) * k, up, Math.sin(a) * k,
                    1.4F + random.nextFloat(), 3.6F + radius * 0.16F, 0.85F, 0.09F + random.nextFloat() * 0.14F, 44 + random.nextInt(46));
        }
        // Стена пыли двумя рядами.
        for (int row = 0; row < 2; row++) {
            for (int i = 0; i < 40; i++) {
                double a = TAU * (i + random.nextDouble()) / 40;
                double k = (row == 0 ? 1.7 : 1.05) * (0.8 + 0.35 * random.nextDouble()) * radius / 8;
                puff(p[0] + Math.cos(a) * radius * 0.4, p[1] + 0.8 + row, p[2] + Math.sin(a) * radius * 0.4, Math.cos(a) * k, 0.05 + 0.12 * row + random.nextDouble() * 0.12, Math.sin(a) * k,
                        1.6F, 4.4F, 0.72F, 0.30F + random.nextFloat() * 0.14F, 34 + random.nextInt(34));
            }
        }
        for (int i = 0; i < 14; i++) {
            double a = TAU * i / 14 + spread() * 0.2;
            double l = radius * (1.1 + 0.9 * random.nextDouble());
            arc(new double[] {p[0], p[1] + 0.6, p[2]}, new double[] {p[0] + Math.cos(a) * l, p[1] + 0.4, p[2] + Math.sin(a) * l}, 0.30F, 0.22F, i % 2 == 0 ? EMBER : MAGENTA, 7 + random.nextInt(9));
        }
    }

    /** Лапа тяжело встала: пыль в стороны, на бегу искры. */
    public void step(double[] p, float power) {
        for (int i = 0; i < 6; i++) {
            double a = TAU * (i + random.nextDouble()) / 6;
            double k = 0.10 + 0.12 * power;
            puff(p[0] + Math.cos(a) * 0.7, p[1] + 0.15, p[2] + Math.sin(a) * 0.7, Math.cos(a) * k, 0.02 + random.nextDouble() * 0.03, Math.sin(a) * k, 0.35F, 0.9F, 0.34F + 0.2F * power, 0.42F, 14 + random.nextInt(8));
        }
        if (power > 0.6F) {
            chips.spray(p[0], p[1] + 0.1, p[2], 0, 0.5, 0, 5, 0.5, 3);
        }
    }

    public void strike(double[] a, double[] b) {
        for (int i = 0; i < 3; i++) {
            arc(a, b, 0.34F - i * 0.08F, 0.13F + i * 0.05F, i == 1 ? VIOLET : CYAN, 7 + i * 2);
        }
        flash(b, 4.5F, 12, CYAN, 9);
        wave(b, null, 8, 0.6F, 1, 0, 0.9F, 9, 0);
        chips.spray(b[0], b[1], b[2], 0, 0.7, 0, 34, 1.0, -1);
        for (int i = 0; i < 8; i++) {
            puff(b[0], b[1], b[2], spread() * 0.25, 0.1 + random.nextDouble() * 0.15, spread() * 0.25, 1, 2.2F, 0.5F, 0.16F, 26);
        }
    }

    /** Горячий пар из сопел дракона. */
    public void vent(double x, double y, double z, double vx, double vy, double vz, float power) {
        puff(x, y, z, vx + spread() * 0.05, vy + spread() * 0.05, vz + spread() * 0.05, 0.5F, 2.0F, 0.45F * power, 0.55F, 18 + random.nextInt(10));
    }

    // ---------- Долгие эффекты ----------

    private double[] ball(double[] p, double yaw, double high, double r) {
        double flat = Math.sqrt(Math.max(0, 1 - high * high));
        return new double[] {p[0] + Math.cos(yaw) * flat * r, p[1] + high * r, p[2] + Math.sin(yaw) * flat * r};
    }

    /** Земля под точкой, чтобы разряды не висели в воздухе и не уходили в склон. */
    private static double floor(Chips.Solid solid, double x, double y, double z) {
        for (int i = 0; i < 26; i++) {
            if (solid.at(x, y - 1, z) && !solid.at(x, y, z)) {
                return Math.floor(y);
            }
            y--;
        }
        return Double.NaN;
    }

    private void crackle(Field f, Chips.Solid solid) {
        double[] c = f.core;
        if (f.charge > 0) { // заряд бегает по телу, с земли к дракону тянутся нити
            for (int i = 0; i < 1 + (int) (4 * f.charge) && f.body.length > 1; i++) {
                double[] a = f.body[random.nextInt(f.body.length)];
                double[] b = f.body[random.nextInt(f.body.length)];
                if (a != b) {
                    arc(a.clone(), b.clone(), 0.10F + 0.10F * f.charge, 0.28F, random.nextInt(4) == 0 ? VIOLET : CYAN, 3 + random.nextInt(2));
                }
            }
            double yaw = random.nextDouble() * TAU;
            double r = 4 + 7 * random.nextDouble();
            double y = floor(solid, c[0] + Math.cos(yaw) * r, c[1] + 3, c[2] + Math.sin(yaw) * r);
            if (!Double.isNaN(y)) {
                arc(new double[] {c[0] + Math.cos(yaw) * r, y + 0.1, c[2] + Math.sin(yaw) * r}, c.clone(), 0.13F * f.charge + 0.04F, 0.22F, CYAN, 4);
            }
            return;
        }
        float power = f.power;
        float r = f.radius;
        // Змейки по самому куполу: ломаная из трёх дуг, чтобы держалась кривизны.
        for (int i = 0; i < 3; i++) {
            double yaw = random.nextDouble() * TAU;
            double high = 0.08 + 0.85 * random.nextDouble();
            double turn = spread() * 0.26;
            double rise = spread() * 0.16;
            float[] tint = random.nextInt(3) == 0 ? VIOLET : CYAN;
            int life = 4 + random.nextInt(4);
            for (int k = 0; k < 3; k++) {
                arc(ball(c, yaw + turn * k, clamp01(high + rise * k), r), ball(c, yaw + turn * (k + 1), clamp01(high + rise * (k + 1)), r), (0.17F - 0.03F * k) * power, 0.22F, tint, life);
            }
        }
        // С тела в землю.
        for (int i = 0; i < 2; i++) {
            double yaw = random.nextDouble() * TAU;
            double far = r * (0.25 + 0.7 * Math.sqrt(random.nextDouble()));
            double x = c[0] + Math.cos(yaw) * far;
            double z = c[2] + Math.sin(yaw) * far;
            double y = floor(solid, x, c[1] + 6, z);
            double[] a = f.body.length > 0 ? f.body[random.nextInt(f.body.length)] : c;
            if (Double.isNaN(y)) {
                continue;
            }
            double[] end = {x, y + 0.1, z};
            arc(a.clone(), end, 0.24F * power, 0.17F, random.nextInt(4) == 0 ? VIOLET : CYAN, 4 + random.nextInt(3));
            flash(end, 1.5F, 5 * power, CYAN, 5);
            chips.spray(x, y + 0.2, z, 0, 0.8, 0, 5, 0.7, 0);
            // и расползается по земле
            for (int k = 0; k < 2; k++) {
                double b = random.nextDouble() * TAU;
                double l = 1.8 + 2.4 * random.nextDouble();
                double y2 = floor(solid, x + Math.cos(b) * l, y + 3, z + Math.sin(b) * l);
                arc(end.clone(), new double[] {x + Math.cos(b) * l, (Double.isNaN(y2) ? y : y2) + 0.1, z + Math.sin(b) * l}, 0.12F * power, 0.35F, CYAN, 5 + random.nextInt(4));
            }
        }
        if (random.nextInt(12) == 0) {
            double y = floor(solid, c[0], c[1] + 1, c[2]);
            if (!Double.isNaN(y)) {
                wave(new double[] {c[0], y, c[2]}, null, r * 1.02F, 0.55F * power, 0.9F, 1, 1, 20, 0);
            }
        }
    }

    private static double clamp01(double v) {
        return Math.max(-0.05, Math.min(0.99, v));
    }

    /** Ток оплетает цель и перескакивает на соседа. */
    private void shake(Victim v, int index) {
        double w = v.wide * 0.75 + 0.2;
        for (int i = 0; i < 3; i++) {
            double a = random.nextDouble() * TAU;
            double b = a + 1.6 + random.nextDouble() * 2.4;
            double y0 = random.nextDouble() * v.high;
            double y1 = random.nextDouble() * v.high;
            arc(new double[] {v.feet[0] + Math.cos(a) * w, v.feet[1] + y0, v.feet[2] + Math.sin(a) * w},
                    new double[] {v.feet[0] + Math.cos(b) * w, v.feet[1] + y1, v.feet[2] + Math.sin(b) * w}, 0.10F, 0.42F, random.nextInt(4) == 0 ? VIOLET : CYAN, 2 + random.nextInt(3));
        }
        double[] middle = {v.feet[0], v.feet[1] + v.high * 0.6, v.feet[2]};
        if (random.nextInt(4) == 0) {
            Victim near = null;
            double best = 100;
            for (Victim other : victims) {
                double d = Math.pow(other.feet[0] - v.feet[0], 2) + Math.pow(other.feet[2] - v.feet[2], 2);
                if (other != v && d < best && random.nextInt(3) != 0) {
                    best = d;
                    near = other;
                }
            }
            double[] to = near != null ? new double[] {near.feet[0], near.feet[1] + near.high * 0.6, near.feet[2]} : fields.isEmpty() ? null : fields.get(0).core.clone();
            if (to != null) {
                arc(to, middle, 0.17F, 0.16F, CYAN, 4);
            }
        }
        if ((index + random.nextInt(3)) % 3 == 0) {
            chips.spray(middle[0], middle[1], middle[2], 0, 0.3, 0, 2, 0.45, 0);
        }
    }

    /** Хвост метеора: огонь, густой дым и срывающиеся разряды. */
    private void trail(Comet m) {
        double[] p = m.nose;
        double[] d = m.dir;
        for (int i = 0; i < 7; i++) {
            double k = 0.2 + 0.5 * random.nextDouble();
            puff(p[0] - d[0] * i * 0.9 + spread() * 2.2, p[1] - d[1] * i * 0.9 + spread(), p[2] - d[2] * i * 0.9 + spread() * 2.2, -d[0] * k + spread() * 0.16, -d[1] * k, -d[2] * k + spread() * 0.16,
                    1.3F, 3.2F, 0.7F * m.power, 0.10F + random.nextFloat() * 0.12F, 26 + random.nextInt(26));
        }
        chips.spray(p[0] - d[0] * 8 + spread() * 3, p[1] - d[1] * 8, p[2] - d[2] * 8 + spread() * 3, -d[0] * 0.5, -d[1] * 0.5, -d[2] * 0.5, 12, 1.0, random.nextInt(3) == 0 ? -1 : 3);
        double a = random.nextDouble() * TAU;
        arc(new double[] {p[0] + Math.cos(a) * 3, p[1] - d[1] * 2, p[2] + Math.sin(a) * 3}, new double[] {p[0] + Math.cos(a) * 5 - d[0] * 13, p[1] - d[1] * 13, p[2] + Math.sin(a) * 5 - d[2] * 13}, 0.16F, 0.2F, MAGENTA, 4);
    }

    /** Воздух впереди сжат в раскалённый щит, его языки обтекают дракона и сходятся сзади. */
    private void falling(Comet m, float time) {
        float[] p = near(m.nose);
        float[] d = {(float) m.dir[0], (float) m.dir[1], (float) m.dir[2]};
        double[] x = sideways(m.dir);
        double[] y = {x[1] * d[2] - x[2] * d[1], x[2] * d[0] - x[0] * d[2], x[0] * d[1] - x[1] * d[0]};
        float k = m.power;
        float beat = 1 + 0.08F * shiver(time, 5);
        ball(add(p, d, 0.8F), 3.3F * beat * k, EMBER, 1.0F * k);
        ball(add(p, d, 0.4F), 4.6F * k, MAGENTA, 0.55F * k);
        streak(add(p, d, 1), 26 * k, 1.8F, EMBER, 1.1F * k);
        light(add(p, d, 2), 9 * k * beat, EMBER);
        light(add(p, d, -7), 4 * k, MAGENTA);
        // Две огненные оболочки, внутренняя короче и ярче. Пламя в них рисует шейдер.
        for (int layer = 0; layer < 2; layer++) {
            float wide = layer == 0 ? 6.2F : 4.6F;
            float tail = layer == 0 ? 27 : 17;
            for (int i = 0; i < 28; i++) {
                for (int j = 0; j < 14; j++) {
                    flame(p, d, x, y, i, j, wide, tail, layer, k, time);
                    flame(p, d, x, y, i + 1, j, wide, tail, layer, k, time);
                    flame(p, d, x, y, i + 1, j + 1, wide, tail, layer, k, time);
                    flame(p, d, x, y, i, j + 1, wide, tail, layer, k, time);
                }
            }
        }
        for (int i = 0; i < 18; i++) {
            float seed = i * 3.7F + 91 * (float) Math.floor(time * 0.16F + noise(i));
            float run = time * 0.16F + noise(i) - (float) Math.floor(time * 0.16F + noise(i));
            float yaw = TAU * noise(seed);
            float longer = 9 + 13 * noise(seed + 3);
            float[][] path = new float[11][];
            float[] wide = new float[11];
            for (int j = 0; j < 11; j++) {
                float s = j / 10F;
                // Профиль капли: быстро расширяется от носа, потом сужается в хвост.
                float r = 5.4F * (float) Math.sqrt(Math.min(1, s * 3.4F + 0.02F)) * (1 - 0.62F * s * s) + 0.7F * noise(seed + 5) * s;
                float back = -1.4F + longer * s * s + 3.2F * s;
                float a = yaw + 0.55F * s + 0.10F * sin(time * 0.9F + i + s * 9);
                float c = cos(a) * r;
                float n = sin(a) * r;
                path[j] = new float[] {p[0] + (float) (x[0] * c + y[0] * n) - d[0] * back, p[1] + (float) (x[1] * c + y[1] * n) - d[1] * back, p[2] + (float) (x[2] * c + y[2] * n) - d[2] * back};
                wide[j] = (0.10F + 0.17F * noise(seed + 8)) * (1 - s) * (0.5F + 0.5F * Math.min(1, s * 6));
            }
            path(path, wide, i % 5 == 0 ? MAGENTA : i % 2 == 0 ? EMBER : SMOKE_FIRE, 1.9F * k * (0.35F + 0.65F * sin(run * PI)));
        }
    }

    /** Точка оболочки-капли. v + 10 говорит шейдеру, что это огонь, а не купол. */
    private void flame(float[] p, float[] d, double[] x, double[] y, int i, int j, float wide, float tail, int layer, float power, float time) {
        float s = j / 14F;
        float a = TAU * i / 28;
        float r = wide * (float) Math.sqrt(Math.min(1, s * 3.2F)) * (1 - 0.55F * s * s) * (1 + 0.05F * sin(time * 1.3F + a * 3 + s * 8));
        float back = -1.8F + tail * s * s + 3 * s;
        float c = cos(a) * r;
        float n = sin(a) * r;
        domes.vertex(p[0] + (float) (x[0] * c + y[0] * n) - d[0] * back, p[1] + (float) (x[1] * c + y[1] * n) - d[1] * back, p[2] + (float) (x[2] * c + y[2] * n) - d[2] * back,
                a + layer * 20, 10 + s, 1, layer, 0, power / 4);
    }

    private void dome(Field f, float time) {
        float[] c = near(f.core);
        if (f.charge > 0) {
            float grow = f.charge * f.charge;
            float beat = 1 + 0.12F * shiver(time, 4) * f.charge;
            ball(c, (0.7F + 2.2F * grow) * beat, CYAN, 0.5F + 0.8F * grow);
            streak(c, 4 + 16 * grow, 0.5F + 0.7F * grow, CYAN, 0.9F * grow);
            light(c, 1 + 6 * grow * beat, CYAN);
            return;
        }
        if (f.power <= 0) {
            return;
        }
        light(c, (3.2F + 0.9F * shiver(time * 0.8F, 2)) * f.power, CYAN);
        int around = 48;
        int rows = 14;
        for (int i = 0; i < around; i++) {
            for (int j = 0; j < rows; j++) {
                float a0 = TAU * i / around;
                float a1 = TAU * (i + 1) / around;
                float y0 = -0.45F + 1.45F * j / rows;
                float y1 = -0.45F + 1.45F * (j + 1) / rows;
                shell(c, f.radius, a0, y0, f.power);
                shell(c, f.radius, a1, y0, f.power);
                shell(c, f.radius, a1, y1, f.power);
                shell(c, f.radius, a0, y1, f.power);
            }
        }
    }

    private void shell(float[] c, float r, float a, float y, float power) {
        float flat = (float) Math.sqrt(Math.max(0, 1 - y * y)) * r;
        domes.vertex(c[0] + cos(a) * flat, c[1] + y * r, c[2] + sin(a) * flat, a, y, CYAN[0], CYAN[1], CYAN[2], power / 4);
    }

    // ---------- Каждый тик ----------

    /** beams - лучи всех драконов рядом. */
    public void tick(Chips.Solid solid, List<Beam> beams) {
        float want = 0;
        for (Beam beam : beams) {
            want = Math.max(want, beam.charge > 0 ? 0.75F * beam.charge : (0.42F + 0.28F * beam.power) * beam.fade);
            if (beam.fade > 0.9F) {
                burning(beam);
            }
        }
        for (Field f : fields) {
            want = Math.max(want, f.charge > 0 ? 0.8F * f.charge : 0.62F * f.power);
            crackle(f, solid);
        }
        for (int i = 0; i < victims.size(); i++) {
            shake(victims.get(i), i);
        }
        for (Comet m : comets) {
            want = Math.max(want, 0.5F * m.power);
            trail(m);
        }
        for (Wave w : waves) {
            want = Math.max(want, w.size > 28 && w.kind % 2 == 0 ? 0.75F * (1 - Math.max(0, w.age) / (float) w.life) : 0);
        }
        gloomWas = gloom;
        gloom += (want - gloom) * (want > gloom ? 0.28F : 0.10F);
        chips.tick(solid);
        smoke.removeIf(p -> {
            p.xo = p.x;
            p.yo = p.y;
            p.zo = p.z;
            p.vx *= 0.90;
            p.vy = p.vy * 0.90 + 0.006;
            p.vz *= 0.90;
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            return ++p.age >= p.life;
        });
        waves.removeIf(w -> {
            if (w.age >= 0 && w.move != null) {
                for (int i = 0; i < 3; i++) {
                    w.at[i] += w.move[i];
                }
            }
            return ++w.age >= w.life;
        });
        flashes.removeIf(f -> ++f.age >= f.life);
        arcs.removeIf(a -> ++a.age >= a.life);
    }

    private void burning(Beam beam) {
        if (!beam.hit) {
            return;
        }
        double[] p = beam.to;
        float[] n = beam.normal;
        float power = beam.power;
        // Дым валит из дыры навстречу лучу.
        double[] back = direction(beam.to, beam.from);
        chips.spray(p[0], p[1], p[2], back[0] * 0.8 + n[0] * 0.5, back[1] * 0.8 + n[1] * 0.5, back[2] * 0.8 + n[2] * 0.5, 7 + (int) (16 * power), 0.55 + 0.7 * power, random.nextInt(4) == 0 ? 3 : -1);
        for (int i = 0; i < 2 + (int) (2 * power); i++) {
            double k = 0.2 + random.nextDouble() * (0.35 + 0.4 * power);
            double wide = power * (1 + 9 * beam.giant);
            puff(p[0] + spread() * wide, p[1] + spread() * wide, p[2] + spread() * wide, (back[0] + spread() * 0.7) * k, (back[1] + spread() * 0.7) * k + 0.05,
                    (back[2] + spread() * 0.7) * k, 0.9F + power * 0.8F + 2 * beam.giant, 2.4F + 1.6F * power + 3 * beam.giant, 0.62F, 0.17F + random.nextFloat() * 0.10F, 24 + random.nextInt(26));
        }
        float reach = 2.2F + 6.5F * power + 12 * beam.giant;
        if (random.nextInt(3) != 0) { // разряды бьют из точки удара по породе
            double[] x = sideways(new double[] {n[0], n[1], n[2]});
            double[] y = {x[1] * n[2] - x[2] * n[1], x[2] * n[0] - x[0] * n[2], x[0] * n[1] - x[1] * n[0]};
            double a = random.nextDouble() * TAU;
            double l = reach * (0.5 + 0.5 * random.nextDouble());
            double c = Math.cos(a) * l;
            double s = Math.sin(a) * l;
            double lift = 0.3 + random.nextDouble();
            arc(p.clone(), new double[] {p[0] + x[0] * c + y[0] * s + n[0] * lift, p[1] + x[1] * c + y[1] * s + n[1] * lift, p[2] + x[2] * c + y[2] * s + n[2] * lift},
                    0.13F + 0.13F * power, 0.32F, random.nextInt(3) == 0 ? CYAN : MAGENTA, 3 + random.nextInt(3));
        }
        if (random.nextInt(3) == 0) { // и скачут вдоль самого луча
            double t0 = random.nextDouble() * 0.75;
            double t1 = t0 + 0.12 + random.nextDouble() * 0.15;
            double r = Melt.width(power, beam.giant) * 1.2;
            arc(new double[] {mixed(beam, 0, t0) + spread() * r, mixed(beam, 1, t0) + spread() * r, mixed(beam, 2, t0) + spread() * r},
                    new double[] {mixed(beam, 0, t1) + spread() * r, mixed(beam, 1, t1) + spread() * r, mixed(beam, 2, t1) + spread() * r}, 0.12F, 0.3F, CYAN, 3);
        }
    }

    private static double mixed(Beam beam, int i, double t) {
        return beam.from[i] + (beam.to[i] - beam.from[i]) * t;
    }

    private static double[] direction(double[] a, double[] b) {
        double x = b[0] - a[0];
        double y = b[1] - a[1];
        double z = b[2] - a[2];
        double l = Math.max(1.0E-6, Math.sqrt(x * x + y * y + z * z));
        return new double[] {x / l, y / l, z / l};
    }

    private static double[] sideways(double[] d) {
        if (Math.abs(d[1]) > 0.95) {
            return new double[] {1, 0, 0};
        }
        double l = Math.hypot(d[0], d[2]);
        return new double[] {-d[2] / l, 0, d[0] / l};
    }

    // ---------- Кадр ----------

    private float[] near(double[] p) {
        return new float[] {(float) (p[0] - camera[0]), (float) (p[1] - camera[1]), (float) (p[2] - camera[2])};
    }

    /** Готовит всё для шейдеров. Главный луч (самый яркий) освещает мир. Возвращает его или null. */
    public Beam build(double[] camera, float time, float t, List<Beam> beams) {
        this.camera = camera;
        ribbons.clear();
        balls.clear();
        streaks.clear();
        puffs.clear();
        domes.clear();
        java.util.Arrays.fill(lights, 0);
        java.util.Arrays.fill(shocks, 0);
        java.util.Arrays.fill(shockInfo, 0);
        lightCount = 0;
        beamLight = 0;
        warp = 0;
        dark = gloomWas + (gloom - gloomWas) * t;
        java.util.Arrays.fill(smokeColor, 0);

        for (Field f : fields) {
            dome(f, time);
        }
        for (Comet m : comets) {
            falling(m, time);
        }
        for (Victim v : victims) {
            float[] p = near(new double[] {v.feet[0], v.feet[1] + v.high * 0.55, v.feet[2]});
            float beat = 0.75F + 0.35F * shiver(time * 1.1F, (int) (v.feet[0] * 7 + v.feet[2] * 3));
            ball(p, 0.75F * v.high + 0.3F, CYAN, 0.75F * Math.max(0.25F, beat));
        }
        Beam main = null;
        for (Beam beam : beams) {
            if (beam.charge > 0) {
                charging(near(beam.from), time, beam.charge);
            } else if (beam.fade > 0) {
                shining(beam, time);
            } else {
                continue;
            }
            if (main == null || beam.power + beam.fade > main.power + main.fade) {
                main = beam;
            }
        }
        if (main != null && main.charge <= 0) {
            float flicker = 0.9F + 0.1F * shiver(time * 0.6F, 3) * 0.5F;
            beamLight = (0.75F + 1.15F * main.power + 1.6F * main.giant) * main.fade * flicker;
            warp = (0.5F + 0.6F * main.power) * main.fade;
        }
        for (Flash f : flashes) {
            float k = 1 - (f.age + t) / f.life;
            if (k <= 0) {
                continue;
            }
            float[] p = near(f.at);
            float burn = k * k;
            ball(p, f.size * (1.25F - 0.6F * k), f.tint, 1.5F * burn);
            streak(p, f.size * 4.2F * (0.5F + 0.5F * k), f.size * 0.3F, f.tint, 1.3F * burn);
            light(p, f.light * burn * 0.3F, f.tint);
        }
        int n = 0;
        for (Wave w : waves) {
            if (w.age + t < 0 || n >= 4) {
                continue;
            }
            float k = Math.min(1, (w.age + t) / w.life);
            float left = 1 - k;
            float r = w.size * (1 - left * left * left);
            float[] p = near(w.at);
            shocks[n * 4] = p[0];
            shocks[n * 4 + 1] = p[1];
            shocks[n * 4 + 2] = p[2];
            shocks[n * 4 + 3] = r;
            shockInfo[n * 4] = w.strength * left * (float) Math.sqrt(left) + 1.0E-4F;
            shockInfo[n * 4 + 1] = w.thick * (0.5F + 0.9F * k);
            shockInfo[n * 4 + 2] = w.kind;
            shockInfo[n * 4 + 3] = w.mix;
            n++;
        }
        for (Arc a : arcs) {
            float k = 1 - (a.age + t) / a.life;
            // Разряд дважды меняет форму, пока гаснет.
            lightning(near(a.a), near(a.b), a.seed + (float) Math.floor(a.age * 0.5F) * 17, a.width * (0.4F + 0.6F * k), a.wild, a.tint, 1.5F * (float) Math.sqrt(Math.max(0, k)), 2);
        }
        for (Chips.Chip c : chips.sparks) {
            spark(c, t);
        }
        smoke(t);
        return main;
    }

    private void light(float[] p, float power, float[] tint) {
        if (power <= 0.02F) {
            return;
        }
        int i = lightCount;
        if (i >= 4) { // мест четыре, слабый уступает
            i = 0;
            for (int k = 1; k < 4; k++) {
                if (lights[k * 4 + 3] < lights[i * 4 + 3]) {
                    i = k;
                }
            }
            if (lights[i * 4 + 3] >= power) {
                return;
            }
        } else {
            lightCount++;
        }
        lights[i * 4] = p[0];
        lights[i * 4 + 1] = p[1];
        lights[i * 4 + 2] = p[2];
        lights[i * 4 + 3] = power;
        lightColors[i * 4] = tint[0];
        lightColors[i * 4 + 1] = tint[1];
        lightColors[i * 4 + 2] = tint[2];
        if (power > smokeColor[0] + smokeColor[1] + smokeColor[2]) {
            smokeLight[0] = p[0];
            smokeLight[1] = p[1];
            smokeLight[2] = p[2];
            for (int k = 0; k < 3; k++) {
                smokeColor[k] = tint[k] * Math.min(6, power) * 0.65F;
            }
        }
    }

    private void shining(Beam beam, float time) {
        float[] a = near(beam.from);
        float[] b = near(beam.to);
        float size = (Math.min(3.4F, Melt.width(beam.power)) + 1.2F * beam.giant) * beam.fade;
        float beat = 1 + 0.07F * shiver(time * 0.7F, 1);
        ball(a, (0.8F + size * 0.6F) * beat, VIOLET, 0.9F * beam.fade);
        streak(a, 6 + 9 * size, 0.5F + size * 0.5F, MAGENTA, 0.55F * beam.fade);
        light(a, (0.8F + 1.4F * beam.power) * beam.fade, VIOLET);
        if (beam.hit) {
            float[] p = add(b, beam.normal, 0.4F);
            ball(p, (1.4F + size * 2.0F + 9 * beam.giant) * beat, MAGENTA, 1.1F * beam.fade);
            streak(p, 9 + 13 * size, 0.7F + size * 0.6F, MAGENTA, 0.9F * beam.fade);
            light(add(b, beam.normal, 1.5F + 5 * beam.giant), (2 + 3.2F * beam.power + 7 * beam.giant) * beam.fade, MAGENTA);
        }
    }

    /** Энергия стекается по спиралям, шар сжимается и темнеет мир. */
    private void charging(float[] m, float time, float charge) {
        float grow = charge * charge * (3 - 2 * charge);
        float beat = 1 + 0.10F * shiver(time, 2) * charge;
        ball(m, (0.6F + 1.9F * grow) * beat, VIOLET, 0.4F + 1.0F * grow);
        ball(m, (0.2F + 0.75F * grow) * beat, CYAN, 1.3F * grow);
        streak(m, 3 + 15 * grow, 0.5F + 0.6F * grow, VIOLET, 0.8F * grow);
        light(m, 0.4F + 4.2F * grow, VIOLET);
        for (int i = 0; i < 34; i++) {
            float phase = time * 0.058F + noise(i);
            float seed = i + 41 * (float) Math.floor(phase);
            float k = phase - (float) Math.floor(phase);
            float yaw = noise(seed + 7) * TAU;
            float tilt = (noise(seed + 13) - 0.5F) * 2.4F;
            float[][] path = new float[9][];
            float[] wide = new float[9];
            for (int j = 0; j < 9; j++) {
                float s = Math.max(0, Math.min(1, k + 0.17F - j * 0.032F * (0.6F + k)));
                float r = 9.5F * (float) Math.pow(1 - s, 1.7) + 0.2F;
                float a = yaw + s * s * 5.2F;
                path[j] = new float[] {m[0] + cos(a) * r, m[1] + sin(tilt) * r * (1 - 0.4F * s) + sin(a * 2) * 0.12F * r, m[2] + sin(a) * r};
                wide[j] = (0.03F + 0.06F * k) * (1 - j / 9F);
            }
            path(path, wide, i % 4 == 0 ? CYAN : i % 2 == 0 ? MAGENTA : VIOLET, 1.7F * charge * Math.min(1, k * 3));
        }
        if (charge > 0.35F) {
            for (int i = 0; i < 4; i++) { // шар «пробивает» короткими разрядами
                float s = (float) Math.floor(time * 0.8F) * 3.3F + i * 9;
                float a = noise(s) * TAU;
                float l = (1.6F + 2.6F * grow) * (0.6F + 0.6F * noise(s + 4));
                lightning(m, new float[] {m[0] + cos(a) * l, m[1] + (noise(s + 2) - 0.5F) * 2 * l, m[2] + sin(a) * l}, s, 0.11F, 0.35F, CYAN, 1.2F * grow, 1);
            }
        }
    }

    static float noise(float i) {
        double v = Math.sin(i * 12.9898) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    private void spark(Chips.Chip c, float t) {
        float left = 1 - (c.age + t) / c.life;
        if (left <= 0) {
            return;
        }
        float[] p = near(new double[] {c.x(t), c.y(t), c.z(t)});
        // Остывает: белая, розовая, фиолетовая. Огненные - жёлтая, красная.
        boolean fire = c.what >= 2;
        float[] tint = fire ? new float[] {1, 0.16F + 0.55F * left, 0.03F + 0.3F * left * left} : new float[] {0.45F + 0.55F * left, 0.08F + 0.45F * left * left, 0.75F};
        float[] tail = {p[0] - (float) c.vx * 3.2F, p[1] - (float) c.vy * 3.2F, p[2] - (float) c.vz * 3.2F};
        path(new float[][] {p, blendPoint(p, tail, 0.5F), tail}, new float[] {c.size * 0.7F, c.size * 0.5F, c.size * 0.05F}, tint, 2.4F * Math.min(1, left * 1.6F));
    }

    private void smoke(float t) {
        List<Puff> order = new ArrayList<>(smoke);
        order.sort((a, b) -> Double.compare(far(b), far(a)));
        for (Puff p : order) {
            float k = (p.age + t) / p.life;
            float[] m = near(new double[] {p.xo + (p.x - p.xo) * t, p.yo + (p.y - p.yo) * t, p.zo + (p.z - p.zo) * t});
            float d = length(m);
            if (d < 0.6F) {
                continue;
            }
            float size = p.size + p.grow * (float) Math.sqrt(k);
            float[] x = right(m);
            float[] y = cross(x, unit(m));
            float turn = p.seed * 1.7F + k * (p.seed % 2 == 0 ? 0.5F : -0.5F);
            // Не залепляет экран, если дракон влетел в дым.
            float alpha = p.alpha * Math.min(1, (d - 0.6F) / 5) * Math.min(1, (p.age + t) / 2);
            int age = Math.min(63, (int) (k * 64));
            float shade = p.shade;
            for (int i = 0; i < 4; i++) {
                float u = i == 0 || i == 3 ? -1 : 1;
                float v = i < 2 ? -1 : 1;
                float a = u * cos(turn) - v * sin(turn);
                float b = u * sin(turn) + v * cos(turn);
                puffs.vertex(m[0] + (x[0] * a + y[0] * b) * size, m[1] + (x[1] * a + y[1] * b) * size, m[2] + (x[2] * a + y[2] * b) * size,
                        u + p.seed * 4, v + age * 4, shade, shade * 0.92F, shade * 1.08F, alpha);
            }
        }
    }

    private double far(Puff p) {
        double x = p.x - camera[0];
        double y = p.y - camera[1];
        double z = p.z - camera[2];
        return x * x + y * y + z * z;
    }

    // ---------- Фигуры ----------

    private static float length(float[] a) {
        return (float) Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
    }

    private static float[] right(float[] p) {
        float l = (float) Math.sqrt(p[0] * p[0] + p[2] * p[2]);
        return l < 1.0E-3F ? new float[] {1, 0, 0} : new float[] {-p[2] / l, 0, p[0] / l};
    }

    /** Квадрат лицом к камере, шар в нём рисует шейдер. */
    private void ball(float[] p, float r, float[] tint, float power) {
        card(balls, p, r * 2.4F, r * 2.4F, tint, power);
    }

    private void streak(float[] p, float wide, float high, float[] tint, float power) {
        card(streaks, p, wide, high, tint, power);
    }

    private static void card(FxMesh mesh, float[] p, float wide, float high, float[] tint, float power) {
        if (power <= 0.003F || length(p) < 0.3F) {
            return;
        }
        float[] x = right(p);
        float[] y = cross(x, unit(p));
        float a = Math.min(1, power / 4);
        for (int i = 0; i < 4; i++) {
            float u = i == 0 || i == 3 ? -1 : 1;
            float v = i < 2 ? -1 : 1;
            mesh.vertex(p[0] + x[0] * u * wide + y[0] * v * high, p[1] + x[1] * u * wide + y[1] * v * high, p[2] + x[2] * u * wide + y[2] * v * high,
                    u, v, tint[0], tint[1], tint[2], a);
        }
    }

    /** Непрерывная лента по точкам, всегда лицом к камере, без щелей на сгибах. */
    private void path(float[][] points, float[] wide, float[] tint, float power) {
        float a = Math.min(1, power / 4);
        if (a <= 0.002F) {
            return;
        }
        float[] s0 = null;
        for (int i = 0; i < points.length; i++) {
            float[] before = points[Math.max(0, i - 1)];
            float[] after = points[Math.min(points.length - 1, i + 1)];
            float[] side = cross(new float[] {after[0] - before[0], after[1] - before[1], after[2] - before[2]}, points[i]);
            float l = length(side);
            if (l < 1.0E-6F) {
                side = new float[] {0, 0, 0};
                l = 1;
            }
            // Мягкий ореол шире самой нити.
            float k = wide[i] * 3.2F / l;
            float[] s1 = {side[0] * k, side[1] * k, side[2] * k};
            if (s0 != null) {
                float[] p = points[i - 1];
                float[] q = points[i];
                ribbons.vertex(p[0] - s0[0], p[1] - s0[1], p[2] - s0[2], -1, 2, tint[0], tint[1], tint[2], a);
                ribbons.vertex(p[0] + s0[0], p[1] + s0[1], p[2] + s0[2], 1, 2, tint[0], tint[1], tint[2], a);
                ribbons.vertex(q[0] + s1[0], q[1] + s1[1], q[2] + s1[2], 1, 2, tint[0], tint[1], tint[2], a);
                ribbons.vertex(q[0] - s1[0], q[1] - s1[1], q[2] - s1[2], -1, 2, tint[0], tint[1], tint[2], a);
            }
            s0 = s1;
        }
    }

    /** Молния делением пополам: крупные изломы, мелкая рябь, ветки. */
    private void lightning(float[] a, float[] b, float seed, float width, float wild, float[] tint, float power, int branches) {
        int n = 32;
        float[][] p = new float[n + 1][];
        p[0] = a;
        p[n] = b;
        float l = length(new float[] {b[0] - a[0], b[1] - a[1], b[2] - a[2]});
        float amp = l * wild;
        for (int gap = n; gap > 1; gap /= 2) {
            for (int i = gap / 2; i < n; i += gap) {
                float[] m = blendPoint(p[i - gap / 2], p[i + gap / 2], 0.5F);
                for (int k = 0; k < 3; k++) {
                    m[k] += (noise(seed + i * 3.1F + k * 7.7F) - 0.5F) * amp;
                }
                p[i] = m;
            }
            amp *= 0.54F;
        }
        float[] wide = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            wide[i] = width * (0.35F + 0.65F * (1 - i / (float) n)) * (0.7F + 0.6F * noise(seed + i));
        }
        path(p, wide, tint, power);
        for (int k = 0; k < branches; k++) {
            int i = 5 + (int) (noise(seed + k * 5.3F) * (n - 10));
            float reach = l * (0.18F + 0.25F * noise(seed + k * 2.9F));
            float[] end = {p[i][0] + (b[0] - a[0]) / l * reach + (noise(seed + k + 0.3F) - 0.5F) * reach * 1.6F,
                    p[i][1] + (b[1] - a[1]) / l * reach + (noise(seed + k + 0.6F) - 0.5F) * reach * 1.6F,
                    p[i][2] + (b[2] - a[2]) / l * reach + (noise(seed + k + 0.9F) - 0.5F) * reach * 1.6F};
            lightning(p[i], end, seed + 100 + k * 31, width * 0.5F, wild, tint, power * 0.7F, 0);
        }
    }
}
