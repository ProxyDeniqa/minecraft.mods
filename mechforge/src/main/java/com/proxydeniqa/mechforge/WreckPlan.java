package com.proxydeniqa.mechforge;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Останки старого робота: лежит на спине, ушёл в землю по грудь или остались одни ноги. Внутри бочка с находками.
 * Не зависит от Minecraft. Ноль - середина, y = 0 - верхний блок земли. Виды блоков те же, что в LairPlan.
 */
public final class WreckPlan {
    /** Дальше этого от середины ничего не меняет. */
    public static final int EDGE = 9;
    /** Насколько глубоко уходит в землю. */
    public static final int BELOW = 3;
    public static final int KINDS = 3;

    private final Map<Long, LairPlan.Cell> cells = new HashMap<>();
    private final Random random;
    private final int turn;

    private WreckPlan(long seed) {
        random = new Random(seed);
        turn = random.nextInt(4);
    }

    /** Снизу вверх: ничего не повисает. */
    public static List<LairPlan.Cell> of(long seed) {
        WreckPlan plan = new WreckPlan(seed);
        switch (plan.random.nextInt(KINDS)) {
            case 0 -> plan.fallen();
            case 1 -> plan.buried();
            default -> plan.legs();
        }
        plan.shake();
        plan.fill();
        List<LairPlan.Cell> all = new ArrayList<>(plan.cells.values());
        all.sort((a, b) -> a.y() != b.y() ? a.y() - b.y() : a.x() != b.x() ? a.x() - b.x() : a.z() - b.z());
        return all;
    }

    private static long key(int x, int y, int z) {
        return (x + 64L) << 32 | (y + 64L) << 16 | z + 64L;
    }

    /** ahead - туда, где голова, side - вбок. */
    private void put(int ahead, int y, int side, byte kind) {
        int x = switch (turn) {
            case 0 -> ahead;
            case 1 -> -side;
            case 2 -> -ahead;
            default -> side;
        };
        int z = switch (turn) {
            case 0 -> side;
            case 1 -> ahead;
            case 2 -> -side;
            default -> -ahead;
        };
        cells.put(key(x, y, z), new LairPlan.Cell(x, y, z, kind));
    }

    private byte metal() {
        int n = random.nextInt(12);
        return n < 4 ? LairPlan.RUST : n < 7 ? LairPlan.OLD : n < 9 ? LairPlan.GREEN : LairPlan.PLATES;
    }

    /** Полый короб: рёбра из тёмного камня, стенки медные, кое-где дыры. */
    private void shell(int a0, int y0, int s0, int a1, int y1, int s1, int holes) {
        for (int a = a0; a <= a1; a++) {
            for (int y = y0; y <= y1; y++) {
                for (int s = s0; s <= s1; s++) {
                    int sides = (a == a0 || a == a1 ? 1 : 0) + (y == y0 || y == y1 ? 1 : 0) + (s == s0 || s == s1 ? 1 : 0);
                    if (sides == 0) {
                        put(a, y, s, LairPlan.AIR);
                    } else if (sides >= 2) {
                        put(a, y, s, LairPlan.BONE);
                    } else if (y <= 0 || random.nextInt(10) >= holes) {
                        put(a, y, s, metal());
                    }
                }
            }
        }
    }

    /** Брус толщиной 2 на 2, с суставом посередине. */
    private void beam(int a0, int y0, int s0, int a1, int y1, int s1, int joint) {
        for (int a = a0; a <= a1; a++) {
            for (int y = y0; y <= y1; y++) {
                for (int s = s0; s <= s1; s++) {
                    int along = a1 - a0 > 1 ? a - a0 : y1 - y0 > 1 ? y - y0 : s - s0;
                    put(a, y, s, along == joint ? LairPlan.BONE : metal());
                }
            }
        }
    }

    /** Голова 3 на 3 с пустыми глазницами. face: куда смотрит по оси ahead. */
    private void head(int a, int y, int s, int face) {
        for (int i = -1; i <= 1; i++) {
            for (int j = 0; j <= 2; j++) {
                for (int k = -1; k <= 1; k++) {
                    boolean eye = i == face && j == 1 && k != 0;
                    put(a + i, y + j, s + k, eye ? LairPlan.GRATE : i == 0 && j == 1 && k == 0 ? LairPlan.BONE : metal());
                }
            }
        }
        put(a, y + 3, s - 1, LairPlan.BARS);
    }

    /** Борозда: здесь он проехал по земле. */
    private void furrow(int from, int to, int wide) {
        for (int a = from; a <= to; a++) {
            for (int s = -wide; s <= wide; s++) {
                if (random.nextInt(5) > 0 && !cells.containsKey(key(a, 0, s))) {
                    put(a, 0, s, random.nextInt(4) == 0 ? LairPlan.GRAVEL : LairPlan.SOIL);
                }
            }
        }
    }

    private void fallen() {
        furrow(-8, 7, 2);
        shell(-2, 0, -2, 3, 3, 2, 2);
        for (int a = 0; a <= 1; a++) { // кабина открыта сверху
            for (int s = -1; s <= 1; s++) {
                put(a, 3, s, LairPlan.AIR);
            }
        }
        put(1, 1, 0, LairPlan.CHEST);
        head(6, 0, 0, 1);
        beam(-8, 1, -2, -3, 2, -1, 3);
        beam(-6, 0, 1, -3, 1, 2, 2); // эта нога короче: оторвана
        beam(1, 1, 3, 2, 2, 7, 2);
        put(1, 3, 7, LairPlan.BARS);
        put(2, 3, 7, LairPlan.BARS);
    }

    private void buried() {
        furrow(-5, 5, 5);
        shell(-2, -1, -3, 2, 4, 3, 2);
        for (int s = -1; s <= 1; s++) { // пролом в спине
            for (int y = 1; y <= 2; y++) {
                put(-2, y, s, LairPlan.AIR);
            }
        }
        put(1, 0, 0, LairPlan.CHEST);
        head(0, 5, 0, 1);
        beam(0, 4, 4, 1, 9, 5, 2); // рука поднята к небу
        put(0, 10, 4, LairPlan.BARS);
        put(1, 10, 5, LairPlan.BARS);
        put(0, 10, 5, LairPlan.GRATE);
        beam(0, 0, -7, 1, 1, -4, 2);
    }

    private void legs() {
        furrow(-4, 8, 3);
        for (int s = -3; s <= 2; s += 4) {
            beam(-3, 0, s, -2, 6, s + 1, 3);
            for (int a = -4; a <= -1; a++) {
                put(a, 0, s, LairPlan.BONE);
                put(a, 0, s + 1, LairPlan.BONE);
            }
        }
        for (int s = -3; s <= 2; s++) { // таз с обрывками арматуры
            put(-3, 7, s, LairPlan.BONE);
            put(-2, 7, s, metal());
        }
        put(-2, 8, 0, LairPlan.BARS);
        put(-3, 8, -2, LairPlan.BARS);
        shell(2, 0, -2, 7, 3, 2, 3); // торс упал вперёд
        for (int s = -1; s <= 1; s++) {
            for (int y = 1; y <= 2; y++) {
                put(2, y, s, LairPlan.AIR);
            }
        }
        put(5, 1, 0, LairPlan.CHEST);
    }

    /** Среди дыр в стенке мог остаться блок сам по себе: он отвалился. */
    private void shake() {
        int[][] ways = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        cells.values().removeIf(cell -> {
            if (cell.y() <= 1 || cell.kind() == LairPlan.AIR) {
                return false;
            }
            for (int[] way : ways) {
                LairPlan.Cell near = cells.get(key(cell.x() + way[0], cell.y() + way[1], cell.z() + way[2]));
                if (near != null && near.kind() != LairPlan.AIR) {
                    return false;
                }
            }
            return true;
        });
    }

    /** Под низом не должно быть пусто: земля бывает неровной. */
    private void fill() {
        Map<Long, LairPlan.Cell> low = new HashMap<>();
        for (LairPlan.Cell cell : cells.values()) {
            if (cell.kind() != LairPlan.AIR) {
                low.merge(key(cell.x(), 0, cell.z()), cell, (a, b) -> a.y() < b.y() ? a : b);
            }
        }
        for (LairPlan.Cell cell : low.values()) {
            for (int y = cell.y() - 1; cell.y() <= 1 && y >= -BELOW; y--) {
                cells.put(key(cell.x(), y, cell.z()), new LairPlan.Cell(cell.x(), y, cell.z(), LairPlan.FILL));
            }
        }
    }
}
