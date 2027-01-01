package com.proxydeniqa.deepwell.land;

import static com.proxydeniqa.deepwell.land.Edge.SEA;
import static com.proxydeniqa.deepwell.land.Edge.VAULT;
import static com.proxydeniqa.deepwell.land.Edge.noise;
import static com.proxydeniqa.deepwell.land.Edge.step;

/** Земля слоя 2 «Звонница»: высоты, расщелина, Орган (дорога наверх), висячие колокола. Чистая математика без Minecraft.
 * Середина земли - под спуском со слоя 1: снаружи координаты мира, внутри (u-имена lx, lz) от этой середины. Карта одна и та же всегда. */
public final class Toll {
    public static final int MID_X = (int) Edge.DOWN_X, MID_Z = (int) Edge.DOWN_Z;
    /** Расщелина в своде стоит точно над спуском слоя 1, книзу чуть шире. BEND - размах изгиба. Те же числа уходят в air.glsl. */
    public static final double COS = Edge.DOWN_COS, SIN = Edge.DOWN_SIN, LONG = 135, WIDE = 25, BEND = 0.6;
    /** Орган: пучок каменных труб у края расщелины, вокруг тропа. Числа от середины земли. */
    public static final double POST_X, POST_Z;
    public static final int FALL_X, FALL_Z;
    public static final int VIEW_X, VIEW_Z;
    static final double PITCH = 38;
    /** Высота каждой боковой трубы Органа. Верх трубы - площадка для привала. То же в air_mix.fsh. */
    static final double[] TOPS = {205, 335, 250, 415, 290, 375};

    /** Кольца застывшего звука: {x, z, радиус, шаг волны, высота волны} от середины. */
    static final double[][] RINGS = {{330, -190, 150, 34, 9}, {-390, -170, 165, 38, 10}, {-260, 430, 140, 30, 8}, {430, 330, 130, 30, 9}, {40, -520, 150, 36, 10}, {-650, 170, 115, 28, 8}, {660, -80, 120, 30, 8}, {90, 560, 110, 27, 8}};

    /** Исполинские каменные колокола под сводом: {x, z, высота нижнего края, радиус} от середины. То же уходит в шейдер, поэтому видны издалека. */
    public static final double[][] BELLS = {{-210, -90, 268, 25}, {170, -160, 300, 19}, {250, 120, 256, 28}, {-120, 250, 292, 20}, {-420, 60, 285, 23}, {20, -330, 262, 26}, {430, -60, 310, 17}, {90, 380, 275, 24},
            {-330, -330, 305, 18}, {390, -380, 280, 24}, {-430, 390, 270, 26}, {330, 480, 300, 19}, {-650, -90, 290, 21}, {620, 200, 265, 27}, {-130, -610, 300, 19}, {-60, 640, 285, 22}};

    static {
        double u = 55, v = middle(u) + half(u) + 6;
        POST_X = u * COS - v * SIN;
        POST_Z = u * SIN + v * COS;
        u = -84;
        v = middle(u) - half(u) + 3;
        FALL_X = (int) Math.round(u * COS - v * SIN);
        FALL_Z = (int) Math.round(u * SIN + v * COS);
        VIEW_X = (int) POST_X + 57; // высокий берег к юго-востоку: Орган, расщелина и водопад в одном кадре
        VIEW_Z = (int) POST_Z + 100;
    }

    private static double middle(double u) {
        return BEND * (14 * Math.sin(u * 0.021) + 6 * Math.sin(u * 0.053 + 1));
    }

    private static double half(double u) {
        double q = 1 - u * u / (LONG * LONG);
        return q <= 0 ? 0 : WIDE * Math.pow(q, 0.6) * (1 + 0.24 * Math.sin(u * 0.06) + 0.14 * Math.sin(u * 0.17 + 2) + 0.07 * Math.sin(u * 0.43));
    }

    /** Сколько блоков до края расщелины в своде: внутри меньше нуля. */
    public static double gap(double x, double z) {
        double lx = x - MID_X, lz = z - MID_Z, u = lx * COS + lz * SIN, v = lz * COS - lx * SIN;
        return Math.abs(v - middle(u)) - half(u) + Math.max(0, Math.abs(u) - LONG);
    }

    private static double folds(double x, double z, int octaves, int seed) {
        double sum = 0, power = 0.55;
        for (int i = 0; i < octaves; i++, power *= 0.5) {
            sum += noise(x, z, seed + i) * power;
            x = x * 2.03 + 17.3;
            z = z * 2.03 - 9.1;
        }
        return sum;
    }

    public static double ground(double x, double z) {
        double lx = x - MID_X, lz = z - MID_Z;
        double wx = lx + 55 * noise(lx / 210, lz / 210, 611), wz = lz + 55 * noise(lx / 210, lz / 210, 612);
        double wide = folds(wx / 520, wz / 520, 2, 621), hills = folds(wx / 150, wz / 150, 3, 631);
        double h = SEA + 14 + wide * 58 + hills * (11 + 26 * step(-0.1, 0.5, wide));
        // чёрные уступы: длинные стены из каменных столбов
        double table = noise(wx / 260 + 9, wz / 260, 641) + 0.1 * noise(lx / 19, lz / 19, 642), high = step(-0.3, 0.08, wide);
        h += high * (27 * step(0.1, 0.15, table) + 31 * step(0.36, 0.41, table));
        // широкие медленные реки с фарфоровыми отмелями
        double river = Math.abs(noise(wx / 390, wz / 390 + 5, 651) + 0.07 * noise(lx / 70, lz / 70, 652));
        double wet = step(0.1, 0.035, river);
        h += (SEA - 5 + 3 * hills - h) * wet;
        // кольца застывшего звука: чаша и круговые гряды, между ними вода
        for (double[] ring : RINGS) {
            double d = Math.hypot(lx - ring[0], lz - ring[1]) + 11 * noise(lx / 58, lz / 58, 661);
            if (d < ring[2]) {
                double in = SEA + 13 - 11 * (1 - d / ring[2]) + ring[4] * (0.35 + 0.65 * step(-0.45, 0.1, noise(lx / 47, lz / 47, 662))) * Math.cos(d * 2 * Math.PI / ring[3]);
                h += (in - h) * step(ring[2], ring[2] * 0.76, d);
            }
        }
        // под расщелиной равнина
        double u = lx * COS + lz * SIN, v = lz * COS - lx * SIN, away = Math.hypot(Math.max(0, Math.abs(u) - LONG * 0.8), v);
        h += (SEA + 8 + hills * 10 - h) * step(210, 70, away) * 0.9 * (1 - 0.7 * wet);
        double lake = Math.hypot(lx - FALL_X, lz - FALL_Z) + 7 * noise(lx / 19, lz / 19, 671);
        h += (SEA - 10 - h) * step(44, 18, lake);
        double post = Math.hypot(lx - POST_X, lz - POST_Z);
        h += (SEA + 13 + hills * 4 - h) * step(105, 55, post);
        double coast = Math.hypot(lx, lz) + 60 * noise(lx / 150, lz / 150, 681);
        h += (SEA - 28 - h) * step(860, 985, coast);
        return Math.max(6, h);
    }

    public static int top(int x, int z) {
        return (int) Math.floor(ground(x + 0.5, z + 0.5));
    }

    public static double woods(double x, double z) {
        return noise(x / 140, z / 140, 691) + 0.3 * noise(x / 45, z / 45, 692);
    }

    /** Колокольное дерево клетки CELL x CELL: {x, z, высота} или null. Приметные места рядом проверяет генератор. */
    static final int CELL = 18;

    static int[] tree(int cx, int cz) {
        int x = cx * CELL + (int) (Edge.roll(cx, cz, 741) * 10), z = cz * CELL + (int) (Edge.roll(cx, cz, 742) * 10);
        double woods = woods(x, z) + 0.2 * lit(x, z);
        if (Edge.roll(cx, cz, 743) > 0.05 + 0.9 * step(-0.02, 0.35, woods)) {
            return null;
        }
        double size = Edge.roll(cx, cz, 744);
        return new int[] {x, z, 19 + (int) (17 * size * size + 5 * Math.max(0, woods))};
    }

    /** Клетки деревьев по всей земле - для карты далёкой земли. */
    public static java.util.List<int[]> forest() {
        java.util.List<int[]> all = new java.util.ArrayList<>();
        for (int cx = (MID_X - 1000) / CELL; cx <= (MID_X + 1000) / CELL; cx++) {
            for (int cz = (MID_Z - 1000) / CELL; cz <= (MID_Z + 1000) / CELL; cz++) {
                int[] one = tree(cx, cz);
                if (one != null && ground(one[0], one[1]) > SEA + 2) {
                    all.add(one);
                }
            }
        }
        return all;
    }

    public static double lit(double x, double z) {
        return step(30, -10, gap(x, z));
    }

    // ---------- Орган ----------

    /** Внешний край труб на высоте y: пока трубы есть, 25, выше последней сужается. */
    static double girth(double y) {
        return 25 - 8 * step(405, 425, y) + 14 * step(432, 464, y) + 20 * Math.exp(-Math.max(0, y - SEA - 12) / 13);
    }

    /** 0 пусто, 1 камень труб, 2 тропа, 3 край тропы, 4 кольцо на трубе. dx, dz - от середины Органа. */
    static int post(double y, double dx, double dz, double noise) {
        double far = Math.hypot(dx, dz), rim = girth(y);
        if (far > rim + 14) {
            return 0;
        }
        double turn = (y - SEA - 14) / PITCH - Math.atan2(dz, dx) / (2 * Math.PI), above = (turn - Math.floor(turn)) * PITCH, edge = rim + 7 + noise * 1.2;
        if (y > SEA + 13 && y < VAULT + 28) {
            if (above < 10 && far > rim - 0.5) {
                return 0;
            }
            if (above > PITCH - 1.001 && far < edge) {
                return far > edge - 1.5 ? 3 : 2;
            }
            if (above > PITCH - 4 - 2 * noise && far < edge - (PITCH - above) * 1.7) {
                return 1;
            }
        }
        if (y < SEA + 40 && far < rim - 25 + 16 || y > 430 && far < rim - 3) {
            return 1;
        }
        boolean band = Math.floorMod((int) y, 21) < 2;
        if (far < 14 + (band ? 1 : 0)) {
            return band ? 4 : 1;
        }
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3 + 0.3, own = Math.floorMod((int) (TOPS[i] - y), 24) < 2 ? 1 : 0;
            if (y <= TOPS[i] && Math.hypot(dx - 16.5 * Math.cos(a), dz - 16.5 * Math.sin(a)) < 7.4 + own) {
                return own > 0 ? 4 : 1;
            }
        }
        return 0;
    }

    // ---------- свод ----------

    static int[] shell(double x, double z) {
        double g = gap(x, z) + 3 * noise(x / 6, z / 6, 701);
        if (g < 0 || g > 46) {
            return null;
        }
        double lip = Math.exp(-g / 9), out = 1 - g / 46;
        int low = (int) (VAULT - (4 + 7 * noise(x / 13, z / 13, 702) + 17 * Math.max(0, noise(x / 4, z / 4, 703))) * out - 7 * lip);
        return new int[] {low, (int) (VAULT + 2 + 13 * out * (1 - lip * 0.7))};
    }

    /** Радиус колокола на доле высоты t: 0 у свода, 1 у нижнего края. То же в air_mix.fsh. */
    public static double bell(double t) {
        double s = (t - 0.3) / 0.7;
        return s < 0 ? 0.15 + 0.3 * Math.exp(-t * 16) : 0.2 + 0.42 * Math.pow(Math.min(1, s * 1.6), 0.55) + 0.38 * Math.pow(s, 5);
    }

    private Toll() {}
}
