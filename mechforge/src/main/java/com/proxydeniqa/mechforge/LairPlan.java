package com.proxydeniqa.mechforge;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Логово титана по блокам: воронка со свалкой, рука погибшего великана, рёбра и дым над кучей. Не зависит от Minecraft.
 * Ноль - середина, y = 0 - верхний блок земли вокруг. Одно зерно всегда даёт одно и то же логово.
 */
public final class LairPlan {
    public static final int RADIUS = 16;
    /** Дальше этого от середины логово ничего не меняет. */
    public static final int EDGE = RADIUS + 4;
    public static final int DEPTH = 5;
    /** На сколько блоков вверх расчищает. */
    public static final int SKY = 14;
    /** Насколько глубоко подсыпает. */
    public static final int BELOW = DEPTH + 4;

    public static final byte AIR = 0;
    /** Земля только туда, где пусто: под логовом бывают ямы и пещеры. */
    public static final byte FILL = 1;
    public static final byte SOIL = 2;
    public static final byte GRAVEL = 3;
    public static final byte SLAG = 4;
    /** Ржавая медь трёх возрастов и резная. */
    public static final byte RUST = 5;
    public static final byte OLD = 6;
    public static final byte GREEN = 7;
    public static final byte PLATES = 8;
    public static final byte GRATE = 9;
    public static final byte BARS = 10;
    public static final byte BONE = 11;
    public static final byte HAY = 12;
    /** Костёр с высоким дымом: по нему логово видно издалека. */
    public static final byte SMOKE = 13;
    /** Бочка с находками: только в WreckPlan. */
    public static final byte CHEST = 14;

    public record Cell(int x, int y, int z, byte kind) {}

    private final Map<Long, Cell> cells = new HashMap<>();
    private final Random random;
    private final double[] wave = new double[6];

    private LairPlan(long seed) {
        random = new Random(seed);
        for (int i = 0; i < wave.length; i++) {
            wave[i] = random.nextDouble() * Math.PI * 2;
        }
    }

    /** Сначала сверху вниз воздух, потом снизу вверх всё остальное: так ничего не повисает и не падает. */
    public static List<Cell> of(long seed) {
        LairPlan plan = new LairPlan(seed);
        double turn = plan.random.nextDouble() * Math.PI * 2;
        plan.crater();
        plan.heaps(turn);
        plan.arm(turn);
        plan.ribs(turn + 2.5);
        plan.smoke(turn + 1.15);
        plan.smoke(turn + 4.1);
        List<Cell> all = new ArrayList<>(plan.cells.values());
        all.sort((a, b) -> {
            boolean air = a.kind == AIR;
            if (air != (b.kind == AIR)) {
                return air ? -1 : 1;
            }
            int high = air ? b.y - a.y : a.y - b.y;
            return high != 0 ? high : a.x != b.x ? a.x - b.x : a.z - b.z;
        });
        return all;
    }

    private void put(int x, int y, int z, byte kind) {
        if (x * x + z * z <= EDGE * EDGE) {
            cells.put((x + 64L) << 32 | (y + 64L) << 16 | z + 64L, new Cell(x, y, z, kind));
        }
    }

    private boolean solid(int x, int y, int z) {
        Cell cell = cells.get((x + 64L) << 32 | (y + 64L) << 16 | z + 64L);
        return cell != null && cell.kind != AIR;
    }

    /** Высота дна в этой точке. Середина ровная: там дерутся. */
    public static int floor(double r) {
        double k = Math.max(0, Math.min(1, (r - 7) / (RADIUS - 7.0)));
        return (int) Math.round(-DEPTH * (1 - k * k));
    }

    private double bumps(int x, int z) {
        return Math.sin(x * 0.41 + wave[0]) + Math.sin(z * 0.37 + wave[1]) + 0.7 * Math.sin((x + z) * 0.23 + wave[2]) + 0.6 * Math.sin((x - z) * 0.61 + wave[3]);
    }

    private byte metal() {
        int n = random.nextInt(20);
        return n < 8 ? RUST : n < 12 ? OLD : n < 15 ? PLATES : n < 17 ? GRATE : n < 18 ? GREEN : SLAG;
    }

    private void crater() {
        for (int x = -EDGE; x <= EDGE; x++) {
            for (int z = -EDGE; z <= EDGE; z++) {
                double r = Math.sqrt(x * x + z * z);
                double bump = bumps(x, z);
                double end = RADIUS + 2.6 + 0.5 * bump;
                if (r > Math.min(EDGE, end)) {
                    continue;
                }
                int low = floor(r);
                if (r > RADIUS - 1) { // вал из выброшенной земли, местами низкий: там вход
                    low = (int) Math.round(Math.max(0, 1.1 + 0.55 * bump) * (1 - Math.max(0, r - RADIUS) / 4));
                }
                for (int y = low + 1; y <= SKY; y++) {
                    put(x, y, z, AIR);
                }
                int n = random.nextInt(12);
                put(x, low, z, n < 7 ? SOIL : n < 10 ? GRAVEL : SLAG);
                for (int y = low - 1; y >= low - 4; y--) {
                    put(x, y, z, FILL);
                }
            }
        }
    }

    private int ground(int x, int z) {
        for (int y = SKY; y > -BELOW; y--) {
            if (solid(x, y, z)) {
                return y;
            }
        }
        return 0;
    }

    /** Горы лома вдоль стен. Середина и проход к ней свободны. */
    private void heaps(double turn) {
        for (int i = 0; i < 9; i++) {
            double a = turn + 0.35 + i * Math.PI * 2 / 9 + random.nextDouble() * 0.25;
            double far = 11.5 + random.nextDouble() * 3.5;
            double wide = 2.2 + random.nextDouble() * 1.7;
            heap((int) Math.round(Math.cos(a) * far), (int) Math.round(Math.sin(a) * far), wide, wide * (0.8 + random.nextDouble() * 0.5));
        }
    }

    private void heap(int cx, int cz, double wide, double tall) {
        int r = (int) Math.ceil(wide);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double d = Math.sqrt(x * x + z * z) / wide;
                if (d > 1) {
                    continue;
                }
                int from = ground(cx + x, cz + z);
                int high = (int) Math.round(tall * (1 - d * d) + random.nextDouble() * 1.1 - 0.4);
                for (int y = 1; y <= high; y++) {
                    put(cx + x, from + y, cz + z, metal());
                }
                if (high > 1 && random.nextInt(5) == 0) { // торчит арматура
                    for (int y = 1; y <= 1 + random.nextInt(2); y++) {
                        put(cx + x, from + high + y, cz + z, BARS);
                    }
                }
            }
        }
    }

    /** Рука погибшего великана: торчит из склона и тянется к небу. */
    private void arm(double a) {
        double ox = Math.cos(a) * 12.5;
        double oz = Math.sin(a) * 12.5;
        double sx = -Math.sin(a);
        double sz = Math.cos(a);
        int low = ground((int) Math.round(ox), (int) Math.round(oz)) - 2;
        for (int y = 0; y < 9; y++) { // предплечье, чуть наклонено к середине
            double lean = y * 0.22;
            for (double u = -1; u <= 1; u++) {
                for (double v = -1; v <= 1; v++) {
                    boolean edge = Math.abs(u) + Math.abs(v) > 1.5;
                    if (!(edge && y % 4 == 3)) {
                        at(ox, oz, a, sx, sz, v - lean, u, low + y, y % 4 == 3 ? BONE : edge ? PLATES : RUST);
                    }
                }
            }
        }
        double lean = 9 * 0.22;
        for (int y = 9; y < 13; y++) { // ладонь
            for (double u = -2; u <= 2; u++) {
                at(ox, oz, a, sx, sz, -lean, u, low + y, y == 9 ? BONE : y == 11 && u == 0 ? GRATE : PLATES);
                at(ox, oz, a, sx, sz, -lean + 1, u, low + y, RUST);
            }
        }
        for (int finger = 0; finger < 4; finger++) {
            double u = finger - 1.5;
            u = u < 0 ? Math.floor(u) : Math.ceil(u);
            int tall = finger == 0 || finger == 3 ? 2 : 3;
            for (int i = 0; i < tall; i++) { // пальцы согнуты к середине
                at(ox, oz, a, sx, sz, -lean - (i == 0 ? 0 : i * 0.9), u, low + 13 + Math.min(i, 1), i == tall - 1 ? OLD : RUST);
            }
        }
        for (int i = 0; i < 3; i++) { // большой палец в сторону
            at(ox, oz, a, sx, sz, -lean, 3 + Math.min(i, 1), low + 10 + i, OLD);
        }
    }

    /** Точка у места (ox, oz): out - наружу по углу a, side - вбок. */
    private void at(double ox, double oz, double a, double sx, double sz, double out, double side, int y, byte kind) {
        put((int) Math.round(ox + Math.cos(a) * out + sx * side), y, (int) Math.round(oz + Math.sin(a) * out + sz * side), kind);
    }

    /** Рёбра: лежащий на боку остов, под дугами можно пройти. */
    private void ribs(double a) {
        double ox = Math.cos(a) * 11;
        double oz = Math.sin(a) * 11;
        double sx = -Math.sin(a);
        double sz = Math.cos(a);
        int low = floor(9);
        for (int side = -6; side <= 6; side++) { // хребет на склоне
            at(ox, oz, a, sx, sz, 3, side, low + 2, side % 3 == 0 ? BONE : OLD);
        }
        for (int rib = -2; rib <= 2; rib++) {
            for (int i = 0; i <= 22; i++) {
                double t = Math.PI * i / 22;
                if (rib == 1 && i > 12) {
                    break; // это сломано
                }
                at(ox, oz, a, sx, sz, 3 - 3.2 * (1 - Math.cos(t)), rib * 3, low + 2 + (int) Math.round(5.2 * Math.sin(t)), i % 7 == 3 ? GRATE : BONE);
            }
        }
    }

    /** Тлеющая куча: дым поднимается высоко над лесом. */
    private void smoke(double a) {
        int x = (int) Math.round(Math.cos(a) * 14);
        int z = (int) Math.round(Math.sin(a) * 14);
        int y = ground(x, z);
        put(x, y + 1, z, HAY);
        put(x, y + 2, z, SMOKE);
        int[][] round = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] side : round) {
            for (int up = ground(x + side[0], z + side[1]) + 1; up <= y + 1; up++) {
                put(x + side[0], up, z + side[1], metal());
            }
        }
    }
}
