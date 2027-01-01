package com.proxydeniqa.mechforge.client.fx;

import static com.proxydeniqa.mechforge.client.fx.Geo.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Режиссёр эффектов: хранит искры, дым, волны и свет, каждый кадр готовит вершины и числа для шейдеров.
 * Не зависит от Minecraft, поэтому ролик-превью рисуется этим же кодом.
 */
public final class FxScene {
    /** Луч одного робота в этом кадре, координаты мира. */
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
        public float[] tint = {1, 0.31F, 0.85F};
    }

    /** Электрошок одного робота: копит заряд, потом держит купол. */
    public static final class Field {
        public double[] core;
        public float radius;
        /** 0..1 пока копит, иначе 0. */
        public float charge;
        public float power;
        /** Точки на теле дракона: рога, крылья, хвост. Между ними бегают разряды. */
        public double[][] body = {};
        /** Щит, а не оружие: не искрит и не гасит свет вокруг. */
        public boolean calm;
        public float[] tint = {1, 0.31F, 0.85F};
    }

    /** Кого бьёт током. */
    public static final class Victim {
        public double[] feet;
        public float wide;
        public float high;
        public float[] tint = {1, 0.31F, 0.85F};
    }

    /** Чёрная дыра: втягивает искры, обломки и дым. Заполняется снаружи каждый кадр. */
    public static final class Hole {
        public double[] center;
        public float radius = 2.4F;
        public float power;
        public float[] tint = {0.6F, 0.3F, 1};
    }

    /** Шип из земли: каменный, ледяной, любой блок. Рисует владелец, здесь только рост и жизнь. */
    public static final class Spike {
        public double x;
        public double y;
        public double z;
        public float yaw;
        public float tilt;
        public float high;
        public float wide;
        /** Номер блока. */
        public int what;
        private int age;
        private int life;

        /** Высота 0..1: выстреливает с перелётом, стоит, уходит в землю. */
        public float grown(float t) {
            float a = age + t;
            if (a <= 0) {
                return 0;
            }
            float up = a < 6 ? 1.18F * (float) Math.sin(Math.min(1, a / 5) * Math.PI * 0.55) : 1 + 0.08F * Math.max(0, 1 - (a - 6) / 4);
            return Math.min(up, Math.max(0, (life - a) / 10));
        }
    }

    /** Дракон падает метеором. */
    public static final class Comet {
        public double[] nose;
        /** Куда летит, длина 1. */
        public double[] dir;
        public float power;
        /** 1 = как дракон, меньше - мельче. */
        public float size = 1;
        /** null = цветом последнего эффекта. */
        public float[] tint;
    }

    /** Летящая ракета: огонь из сопла. Сам корпус рисует владелец. */
    public static final class Missile {
        public double[] at;
        public double[] dir;
        public float[] tint = {1, 0.42F, 0.12F};
    }

    /** Заряд плазмы: яркий шар и хвост. */
    public static final class Bolt {
        public double[] at;
        public double[] dir;
        public float size = 1;
        public float[] tint = {0.3F, 0.9F, 1};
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
        private float[] tint;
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
    /** Краски текущего эффекта: чистый неон робота, он же глубже и он же светлее. Меняет ink(). */
    private float[] inkMain = {1, 0.16F, 0.72F};
    private float[] inkDeep = {0.5F, 0.14F, 1};
    private float[] inkPale = {0.2F, 0.8F, 1};
    private static final float[] EMBER = {1, 0.42F, 0.12F};
    private static final float[] SMOKE_FIRE = {1, 0.30F, 0.05F};
    private static final float TAU = PI * 2;

    /** Заполняются снаружи перед tick() и build(). */
    public final List<Field> fields = new ArrayList<>();
    public final List<Victim> victims = new ArrayList<>();
    public final List<Comet> comets = new ArrayList<>();
    public final List<Missile> missiles = new ArrayList<>();
    public final List<Bolt> bolts = new ArrayList<>();
    public final List<Hole> holes = new ArrayList<>();
    public final List<Spike> spikes = new ArrayList<>();

    public final Chips chips = new Chips();
    private int thin;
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
    public final float[] shockColors = new float[16];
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
        missiles.clear();
        holes.clear();
        spikes.clear();
        gloom = gloomWas = 0;
    }

    /** Нечего рисовать - весь конвейер выключается и не стоит ни кадра. */
    public boolean quiet() {
        return holes.isEmpty() && missiles.isEmpty() && fields.isEmpty() && victims.isEmpty() && comets.isEmpty() && smoke.isEmpty() && waves.isEmpty() && flashes.isEmpty() && arcs.isEmpty() && chips.sparks.isEmpty() && gloom < 0.004F && gloomWas < 0.004F;
    }

    private double spread() {
        return random.nextDouble() * 2 - 1;
    }

    // ---------- События ----------

    private void puff(double x, double y, double z, double vx, double vy, double vz, float size, float grow, float alpha, float shade, int life) {
        if (Chips.light && ++thin % 2 == 0) {
            return;
        }
        if (smoke.size() > (Chips.light ? 130 : 320)) {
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
        w.tint = inkMain;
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

    /** Чистый насыщенный цвет: самый слабый канал приглушён, яркость у всех красок одинаковая. Белый остаётся белым. */
    public static float[] pure(float[] c) {
        float most = Math.max(0.01F, Math.max(c[0], Math.max(c[1], c[2])));
        float[] out = new float[3];
        for (int i = 0; i < 3; i++) {
            float v = c[i] / most;
            out[i] = v * v * 0.75F + v * 0.25F;
        }
        return out;
    }

    /** Все следующие эффекты этого цвета. Массивы новые: старые вспышки помнят свои краски. */
    public FxScene ink(float[] neon) {
        inkMain = pure(neon);
        inkDeep = new float[3];
        inkPale = new float[3];
        for (int i = 0; i < 3; i++) {
            // Глубокий сдвинут к соседнему каналу, светлый чуть разбавлен белым: ещё белее его сделает шейдер.
            inkDeep[i] = 0.62F * inkMain[i] + 0.16F * inkMain[(i + 1) % 3];
            inkPale[i] = 0.8F * inkMain[i] + 0.2F;
        }
        chips.tint = inkMain;
        return this;
    }

    /** Выстрел: конус раздвигает воздух, из пасти вылетает кольцо дыма. */
    public void fire(double[] mouth, double[] dir) {
        wave(mouth, new double[] {dir[0] * 0.8, dir[1] * 0.8, dir[2] * 0.8}, 11, 1, 1.3F, 0, 0.3F, 9, 0);
        flash(mouth, 3.4F, 14, inkMain, 8);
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
        flash(p, 11, 46, inkMain, 13);
        flash(p, 3.5F, 22, EMBER, 50);
        chips.spray(p[0], p[1], p[2], out[0], out[1] + 0.3, out[2], 210, 2.1, -1);
        chips.spray(p[0], p[1], p[2], out[0] * 0.5, 0.8, out[2] * 0.5, 90, 1.0, 3);
        for (int i = 0; i < 14; i++) {
            double[] end = {p[0] + (out[0] + spread() * 1.3) * 12, p[1] + (out[1] + spread() * 1.1) * 9, p[2] + (out[2] + spread() * 1.3) * 12};
            arc(p, end, 0.34F, 0.34F, i % 3 == 0 ? inkPale : inkMain, 6 + random.nextInt(6));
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
            flash(new double[] {p[0], p[1] + 2, p[2]}, size * 0.7F, 22, inkMain, 14);
            chips.spray(p[0], p[1] + 1, p[2], 0, 1, 0, 130, 1.5, -1);
            for (int i = 0; i < 9; i++) {
                double a = TAU * i / 9 + spread() * 0.3;
                arc(new double[] {p[0], p[1] + 1, p[2]}, new double[] {p[0] + Math.cos(a) * size, p[1] + 0.3, p[2] + Math.sin(a) * size}, 0.24F, 0.3F, inkPale, 8);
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
        flash(p, 9, 40, inkPale, 11);
        flash(p, 3, 16, inkDeep, 30);
        for (int i = 0; i < 16; i++) {
            double a = TAU * (i + random.nextDouble() * 0.6) / 16;
            double k = radius * (0.7 + 0.3 * random.nextDouble());
            arc(p.clone(), new double[] {p[0] + Math.cos(a) * k, i % 2 == 0 ? floor + 0.2 : p[1] + random.nextDouble() * radius * 0.7, p[2] + Math.sin(a) * k},
                    0.30F, 0.20F, i % 3 == 0 ? inkDeep : inkPale, 6 + random.nextInt(6));
        }
        chips.spray(p[0], p[1], p[2], 0, 0.2, 0, 120, 1.9, 0);
    }

    /** Луч раскалился ещё на ступень: кольцо по лучу и вспышка в пасти. */
    public void surge(double[] mouth, double[] dir, int stage) {
        for (int i = 0; i < 2; i++) {
            wave(mouth, new double[] {dir[0] * 2.2, dir[1] * 2.2, dir[2] * 2.2}, 5 + stage * 2, 0.75F, 0.9F, 0, i * 0.8F, 13, i * 3);
        }
        flash(mouth, 2 + 0.6F * stage, 10 + 3 * stage, stage > 2 ? EMBER : inkMain, 9);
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
        flash(high, radius * 0.5F, 26, inkMain, 40);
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
            arc(new double[] {p[0], p[1] + 0.6, p[2]}, new double[] {p[0] + Math.cos(a) * l, p[1] + 0.4, p[2] + Math.sin(a) * l}, 0.30F, 0.22F, i % 2 == 0 ? EMBER : inkMain, 7 + random.nextInt(9));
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

    // ---------- Удары робота: цвет берётся из его неона ----------

    /** Удар железом: вспышка, волна в воздухе и сноп искр. dir - куда летят искры. */
    public void clash(double[] p, double[] dir, float[] tint, float power) {
        ink(tint);
        flash(p, 1.4F + 2.2F * power, 9 * power, tint, 7);
        flash(p, 0.8F + power, 5 * power, EMBER, 11);
        wave(p, null, 3 + 6 * power, 0.35F + 0.45F * power, 0.9F, 0, 0.4F, 9, 0);
        chips.spray(p[0], p[1], p[2], dir[0], dir[1] + 0.25, dir[2], (int) (18 + 44 * power), 0.5 + 0.6 * power, 3);
        for (int i = 0; i < 5 + 7 * power; i++) {
            puff(p[0], p[1], p[2], dir[0] * 0.12 + spread() * 0.16, 0.05 + random.nextDouble() * 0.08, dir[2] * 0.12 + spread() * 0.16, 0.5F, 1.4F + power, 0.4F, 0.36F, 16 + random.nextInt(12));
        }
    }

    /** Разрез клинком: тонкий росчерк поперёк взгляда и искры вдоль него. */
    public void cut(double[] p, double[] dir, float[] tint, float power) {
        ink(tint);
        double sx = -dir[2];
        double sz = dir[0];
        double r = 2.4 + 1.6 * power;
        double[] a = {p[0] - sx * r, p[1] + r * 0.8, p[2] - sz * r};
        double[] b = {p[0] + sx * r, p[1] - r * 0.8, p[2] + sz * r};
        arc(a, b, 0.42F, 0.02F, tint, 6);
        arc(a, b, 0.16F, 0.03F, tint, 9);
        flash(p, 1.2F + power, 7 * power, tint, 7);
        chips.spray(p[0], p[1], p[2], sx, 0.1, sz, (int) (22 * power), 0.9, -1);
        chips.spray(p[0], p[1], p[2], -sx, 0.3, -sz, (int) (14 * power), 0.7, 3);
    }

    /** Тяжёлое приземление: кольцо пыли, дрожь воздуха, искры из-под ног. */
    public void land(double[] p, float[] tint, float power) {
        ink(tint);
        ground(p, 7 + 8 * power, false);
        wave(p, null, 10 + 12 * power, 0.5F + 0.6F * power, 1.3F, 1, 0.2F, 20, 0);
        flash(new double[] {p[0], p[1] + 0.8, p[2]}, 1.5F + 3 * power, 6 * power, tint, 9);
        chips.spray(p[0], p[1] + 0.4, p[2], 0, 0.8, 0, (int) (16 + 60 * power), 0.6 + 0.7 * power, 3);
    }

    /** Бур грызёт породу: искры веером и каменная пыль. */
    public void drill(double[] p, double[] dir, float[] tint, float power) {
        ink(tint);
        flash(p, 0.7F + 1.1F * power, 3 + 6 * power, power > 0.8F ? tint : EMBER, 6);
        chips.spray(p[0], p[1], p[2], dir[0], dir[1] + 0.2, dir[2], (int) (8 + 20 * power), 0.5 + 0.5 * power, 3);
        for (int i = 0; i < 3; i++) {
            puff(p[0] + spread(), p[1] + spread(), p[2] + spread(), dir[0] * 0.14 + spread() * 0.1, 0.03 + random.nextDouble() * 0.05, dir[2] * 0.14 + spread() * 0.1, 0.7F, 1.9F, 0.42F, 0.40F, 18 + random.nextInt(14));
        }
    }

    /** Сварка: короткая дуга и капли металла. */
    public void weld(double[] p, float[] tint, float power) {
        ink(tint);
        double[] end = {p[0] + spread() * 0.8, p[1] + spread() * 0.6, p[2] + spread() * 0.8};
        arc(p, end, 0.10F + 0.08F * power, 0.3F, tint, 4);
        flash(p, 0.6F + 0.8F * power, 4 + 5 * power, tint, 5);
        chips.spray(p[0], p[1], p[2], spread() * 0.4, 0.3, spread() * 0.4, (int) (8 + 14 * power), 0.4 + 0.3 * power, 3);
    }

    /** Робот сломался: разряды по корпусу и чёрный дым. */
    public void wreck(double[] p, float[] tint) {
        ink(tint);
        flash(p, 5, 20, tint, 14);
        flash(p, 2.5F, 12, EMBER, 30);
        wave(p, null, 18, 0.9F, 1.8F, 0, 0.3F, 16, 0);
        chips.spray(p[0], p[1], p[2], 0, 1, 0, 120, 1.2, 3);
        for (int i = 0; i < 8; i++) {
            arc(p, new double[] {p[0] + spread() * 4, p[1] + spread() * 4, p[2] + spread() * 4}, 0.2F, 0.32F, tint, 6 + random.nextInt(9));
        }
        for (int i = 0; i < 26; i++) {
            puff(p[0] + spread(), p[1] + spread(), p[2] + spread(), spread() * 0.09, 0.08 + random.nextDouble() * 0.14, spread() * 0.09, 1.1F, 3, 0.7F, 0.10F, 44 + random.nextInt(40));
        }
    }

    /** Взмах крыльев: воздух бьёт вниз и поднимает пыль, если земля близко. ground - высота земли. */
    public void gust(double[] p, double ground, float power) {
        double high = p[1] - ground;
        if (high > 14) {
            return;
        }
        float near = (float) (1 - Math.max(0, high) / 14) * power;
        double[] floor = {p[0], ground, p[2]};
        wave(floor, null, 9 + 5 * power, 0.16F * near, 1.5F, 1, 0.9F, 14, 0);
        for (int i = 0; i < 16 * near; i++) {
            double a = random.nextDouble() * TAU;
            double k = 0.28 + 0.3 * random.nextDouble();
            puff(p[0] + Math.cos(a) * 2.5, ground + 0.2, p[2] + Math.sin(a) * 2.5, Math.cos(a) * k, 0.03 + random.nextDouble() * 0.06, Math.sin(a) * k, 0.7F, 2.2F, 0.34F * near + 0.06F, 0.42F, 18 + random.nextInt(14));
        }
    }

    /** Рывок: хлопок воздуха за спиной и кольцо вперёд. dir - куда рванул. */
    public void dash(double[] p, double[] dir, float[] tint) {
        ink(tint);
        wave(p, new double[] {dir[0] * 0.5, dir[1] * 0.5, dir[2] * 0.5}, 9, 0.7F, 1.1F, 0, 0.5F, 11, 0);
        flash(p, 2.4F, 8, inkMain, 8);
        chips.spray(p[0], p[1], p[2], -dir[0], -dir[1], -dir[2], 34, 1.1, -1);
    }

    /** Жало ткнуло: ток уходит в цель тремя изломами. */
    public void sting(double[] from, double[] to, float[] tint) {
        ink(tint);
        strike(from, to);
    }

    /** Деталь прокачана: ток из ядра бежит к ней, она вспыхивает, по корпусу расходится волна. */
    public void upgrade(double[] core, List<double[]> parts, float[] tint) {
        ink(tint);
        flash(core, 1.8F, 7, inkMain, 12);
        for (double[] part : parts) {
            for (int i = 0; i < 3; i++) {
                arc(core, part, 0.24F - i * 0.05F, 0.16F + i * 0.06F, i == 1 ? inkDeep : inkPale, 9 + i * 4);
            }
            flash(part, 2.6F, 11, inkPale, 16);
            wave(part, null, 7, 0.55F, 1, 0, 0.6F, 14, 2);
            chips.spray(part[0], part[1], part[2], 0, 0.7, 0, 46, 0.8, -1);
            chips.spray(part[0], part[1], part[2], 0, 0.3, 0, 18, 0.6, 3);
        }
    }

    // ---------- Большие эффекты для ядер и приёмов ----------

    /** Сейсмоволна: шипы вырываются дорожкой от from по dir. heights - высота земли в точке x, z. */
    public void quake(double[] from, double[] dir, int length, int block, java.util.function.DoubleBinaryOperator heights) {
        double l = Math.max(1e-6, Math.sqrt(dir[0] * dir[0] + dir[2] * dir[2]));
        double x = dir[0] / l;
        double z = dir[2] / l;
        for (int i = 2; i < length; i++) {
            for (int side = -1; side <= 1; side++) {
                double off = side * (1.3 + 0.10 * i) + spread() * 0.3;
                double px = from[0] + x * i * 1.15 - z * off;
                double pz = from[2] + z * i * 1.15 + x * off;
                float big = side == 0 ? 1 : 0.62F;
                spike(px, heights.applyAsDouble(px, pz), pz, (float) Math.atan2(x, z) + side * 0.5F, 24 + 12 * Math.abs(side), (2.2F + 0.17F * i) * big * (0.7F + 0.6F * random.nextFloat()), (1.5F + 0.05F * i) * big, block, i, 46);
            }
        }
        wave(new double[] {from[0] + x * length * 0.5, from[1] + 0.4, from[2] + z * length * 0.5}, null, length * 0.9F, 0.9F, 1.6F, 1, 0.1F, 24, 0);
    }

    /** Корона шипов: ледяной взрыв вокруг робота. */
    public void crown(double[] center, float radius, int block, java.util.function.DoubleBinaryOperator heights) {
        for (int ring = 0; ring < 4; ring++) {
            double r = radius * (0.34 + 0.22 * ring);
            int n = 9 + ring * 7;
            for (int i = 0; i < n; i++) {
                double a = TAU * (i + 0.5 * (ring % 2) + spread() * 0.2) / n;
                double px = center[0] + Math.cos(a) * r;
                double pz = center[2] + Math.sin(a) * r;
                spike(px, heights.applyAsDouble(px, pz), pz, (float) Math.atan2(Math.cos(a), Math.sin(a)), 20 + 12 * random.nextFloat(), (2 + 1.1F * ring) * (0.55F + 0.9F * random.nextFloat()), 1.1F + 0.3F * ring, block, 1 + ring * 3, 70);
            }
        }
        double[] low = {center[0], center[1] + 0.4, center[2]};
        flash(new double[] {center[0], center[1] + 3, center[2]}, 7, 34, inkPale, 16);
        wave(low, null, radius * 1.5F, 1.4F, 2.2F, 1, 1, 26, 0);
        wave(low, null, radius * 1.1F, 0.9F, 1.6F, 0, 0.8F, 20, 3);
        chips.spray(low[0], low[1] + 1, low[2], 0, 0.8, 0, 150, 1.8, -1);
        for (int i = 0; i < 40; i++) { // морозный пар стелется кольцом
            double a = TAU * i / 40;
            double k = 0.55 + 0.4 * random.nextDouble();
            puff(low[0], low[1] + 0.4, low[2], Math.cos(a) * k, 0.03, Math.sin(a) * k, 1.4F, 3.4F, 0.4F, 0.85F, 40 + random.nextInt(20));
        }
    }

    private void spike(double x, double y, double z, float yaw, float tilt, float high, float wide, int block, int delay, int life) {
        Spike s = new Spike();
        s.x = x;
        s.y = y;
        s.z = z;
        s.yaw = yaw;
        s.tilt = tilt;
        s.high = high;
        s.wide = wide;
        s.what = block;
        s.age = -delay;
        s.life = life + random.nextInt(8);
        spikes.add(s);
    }

    /** Гроза: молния с неба в точку с заревом в облаке. */
    public void thunder(double[] to) {
        double[] sky = {to[0] + spread() * 7, to[1] + 34, to[2] + spread() * 7};
        double[] bend = {to[0] + spread() * 4, to[1] + 15, to[2] + spread() * 4};
        arc(sky, bend, 0.5F, 0.16F, inkPale, 10);
        arc(bend, to, 0.55F, 0.13F, inkPale, 10);
        arc(sky, to, 0.26F, 0.2F, inkDeep, 13);
        flash(to, 6, 30, inkPale, 10);
        flash(sky, 9, 10, inkDeep, 12);
        wave(to, null, 12, 0.9F, 1.4F, 0, 0.9F, 13, 0);
        for (int i = 0; i < 5; i++) { // ток растекается по земле
            double a = random.nextDouble() * TAU;
            double r = 4 + 4 * random.nextDouble();
            arc(to.clone(), new double[] {to[0] + Math.cos(a) * r, to[1] + 0.2, to[2] + Math.sin(a) * r}, 0.2F, 0.24F, inkMain, 8 + random.nextInt(7));
        }
        chips.spray(to[0], to[1] + 0.3, to[2], 0, 0.9, 0, 60, 1.3, -1);
    }

    /** Ракета: белое ядро огня и язык из сопла, дрожит. */
    private void jet(Missile m, float time) {
        float[] p = near(m.at);
        float[] d = {(float) m.dir[0], (float) m.dir[1], (float) m.dir[2]};
        float beat = 1 + 0.2F * shiver(time * 2, (int) (m.at[0] * 5));
        float[][] line = new float[7][];
        float[] wide = new float[7];
        for (int i = 0; i < 7; i++) {
            line[i] = add(p, d, -0.6F - 0.42F * i * beat);
            wide[i] = 0.24F * (1 - i / 7F) + 0.01F;
        }
        path(line, wide, EMBER, 2.2F);
        ball(line[0], 0.7F * beat, EMBER, 1.5F);
        ball(line[1], 1.3F * beat, inkMain, 0.6F);
        light(line[0], 1.6F * beat, EMBER);
    }

    /** Плазма: шар вытянут по ходу, за ним рвётся хвост. */
    private void plasma(Bolt b, float time) {
        float[] p = near(b.at);
        float[] d = {(float) b.dir[0], (float) b.dir[1], (float) b.dir[2]};
        float beat = 1 + 0.14F * shiver(time * 2.3F, (int) (b.at[0] * 3 + b.at[2] * 5));
        float[][] line = new float[8][];
        float[] wide = new float[8];
        for (int i = 0; i < 8; i++) {
            line[i] = add(p, d, 0.35F * b.size - 0.46F * i * b.size);
            wide[i] = 0.24F * b.size * (1 - i / 8F) + 0.01F;
        }
        path(line, wide, inkMain, 2.4F);
        ball(p, 0.62F * b.size * beat, inkPale, 1.7F);
        ball(p, 1.25F * b.size * beat, inkMain, 0.55F);
        light(p, 1.5F * b.size * beat, inkMain);
    }

    /** Выстрел пушки: вспышка у среза, кольцо воздуха вперёд, дымок. */
    public void muzzle(double[] p, double[] dir, float[] tint, float power) {
        ink(tint);
        flash(p, 0.8F + 0.8F * power, 4 * power, inkPale, 4);
        wave(p, new double[] {dir[0] * 0.7, dir[1] * 0.7, dir[2] * 0.7}, 2 + 2 * power, 0.35F * power, 0.7F, 0, 0.7F, 7, 0);
        chips.spray(p[0], p[1], p[2], dir[0], dir[1], dir[2], (int) (5 * power), 0.55, -1);
        for (int i = 0; i < 3; i++) {
            puff(p[0], p[1], p[2], dir[0] * 0.14 + spread() * 0.05, dir[1] * 0.14 + 0.03, dir[2] * 0.14 + spread() * 0.05, 0.35F, 1.1F, 0.34F, 0.5F, 14 + random.nextInt(8));
        }
    }

    /** Плазма расплескалась. out - наружу от того, во что попала. */
    public void splash(double[] p, double[] out, float[] tint, float power) {
        ink(tint);
        flash(p, 1.2F + 1.3F * power, 9 * power, inkPale, 6);
        flash(p, 0.8F + 0.8F * power, 5 * power, inkMain, 10);
        wave(p, null, 2 + 4 * power, 0.5F * power, 0.8F, 0, 0.8F, 8, 0);
        chips.spray(p[0], p[1], p[2], out[0], out[1] + 0.25, out[2], (int) (5 + 14 * power), 0.5 + 0.3 * power, -1);
        for (int i = 0; i < 2 + 3 * power; i++) {
            arc(p.clone(), new double[] {p[0] + out[0] + spread() * 2 * power, p[1] + out[1] + spread() * 1.6 * power, p[2] + out[2] + spread() * 2 * power}, 0.09F, 0.3F, inkPale, 4 + random.nextInt(4));
        }
        for (int i = 0; i < 4; i++) {
            puff(p[0], p[1], p[2], out[0] * 0.08 + spread() * 0.1, 0.04 + random.nextDouble() * 0.05, out[2] * 0.08 + spread() * 0.1, 0.4F, 1.1F + 0.5F * power, 0.32F, 0.5F, 14 + random.nextInt(10));
        }
    }

    /** Крик ворона: воздух рвётся кольцами вдоль взгляда, по земле гонит пыль. floor - высота земли у робота. */
    public void scream(double[] mouth, double[] dir, float[] tint, double reach, double floor) {
        ink(tint);
        flash(mouth, 2, 8, inkMain, 7);
        for (int i = 0; i < 6; i++) { // кольца догоняют друг друга, каждое шире
            wave(mouth.clone(), new double[] {dir[0] * reach / 15, dir[1] * reach / 15, dir[2] * reach / 15}, 4.6F + 0.7F * i, 1.15F - 0.1F * i, 0.6F, 0, 0.95F - 0.1F * i, 15, i * 2);
        }
        double yaw = Math.atan2(dir[2], dir[0]);
        for (int i = 0; i < 34; i++) {
            double a = yaw + spread() * 0.55;
            double r = 2 + random.nextDouble() * (reach - 3);
            double k = 0.45 + 0.35 * random.nextDouble();
            puff(mouth[0] + Math.cos(a) * r, floor + 0.3, mouth[2] + Math.sin(a) * r, Math.cos(a) * k, 0.03 + random.nextDouble() * 0.06, Math.sin(a) * k, 0.6F, 2, 0.4F, 0.44F, 16 + random.nextInt(16));
        }
        chips.spray(mouth[0], mouth[1], mouth[2], dir[0], dir[1], dir[2], 12, 1.3, -1);
    }

    /** Клешня сомкнулась. fury 0..0.6 - разгон: искр всё больше. */
    public void pinch(double[] p, double[] dir, float[] tint, float fury) {
        ink(tint);
        flash(p, 0.7F + 0.9F * fury, 2.4F + 4 * fury, fury > 0.3F ? inkMain : EMBER, 5);
        double sx = -dir[2];
        double sz = dir[0];
        for (int s = -1; s <= 1; s += 2) { // три когтя сходятся
            arc(new double[] {p[0] + sx * s * 1.5, p[1] + 0.9, p[2] + sz * s * 1.5}, p.clone(), 0.10F + 0.14F * fury, 0.03F, tint, 5);
        }
        arc(new double[] {p[0], p[1] - 1.5, p[2]}, p.clone(), 0.10F + 0.14F * fury, 0.03F, tint, 5);
        chips.spray(p[0], p[1], p[2], -dir[0], 0.4, -dir[2], (int) (6 + 20 * fury), 0.45 + 0.3 * fury, 3);
    }

    /** Дым и искры за ракетой, раз в тик. */
    public void exhaust(double[] p, double[] dir) {
        for (int i = 0; i < 2; i++) {
            double k = 0.6 * i;
            puff(p[0] - dir[0] * k, p[1] - dir[1] * k, p[2] - dir[2] * k, -dir[0] * 0.1 + spread() * 0.03, -dir[1] * 0.1 + spread() * 0.03, -dir[2] * 0.1 + spread() * 0.03, 0.42F, 1.3F, 0.5F, 0.5F, 20 + random.nextInt(12));
        }
        chips.spray(p[0], p[1], p[2], -dir[0], -dir[1], -dir[2], 1, 0.4, 3);
    }

    /** Взрыв ракеты: вспышка, хлопок воздуха, клубы и искры. */
    public void boom(double[] p, float[] tint, float power) {
        ink(tint);
        flash(p, 3.2F * power, 16 * power, EMBER, 9);
        flash(p, 1.6F * power, 8, inkPale, 5);
        wave(p, null, 8 * power, 0.7F, 1.2F, 0, 0.3F, 10, 0);
        chips.spray(p[0], p[1], p[2], 0, 0.5, 0, (int) (34 * power), 1.0, 3);
        for (int i = 0; i < 12; i++) {
            puff(p[0] + spread(), p[1] + spread(), p[2] + spread(), spread() * 0.26, 0.06 + random.nextDouble() * 0.14, spread() * 0.26, 1, 2.3F * power, 0.62F, 0.16F + 0.12F * random.nextFloat(), 24 + random.nextInt(18));
        }
    }

    /** Лёд прихватил ноги: венок мелких шипов вокруг цели. */
    public void frost(double[] p, float size, int block, java.util.function.DoubleBinaryOperator heights) {
        int n = 7;
        for (int i = 0; i < n; i++) {
            double a = TAU * (i + 0.4 * spread()) / n;
            double x = p[0] + Math.cos(a) * size * 0.75;
            double z = p[2] + Math.sin(a) * size * 0.75;
            spike(x, heights.applyAsDouble(x, z), z, (float) Math.atan2(-Math.cos(a), -Math.sin(a)), 12 + 14 * random.nextFloat(), size * (0.9F + 0.8F * random.nextFloat()), 0.34F + 0.16F * size, block, random.nextInt(3), 38);
        }
        flash(new double[] {p[0], p[1] + size * 0.6, p[2]}, 1 + size, 7, inkPale, 8);
        chips.spray(p[0], p[1] + 0.3, p[2], 0, 0.7, 0, 16, 0.6, -1);
        for (int i = 0; i < 6; i++) {
            puff(p[0] + spread() * size, p[1] + 0.3, p[2] + spread() * size, spread() * 0.05, 0.02, spread() * 0.05, 0.6F, 1.6F, 0.35F, 0.85F, 22 + random.nextInt(12));
        }
    }

    /** Щит принял удар в точку p. power 1 = разбит. */
    public void guard(double[] p, double[] core, float[] tint, float power) {
        ink(tint);
        flash(p, 1.6F + 2.4F * power, 9 + 14 * power, inkPale, 8);
        wave(p, null, 5 + 14 * power, 0.4F + 0.5F * power, 0.9F, 0, 1, 11, 0);
        chips.spray(p[0], p[1], p[2], p[0] - core[0] > 0 ? 0.3 : -0.3, 0.2, p[2] - core[2] > 0 ? 0.3 : -0.3, (int) (14 + 60 * power), 0.8 + 0.6 * power, 0);
        double r = Math.sqrt((p[0] - core[0]) * (p[0] - core[0]) + (p[1] - core[1]) * (p[1] - core[1]) + (p[2] - core[2]) * (p[2] - core[2]));
        for (int i = 0; i < 3 + 9 * power; i++) { // трещины разбегаются по куполу
            double wide = 0.35 + 0.5 * power;
            double[] q = {p[0] - core[0] + spread() * r * wide, p[1] - core[1] + spread() * r * wide, p[2] - core[2] + spread() * r * wide};
            double l = r / Math.max(0.01, Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2]));
            arc(p.clone(), new double[] {core[0] + q[0] * l, core[1] + q[1] * l, core[2] + q[2] * l}, 0.12F + 0.1F * power, 0.2F, inkPale, 6 + random.nextInt(5));
        }
    }

    /** Робот растворился: воздух схлопнулся, искры осыпались. */
    public void phase(double[] p, float[] tint) {
        ink(tint);
        wave(p, null, 11, 0.9F, 1.6F, 0, 0.7F, 14, 0);
        flash(p, 3.4F, 10, inkMain, 8);
        for (int i = 0; i < 26; i++) {
            chips.spray(p[0] + spread() * 2.4, p[1] + spread() * 4, p[2] + spread() * 2.4, 0, -0.1, 0, 2, 0.3, -1);
        }
    }

    /** Разряд между двумя точками на корпусе. */
    public void crackle(double[] a, double[] b, float[] tint) {
        ink(tint);
        arc(a, b, 0.13F, 0.3F, inkPale, 4);
    }

    /** Дыра схлопнулась. */
    public void collapse(double[] p, float[] tint) {
        ink(tint);
        flash(p, 9, 46, inkPale, 14);
        flash(p, 4, 20, inkDeep, 26);
        wave(p, null, 34, 1.5F, 2.6F, 0, 1, 20, 0);
        wave(p, null, 24, 1.0F, 1.6F, 0, 0.5F, 26, 5);
        chips.spray(p[0], p[1], p[2], 0, 0.1, 0, 170, 2.4, -1);
        streak(near(p), 1, 1, inkPale, 0);
    }

    /** Всё лёгкое падает в дыру по спирали. */
    private void swallow(Hole h) {
        for (List<Chips.Chip> list : List.of(chips.chunks, chips.sparks)) {
            for (Chips.Chip c : list) {
                double x = h.center[0] - c.x;
                double y = h.center[1] - c.y;
                double z = h.center[2] - c.z;
                double l = Math.max(0.5, Math.sqrt(x * x + y * y + z * z));
                double k = h.power * Math.min(0.3, 2.6 / l);
                c.vx += (x * 0.8 - z * 0.5) / l * k;
                c.vy += y / l * k + (list == chips.chunks ? 0.05 : 0.02);
                c.vz += (z * 0.8 + x * 0.5) / l * k;
                if (l < h.radius * 0.8) {
                    c.age = c.life;
                }
            }
        }
        // Чёрное ядро: плотный дым без света, свечение ложится только вокруг.
        for (int i = 0; i < 5; i++) {
            puff(h.center[0] + spread() * h.radius * 0.22, h.center[1] + spread() * h.radius * 0.22, h.center[2] + spread() * h.radius * 0.22, 0, -0.006, 0, h.radius * 1.05F, 0.3F, 0.98F * h.power, 0.002F, 8);
        }
        for (int i = 0; i < 2; i++) {
            double a = random.nextDouble() * TAU;
            double r = h.radius * (3.5 + 2.5 * random.nextDouble());
            chips.spray(h.center[0] + Math.cos(a) * r, h.center[1] + spread() * 2.5, h.center[2] + Math.sin(a) * r, -Math.sin(a), 0, Math.cos(a), 2, 0.4, -1);
        }
    }

    private void hole(Hole h, float time) {
        float[] c = near(h.center);
        float r = h.radius;
        float p = h.power;
        light(c, 6 * p, inkMain);
        streak(c, r * 13 * p, r * 0.55F, inkPale, 1.0F * p);
        // Кольцо раскалённой материи, наклонено и крутится: внутри быстрее.
        for (int i = 0; i < 26; i++) {
            float k = i / 25F;
            float far = r * (1.25F + 2.6F * k * k);
            float go = time * (0.30F - 0.21F * k) + noise(i * 1.7F) * TAU;
            float long0 = 0.9F + 1.5F * noise(i + 9);
            float[][] line = new float[14][];
            float[] wide = new float[14];
            for (int j = 0; j < 14; j++) {
                float s = j / 13F;
                float a = go - long0 * s;
                float y = 0.10F * r * sin(a * 2 + i) * k;
                float x = cos(a) * far;
                float z = sin(a) * far;
                line[j] = new float[] {c[0] + x, c[1] + y + 0.36F * x - 0.12F * z, c[2] + z};
                wide[j] = (0.05F + 0.13F * (1 - k)) * (1 - s) * r * 0.5F + 0.01F;
            }
            path(line, wide, i % 3 == 0 ? inkPale : i % 3 == 1 ? inkMain : inkDeep, (2.2F - 1.2F * k) * p);
        }
        // Нити, падающие внутрь.
        for (int i = 0; i < 22; i++) {
            float run = time * 0.035F + noise(i * 3.3F);
            float s0 = run - (float) Math.floor(run);
            float yaw = noise(i + 31 * (float) Math.floor(run)) * TAU;
            float up = (noise(i * 2 + 7 * (float) Math.floor(run)) - 0.5F) * 2.2F;
            float[][] line = new float[9][];
            float[] wide = new float[9];
            for (int j = 0; j < 9; j++) {
                float s = Math.max(0, Math.min(1, s0 - j * 0.028F));
                float far = r * (1 + 6 * (1 - s) * (1 - s));
                float a = yaw + s * s * 4.4F;
                line[j] = new float[] {c[0] + cos(a) * far, c[1] + up * far * 0.4F * (1 - 0.6F * s), c[2] + sin(a) * far};
                wide[j] = 0.05F * (1 - j / 9F) * (0.5F + s);
            }
            path(line, wide, inkMain, 1.6F * p * Math.min(1, s0 * 4));
        }
    }

    /** Луч погас: пасть дымится. */
    public void fume(double[] p) {
        for (int i = 0; i < 9; i++) {
            puff(p[0] + spread() * 0.4, p[1] + spread() * 0.3, p[2] + spread() * 0.4, spread() * 0.05, 0.05 + random.nextDouble() * 0.06, spread() * 0.05, 0.4F, 1.6F, 0.45F, 0.30F, 26 + random.nextInt(18));
        }
    }

    /** Дымок над сломанным роботом. */
    public void smoulder(double[] p) {
        puff(p[0] + spread() * 0.6, p[1], p[2] + spread() * 0.6, spread() * 0.02, 0.07 + random.nextDouble() * 0.04, spread() * 0.02, 0.6F, 2.2F, 0.45F, 0.12F, 40 + random.nextInt(20));
    }

    public void strike(double[] a, double[] b) {
        for (int i = 0; i < 3; i++) {
            arc(a, b, 0.34F - i * 0.08F, 0.13F + i * 0.05F, i == 1 ? inkDeep : inkPale, 7 + i * 2);
        }
        flash(b, 4.5F, 12, inkPale, 9);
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
                    arc(a.clone(), b.clone(), 0.10F + 0.10F * f.charge, 0.28F, random.nextInt(4) == 0 ? inkDeep : inkPale, 3 + random.nextInt(2));
                }
            }
            double yaw = random.nextDouble() * TAU;
            double r = 4 + 7 * random.nextDouble();
            double y = floor(solid, c[0] + Math.cos(yaw) * r, c[1] + 3, c[2] + Math.sin(yaw) * r);
            if (!Double.isNaN(y)) {
                arc(new double[] {c[0] + Math.cos(yaw) * r, y + 0.1, c[2] + Math.sin(yaw) * r}, c.clone(), 0.13F * f.charge + 0.04F, 0.22F, inkPale, 4);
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
            float[] tint = random.nextInt(3) == 0 ? inkDeep : inkPale;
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
            arc(a.clone(), end, 0.24F * power, 0.17F, random.nextInt(4) == 0 ? inkDeep : inkPale, 4 + random.nextInt(3));
            flash(end, 1.5F, 5 * power, inkPale, 5);
            chips.spray(x, y + 0.2, z, 0, 0.8, 0, 5, 0.7, 0);
            // и расползается по земле
            for (int k = 0; k < 2; k++) {
                double b = random.nextDouble() * TAU;
                double l = 1.8 + 2.4 * random.nextDouble();
                double y2 = floor(solid, x + Math.cos(b) * l, y + 3, z + Math.sin(b) * l);
                arc(end.clone(), new double[] {x + Math.cos(b) * l, (Double.isNaN(y2) ? y : y2) + 0.1, z + Math.sin(b) * l}, 0.12F * power, 0.35F, inkPale, 5 + random.nextInt(4));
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
                    new double[] {v.feet[0] + Math.cos(b) * w, v.feet[1] + y1, v.feet[2] + Math.sin(b) * w}, 0.10F, 0.42F, random.nextInt(4) == 0 ? inkDeep : inkPale, 2 + random.nextInt(3));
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
                arc(to, middle, 0.17F, 0.16F, inkPale, 4);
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
        double z = m.size;
        for (int i = 0; i < (z < 0.7 ? 3 : 7); i++) {
            double k = 0.2 + 0.5 * random.nextDouble();
            puff(p[0] - d[0] * i * 0.9 + spread() * 2.2 * z, p[1] - d[1] * i * 0.9 + spread() * z, p[2] - d[2] * i * 0.9 + spread() * 2.2 * z, -d[0] * k + spread() * 0.16, -d[1] * k, -d[2] * k + spread() * 0.16,
                    1.3F * m.size, 3.2F * m.size, 0.7F * m.power, 0.10F + random.nextFloat() * 0.12F, 26 + random.nextInt(26));
        }
        chips.spray(p[0] - d[0] * 8 * z + spread() * 3 * z, p[1] - d[1] * 8 * z, p[2] - d[2] * 8 * z + spread() * 3 * z, -d[0] * 0.5, -d[1] * 0.5, -d[2] * 0.5, z < 0.7 ? 5 : 12, 1.0, random.nextInt(3) == 0 ? -1 : 3);
        double a = random.nextDouble() * TAU;
        arc(new double[] {p[0] + Math.cos(a) * 3 * z, p[1] - d[1] * 2 * z, p[2] + Math.sin(a) * 3 * z}, new double[] {p[0] + (Math.cos(a) * 5 - d[0] * 13) * z, p[1] - d[1] * 13 * z, p[2] + (Math.sin(a) * 5 - d[2] * 13) * z}, 0.16F * m.size, 0.2F, inkMain, 4);
    }

    /** Воздух впереди сжат в раскалённый щит, его языки обтекают дракона и сходятся сзади. */
    private void falling(Comet m, float time) {
        float[] p = near(m.nose);
        float[] d = {(float) m.dir[0], (float) m.dir[1], (float) m.dir[2]};
        double[] x = sideways(m.dir);
        double[] y = {x[1] * d[2] - x[2] * d[1], x[2] * d[0] - x[0] * d[2], x[0] * d[1] - x[1] * d[0]};
        float k = m.power;
        float z = m.size;
        float beat = 1 + 0.08F * shiver(time, 5);
        ball(add(p, d, 0.8F * z), 3.3F * beat * k * z, EMBER, 1.0F * k);
        ball(add(p, d, 0.4F * z), 4.6F * k * z, inkMain, 0.55F * k);
        streak(add(p, d, z), 26 * k * z, 1.8F * z, EMBER, 1.1F * k);
        light(add(p, d, 2 * z), 9 * k * beat * z, EMBER);
        light(add(p, d, -7 * z), 4 * k * z, inkMain);
        // Две огненные оболочки, внутренняя короче и ярче. Пламя в них рисует шейдер.
        for (int layer = 0; layer < 2; layer++) {
            float wide = (layer == 0 ? 6.2F : 4.6F) * z;
            float tail = (layer == 0 ? 27 : 17) * z;
            for (int i = 0; i < 28; i++) {
                for (int j = 0; j < 14; j++) {
                    flame(p, d, x, y, i, j, wide, tail, layer, k, time);
                    flame(p, d, x, y, i + 1, j, wide, tail, layer, k, time);
                    flame(p, d, x, y, i + 1, j + 1, wide, tail, layer, k, time);
                    flame(p, d, x, y, i, j + 1, wide, tail, layer, k, time);
                }
            }
        }
        for (int i = 0; i < (z < 0.7F ? 9 : 18); i++) {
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
                r *= z;
                float back = (-1.4F + longer * s * s + 3.2F * s) * z;
                float a = yaw + 0.55F * s + 0.10F * sin(time * 0.9F + i + s * 9);
                float c = cos(a) * r;
                float n = sin(a) * r;
                path[j] = new float[] {p[0] + (float) (x[0] * c + y[0] * n) - d[0] * back, p[1] + (float) (x[1] * c + y[1] * n) - d[1] * back, p[2] + (float) (x[2] * c + y[2] * n) - d[2] * back};
                wide[j] = (0.10F + 0.17F * noise(seed + 8)) * (1 - s) * (0.5F + 0.5F * Math.min(1, s * 6)) * z;
            }
            path(path, wide, i % 5 == 0 ? inkMain : i % 2 == 0 ? EMBER : SMOKE_FIRE, 1.9F * k * (0.35F + 0.65F * sin(run * PI)));
        }
    }

    /** Точка оболочки-капли. v + 10 говорит шейдеру, что это огонь, а не купол. */
    private void flame(float[] p, float[] d, double[] x, double[] y, int i, int j, float wide, float tail, int layer, float power, float time) {
        float s = j / 14F;
        float a = TAU * i / 28;
        float r = wide * (float) Math.sqrt(Math.min(1, s * 3.2F)) * (1 - 0.55F * s * s) * (1 + 0.05F * sin(time * 1.3F + a * 3 + s * 8));
        float back = tail * s * s + (3 * s - 1.8F) * wide / (layer == 0 ? 6.2F : 4.6F);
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
            ball(c, (0.7F + 2.2F * grow) * beat, inkPale, 0.5F + 0.8F * grow);
            streak(c, 4 + 16 * grow, 0.5F + 0.7F * grow, inkPale, 0.9F * grow);
            light(c, 1 + 6 * grow * beat, inkPale);
            return;
        }
        if (f.power <= 0) {
            return;
        }
        if (f.calm) {
            light(c, 1.4F * f.power, inkMain);
        } else {
            light(c, (3.2F + 0.9F * shiver(time * 0.8F, 2)) * f.power, inkPale);
        }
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
        domes.vertex(c[0] + cos(a) * flat, c[1] + y * r, c[2] + sin(a) * flat, a, y, inkPale[0], inkPale[1], inkPale[2], power / 4);
    }

    // ---------- Каждый тик ----------

    /** beams - лучи всех драконов рядом. */
    public void tick(Chips.Solid solid, List<Beam> beams) {
        float want = 0;
        for (Beam beam : beams) {
            want = Math.max(want, beam.charge > 0 ? 0.75F * beam.charge : (0.42F + 0.28F * beam.power) * beam.fade);
            if (beam.fade > 0.9F) {
                ink(beam.tint);
                burning(beam);
            }
        }
        for (Field f : fields) {
            if (f.calm) {
                continue;
            }
            want = Math.max(want, f.charge > 0 ? 0.8F * f.charge : 0.62F * f.power);
            ink(f.tint);
            crackle(f, solid);
        }
        for (int i = 0; i < victims.size(); i++) {
            ink(victims.get(i).tint);
            shake(victims.get(i), i);
        }
        for (Hole h : holes) {
            want = Math.max(want, 0.55F * h.power);
            ink(h.tint);
            swallow(h);
        }
        spikes.removeIf(spike -> ++spike.age >= spike.life);
        for (Comet m : comets) {
            want = Math.max(want, 0.5F * m.power * Math.min(1, m.size + 0.2F));
            if (m.tint != null) {
                ink(m.tint);
            }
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
                    0.13F + 0.13F * power, 0.32F, random.nextInt(3) == 0 ? inkPale : inkMain, 3 + random.nextInt(3));
        }
        if (random.nextInt(3) == 0) { // и скачут вдоль самого луча
            double t0 = random.nextDouble() * 0.75;
            double t1 = t0 + 0.12 + random.nextDouble() * 0.15;
            double r = Melt.width(power, beam.giant) * 1.2;
            arc(new double[] {mixed(beam, 0, t0) + spread() * r, mixed(beam, 1, t0) + spread() * r, mixed(beam, 2, t0) + spread() * r},
                    new double[] {mixed(beam, 0, t1) + spread() * r, mixed(beam, 1, t1) + spread() * r, mixed(beam, 2, t1) + spread() * r}, 0.12F, 0.3F, inkPale, 3);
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
            ink(f.tint);
            dome(f, time);
        }
        for (Hole h : holes) {
            ink(h.tint);
            hole(h, time);
        }
        for (Comet m : comets) {
            if (m.tint != null) {
                ink(m.tint);
            }
            falling(m, time);
        }
        for (Missile m : missiles) {
            ink(m.tint);
            jet(m, time);
        }
        for (Bolt b : bolts) {
            ink(b.tint);
            plasma(b, time);
        }
        for (Victim v : victims) {
            float[] p = near(new double[] {v.feet[0], v.feet[1] + v.high * 0.55, v.feet[2]});
            ink(v.tint);
            float beat = 0.75F + 0.35F * shiver(time * 1.1F, (int) (v.feet[0] * 7 + v.feet[2] * 3));
            ball(p, 0.75F * v.high + 0.3F, inkPale, 0.75F * Math.max(0.25F, beat));
        }
        Beam main = null;
        for (Beam beam : beams) {
            ink(beam.tint);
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
            System.arraycopy(w.tint, 0, shockColors, n * 4, 3);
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
        ball(a, (0.45F + size * 0.35F) * beat, inkDeep, 0.9F * beam.fade);
        streak(a, 3 + 8 * size, 0.5F + size * 0.5F, inkMain, 0.55F * beam.fade);
        light(a, (0.8F + 1.4F * beam.power) * beam.fade, inkDeep);
        if (beam.hit) {
            float[] p = add(b, beam.normal, 0.4F);
            ball(p, (0.9F + size * 2.0F + 9 * beam.giant) * beat, inkMain, 1.1F * beam.fade);
            streak(p, 4 + 12 * size, 0.7F + size * 0.6F, inkMain, 0.9F * beam.fade);
            light(add(b, beam.normal, 1.5F + 5 * beam.giant), (2 + 3.2F * beam.power + 7 * beam.giant) * beam.fade, inkMain);
        }
    }

    /** Энергия стекается по спиралям, шар сжимается и темнеет мир. */
    private void charging(float[] m, float time, float charge) {
        float grow = charge * charge * (3 - 2 * charge);
        float beat = 1 + 0.10F * shiver(time, 2) * charge;
        ball(m, (0.5F + 1.3F * grow) * beat, inkDeep, 0.4F + 1.0F * grow);
        ball(m, (0.2F + 0.75F * grow) * beat, inkPale, 1.3F * grow);
        streak(m, 3 + 15 * grow, 0.5F + 0.6F * grow, inkDeep, 0.8F * grow);
        light(m, 0.4F + 4.2F * grow, inkDeep);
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
                float r = 6.5F * (float) Math.pow(1 - s, 1.7) + 0.2F;
                float a = yaw + s * s * 5.2F;
                path[j] = new float[] {m[0] + cos(a) * r, m[1] + sin(tilt) * r * (1 - 0.4F * s) + sin(a * 2) * 0.12F * r, m[2] + sin(a) * r};
                wide[j] = (0.03F + 0.06F * k) * (1 - j / 9F);
            }
            path(path, wide, i % 4 == 0 ? inkPale : i % 2 == 0 ? inkMain : inkDeep, 1.7F * charge * Math.min(1, k * 3));
        }
        if (charge > 0.35F) {
            for (int i = 0; i < 4; i++) { // шар «пробивает» короткими разрядами
                float s = (float) Math.floor(time * 0.8F) * 3.3F + i * 9;
                float a = noise(s) * TAU;
                float l = (1.6F + 2.6F * grow) * (0.6F + 0.6F * noise(s + 4));
                lightning(m, new float[] {m[0] + cos(a) * l, m[1] + (noise(s + 2) - 0.5F) * 2 * l, m[2] + sin(a) * l}, s, 0.11F, 0.35F, inkPale, 1.2F * grow, 1);
            }
        }
    }

    static float noise(float i) {
        double v = Math.sin(i * 12.9898) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    /** Свежая искра почти белая, старая - чистого цвета. */
    private static float[] glow(float[] tint, float left) {
        float white = 0.55F * left * left;
        return new float[] {tint[0] + (1 - tint[0]) * white, tint[1] + (1 - tint[1]) * white, tint[2] + (1 - tint[2]) * white};
    }

    private void spark(Chips.Chip c, float t) {
        float left = 1 - (c.age + t) / c.life;
        if (left <= 0) {
            return;
        }
        float[] p = near(new double[] {c.x(t), c.y(t), c.z(t)});
        // Остывает от белой до цвета неона. Огненные - жёлтая, красная.
        boolean fire = c.what >= 2;
        float[] tint = fire ? new float[] {1, 0.16F + 0.55F * left, 0.03F + 0.3F * left * left} : glow(c.tint, left);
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
        for (int k = 0; k < (Chips.light ? 0 : branches); k++) {
            int i = 5 + (int) (noise(seed + k * 5.3F) * (n - 10));
            float reach = l * (0.18F + 0.25F * noise(seed + k * 2.9F));
            float[] end = {p[i][0] + (b[0] - a[0]) / l * reach + (noise(seed + k + 0.3F) - 0.5F) * reach * 1.6F,
                    p[i][1] + (b[1] - a[1]) / l * reach + (noise(seed + k + 0.6F) - 0.5F) * reach * 1.6F,
                    p[i][2] + (b[2] - a[2]) / l * reach + (noise(seed + k + 0.9F) - 0.5F) * reach * 1.6F};
            lightning(p[i], end, seed + 100 + k * 31, width * 0.5F, wild, tint, power * 0.7F, 0);
        }
    }
}
