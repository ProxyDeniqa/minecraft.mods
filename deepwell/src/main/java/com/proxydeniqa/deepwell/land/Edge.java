package com.proxydeniqa.deepwell.land;

/** Земля слоя 1: высоты, расщелины, Опора, свисающие скалы. Чистая математика без Minecraft: одна точка - один ответ. */
public final class Edge {
    public static final int HEIGHT = 512, SEA = 96, VAULT = 456;
    /** Расщелина в своде: поворот, половина длины и ширины. Те же числа и формулы в air.glsl. */
    public static final double COS = Math.cos(0.42), SIN = Math.sin(0.42), LONG = 260, WIDE = 42;
    /** Опора стоит у края расщелины. */
    public static final double POST_U = 118, PITCH = 38;
    public static final double POST_X, POST_Z;
    /** Водопад с края свода и озеро под ним. */
    public static final int FALL_X, FALL_Z;
    /** Смотровая точка: отсюда видно расщелину и Опору, деревья здесь не растут. */
    public static final int VIEW_X = 20, VIEW_Z = 195;
    /** Расщелина в земле, спуск на слой 2. */
    public static final double DOWN_X = -540, DOWN_Z = 390, DOWN_COS = Math.cos(-0.9), DOWN_SIN = Math.sin(-0.9), DOWN_LONG = 105, DOWN_WIDE = 15;

    static {
        double v = middle(POST_U) + half(POST_U, LONG, WIDE) + 4;
        POST_X = POST_U * COS - v * SIN;
        POST_Z = POST_U * SIN + v * COS;
        double u = -128, w = middle(u) - half(u, LONG, WIDE) + 3;
        FALL_X = (int) Math.round(u * COS - w * SIN);
        FALL_Z = (int) Math.round(u * SIN + w * COS);
    }

    private static double middle(double u) {
        return 14 * Math.sin(u * 0.021) + 6 * Math.sin(u * 0.053 + 1);
    }

    private static double half(double u, double length, double width) {
        double q = 1 - u * u / (length * length);
        return q <= 0 ? 0 : width * Math.pow(q, 0.6) * (1 + 0.24 * Math.sin(u * 0.06) + 0.14 * Math.sin(u * 0.17 + 2) + 0.07 * Math.sin(u * 0.43));
    }

    /** Точка внутри расщелины свода: a - вдоль, b - поперёк, обе -1..1. Опору обходит. */
    public static double[] rift(double a, double b) {
        double u = Math.max(-0.95, Math.min(0.95, a)) * 190;
        if (Math.abs(u - POST_U) < 48) {
            u = POST_U - 48;
        }
        double v = middle(u) + Math.max(-1, Math.min(1, b)) * Math.max(0, half(u, LONG, WIDE) - 12);
        return new double[] {u * COS - v * SIN, u * SIN + v * COS};
    }

    /** Сухой край спуска на слой 2: сюда выходят, поднявшись снизу. {x, z, поворот от обрыва}. */
    public static double[] brink() {
        double v = 0;
        while (gapDown(DOWN_X - v * DOWN_SIN, DOWN_Z + v * DOWN_COS) < 10) {
            v += 0.5;
        }
        return new double[] {DOWN_X - v * DOWN_SIN, DOWN_Z + v * DOWN_COS, Math.toDegrees(Math.atan2(DOWN_SIN, DOWN_COS))};
    }

    /** Сколько блоков до края расщелины в своде: внутри меньше нуля. */
    public static double gap(double x, double z) {
        double u = x * COS + z * SIN, v = z * COS - x * SIN;
        return Math.abs(v - middle(u)) - half(u, LONG, WIDE) + Math.max(0, Math.abs(u) - LONG);
    }

    public static double gapDown(double x, double z) {
        double dx = x - DOWN_X, dz = z - DOWN_Z, u = dx * DOWN_COS + dz * DOWN_SIN, v = dz * DOWN_COS - dx * DOWN_SIN;
        return Math.abs(v - 0.6 * middle(u)) - half(u, DOWN_LONG, DOWN_WIDE) + Math.max(0, Math.abs(u) - DOWN_LONG);
    }

    // ---------- шум ----------

    public static int hash(int x, int z, int seed) {
        int h = seed * 374761393 + x * 668265263 + z * 1274126177;
        h = (h ^ (h >>> 13)) * 1103515245;
        h = (h ^ (h >>> 15)) * 498729871;
        return h ^ (h >>> 16);
    }

    /** Ровное случайное 0..1 для клетки. */
    public static double roll(int x, int z, int seed) {
        return (hash(x, z, seed) >>> 1) / 2147483648.0;
    }

    private static double slope(int ix, int iz, int seed, double fx, double fz) {
        double a = (hash(ix, iz, seed) & 1023) * (Math.PI / 512);
        return Math.cos(a) * fx + Math.sin(a) * fz;
    }

    /** Плавный шум примерно -1..1. */
    public static double noise(double x, double z, int seed) {
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        double fx = x - ix, fz = z - iz, u = fx * fx * fx * (fx * (fx * 6 - 15) + 10), v = fz * fz * fz * (fz * (fz * 6 - 15) + 10);
        double a = slope(ix, iz, seed, fx, fz), b = slope(ix + 1, iz, seed, fx - 1, fz), c = slope(ix, iz + 1, seed, fx, fz - 1), d = slope(ix + 1, iz + 1, seed, fx - 1, fz - 1);
        return 1.5 * (a + (b - a) * u + (c - a) * v + (a - b - c + d) * u * v);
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

    static double step(double from, double to, double v) {
        double t = Math.max(0, Math.min(1, (v - from) / (to - from)));
        return t * t * (3 - 2 * t);
    }

    // ---------- земля ----------

    public static double ground(double x, double z) {
        double wx = x + 42 * noise(x / 170, z / 170, 11), wz = z + 42 * noise(x / 170, z / 170, 12);
        double wide = folds(wx / 480, wz / 480, 2, 21), hills = folds(wx / 135, wz / 135, 4, 31);
        double h = SEA + 15 + wide * 48 + hills * (13 + 26 * step(-0.15, 0.5, wide));
        // столовые холмы с обрывами: ветер срезал их уступами
        double table = noise(wx / 215 + 5, wz / 215, 41) + 0.12 * noise(x / 23, z / 23, 42), high = step(-0.35, 0.05, wide);
        h += high * (29 * step(0.13, 0.19, table) + 24 * step(0.42, 0.47, table));
        // реки прорезают всё, у обрывов выходят ущелья
        double river = Math.abs(noise(wx / 330, wz / 330 + 3, 51) + 0.1 * noise(x / 60, z / 60, 52));
        double wet = step(0.085, 0.03, river);
        h += (SEA - 6 + 2 * hills - h) * wet;
        // под расщелиной просторная долина
        double u = x * COS + z * SIN, v = z * COS - x * SIN, away = Math.hypot(Math.max(0, Math.abs(u) - LONG * 0.8), v);
        h += (SEA + 9 + hills * 11 - h) * step(230, 70, away) * 0.9 * (1 - wet);
        double lake = Math.hypot(x - FALL_X, z - FALL_Z) + 7 * noise(x / 19, z / 19, 61);
        h += (SEA - 11 - h) * step(46, 20, lake);
        double post = Math.hypot(x - POST_X, z - POST_Z);
        h += (SEA + 13 + hills * 5 - h) * step(95, 48, post);
        // спуск на слой 2: сухой край, потом обрыв до самого дна
        double down = gapDown(x, z);
        if (down < 90) {
            h += (SEA + 27 + hills * 9 - h) * step(90, 34, down);
            h += (9 - h) * step(3.5 + 2.5 * noise(x / 7, z / 7, 71), -1.5, down);
        }
        // край земли уходит в море и дымку
        double coast = Math.hypot(x, z) + 60 * noise(x / 150, z / 150, 81);
        h += (SEA - 30 - h) * step(860, 985, coast);
        return Math.max(6, h);
    }

    public static int top(int x, int z) {
        return (int) Math.floor(ground(x + 0.5, z + 0.5));
    }

    /** Густота леса: выше нуля - лес, выше 0.35 - чаща. */
    public static double woods(double x, double z) {
        return noise(x / 125, z / 125, 91) + 0.35 * noise(x / 40, z / 40, 92);
    }

    /** Насколько близко полоса света от расщелины: 1 в середине, 0 вдали. */
    public static double lit(double x, double z) {
        return step(34, -14, gap(x, z));
    }

    // ---------- Опора ----------

    /** Толщина корня на высоте y. */
    static double girth(double y) {
        double low = y - SEA - 12;
        return 17 + 27 * Math.exp(-Math.max(0, low) / 20) + 12 * step(425, 462, y) + 2.5 * Math.sin(y * 0.047) + 1.5 * Math.sin(y * 0.13 + 1);
    }

    /** 0 пусто, 1 камень, 2 тропа, 3 край тропы с карнизом. Угол и расстояние посчитаны заранее, noise - неровность столбца. */
    static int post(double y, double angle, double far, double noise) {
        double r = girth(y);
        if (far > r + 19) {
            return 0;
        }
        double turn = (y - SEA - 14) / PITCH - angle / (2 * Math.PI);
        double above = (turn - Math.floor(turn)) * PITCH; // высота над витком тропы, который прямо под нами
        int lap = (int) Math.floor(turn);
        double rib = r * (1 + 0.15 * Math.cos(3 * (angle + y * 0.021))) + noise * 2;
        double rest = Math.floorMod(lap, 2) == 1 ? 7 * step(0.55, 0.95, Math.cos(angle - 1 - lap)) : 0; // площадка для привала
        double edge = r + 8 + rest + noise * 1.6;
        if (y > SEA + 13 && y < HEIGHT) {
            if (above < 10 && far > r * 0.86 - 1) {
                return 0;
            }
            if (above > PITCH - 1.001 && far < edge) {
                return far > edge - 1.5 ? 3 : 2;
            }
            if (above > PITCH - 5 - 3 * noise && far < edge - (PITCH - above) * 1.5) {
                return 1;
            }
        }
        return far < rib ? 1 : 0;
    }

    // ---------- свод ----------

    /** Низ и верх настоящих камней свода вокруг расщелины или null. */
    static int[] shell(double x, double z) {
        double g = gap(x, z) + 3 * noise(x / 6, z / 6, 101);
        if (g < 0 || g > 46) {
            return null;
        }
        double lip = Math.exp(-g / 9), out = 1 - g / 46;
        int low = (int) (VAULT - (4 + 9 * noise(x / 13, z / 13, 102) + 15 * Math.max(0, noise(x / 5, z / 5, 103))) * out - 7 * lip);
        return new int[] {low, (int) (VAULT + 2 + 13 * out * (1 - lip * 0.7))};
    }

    // ---------- горло: стены от свода до потолка мира, дальше их продолжает шейдер ----------

    /** За столько блоков щель свода превращается в берег дыры на острове. То же число в throat() из air_mix.fsh. */
    public static final double MORPH = 144;

    /** Блоков до стены горла: внутри меньше нуля. У свода это расщелина, выше всё больше похоже на дыру острова, один к одному. */
    public static double throat(double x, double y, double z) {
        return neck(gap(x, z), Pit.shore((int) Math.floor(x) + Pit.MID_X, (int) Math.floor(z) + Pit.MID_Z), y);
    }

    static double neck(double gap, double shore, double y) {
        double t = Math.max(0, Math.min(1, (y - VAULT) / MORPH));
        return gap + (-shore - gap) * t;
    }

    /** Место в горле под точкой дыры острова. dx, dz - от её середины. Стены и Опору обходит. */
    public static double[] mouth(double dx, double dz, double y) {
        for (double k = 1; k > 0; k -= 0.02) {
            double x = dx * k, z = dz * k;
            if (throat(x, y, z) < -9 && throat(x, VAULT, z) < -7 && Math.hypot(x - POST_X, z - POST_Z) > girth(y) + 16) {
                return new double[] {x, z};
            }
        }
        return new double[] {0, 0};
    }

    static final int SPIKE = 230;

    /** Скала, свисающая со свода: {x, z, длина, толщина} для клетки или null. */
    static double[] spike(int cx, int cz) {
        if (roll(cx, cz, 111) > 0.6) {
            return null;
        }
        double x = (cx + 0.2 + 0.6 * roll(cx, cz, 112)) * SPIKE, z = (cz + 0.2 + 0.6 * roll(cx, cz, 113)) * SPIKE;
        if (gap(x, z) < 45 || Math.hypot(x, z) > 900) {
            return null;
        }
        double size = roll(cx, cz, 114);
        return new double[] {x, z, 60 + 120 * size, 11 + 13 * size};
    }

    private Edge() {}
}
