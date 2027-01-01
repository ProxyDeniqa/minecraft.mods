package com.proxydeniqa.kairos.client.fx;

import static com.proxydeniqa.kairos.client.fx.Geo.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Режиссёр эффектов костюма: струи, щит, рой, луч, искры, дым, волны и свет. Каждый кадр готовит вершины и числа для шейдеров.
 * Вырос из движка дракона, но в масштабе игрока. Не зависит от Minecraft, превью рисуется этим же кодом.
 */
public final class SuitScene {
    public interface Solid {
        boolean at(double x, double y, double z);
    }

    // ---------- Заполняется снаружи каждый кадр ----------

    /** Объёмный луч. Координаты мира. */
    public static final class Beam {
        public double[] from;
        public double[] to;
        public float[] normal = {0, 1, 0};
        public boolean hit;
        /** 0..1 во время зарядки, иначе 0. */
        public float charge;
        public float power;
        public float fade;
        /** Свой луч из глаз: тоньше, чтобы не закрывал цель. */
        public boolean own;

        public float width() {
            return (0.09F + 0.17F * power) * (own ? 0.42F : 1);
        }
    }

    /** Реактивная струя. */
    public static final class Jet {
        public double[] at;
        public double[] dir;
        public float length;
        public float radius;
        public float power;
        /** Куда относит хвост струи встречным ветром, блоки. */
        public double[] drag = {0, 0, 0};
        public float seed;
    }

    public static final class Hit {
        public final double[] dir;
        public final float power;
        public int age;

        public Hit(double[] dir, float power) {
            this.dir = dir;
            this.power = power;
        }
    }

    /** Щит из шестигранных призм на куске сферы. */
    public static final class Shield {
        public double[] center;
        public double[] look;
        /** Кольцо на левом наруче, оттуда вылетают ячейки. */
        public double[] ring;
        public float open;
        /** Накопленный удар 0..1. */
        public float stored;
        public List<Hit> hits = List.of();
        /** Свой щит из глаз: слабее, чтобы не слепил. */
        public boolean own;
    }

    /** Сборка и распад костюма. */
    public static final class Weave {
        public double[] feet;
        public float progress;
    }

    /** Заряд «Сверхновой»: звезда над головой. */
    public static final class Nova {
        public double[] core;
        /** 0..1 */
        public float charge;
    }

    /** Остаточный образ. */
    private static final class Ghost {
        private double[] feet;
        private float[] shell;
        private float[] tint;
        private int age;
        private int life;
    }

    /** Летящая световая дуга. */
    private static final class Slash {
        private double[] at;
        private double[] dir;
        private double speed;
        private double left;
        private float wide;
        private float tilt;
        private int age;
        private boolean big;
    }

    /** Раскалённая оболочка взрыва. */
    private static final class Blast {
        private double[] at;
        private float radius;
        private int age;
        private int life;
    }

    // ---------- Рой ----------

    private static final class Mote {
        private final double[] p = new double[3];
        private final double[] v = new double[3];
        /** Последние места, для следа. */
        private final double[][] path = new double[4][];
        private float phase;
        private float speed;
        private float wide;
        private float high;
        private float stiff;
        private int wait;
        private int squad;
        private boolean gone;
    }

    /** Куда летит одна стая. */
    public static final class Squad {
        public double[] focus = {0, 0, 0};
        public float wide = 1.7F;
        public float high = 0.95F;
        /** Облепила врага. */
        public boolean biting;
        /** Несёт добычу: плотный светлый кокон. */
        public boolean carrying;
        /** Кружит вокруг хозяина. */
        public boolean idle = true;
    }

    /** Живой рой одного игрока. Хозяин двигает focus каждой стаи, частицы сами собираются вокруг. */
    public final class Swarm {
        /** Спина хозяина. */
        public double[] home = {0, 0, 0};
        public final Squad[] squads;
        public boolean returning;
        /** Яркость кубиков от света мира. */
        public float bright = 1;
        private final List<Mote> motes = new ArrayList<>();
        private int age;

        private Swarm(double[] from, double[] back, int count, int parts) {
            home = from.clone();
            squads = new Squad[parts];
            for (int i = 0; i < parts; i++) {
                squads[i] = new Squad();
                squads[i].focus = from.clone();
            }
            for (int i = 0; i < count; i++) {
                Mote m = new Mote();
                for (int k = 0; k < 3; k++) {
                    m.p[k] = from[k] + spread() * 0.25;
                    m.v[k] = back[k] * (0.25 + 0.35 * random.nextDouble()) + spread() * 0.22 + (k == 1 ? 0.22 : 0);
                }
                // Три жгута закручены в вихрь, каждый восьмой кубик летает сам по себе.
                m.squad = i % parts;
                int k3 = i / parts;
                boolean free = k3 % 8 == 0;
                m.high = (i + random.nextFloat() * 2) / count * 2 - 1;
                m.phase = free ? random.nextFloat() * TAU : k3 % 3 * TAU / 3 + m.high * 3.4F + (float) spread() * 0.22F;
                m.speed = free ? -0.12F - 0.10F * random.nextFloat() : 0.30F;
                m.wide = free ? 0.5F + 0.6F * random.nextFloat() : (0.55F + 0.45F * cos(m.high * 1.5F)) * (0.90F + 0.16F * random.nextFloat());
                m.stiff = 0.085F + 0.05F * random.nextFloat();
                m.wait = i * 14 / count;
                motes.add(m);
            }
        }

        public boolean empty() {
            return motes.isEmpty();
        }

        private void tick() {
            age++;
            for (Mote m : motes) {
                Squad q = squads[m.squad];
                boolean biting = q.biting;
                double beat = biting ? 0.62 + 0.38 * Math.sin(age * 0.75 + m.squad) : 1;
                if (m.wait > 0) {
                    m.wait--;
                    for (int k = 0; k < 3; k++) {
                        m.p[k] += home[k] - m.p[k];
                    }
                    continue;
                }
                System.arraycopy(m.path, 0, m.path, 1, m.path.length - 1);
                m.path[0] = m.p.clone();
                m.phase += m.speed * (biting ? 1.7F : 1);
                double[] to = returning ? home : q.focus;
                double far = Math.sqrt(sq(to[0] - m.p[0]) + sq(to[1] - m.p[1]) + sq(to[2] - m.p[2]));
                // В перелёте рой вытягивается в струю, у цели раскрывается вихрем.
                double near = returning ? 0.1 : Math.min(1, 2.6 / (far + 0.6));
                double r = q.wide * m.wide * beat * near;
                double[] aim = {to[0] + Math.cos(m.phase) * r, to[1] + m.high * q.high * near + 0.07 * Math.sin(m.phase * 2.3 + m.high * 5), to[2] + Math.sin(m.phase) * r};
                double pull = m.stiff * (biting || q.carrying ? 2.4 : far > 4 ? 1.7 : 1.2);
                for (int k = 0; k < 3; k++) {
                    m.v[k] = m.v[k] * 0.78 + (aim[k] - m.p[k]) * pull + spread() * 0.012;
                }
                double fast = Math.sqrt(sq(m.v[0]) + sq(m.v[1]) + sq(m.v[2]));
                double most = 1.9;
                for (int k = 0; k < 3; k++) {
                    m.p[k] += m.v[k] * (fast > most ? most / fast : 1);
                }
                if (returning && far < 0.7) {
                    m.gone = true;
                    if (random.nextInt(4) == 0) {
                        spray(m.p, 0, 0.3, 0, 1, 0.12, MINT);
                    }
                }
            }
            motes.removeIf(m -> m.gone);
            for (int n = 0; n < squads.length; n++) {
                Squad q = squads[n];
                if (returning || !q.biting) {
                    continue;
                }
                double a = random.nextDouble() * TAU;
                double[] at = {q.focus[0] + Math.cos(a) * q.wide * 0.45, q.focus[1] + spread() * q.high * 0.7, q.focus[2] + Math.sin(a) * q.wide * 0.45};
                spray(at, Math.cos(a), 0.4, Math.sin(a), 2, 0.28, random.nextInt(3) == 0 ? EMBER : MINT);
                if ((age + n) % 3 == 0) {
                    double b = a + 1.5 + random.nextDouble() * 2;
                    arc(at, new double[] {q.focus[0] + Math.cos(b) * q.wide * 0.6, q.focus[1] + spread() * q.high * 0.7, q.focus[2] + Math.sin(b) * q.wide * 0.6}, 0.028F, 0.30F, random.nextInt(3) == 0 ? VIOLET : MINT, 3);
                }
            }
        }

        private void draw(float time, float t) {
            float[][] middle = new float[squads.length][3];
            int[] seen = new int[squads.length];
            for (int i = 0; i < motes.size(); i++) {
                Mote m = motes.get(i);
                if (m.wait > 0 || m.path[0] == null) {
                    continue;
                }
                double[] was = m.path[0];
                float[] p = near(new double[] {was[0] + (m.p[0] - was[0]) * t, was[1] + (m.p[1] - was[1]) * t, was[2] + (m.p[2] - was[2]) * t});
                for (int k = 0; k < 3; k++) {
                    middle[m.squad][k] += p[k];
                }
                seen[m.squad]++;
                if (length(p) < 0.45F) {
                    continue;
                }
                float[] v = {(float) m.v[0], (float) m.v[1], (float) m.v[2]};
                float speed = length(v);
                float[] z = speed < 1.0E-4F ? new float[] {0, 0, 1} : unit(v);
                float[] x = Math.abs(z[1]) > 0.95F ? new float[] {1, 0, 0} : unit(cross(z, Geo.Y));
                float[] y = cross(x, z);
                float roll = m.phase * 1.7F;
                float[] x1 = blend(x, y, cos(roll), sin(roll));
                float[] y1 = blend(x, y, -sin(roll), cos(roll));
                boolean pale = i % 3 == 0;
                float c = bright * (pale ? 0.82F : 0.16F);
                brick(p, x1, y1, z, 0.027F, 0.027F, 0.052F, c, c * (pale ? 1.01F : 1.15F), c * (pale ? 1.05F : 1.8F));
                // Горящий нос и след.
                float[] tint = i % 4 == 0 ? VIOLET : squads[m.squad].carrying ? ICE : MINT;
                float[] nose = add(p, z, 0.062F);
                float flick = 0.75F + 0.25F * sin(time * 0.9F + i * 2.1F);
                path(new float[][] {nose, add(p, z, 0.02F)}, new float[] {0.020F, 0.014F}, tint, 2.2F * flick);
                int n = 1;
                while (n < m.path.length && m.path[n] != null) {
                    n++;
                }
                float[][] line = new float[n + 1][];
                float[] wide = new float[n + 1];
                line[0] = add(p, z, -0.045F);
                wide[0] = 0.015F;
                for (int k = 1; k <= n; k++) {
                    // Ещё не пройденная часть последнего отрезка не рисуется.
                    double[] a = m.path[k - 1];
                    double[] b = k < n ? m.path[k] : a;
                    line[k] = near(new double[] {b[0] + (a[0] - b[0]) * t, b[1] + (a[1] - b[1]) * t, b[2] + (a[2] - b[2]) * t});
                    wide[k] = 0.015F * (1 - k / (n + 1F));
                }
                path(line, wide, tint, 0.16F + 0.30F * Math.min(1, speed * 1.2F));
            }
            for (int n = 0; n < squads.length; n++) {
                if (seen[n] == 0) {
                    continue;
                }
                Squad q = squads[n];
                float[] p = {middle[n][0] / seen[n], middle[n][1] / seen[n], middle[n][2] / seen[n]};
                float full = seen[n] * squads.length / (float) SWARM;
                light(p, (q.biting ? 0.75F : q.idle ? 0.16F : 0.4F) * full * (0.9F + 0.1F * shiver(time * 0.6F, 4 + n)), MINT);
                if (q.biting && !returning) {
                    ball(near(q.focus), 0.75F * q.wide, MINT, 0.20F + 0.05F * shiver(time, 7 + n));
                } else if (q.carrying && !returning) {
                    ball(near(q.focus), 0.42F, ICE, 0.45F);
                }
            }
        }
    }

    // ---------- Мелочь ----------

    private static final class Puff {
        private final double[] p = new double[3];
        private final double[] o = new double[3];
        private final double[] v = new double[3];
        private float size;
        private float grow;
        private float alpha;
        private float shade;
        private int seed;
        private int age;
        private int life;
    }

    private static final class Spark {
        private final double[] p = new double[3];
        private final double[] o = new double[3];
        private final double[] v = new double[3];
        private float size;
        private float[] tint;
        private int age;
        private int life;
    }

    /** Кусок земли цвета настоящего блока. */
    private static final class Chunk {
        private final double[] p = new double[3];
        private final double[] o = new double[3];
        private final double[] v = new double[3];
        private float size;
        private float turn;
        private float spin;
        private float yaw;
        private float[] tint;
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

    /** Снаряд импульса: копьё света, за ним кольца. */
    private static final class Bolt {
        private double[] a;
        private double[] b;
        private int age;
    }

    /** Ожог от луча: светится, остывает, остаётся копоть. */
    private static final class Scorch {
        private double[] at;
        private float[] normal;
        private float size;
        private float heat;
        private float heatWas;
        private float seed;
        private int left;
    }

    private static final class Trail {
        private final List<double[]> points = new ArrayList<>();
        private boolean fed;
    }

    public static final float[] MINT = {0.16F, 1, 0.66F};
    public static final float[] ICE = {0.55F, 1, 0.92F};
    public static final float[] VIOLET = {0.46F, 0.24F, 1};
    public static final float[] EMBER = {1, 0.50F, 0.16F};
    private static final float TAU = PI * 2;
    /** Сколько кубиков во всём рое. */
    private static final int SWARM = 330;

    public final List<Beam> beams = new ArrayList<>();
    public final List<Jet> jets = new ArrayList<>();
    public final List<Shield> shields = new ArrayList<>();
    public final List<Weave> weaves = new ArrayList<>();
    public final List<Nova> novas = new ArrayList<>();
    private final List<Ghost> ghosts = new ArrayList<>();
    private final List<Slash> slashes = new ArrayList<>();
    private final List<Blast> blasts = new ArrayList<>();
    private final List<Swarm> swarms = new ArrayList<>();
    private final List<Puff> smoke = new ArrayList<>();
    private final List<Spark> sparks = new ArrayList<>();
    private final List<Chunk> chunks = new ArrayList<>();
    private final List<Wave> waves = new ArrayList<>();
    private final List<Flash> flashes = new ArrayList<>();
    private final List<Arc> arcs = new ArrayList<>();
    private final List<Bolt> bolts = new ArrayList<>();
    private final List<Scorch> scorches = new ArrayList<>();
    private final Map<Integer, Trail> trails = new HashMap<>();
    private final Random random = new Random(11);

    // Готовый кадр
    public final FxMesh ribbons = new FxMesh();
    public final FxMesh balls = new FxMesh();
    public final FxMesh streaks = new FxMesh();
    public final FxMesh cells = new FxMesh();
    public final FxMesh shades = new FxMesh();
    public final FxMesh arcsOfLight = new FxMesh();
    public final FxMesh shells = new FxMesh();
    public final FxMesh puffs = new FxMesh();
    public final FxMesh marks = new FxMesh();
    /** Непрозрачные кубики: рой и комья. */
    public final FxMesh bricks = new FxMesh();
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
        for (List<?> list : List.of(beams, jets, shields, weaves, novas, ghosts, slashes, blasts, swarms, smoke, sparks, chunks, waves, flashes, arcs, bolts, scorches)) {
            list.clear();
        }
        trails.clear();
        gloom = gloomWas = 0;
    }

    /** Нечего рисовать: весь конвейер выключен и не стоит ни кадра. */
    public boolean quiet() {
        for (List<?> list : List.of(beams, jets, shields, weaves, novas, ghosts, slashes, blasts, swarms, smoke, sparks, chunks, waves, flashes, arcs, bolts, scorches)) {
            if (!list.isEmpty()) {
                return false;
            }
        }
        return trails.isEmpty() && gloom < 0.004F && gloomWas < 0.004F;
    }

    private double spread() {
        return random.nextDouble() * 2 - 1;
    }

    private static double sq(double v) {
        return v * v;
    }

    // ---------- Кирпичики событий ----------

    private void puff(double x, double y, double z, double vx, double vy, double vz, float size, float grow, float alpha, float shade, int life) {
        if (smoke.size() > 260) {
            smoke.remove(0);
        }
        Puff p = new Puff();
        p.p[0] = p.o[0] = x;
        p.p[1] = p.o[1] = y;
        p.p[2] = p.o[2] = z;
        p.v[0] = vx;
        p.v[1] = vy;
        p.v[2] = vz;
        p.size = size;
        p.grow = grow;
        p.alpha = alpha;
        p.shade = shade;
        p.seed = random.nextInt(60);
        p.life = life;
        smoke.add(p);
    }

    public void spray(double[] at, double dx, double dy, double dz, int count, double force, float[] tint) {
        for (int i = 0; i < count && sparks.size() < 700; i++) {
            Spark s = new Spark();
            double k = force * (0.3 + random.nextDouble());
            for (int j = 0; j < 3; j++) {
                s.p[j] = s.o[j] = at[j] + spread() * 0.05;
                s.v[j] = ((j == 0 ? dx : j == 1 ? dy : dz) + spread() * 0.85) * k;
            }
            s.size = 0.012F + random.nextFloat() * 0.022F;
            s.tint = tint;
            s.life = 7 + random.nextInt(14);
            sparks.add(s);
        }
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

    private static double[] along(double[] p, double[] d, double k) {
        return new double[] {p[0] + d[0] * k, p[1] + d[1] * k, p[2] + d[2] * k};
    }

    // ---------- События ----------

    /** Костюм собрался: пластины захлопнулись, кольцо света и пар. */
    public void locked(double[] feet) {
        double[] core = {feet[0], feet[1] + 1.2, feet[2]};
        wave(core, null, 3.2F, 0.55F, 0.45F, 0, 0.1F, 10, 0);
        wave(new double[] {feet[0], feet[1] + 0.02, feet[2]}, null, 3.6F, 0.7F, 0.35F, 1, 0.1F, 14, 0);
        flash(core, 0.9F, 5, MINT, 8);
        spray(core, 0, 0.2, 0, 46, 0.34, MINT);
        for (int i = 0; i < 12; i++) {
            double a = TAU * i / 12;
            puff(feet[0] + Math.cos(a) * 0.4, feet[1] + 0.15 + (i % 3) * 0.5, feet[2] + Math.sin(a) * 0.4, Math.cos(a) * 0.12, 0.01, Math.sin(a) * 0.12, 0.10F, 0.45F, 0.40F, 0.62F, 14 + random.nextInt(8));
        }
    }

    /** Импульс из ладони. to - куда попал. */
    public void pulse(double[] from, double[] to, float[] normal, boolean hit) {
        double[] d = direction(from, to);
        Bolt b = new Bolt();
        b.a = from.clone();
        b.b = to.clone();
        bolts.add(b);
        flash(from, 0.55F, 4.5F, MINT, 6);
        wave(from, new double[] {d[0] * 0.5, d[1] * 0.5, d[2] * 0.5}, 1.5F, 0.6F, 0.24F, 0, 0, 7, 0);
        spray(from, d[0], d[1], d[2], 20, 0.55, MINT);
        double[] x = sideways(d);
        double[] y = over(x, d);
        for (int i = 0; i < 10; i++) { // кольцо пара вокруг ствола
            double c = Math.cos(TAU * i / 10);
            double s = Math.sin(TAU * i / 10);
            puff(from[0], from[1], from[2], (x[0] * c + y[0] * s) * 0.13 + d[0] * 0.07, (x[1] * c + y[1] * s) * 0.13 + d[1] * 0.07, (x[2] * c + y[2] * s) * 0.13 + d[2] * 0.07,
                    0.07F, 0.34F, 0.42F, 0.55F, 10 + random.nextInt(5));
        }
        if (!hit) {
            return;
        }
        double[] out = {normal[0], normal[1], normal[2]};
        double[] p = along(to, out, 0.12);
        wave(p, null, 3.4F, 0.95F, 0.5F, 0, 0.35F, 10, 2);
        flash(p, 1.1F, 9, MINT, 8);
        flash(p, 0.45F, 4, VIOLET, 18);
        spray(p, out[0] - d[0] * 0.3, out[1] - d[1] * 0.3 + 0.25, out[2] - d[2] * 0.3, 60, 0.62, MINT);
        spray(p, out[0], out[1] + 0.4, out[2], 18, 0.4, EMBER);
        for (int i = 0; i < 6; i++) {
            arc(p.clone(), new double[] {p[0] + (out[0] * 0.5 + spread()) * 1.8, p[1] + (out[1] * 0.5 + spread()) * 1.5, p[2] + (out[2] * 0.5 + spread()) * 1.8}, 0.05F, 0.34F, i % 3 == 0 ? VIOLET : ICE, 4 + random.nextInt(4));
        }
        for (int i = 0; i < 16; i++) {
            double k = 0.05 + 0.13 * random.nextDouble();
            puff(p[0], p[1], p[2], (out[0] + spread()) * k, (out[1] + spread()) * k + 0.02, (out[2] + spread()) * k, 0.18F, 0.7F, 0.55F, 0.20F + 0.1F * random.nextFloat(), 18 + random.nextInt(18));
        }
        scorch(to, normal, 0.75F, 0.9F);
    }

    /** Луч вырвался после зарядки. */
    public void ignite(double[] from, double[] dir) {
        wave(from, new double[] {dir[0] * 0.7, dir[1] * 0.7, dir[2] * 0.7}, 2.8F, 0.85F, 0.35F, 0, 0.4F, 9, 0);
        flash(from, 0.9F, 7, ICE, 8);
        spray(from, dir[0], dir[1], dir[2], 40, 0.7, MINT);
    }

    /** Удар в щит. */
    public void blocked(double[] at, double[] out, float power) {
        flash(at, 0.35F + 0.35F * power, 3 + 3 * power, power > 0.6F ? VIOLET : MINT, 6);
        wave(at, null, 1.2F + power, 0.45F + 0.3F * power, 0.22F, 0, power, 8, 0);
        spray(at, out[0], out[1] + 0.2, out[2], 14 + (int) (22 * power), 0.38, ICE);
        for (int i = 0; i < 3; i++) {
            arc(at.clone(), new double[] {at[0] + spread() * 0.9, at[1] + spread() * 0.9, at[2] + spread() * 0.9}, 0.035F, 0.35F, i == 0 ? VIOLET : MINT, 4);
        }
    }

    /** Щит отдаёт накопленное вперёд. */
    public void release(double[] from, double[] dir, float power) {
        for (int i = 0; i < 3; i++) {
            wave(from, new double[] {dir[0] * (0.9 + 0.2 * i), dir[1] * (0.9 + 0.2 * i), dir[2] * (0.9 + 0.2 * i)}, 5 + 3 * power - i, (0.9F + 0.35F * power) * (1 - 0.25F * i), 0.7F, 0, 0.2F + 0.35F * i, 12, i * 3);
        }
        flash(from, 1.2F + power, 12, ICE, 9);
        double[] x = sideways(dir);
        double[] y = over(x, dir);
        for (int i = 0; i < 90; i++) {
            double a = random.nextDouble() * TAU;
            double r = Math.sqrt(random.nextDouble()) * 1.1;
            double[] p = {from[0] + (x[0] * Math.cos(a) + y[0] * Math.sin(a)) * r, from[1] + (x[1] * Math.cos(a) + y[1] * Math.sin(a)) * r, from[2] + (x[2] * Math.cos(a) + y[2] * Math.sin(a)) * r};
            spray(p, dir[0] * 1.6, dir[1] * 1.6, dir[2] * 1.6, 1, 0.75, i % 3 == 0 ? VIOLET : MINT);
        }
        for (int i = 0; i < 8; i++) {
            double[] end = along(from, dir, 4 + 4 * power);
            for (int k = 0; k < 3; k++) {
                end[k] += spread() * 3;
            }
            arc(from.clone(), end, 0.07F, 0.16F, i % 2 == 0 ? ICE : VIOLET, 5 + random.nextInt(4));
        }
    }

    /** Включился форсаж: хлопок воздуха за спиной и конус вперёд. */
    public void boom(double[] at, double[] dir) {
        wave(at, null, 6, 0.9F, 0.55F, 0, 0.1F, 12, 0);
        wave(at, new double[] {dir[0] * 1.2, dir[1] * 1.2, dir[2] * 1.2}, 3.4F, 0.6F, 0.35F, 0, 0.6F, 12, 3);
        flash(at, 0.8F, 6, MINT, 7);
        double[] x = sideways(dir);
        double[] y = over(x, dir);
        for (int i = 0; i < 26; i++) {
            double c = Math.cos(TAU * i / 26);
            double s = Math.sin(TAU * i / 26);
            double k = 0.34 + 0.05 * random.nextDouble();
            puff(at[0], at[1], at[2], (x[0] * c + y[0] * s) * k, (x[1] * c + y[1] * s) * k, (x[2] * c + y[2] * s) * k, 0.22F, 0.75F, 0.5F, 0.72F, 14 + random.nextInt(8));
        }
    }

    /** Взлёт и удар о землю. heavy 0..1: от лёгкой посадки до метеора. */
    public void ground(double[] p, float size, float heavy) {
        double[] low = {p[0], p[1] + 0.05, p[2]};
        wave(low, null, size * 1.6F, 0.45F + 0.95F * heavy, 0.4F + 0.7F * heavy, 1, 0.15F, 14 + (int) (14 * heavy), 0);
        int count = (int) (16 + 28 * heavy);
        for (int i = 0; i < count; i++) {
            double a = TAU * (i + random.nextDouble()) / count;
            double k = (0.12 + 0.055 * size) * (0.7 + random.nextDouble() * 0.6);
            puff(p[0] + Math.cos(a) * 0.4, p[1] + 0.12, p[2] + Math.sin(a) * 0.4, Math.cos(a) * k, 0.01 + random.nextDouble() * 0.05 * (1 + heavy), Math.sin(a) * k,
                    0.22F + 0.35F * heavy, 0.6F + 1.3F * heavy, 0.45F - 0.05F * heavy, 0.44F + random.nextFloat() * 0.14F, 14 + random.nextInt(14) + (int) (6 * heavy));
        }
        if (heavy < 0.3F) {
            return;
        }
        wave(new double[] {p[0], p[1] + 0.6, p[2]}, null, size * 1.35F, 0.9F * heavy, 0.9F, 0, 0.3F, 13, 0);
        flash(new double[] {p[0], p[1] + 0.5, p[2]}, 0.7F + size * 0.22F, 14 * heavy, ICE, 10);
        flash(new double[] {p[0], p[1] + 0.3, p[2]}, 0.8F, 5 * heavy, VIOLET, 26);
        spray(new double[] {p[0], p[1] + 0.3, p[2]}, 0, 0.9, 0, (int) (110 * heavy), 0.75, MINT);
        spray(new double[] {p[0], p[1] + 0.3, p[2]}, 0, 0.8, 0, (int) (40 * heavy), 0.55, EMBER);
        for (int i = 0; i < 9; i++) {
            double a = TAU * i / 9 + spread() * 0.3;
            double l = size * (0.5 + 0.5 * random.nextDouble());
            arc(new double[] {p[0], p[1] + 0.25, p[2]}, new double[] {p[0] + Math.cos(a) * l, p[1] + 0.12, p[2] + Math.sin(a) * l}, 0.07F, 0.26F, i % 3 == 0 ? VIOLET : ICE, 6 + random.nextInt(6));
        }
        scorch(p, new float[] {0, 1, 0}, 1.0F + 0.15F * size, 1);
    }

    /** Комок земли от удара. */
    public void clod(double x, double y, double z, double vx, double vy, double vz, float size, float[] tint) {
        if (chunks.size() > 260) {
            return;
        }
        Chunk c = new Chunk();
        c.p[0] = c.o[0] = x;
        c.p[1] = c.o[1] = y;
        c.p[2] = c.o[2] = z;
        c.v[0] = vx;
        c.v[1] = vy;
        c.v[2] = vz;
        c.size = size * (0.7F + 0.6F * random.nextFloat());
        c.spin = (float) spread() * 0.6F;
        c.yaw = random.nextFloat() * TAU;
        float k = 0.8F + 0.35F * random.nextFloat();
        c.tint = new float[] {tint[0] * k, tint[1] * k, tint[2] * k};
        c.life = 26 + random.nextInt(24);
        chunks.add(c);
    }

    public Swarm swarm(double[] from, double[] back, int squads) {
        Swarm s = new Swarm(from, back, SWARM, squads);
        swarms.add(s);
        flash(from, 0.5F, 3, MINT, 8);
        return s;
    }

    /** Остаточный образ: shell из SuitRig.shell(). */
    public void ghost(double[] feet, float[] shell, boolean violet) {
        Ghost g = new Ghost();
        g.feet = feet.clone();
        g.shell = shell;
        g.tint = violet ? VIOLET : MINT;
        g.life = 13;
        ghosts.add(g);
    }

    /** Рывок: хлопок воздуха в точке старта. */
    public void dash(double[] at, double[] dir) {
        wave(at, null, 2.2F, 0.6F, 0.3F, 0, 0.2F, 8, 0);
        flash(at, 0.5F, 3, MINT, 6);
        spray(at, -dir[0], 0.1, -dir[2], 22, 0.4, MINT);
        for (int i = 0; i < 9; i++) {
            puff(at[0] + spread() * 0.3, at[1] + spread() * 0.7, at[2] + spread() * 0.3, -dir[0] * 0.12 + spread() * 0.05, 0.01, -dir[2] * 0.12 + spread() * 0.05, 0.14F, 0.5F, 0.38F, 0.6F, 12 + random.nextInt(8));
        }
    }

    /** Взмах клинка: дуга летит вперёд, пока не пройдёт far блоков. kind как в SuitMotion.slash. */
    public void slash(double[] from, double[] dir, int kind, double speed, double far, float wide) {
        Slash s = new Slash();
        s.at = from.clone();
        s.dir = dir;
        s.speed = speed;
        s.left = far;
        s.wide = wide;
        s.big = kind == 2;
        s.tilt = kind == 0 ? 0.62F : kind == 1 ? -0.62F : 0.06F;
        slashes.add(s);
        flash(along(from, dir, 0.8), 0.5F, 4, MINT, 5);
        wave(along(from, dir, 0.8), new double[] {dir[0] * 0.9, dir[1] * 0.9, dir[2] * 0.9}, s.big ? 3 : 1.8F, 0.5F, 0.3F, 0, 0.3F, 7, 0);
    }

    /** Дуга рассекла врага. */
    public void cut(double[] at, double[] dir) {
        flash(at, 0.6F, 5, ICE, 6);
        spray(at, dir[0], dir[1] + 0.3, dir[2], 26, 0.55, ICE);
        spray(at, dir[0], dir[1] + 0.2, dir[2], 10, 0.4, VIOLET);
    }

    private void shatter(Slash s) {
        spray(s.at, -s.dir[0] * 0.5, 0.4, -s.dir[2] * 0.5, s.big ? 44 : 26, 0.4, MINT);
        flash(s.at, 0.6F, 4, MINT, 6);
    }

    /** Взрыв «Сверхновой». floor - земля под звездой или NaN. */
    public void supernova(double[] p, float radius, double floor) {
        flash(p, 5.5F, 60, new float[] {0.85F, 1, 0.97F}, 9);
        flash(p, 2.4F, 26, MINT, 26);
        flash(p, 1.2F, 12, VIOLET, 46);
        wave(p, null, radius * 1.7F, 1.35F, 2.0F, 0, 0, 18, 0);
        wave(p, null, radius * 2.3F, 0.8F, 3.0F, 0, 0.9F, 28, 5);
        for (int i = 0; i < 2; i++) {
            Blast b = new Blast();
            b.at = p.clone();
            b.radius = radius * (i == 0 ? 0.95F : 0.6F);
            b.life = i == 0 ? 20 : 30;
            blasts.add(b);
        }
        spray(p, 0, 0.1, 0, 260, 1.5, MINT);
        spray(p, 0, 0, 0, 90, 1.1, VIOLET);
        spray(p, 0, 0.2, 0, 60, 0.8, EMBER);
        for (int i = 0; i < 16; i++) {
            double a = TAU * i / 16 + spread() * 0.2;
            double l = radius * (0.5 + 0.5 * random.nextDouble());
            arc(p.clone(), new double[] {p[0] + Math.cos(a) * l, p[1] + spread() * l * 0.5, p[2] + Math.sin(a) * l}, 0.14F, 0.2F, i % 3 == 0 ? VIOLET : ICE, 7 + random.nextInt(8));
        }
        if (!Double.isNaN(floor) && p[1] - floor < radius) {
            double[] low = {p[0], floor + 0.05, p[2]};
            wave(low, null, radius * 1.8F, 1.4F, 1.5F, 1, 0.1F, 30, 3);
            scorch(low, new float[] {0, 1, 0}, 5, 1.2F);
            for (int i = 0; i < 46; i++) {
                double a = TAU * (i + random.nextDouble()) / 46;
                double k = 0.55 + 0.45 * random.nextDouble();
                puff(p[0] + Math.cos(a) * 2, floor + 0.3, p[2] + Math.sin(a) * 2, Math.cos(a) * k, 0.03 + 0.06 * random.nextDouble(), Math.sin(a) * k, 0.7F, 2.6F, 0.45F, 0.42F, 24 + random.nextInt(20));
            }
        }
    }

    /** Рой добил цель и сорвался с неё. */
    public void scatter(double[] at) {
        wave(at, null, 2.6F, 0.6F, 0.4F, 0, 0.2F, 9, 0);
        flash(at, 0.8F, 6, MINT, 8);
        spray(at, 0, 0.4, 0, 40, 0.5, MINT);
    }

    /** Стая подхватила добычу или принесла её. */
    public void grabbed(double[] at) {
        flash(at, 0.45F, 2.5F, ICE, 7);
        spray(at, 0, 0.5, 0, 12, 0.22, ICE);
    }

    /** В броне выбило дыру: кубики и искры. */
    public void chipped(double[] at, double[] out, float bright) {
        flash(at, 0.3F, 2.5F, ICE, 5);
        spray(at, out[0], out[1] + 0.2, out[2], 16, 0.36, EMBER);
        for (int i = 0; i < 9; i++) {
            float c = bright * (i % 2 == 0 ? 0.85F : 0.2F);
            clod(at[0], at[1], at[2], out[0] * 0.16 + spread() * 0.12, 0.12 + random.nextDouble() * 0.12, out[2] * 0.16 + spread() * 0.12, 0.055F, new float[] {c, c, c * 1.15F});
        }
    }

    /** Луч ведут по стене: ожоги сливаются в полосу. */
    public void scorch(double[] at, float[] normal, float size, float heat) {
        for (Scorch s : scorches) {
            if (sq(s.at[0] - at[0]) + sq(s.at[1] - at[1]) + sq(s.at[2] - at[2]) < sq(size * 0.35)) {
                s.heat = Math.min(1.25F, Math.max(s.heat, heat * 0.6F) + 0.10F);
                s.size = Math.min(size * 1.25F, s.size + 0.012F);
                s.left = 150;
                return;
            }
        }
        if (scorches.size() > 90) {
            scorches.remove(0);
        }
        Scorch s = new Scorch();
        s.at = at.clone();
        s.normal = normal.clone();
        s.size = size;
        s.heat = s.heatWas = heat;
        s.seed = random.nextFloat();
        s.left = 150;
        scorches.add(s);
    }

    /** Светящийся след от двигателей на форсаже. id - какое сопло. */
    public void trail(int id, double[] p) {
        Trail t = trails.computeIfAbsent(id, k -> new Trail());
        t.points.add(0, p.clone());
        t.fed = true;
    }

    /** Дым и искры из сопла, вызывать каждый тик. floor - земля под струёй или NaN. */
    public void exhaust(Jet j, double floor) {
        double[] tip = along(j.at, j.dir, j.length * 0.7);
        for (int k = 0; k < 3; k++) {
            tip[k] += j.drag[k] * 0.5;
        }
        if (random.nextFloat() < 0.35F * j.power) {
            double k = 0.10 + 0.14 * j.power;
            puff(tip[0], tip[1], tip[2], j.dir[0] * k + spread() * 0.02, j.dir[1] * k + spread() * 0.02, j.dir[2] * k + spread() * 0.02, 0.09F, 0.42F, 0.26F * Math.min(1.2F, j.power), 0.62F, 12 + random.nextInt(10));
        }
        if (random.nextFloat() < 0.3F * j.power) {
            spray(along(j.at, j.dir, 0.15), j.dir[0], j.dir[1], j.dir[2], 1, 0.26, MINT);
        }
        // Струя бьёт в землю: пыль разбегается от точки удара.
        double drop = j.at[1] - floor;
        if (!Double.isNaN(floor) && drop > 0 && drop < 3.4 && j.dir[1] < -0.4) {
            double push = (1 - drop / 3.4) * j.power;
            double x = j.at[0] + j.dir[0] * drop;
            double z = j.at[2] + j.dir[2] * drop;
            for (int i = 0; i < 1 + (int) (2.4 * push); i++) {
                double a = random.nextDouble() * TAU;
                double k = 0.10 + 0.20 * push;
                puff(x + Math.cos(a) * 0.2, floor + 0.08, z + Math.sin(a) * 0.2, Math.cos(a) * k, 0.012, Math.sin(a) * k, 0.12F, 0.55F, (float) (0.42 * push), 0.46F, 12 + random.nextInt(10));
            }
        }
    }

    // ---------- Каждый тик ----------

    public void tick(Solid solid) {
        float want = 0;
        for (Beam b : beams) {
            want = Math.max(want, b.charge > 0 ? 0.35F * b.charge : (0.18F + 0.22F * b.power) * b.fade);
            if (b.fade > 0.9F && b.charge <= 0 && b.hit) {
                burning(b);
            }
        }
        for (Wave w : waves) {
            want = Math.max(want, w.size > 8 && w.kind < 0.5F ? 0.35F * (1 - Math.max(0, w.age) / (float) w.life) : 0);
        }
        for (Nova n : novas) {
            want = Math.max(want, 1.15F * n.charge);
            if (random.nextInt(3) == 0) { // звезда срывает разряды
                double a = random.nextDouble() * TAU;
                double l = 1 + 2.5 * n.charge;
                arc(n.core.clone(), new double[] {n.core[0] + Math.cos(a) * l, n.core[1] + spread() * l, n.core[2] + Math.sin(a) * l}, 0.05F, 0.3F, random.nextInt(3) == 0 ? VIOLET : ICE, 4);
            }
        }
        gloomWas = gloom;
        gloom += (want - gloom) * (want > gloom ? 0.28F : 0.12F);
        for (Swarm s : swarms) {
            s.tick();
        }
        swarms.removeIf(Swarm::empty);
        for (Trail t : trails.values()) {
            if (!t.fed && !t.points.isEmpty()) {
                t.points.remove(t.points.size() - 1);
            }
            while (t.points.size() > 18) {
                t.points.remove(t.points.size() - 1);
            }
            t.fed = false;
        }
        trails.values().removeIf(t -> t.points.isEmpty());
        smoke.removeIf(p -> {
            for (int k = 0; k < 3; k++) {
                p.o[k] = p.p[k];
                p.v[k] *= 0.88;
                p.p[k] += p.v[k];
            }
            p.v[1] += 0.0022;
            return ++p.age >= p.life;
        });
        sparks.removeIf(s -> {
            for (int k = 0; k < 3; k++) {
                s.o[k] = s.p[k];
            }
            s.v[1] -= 0.022;
            if (s.v[1] < 0 && solid.at(s.p[0], s.p[1] + s.v[1], s.p[2]) && !solid.at(s.p[0], s.p[1], s.p[2])) {
                s.v[1] *= -0.45;
            }
            for (int k = 0; k < 3; k++) {
                s.v[k] *= 0.93;
                s.p[k] += s.v[k];
            }
            return ++s.age >= s.life;
        });
        chunks.removeIf(c -> {
            c.v[1] -= 0.045;
            c.turn += c.spin;
            if (c.v[1] < 0 && solid.at(c.p[0], c.p[1] + c.v[1] - c.size, c.p[2]) && !solid.at(c.p[0], c.p[1], c.p[2])) {
                c.v[1] *= -0.36;
                c.v[0] *= 0.6;
                c.v[2] *= 0.6;
                c.spin *= 0.5F;
            }
            for (int k = 0; k < 3; k++) {
                c.o[k] = c.p[k];
                c.v[k] *= 0.985;
                c.p[k] += c.v[k];
            }
            return ++c.age >= c.life;
        });
        for (Slash s : slashes) {
            double step = Math.min(s.speed, s.left);
            for (int k = 0; k < 3; k++) {
                s.at[k] += s.dir[k] * step;
            }
            s.left -= s.speed;
            s.age++;
            for (int i = 0; i < (s.big ? 5 : 3); i++) {
                double[] x = sideways(s.dir);
                double k = spread() * s.wide * 0.8;
                double up = Math.sin(s.tilt) * k;
                spray(new double[] {s.at[0] + x[0] * k * Math.cos(s.tilt), s.at[1] + up, s.at[2] + x[2] * k * Math.cos(s.tilt)}, -s.dir[0] * 0.3, -s.dir[1] * 0.3, -s.dir[2] * 0.3, 1, 0.3, i == 0 ? VIOLET : MINT);
            }
            if (s.left <= 0) {
                shatter(s);
            }
        }
        slashes.removeIf(s -> s.left <= 0);
        ghosts.removeIf(g -> ++g.age >= g.life);
        blasts.removeIf(b -> ++b.age >= b.life);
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
        bolts.removeIf(b -> ++b.age >= 7);
        scorches.removeIf(s -> {
            s.heatWas = s.heat;
            s.heat *= 0.955F;
            return --s.left <= 0;
        });
    }

    private void burning(Beam b) {
        double[] p = b.to;
        float[] n = b.normal;
        double[] back = direction(b.to, b.from);
        float power = b.power;
        spray(p, back[0] * 0.4 + n[0], back[1] * 0.4 + n[1] + 0.2, back[2] * 0.4 + n[2], 5 + (int) (9 * power), 0.32 + 0.3 * power, random.nextInt(3) == 0 ? EMBER : MINT);
        if (random.nextInt(2) == 0) {
            double k = 0.05 + 0.10 * random.nextDouble();
            puff(p[0], p[1], p[2], (n[0] + spread() * 0.6) * k, (n[1] + spread() * 0.6) * k + 0.025, (n[2] + spread() * 0.6) * k, 0.14F, 0.65F + 0.5F * power, 0.5F, 0.20F, 20 + random.nextInt(18));
        }
        if (random.nextInt(3) != 0) {
            double[] x = sideways(new double[] {n[0], n[1], n[2]});
            double[] y = over(x, new double[] {n[0], n[1], n[2]});
            double a = random.nextDouble() * TAU;
            double l = (0.5 + 1.6 * power) * (0.5 + 0.5 * random.nextDouble());
            double c = Math.cos(a) * l;
            double s = Math.sin(a) * l;
            arc(p.clone(), new double[] {p[0] + x[0] * c + y[0] * s + n[0] * 0.12, p[1] + x[1] * c + y[1] * s + n[1] * 0.12, p[2] + x[2] * c + y[2] * s + n[2] * 0.12},
                    0.03F + 0.03F * power, 0.30F, random.nextInt(3) == 0 ? VIOLET : ICE, 3 + random.nextInt(3));
        }
        if (random.nextInt(4) == 0) { // разряд бежит вдоль луча
            double t0 = random.nextDouble() * 0.7;
            double t1 = t0 + 0.08 + random.nextDouble() * 0.12;
            double r = b.width() * 1.6;
            double[] a = new double[3];
            double[] e = new double[3];
            for (int k = 0; k < 3; k++) {
                a[k] = b.from[k] + (b.to[k] - b.from[k]) * t0 + spread() * r;
                e[k] = b.from[k] + (b.to[k] - b.from[k]) * t1 + spread() * r;
            }
            arc(a, e, 0.03F, 0.22F, VIOLET, 3);
        }
    }

    public static double[] direction(double[] a, double[] b) {
        double x = b[0] - a[0];
        double y = b[1] - a[1];
        double z = b[2] - a[2];
        double l = Math.max(1.0E-6, Math.sqrt(x * x + y * y + z * z));
        return new double[] {x / l, y / l, z / l};
    }

    private static double[] sideways(double[] d) {
        double l = Math.hypot(d[0], d[2]);
        return l < 0.05 ? new double[] {1, 0, 0} : new double[] {-d[2] / l, 0, d[0] / l};
    }

    private static double[] over(double[] x, double[] d) {
        return new double[] {x[1] * d[2] - x[2] * d[1], x[2] * d[0] - x[0] * d[2], x[0] * d[1] - x[1] * d[0]};
    }

    // ---------- Кадр ----------

    private float[] near(double[] p) {
        return new float[] {(float) (p[0] - camera[0]), (float) (p[1] - camera[1]), (float) (p[2] - camera[2])};
    }

    /** Готовит всё для шейдеров. Возвращает главный луч (его рисует объёмный шейдер) или null. */
    public Beam build(double[] camera, float time, float t) {
        this.camera = camera;
        for (FxMesh mesh : new FxMesh[] {ribbons, balls, streaks, cells, shades, arcsOfLight, shells, puffs, marks, bricks}) {
            mesh.clear();
        }
        for (float[] list : new float[][] {lights, shocks, shockInfo, smokeColor}) {
            Arrays.fill(list, 0);
        }
        lightCount = 0;
        beamLight = 0;
        warp = 0;
        dark = gloomWas + (gloom - gloomWas) * t;

        for (Weave w : weaves) {
            weave(w, time);
        }
        for (Jet j : jets) {
            if (j.power > 0.03F) {
                float[] p = near(j.at);
                float beat = 1 + 0.08F * shiver(time * 0.8F, (int) (j.seed * 9));
                ball(p, j.radius * 1.5F * beat, ICE, 0.55F * j.power);
                streak(p, j.radius * 7 * j.power, j.radius * 0.7F, MINT, 0.35F * j.power);
                light(near(along(j.at, j.dir, j.length * 0.35)), 0.85F * j.power * beat, MINT);
            }
        }
        for (Shield s : shields) {
            shield(s, time, t);
        }
        for (Swarm s : swarms) {
            s.draw(time, t);
        }
        for (Nova n : novas) {
            star(near(n.core), time, n.charge);
        }
        for (Ghost g : ghosts) {
            shade(g, t);
        }
        for (Slash s : slashes) {
            crescent(s, t);
        }
        for (Blast b : blasts) {
            sphere(b, t);
        }
        Beam main = null;
        for (Beam b : beams) {
            if (b.charge > 0) {
                charging(near(b.from), time, b.charge);
            } else if (b.fade > 0) {
                shining(b, time);
            } else {
                continue;
            }
            if (main == null || b.power + b.fade > main.power + main.fade) {
                main = b;
            }
        }
        if (main != null && main.charge <= 0) {
            beamLight = (0.55F + 0.85F * main.power) * main.fade * (0.95F + 0.05F * shiver(time * 0.6F, 3));
            warp = (0.35F + 0.4F * main.power) * main.fade;
        }
        for (Bolt b : bolts) {
            bolt(b, t);
        }
        for (Trail tr : trails.values()) {
            int n = tr.points.size();
            if (n > 2) {
                float[][] line = new float[n][];
                float[] wide = new float[n];
                for (int i = 0; i < n; i++) {
                    line[i] = near(tr.points.get(i));
                    float k = i / (n - 1F);
                    wide[i] = 0.055F * (1 - k) * Math.min(1, i * 0.35F + 0.1F);
                }
                path(line, wide, MINT, 0.8F);
            }
        }
        for (Flash f : flashes) {
            float k = 1 - (f.age + t) / f.life;
            if (k > 0) {
                float[] p = near(f.at);
                float burn = k * k;
                ball(p, f.size * (1.25F - 0.6F * k), f.tint, 1.4F * burn);
                streak(p, f.size * 4 * (0.5F + 0.5F * k), f.size * 0.26F, f.tint, 1.1F * burn);
                light(p, f.light * burn * 0.35F, f.tint);
            }
        }
        int n = 0;
        for (Wave w : waves) {
            if (w.age + t < 0 || n >= 4) {
                continue;
            }
            float k = Math.min(1, (w.age + t) / w.life);
            float left = 1 - k;
            float[] p = w.move == null ? near(w.at) : near(along(w.at, w.move, t));
            shocks[n * 4] = p[0];
            shocks[n * 4 + 1] = p[1];
            shocks[n * 4 + 2] = p[2];
            shocks[n * 4 + 3] = w.size * (1 - left * left * left);
            shockInfo[n * 4] = w.strength * left * (float) Math.sqrt(left) + 1.0E-4F;
            shockInfo[n * 4 + 1] = w.thick * (0.5F + 0.9F * k);
            shockInfo[n * 4 + 2] = w.kind;
            shockInfo[n * 4 + 3] = w.mix;
            n++;
        }
        for (Arc a : arcs) {
            float k = 1 - (a.age + t) / a.life;
            lightning(near(a.a), near(a.b), a.seed + (float) Math.floor(a.age * 0.5F) * 17, a.width * (0.4F + 0.6F * k), a.wild, a.tint, 1.6F * (float) Math.sqrt(Math.max(0, k)), 2);
        }
        for (Spark s : sparks) {
            float left = 1 - (s.age + t) / s.life;
            if (left > 0 && sq(s.p[0] - camera[0]) + sq(s.p[1] - camera[1]) + sq(s.p[2] - camera[2]) > 1.2) {
                float[] p = near(new double[] {s.o[0] + (s.p[0] - s.o[0]) * t, s.o[1] + (s.p[1] - s.o[1]) * t, s.o[2] + (s.p[2] - s.o[2]) * t});
                float[] tail = {p[0] - (float) s.v[0] * 2.1F, p[1] - (float) s.v[1] * 2.1F, p[2] - (float) s.v[2] * 2.1F};
                path(new float[][] {p, blendPoint(p, tail, 0.5F), tail}, new float[] {s.size * 0.8F, s.size * 0.6F, s.size * 0.05F}, s.tint, 2.3F * Math.min(1, left * 1.6F));
            }
        }
        for (Chunk c : chunks) {
            float[] p = near(new double[] {c.o[0] + (c.p[0] - c.o[0]) * t, c.o[1] + (c.p[1] - c.o[1]) * t, c.o[2] + (c.p[2] - c.o[2]) * t});
            float a = c.turn + c.spin * t;
            float[] side = {cos(c.yaw), 0, sin(c.yaw)};
            float[] y = {-side[2] * sin(a), cos(a), side[0] * sin(a)};
            float s = c.size * Math.min(1, (c.life - c.age - t) / 7F);
            brick(p, side, y, cross(side, y), s, s, s, c.tint[0], c.tint[1], c.tint[2]);
        }
        for (Scorch s : scorches) {
            mark(s, t);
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
        System.arraycopy(tint, 0, lightColors, i * 4, 3);
        if (power > smokeColor[0] + smokeColor[1] + smokeColor[2]) {
            System.arraycopy(p, 0, smokeLight, 0, 3);
            for (int k = 0; k < 3; k++) {
                smokeColor[k] = tint[k] * Math.min(3, power) * 0.6F;
            }
        }
    }

    /** Нити частиц обвивают тело снизу вверх, вокруг ядра горит свет. */
    private void weave(Weave w, float time) {
        float k = w.progress;
        float bell = sin(Math.max(0, Math.min(1, k)) * PI);
        float[] feet = near(w.feet);
        light(new float[] {feet[0], feet[1] + 1.2F, feet[2]}, 1.6F * bell, MINT);
        for (int i = 0; i < 14; i++) {
            float seed = noise(i + 3);
            float start = time * (0.11F + 0.05F * seed) + seed * TAU;
            float high = (float) ((time * 0.03F + seed * 7) % 1);
            float[][] line = new float[14][];
            float[] wide = new float[14];
            for (int j = 0; j < 14; j++) {
                float s = j / 13F;
                float y = high * 2.3F - 0.1F - s * 0.55F;
                float r = (0.62F + 0.75F * (1 - k) + 0.22F * noise(i * 2.3F)) * (0.75F + 0.35F * sin(y * 1.6F + 0.2F));
                float a = start * 2.2F - s * 2.4F;
                line[j] = new float[] {feet[0] + cos(a) * r, feet[1] + y, feet[2] + sin(a) * r};
                wide[j] = 0.018F * (1 - s) * (0.4F + 0.6F * Math.min(1, s * 6));
            }
            path(line, wide, i % 3 == 0 ? VIOLET : MINT, 1.7F * bell * Math.min(1, 4 * high * (1 - high) + 0.1F));
        }
    }

    private void charging(float[] m, float time, float charge) {
        float grow = charge * charge * (3 - 2 * charge);
        float beat = 1 + 0.10F * shiver(time, 2) * charge;
        ball(m, (0.10F + 0.26F * grow) * beat, MINT, 0.3F + 0.6F * grow);
        ball(m, (0.05F + 0.15F * grow) * beat, ICE, 1.2F * grow);
        streak(m, 0.6F + 2.6F * grow, 0.10F + 0.12F * grow, MINT, 0.9F * grow);
        light(m, 0.15F + 0.45F * grow, MINT);
        for (int i = 0; i < 24; i++) { // энергия стягивается по спиралям
            float phase = time * 0.075F + noise(i);
            float seed = i + 41 * (float) Math.floor(phase);
            float k = phase - (float) Math.floor(phase);
            float yaw = noise(seed + 7) * TAU;
            float tilt = (noise(seed + 13) - 0.5F) * 2.6F;
            float[][] line = new float[8][];
            float[] wide = new float[8];
            for (int j = 0; j < 8; j++) {
                float s = Math.max(0, Math.min(1, k + 0.17F - j * 0.035F * (0.6F + k)));
                float r = 1.7F * (float) Math.pow(1 - s, 1.7) + 0.04F;
                float a = yaw + s * s * 5.2F;
                line[j] = new float[] {m[0] + cos(a) * r, m[1] + sin(tilt) * r * (1 - 0.4F * s) + sin(a * 2) * 0.12F * r, m[2] + sin(a) * r};
                wide[j] = (0.008F + 0.012F * k) * (1 - j / 8F);
            }
            path(line, wide, i % 4 == 0 ? VIOLET : MINT, 1.8F * charge * Math.min(1, k * 3));
        }
    }

    /** Свет стекается со всей округи, звезда растёт, потом сжимается в слепящую точку. */
    private void star(float[] m, float time, float charge) {
        float squeeze = Math.max(0, (charge - 0.72F) / 0.28F);
        float size = (0.15F + 1.25F * Math.min(1, charge / 0.72F)) * (1 - 0.78F * squeeze * squeeze);
        float beat = 1 + 0.06F * shiver(time, 3) * charge;
        ball(m, size * beat, MINT, 0.6F + 1.0F * charge);
        ball(m, size * 0.55F * beat, ICE, 0.6F + 2.2F * charge + 1.2F * squeeze);
        streak(m, 3 + 15 * charge, 0.25F + 0.45F * charge, ICE, 0.9F * charge);
        light(m, 0.5F + 3.6F * charge, MINT);
        for (int i = 0; i < 60; i++) {
            float phase = time * (0.030F + 0.035F * charge) + noise(i);
            float seed = i + 61 * (float) Math.floor(phase);
            float k = phase - (float) Math.floor(phase);
            float yaw = noise(seed + 7) * TAU;
            float tilt = (noise(seed + 13) - 0.5F) * 2.9F;
            float[][] line = new float[11][];
            float[] wide = new float[11];
            for (int j = 0; j < 11; j++) {
                float s = Math.max(0, Math.min(1, k + 0.2F - j * 0.032F * (0.6F + k)));
                float r = 13 * (float) Math.pow(1 - s, 1.8) + size * 0.3F;
                float a = yaw + s * s * 4.2F;
                line[j] = new float[] {m[0] + cos(a) * r * cos(tilt), m[1] + sin(tilt) * r, m[2] + sin(a) * r * cos(tilt)};
                wide[j] = (0.018F + 0.04F * k) * (1 - j / 11F);
            }
            path(line, wide, i % 4 == 0 ? VIOLET : i % 4 == 1 ? ICE : MINT, 1.9F * charge * Math.min(1, k * 3));
        }
        for (int ring = 0; ring < 3; ring++) { // кольца вокруг звезды, наклонены по-разному
            float r = size * (1.5F + 0.45F * ring) * (1 + 1.6F * (1 - charge));
            float tip = 0.5F + ring * 1.1F + time * 0.02F;
            float[][] line = new float[33][];
            float[] wide = new float[33];
            for (int j = 0; j <= 32; j++) {
                float a = TAU * j / 32 + time * 0.12F;
                line[j] = new float[] {m[0] + cos(a) * r, m[1] + sin(a) * r * sin(tip), m[2] + sin(a) * r * cos(tip)};
                wide[j] = 0.022F;
            }
            path(line, wide, ring == 1 ? VIOLET : MINT, 1.3F * charge);
        }
    }

    private void shade(Ghost g, float t) {
        float k = 1 - (g.age + t) / g.life;
        if (k <= 0) {
            return;
        }
        float[] o = near(g.feet);
        if (length(new float[] {o[0], o[1] + 1, o[2]}) < 1.3F) {
            return; // свой образ из глаз не слепит
        }
        for (int i = 0; i + 2 < g.shell.length; i += 3) {
            shades.vertex(o[0] + g.shell[i], o[1] + g.shell[i + 1], o[2] + g.shell[i + 2], k, g.shell[i + 1], g.tint[0], g.tint[1], g.tint[2], 0.25F * k * k);
        }
        light(new float[] {o[0], o[1] + 1, o[2]}, 0.45F * k, g.tint);
    }

    /** Полумесяц с гранёным сечением: снаружи кромка, внутри он сходит на нет. */
    private void crescent(Slash s, float t) {
        double go = Math.min(s.speed, s.left) * t;
        float[] c = near(along(s.at, s.dir, go));
        double[] xd = sideways(s.dir);
        double[] yd = over(xd, s.dir);
        float ct = cos(s.tilt);
        float st = sin(s.tilt);
        float[] d = {(float) s.dir[0], (float) s.dir[1], (float) s.dir[2]};
        float[] x = new float[3];
        float[] y = new float[3];
        for (int i = 0; i < 3; i++) {
            x[i] = (float) (xd[i] * ct + yd[i] * st);
            y[i] = (float) (yd[i] * ct - xd[i] * st);
        }
        // Полумесяц приподнят носом: так он широкий и сбоку, и сзади.
        float[] flat = d;
        d = new float[3];
        for (int i = 0; i < 3; i++) {
            d[i] = flat[i] * 0.80F + y[i] * 0.60F;
            y[i] = y[i] * 0.80F - flat[i] * 0.60F;
        }
        float age = s.age + t;
        float grow = Math.min(1, 0.45F + age * 0.22F);
        float power = 0.95F * Math.min(1, (float) s.left / 4 + 0.15F);
        float w = s.wide * grow;
        int n = 22;
        for (int i = 0; i < n; i++) {
            float[][] a = rib(c, d, x, y, w, i / (float) n);
            float[][] b = rib(c, d, x, y, w, (i + 1) / (float) n);
            for (int side = 1; side <= 2; side++) {
                strip(a[0], b[0], b[side], a[side], 0, 0.45F, i / (float) n, (i + 1) / (float) n, power);
                strip(a[side], b[side], b[3], a[3], 0.45F, 1, i / (float) n, (i + 1) / (float) n, power);
            }
        }
        float[][] rim = new float[n + 1][];
        float[] thick = new float[n + 1];
        for (int i = 0; i <= n; i++) {
            rim[i] = rib(c, d, x, y, w, i / (float) n)[0];
            thick[i] = (s.big ? 0.060F : 0.042F) * (float) Math.sqrt(Math.max(0, sin(i / (float) n * PI)));
        }
        path(rim, thick, ICE, 2.6F * power);
        light(c, (s.big ? 1.9F : 1.2F) * power, MINT);
    }

    /** Поперечник дуги: кромка, верхняя и нижняя грань, внутренний край. */
    private static float[][] rib(float[] c, float[] d, float[] x, float[] y, float w, float k) {
        float a = (k * 2 - 1) * 1.42F;
        float ca = cos(a);
        float sa = sin(a);
        float thick = 0.07F + 0.09F * ca;
        float back = w * (0.10F + 0.62F * ca);
        float[] edge = add(add(c, d, w * 0.75F * ca), x, w * sa);
        float[] middle = add(add(c, d, w * 0.75F * ca - back * 0.35F), x, w * sa * 0.97F);
        float[] inner = add(add(c, d, w * 0.75F * ca - back), x, w * sa * 0.92F);
        return new float[][] {edge, add(middle, y, thick), add(middle, y, -thick), inner};
    }

    private void strip(float[] a, float[] b, float[] c, float[] d, float u0, float u1, float v0, float v1, float power) {
        float[][] p = {a, b, c, d};
        for (int i = 0; i < 4; i++) {
            arcsOfLight.vertex(p[i][0], p[i][1], p[i][2], i < 2 ? u0 : u1, i == 0 || i == 3 ? v0 : v1, MINT[0], MINT[1], MINT[2], power / 4);
        }
    }

    private void sphere(Blast b, float t) {
        float k = (b.age + t) / b.life;
        float left = 1 - k;
        float r = b.radius * (1 - left * left * left) + 0.3F;
        float[] c = near(b.at);
        float power = 1.7F * left * left;
        int around = 40;
        int rows = 20;
        for (int i = 0; i < around; i++) {
            for (int j = 0; j < rows; j++) {
                for (int q = 0; q < 4; q++) {
                    float a = TAU * (i + (q == 1 || q == 2 ? 1 : 0)) / around;
                    float y = -PI / 2 + PI * (j + (q >= 2 ? 1 : 0)) / rows;
                    shells.vertex(c[0] + cos(a) * cos(y) * r, c[1] + sin(y) * r, c[2] + sin(a) * cos(y) * r, a, sin(y), MINT[0], MINT[1], MINT[2], power / 4);
                }
            }
        }
    }

    private void shining(Beam b, float time) {
        float[] a = near(b.from);
        float[] e = near(b.to);
        float size = b.width() * b.fade;
        float beat = 1 + 0.07F * shiver(time * 0.7F, 1);
        ball(a, (0.16F + size * 1.0F) * beat, MINT, 0.9F * b.fade);
        streak(a, 1.1F + 5 * size, 0.10F + size * 0.4F, MINT, 0.6F * b.fade);
        light(a, (0.7F + 0.8F * b.power) * b.fade, MINT);
        if (b.hit) {
            float[] p = add(e, b.normal, 0.08F);
            ball(p, (0.26F + size * 1.9F) * beat, ICE, 1.0F * b.fade);
            streak(p, 1.6F + 8 * size, 0.14F + size * 0.5F, MINT, 0.8F * b.fade);
            light(add(e, b.normal, 0.4F), (1.4F + 1.7F * b.power) * b.fade, MINT);
        }
    }

    private void bolt(Bolt b, float t) {
        float k = (b.age + t) / 7;
        float[] a = near(b.a);
        float[] e = near(b.b);
        float l = length(new float[] {e[0] - a[0], e[1] - a[1], e[2] - a[2]});
        float head = Math.min(1, (b.age + t) / 2.2F);
        float tail = Math.max(0, Math.min(1, (b.age + t - 1.2F) / 4.5F));
        float[] p = blendPoint(a, e, head);
        float[] q = blendPoint(a, e, tail);
        float fade = (1 - k) * (1 - k);
        path(new float[][] {p, blendPoint(p, q, 0.3F), q}, new float[] {0.09F * (1 - k), 0.07F * (1 - k), 0.01F}, MINT, 3.2F * fade);
        // Спираль вокруг следа расходится.
        int n = Math.max(8, Math.min(60, (int) (l * 5)));
        float[] d = {(e[0] - a[0]) / l, (e[1] - a[1]) / l, (e[2] - a[2]) / l};
        float[] x = Math.abs(d[1]) > 0.95F ? new float[] {1, 0, 0} : unit(cross(d, Geo.Y));
        float[] y = cross(x, d);
        for (int s = 0; s < 2; s++) {
            float[][] line = new float[n + 1][];
            float[] wide = new float[n + 1];
            for (int i = 0; i <= n; i++) {
                float v = i / (float) n * head;
                float r = 0.05F + 0.26F * k;
                float g = v * l * 2.6F + s * PI + k * 2;
                line[i] = add(add(add(a, d, v * l), x, cos(g) * r), y, sin(g) * r);
                wide[i] = 0.016F * (1 - k);
            }
            path(line, wide, s == 0 ? VIOLET : ICE, 1.5F * fade);
        }
        if (head < 1) {
            ball(p, 0.32F, ICE, 1.5F);
            light(p, 2.4F, MINT);
        }
    }

    // ---------- Щит ----------

    private static final float SHIELD_RADIUS = 1.62F;
    private static final float CELL = 0.215F;

    private void shield(Shield s, float time, float t) {
        if (s.open <= 0) {
            return;
        }
        double[] rightD = sideways(s.look);
        float[] look = {(float) s.look[0], (float) s.look[1], (float) s.look[2]};
        float[] right = {(float) rightD[0], (float) rightD[1], (float) rightD[2]};
        float[] up = cross(right, look);
        if (up[1] < 0) {
            up = new float[] {-up[0], -up[1], -up[2]};
        }
        float[] c = near(s.center);
        float[] ring = near(s.ring);
        light(add(c, look, SHIELD_RADIUS + 0.3F), (0.75F + 1.3F * s.stored) * s.open, s.stored > 0.65F ? VIOLET : MINT);
        ball(ring, 0.12F + 0.08F * s.stored, MINT, 0.9F * s.open);
        int id = 0;
        for (int q = -4; q <= 4; q++) {
            for (int p = -4; p <= 4; p++) {
                int far = Math.max(Math.abs(q), Math.max(Math.abs(p), Math.abs(q + p)));
                if (far > 4 || far == 4 && (q == 0 || p == 0 || q + p == 0)) { // углы срезаны, край живой
                    continue;
                }
                float x = CELL * 1.5F * q;
                float y = CELL * 1.7321F * (p + q / 2F);
                float away = (float) Math.sqrt(x * x + y * y) / 1.45F;
                float k = Math.max(0, Math.min(1, s.open * 1.7F - away * 0.7F));
                if (k > 0) {
                    cell(s, c, ring, look, right, up, x, y, ease(k), time, t, id);
                }
                id++;
            }
        }
    }

    /** С небольшим перелётом: ячейка защёлкивается. */
    private static float ease(float k) {
        float u = k - 1;
        return 1 + 2.4F * u * u * u + 1.4F * u * u;
    }

    private static float[] bend(float[] look, float[] right, float[] up, float x, float y) {
        float l = (float) Math.sqrt(x * x + y * y);
        float a = l / SHIELD_RADIUS;
        float k = l < 1.0E-4F ? 0 : sin(a) / l;
        float f = cos(a);
        return new float[] {look[0] * f + right[0] * x * k + up[0] * y * k, look[1] * f + right[1] * x * k + up[1] * y * k, look[2] * f + right[2] * x * k + up[2] * y * k};
    }

    private void cell(Shield s, float[] c, float[] ring, float[] look, float[] right, float[] up, float x, float y, float k, float time, float t, int id) {
        float[] out = bend(look, right, up, x, y);
        float push = 0.022F * sin(time * 0.13F + id * 1.9F);
        float burn = 0;
        for (Hit h : s.hits) { // от удара по щиту бежит волна, ячейки проминаются
            float dot = Math.max(-1, Math.min(1, out[0] * (float) h.dir[0] + out[1] * (float) h.dir[1] + out[2] * (float) h.dir[2]));
            float a = (float) Math.acos(dot);
            float age = h.age + t;
            float front = a * 4.6F - age * 0.62F;
            float fade = (float) Math.exp(-age * 0.13F);
            burn += 1.5F * h.power * fade * (float) Math.exp(-front * front * 1.6F) + 1.6F * h.power * (float) Math.exp(-a * a * 22 - age * 0.22F);
            push -= 0.30F * h.power * fade * (float) Math.exp(-front * front * 1.2F);
        }
        float r = SHIELD_RADIUS + push;
        float[][] low = new float[6][];
        float[][] top = new float[6][];
        float thick = 0.10F + 0.05F * s.stored;
        // Пока летит от наруча, ячейка мельче и ещё крутится.
        float fly = 1 - Math.min(1, k);
        float turn = fly * 2.4F;
        float[] shift = {(ring[0] - c[0] - out[0] * r) * fly, (ring[1] - c[1] - out[1] * r) * fly, (ring[2] - c[2] - out[2] * r) * fly};
        for (int i = 0; i < 6; i++) {
            float a = PI / 3 * i + turn;
            float wide = CELL * k;
            float[] d = bend(look, right, up, x + cos(a) * wide * 0.95F, y + sin(a) * wide * 0.95F);
            float[] e = bend(look, right, up, x + cos(a) * wide * 0.76F, y + sin(a) * wide * 0.76F);
            low[i] = new float[] {c[0] + d[0] * r + shift[0], c[1] + d[1] * r + shift[1], c[2] + d[2] * r + shift[2]};
            float h = r + thick * k;
            top[i] = new float[] {c[0] + e[0] * h + shift[0], c[1] + e[1] * h + shift[1], c[2] + e[2] * h + shift[2]};
        }
        float mix = Math.max(0, Math.min(1, s.stored * 1.15F - 0.12F + 0.12F * sin(time * 0.3F + id)));
        float white = Math.min(0.75F, burn * 0.45F);
        float[] tint = new float[3];
        for (int i = 0; i < 3; i++) {
            float base = MINT[i] + (VIOLET[i] - MINT[i]) * mix;
            tint[i] = base + (1 - base) * white;
        }
        float power = Math.min(3.8F, (s.own ? 0.20F : 0.95F) * (1 + 0.5F * s.stored) + (s.own ? 0.45F * burn : burn));
        float a = power / 4 * Math.min(1, s.open * 2);
        float[] middle = new float[3];
        float[] bottom = new float[3];
        for (int i = 0; i < 6; i++) {
            for (int j = 0; j < 3; j++) {
                middle[j] += top[i][j] / 6;
                bottom[j] += low[i][j] / 6;
            }
        }
        for (int i = 0; i < 6; i++) {
            int n = (i + 1) % 6;
            fan(middle, top[i], top[n], id * 4, tint, a);
            fan(bottom, low[i], low[n], id * 4 + 1, tint, a);
            quad(low[i], low[n], top[n], top[i], id * 4 + 2, tint, a);
        }
    }

    private void fan(float[] m, float[] p, float[] q, float code, float[] tint, float a) {
        cells.vertex(m[0], m[1], m[2], 0, code, tint[0], tint[1], tint[2], a);
        cells.vertex(p[0], p[1], p[2], 1, code, tint[0], tint[1], tint[2], a);
        cells.vertex(q[0], q[1], q[2], 1, code, tint[0], tint[1], tint[2], a);
        cells.vertex(m[0], m[1], m[2], 0, code, tint[0], tint[1], tint[2], a);
    }

    private void quad(float[] p, float[] q, float[] v, float[] w, float code, float[] tint, float a) {
        float[][] all = {p, q, v, w};
        for (int i = 0; i < 4; i++) {
            cells.vertex(all[i][0], all[i][1], all[i][2], i < 2 ? 1 : 0, code, tint[0], tint[1], tint[2], a);
        }
    }

    // ---------- Фигуры ----------

    static float noise(float i) {
        double v = Math.sin(i * 12.9898) * 43758.5453;
        return (float) (v - Math.floor(v));
    }

    /** Непрозрачный брусок со светом сверху. */
    private void brick(float[] p, float[] x, float[] y, float[] z, float a, float b, float c, float red, float green, float blue) {
        float[][] n = {x, y, z};
        float[] h = {a, b, c};
        for (int s = 0; s < 6; s++) {
            int k = s / 2;
            float g = s % 2 == 0 ? 1 : -1;
            float[] d = n[k];
            // Обратную сторону не считаем.
            float[] m = add(p, d, g * h[k]);
            if ((m[0] * d[0] + m[1] * d[1] + m[2] * d[2]) * g > 0) {
                continue;
            }
            float shade = 0.66F + 0.34F * (d[1] * g * 0.75F + d[0] * g * 0.35F + d[2] * g * 0.2F);
            float[] u = n[(k + 1) % 3];
            float[] v = n[(k + 2) % 3];
            float hu = h[(k + 1) % 3];
            float hv = h[(k + 2) % 3];
            for (int i = 0; i < 4; i++) {
                float[] q = add(add(m, u, i == 0 || i == 3 ? -hu : hu), v, i < 2 ? -hv : hv);
                bricks.vertex(q[0], q[1], q[2], 0, 0, Math.min(1, red * shade), Math.min(1, green * shade), Math.min(1, blue * shade), 1);
            }
        }
    }

    private void mark(Scorch s, float t) {
        float[] n = s.normal;
        float[] p = add(near(s.at), n, 0.012F);
        float[] x = Math.abs(n[1]) > 0.7F ? new float[] {1, 0, 0} : new float[] {-n[2], 0, n[0]};
        float[] y = cross(x, n);
        float heat = Math.min(1, (s.heatWas + (s.heat - s.heatWas) * t) / 1.25F);
        float fade = Math.min(1, s.left / 40F);
        for (int i = 0; i < 4; i++) {
            float u = i == 0 || i == 3 ? -1 : 1;
            float v = i < 2 ? -1 : 1;
            float[] q = add(add(p, x, u * s.size), y, v * s.size);
            marks.vertex(q[0], q[1], q[2], u, v, heat, s.seed, Math.min(1, s.size / 8), fade);
        }
    }

    private void smoke(float t) {
        List<Puff> order = new ArrayList<>(smoke);
        order.sort((a, b) -> Double.compare(far(b), far(a)));
        for (Puff p : order) {
            float k = (p.age + t) / p.life;
            float[] m = near(new double[] {p.o[0] + (p.p[0] - p.o[0]) * t, p.o[1] + (p.p[1] - p.o[1]) * t, p.o[2] + (p.p[2] - p.o[2]) * t});
            float d = length(m);
            if (d < 0.35F) {
                continue;
            }
            float size = p.size + p.grow * (float) Math.sqrt(k);
            float[] x = right(m);
            float[] y = cross(x, unit(m));
            float turn = p.seed * 1.7F + k * (p.seed % 2 == 0 ? 0.6F : -0.6F);
            float alpha = p.alpha * Math.min(1, (d - 0.35F) / 2) * Math.min(1, (p.age + t) / 2);
            int age = Math.min(63, (int) (k * 64));
            for (int i = 0; i < 4; i++) {
                float u = i == 0 || i == 3 ? -1 : 1;
                float v = i < 2 ? -1 : 1;
                float a = u * cos(turn) - v * sin(turn);
                float b = u * sin(turn) + v * cos(turn);
                puffs.vertex(m[0] + (x[0] * a + y[0] * b) * size, m[1] + (x[1] * a + y[1] * b) * size, m[2] + (x[2] * a + y[2] * b) * size,
                        u + p.seed * 4, v + age * 4, p.shade * 0.96F, p.shade, p.shade * 1.03F, alpha);
            }
        }
    }

    private double far(Puff p) {
        return sq(p.p[0] - camera[0]) + sq(p.p[1] - camera[1]) + sq(p.p[2] - camera[2]);
    }

    private static float length(float[] a) {
        return (float) Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
    }

    private static float[] right(float[] p) {
        float l = (float) Math.sqrt(p[0] * p[0] + p[2] * p[2]);
        return l < 1.0E-3F ? new float[] {1, 0, 0} : new float[] {-p[2] / l, 0, p[0] / l};
    }

    private void ball(float[] p, float r, float[] tint, float power) {
        // Вплотную к глазам шар сжимается, иначе он занял бы пол-экрана.
        float k = r * 2.4F * Math.min(1, 0.12F + length(p) / 3.2F);
        card(balls, p, k, k, tint, power);
    }

    private void streak(float[] p, float wide, float high, float[] tint, float power) {
        card(streaks, p, wide, high, tint, power);
    }

    private static void card(FxMesh mesh, float[] p, float wide, float high, float[] tint, float power) {
        if (power <= 0.003F || length(p) < 0.15F) {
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

    /** Лента по точкам, всегда лицом к камере, без щелей на сгибах. */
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
            if (l < 1.0E-7F) {
                side = new float[] {0, 0, 0};
                l = 1;
            }
            float k = wide[i] * 3.2F / l * Math.min(1, 0.10F + length(points[i]) / 5); // у самых глаз нити тоньше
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
        int n = 16;
        float[][] p = new float[n + 1][];
        p[0] = a;
        p[n] = b;
        float l = Math.max(1.0E-3F, length(new float[] {b[0] - a[0], b[1] - a[1], b[2] - a[2]}));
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
            int i = 3 + (int) (noise(seed + k * 5.3F) * (n - 6));
            float reach = l * (0.18F + 0.25F * noise(seed + k * 2.9F));
            float[] end = new float[3];
            for (int j = 0; j < 3; j++) {
                end[j] = p[i][j] + (b[j] - a[j]) / l * reach + (noise(seed + k + 0.3F * (j + 1)) - 0.5F) * reach * 1.6F;
            }
            lightning(p[i], end, seed + 100 + k * 31, width * 0.5F, wild, tint, power * 0.7F, 0);
        }
    }
}
