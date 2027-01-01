package com.proxydeniqa.mechforge;

/** Цены деталей и уровней. Не зависит от Minecraft. Менять здесь. */
public final class Price {
    public static final int IRON = 0;
    public static final int COPPER = 1;
    public static final int GOLD = 2;
    public static final int DIAMOND = 3;
    public static final int NETHERITE = 4;
    public static final int REDSTONE = 5;
    public static final int BLAZE = 6;
    public static final int ICE = 7;
    public static final int ROD = 8;
    public static final int ECHO = 9;
    /** Чешуя дракона Края: сама в цены не входит, но заменяет незерит, см. SCALES. */
    public static final int SCALE = 10;
    /** Сколько чешуек идёт за один незерит. */
    public static final int SCALES = 2;
    /** Дальше три сорта старых чипов: ими закрывают нехватку. */
    public static final int CHIP = 11;
    public static final int KINDS = CHIP + Upgrade.GRADES;

    /** Слот, вариант: пары «материал, сколько». Простые - железо и медь, средние - алмазы, сильные - незерит. */
    private static final int[][][] PARTS = {
            {{IRON, 8, NETHERITE, 1}, {IRON, 10, COPPER, 6}, {IRON, 8, DIAMOND, 3}, {IRON, 8, DIAMOND, 4}}, // дракон, рыцарь, циклоп, ворон
            {{IRON, 14, COPPER, 8}, {IRON, 14, COPPER, 6}, {IRON, 16, NETHERITE, 2}}, // Разведчик, Рабочий, Гигант
            {{IRON, 10, COPPER, 8}, {IRON, 8, DIAMOND, 4}, {IRON, 10, NETHERITE, 1}, {IRON, 10, COPPER, 8, DIAMOND, 4}, {IRON, 10, DIAMOND, 4}, {IRON, 12, REDSTONE, 3}, {IRON, 14, COPPER, 8, DIAMOND, 2}}, // кулаки, клинки, буры, пушки, клешни, магниты, крюк
            {{IRON, 12, COPPER, 6}, {IRON, 10, DIAMOND, 4}, {IRON, 16, NETHERITE, 1}}, // обычные, пружинные, тяжёлые
            {{}, {IRON, 8, COPPER, 14}, {IRON, 10, DIAMOND, 5}, {IRON, 10, COPPER, 8}, {IRON, 12, DIAMOND, 3, BLAZE, 4}, {IRON, 4, COPPER, 4}}, // пусто, крылья, винт, хвост, ранец, сундук
            {{}}, // пустое место, см. Build.EMPTY
            {{IRON, 6, COPPER, 6}, {IRON, 8, DIAMOND, 3}, {IRON, 12, NETHERITE, 1}}, // базовый, турбина, реактор
            {{REDSTONE, 2}, {BLAZE, 6}, {ICE, 4}, {COPPER, 12, ROD, 3}, {ECHO, 4}}, // импульс, пламя, лёд, гроза, бездна
    };
    /** Переход на уровень 2, 3, 4 и 5. */
    private static final int[][] LEVELS = {{COPPER, 12}, {GOLD, 8}, {DIAMOND, 4}, {NETHERITE, 1}};
    /** Каким сортом чипа заменяется материал и сколько штук закрывает один чип. -1 = никаким. */
    private static final int[] CHIP_FOR = {0, 0, 1, 1, 2, -1, -1, -1, -1, -1, -1};
    private static final int[] CHIP_WORTH = {4, 4, 3, 1, 1, 0, 0, 0, 0, 0, 0};

    public static long bit(int slot, int option) {
        return 1L << slot * 8 + option;
    }

    /** Все детали сборки битами. */
    public static long own(Build build) {
        long all = 0;
        for (int slot = 0; slot < Build.SLOTS; slot++) {
            all |= bit(slot, build.slot(slot));
        }
        return all | bit(2, build.leftArm());
    }

    /** Имена материалов в файлах деталей, по порядку номеров. */
    static final String[] NAMES = {"iron", "copper", "gold", "diamond", "netherite", "redstone_block", "blaze_rod", "blue_ice", "lightning_rod", "echo_shard", "dragon_scale"};

    private static void add(int[] to, int[] pairs) {
        for (int i = 0; i < pairs.length; i += 2) {
            to[pairs[i]] += pairs[i + 1];
        }
    }

    /** Цена из файла детали: пары «материал, сколько». */
    static void set(int slot, int option, int[] pairs) {
        PARTS[slot][option] = pairs;
    }

    static int[] pairs(int slot, int option) {
        return PARTS[slot][option].clone();
    }

    public static int[] part(int slot, int option) {
        int[] cost = new int[KINDS];
        add(cost, PARTS[slot][option]);
        return cost;
    }

    /** Сколько стоят детали, которых у игрока ещё нет. */
    public static int[] cost(Build build, long owned) {
        int[] cost = new int[KINDS];
        for (int slot = 0; slot < Build.SLOTS; slot++) {
            if ((owned & bit(slot, build.slot(slot))) == 0) {
                add(cost, PARTS[slot][build.slot(slot)]);
            }
        }
        if (build.leftArm() != build.arms() && (owned & bit(2, build.leftArm())) == 0) {
            add(cost, PARTS[2][build.leftArm()]);
        }
        return cost;
    }

    /** Цена перехода на этот уровень. */
    public static int[] level(int next) {
        int[] cost = new int[KINDS];
        add(cost, LEVELS[next - 2]);
        return cost;
    }

    /** Что именно забрать из сумки: сначала материалы, нехватку закрывают чипы. null = не хватает. */
    public static int[] bill(int[] cost, int[] have) {
        int[] take = new int[KINDS];
        for (int kind = 0; kind < CHIP; kind++) {
            int paid = Math.min(cost[kind], have[kind]);
            take[kind] += paid;
            int lack = cost[kind] - paid;
            if (kind == NETHERITE) {
                int scales = Math.min(lack, have[SCALE] / SCALES);
                take[SCALE] += scales * SCALES;
                lack -= scales;
            }
            if (lack == 0) {
                continue;
            }
            if (CHIP_FOR[kind] < 0) {
                return null;
            }
            int chip = CHIP + CHIP_FOR[kind];
            take[chip] += (lack + CHIP_WORTH[kind] - 1) / CHIP_WORTH[kind];
            if (take[chip] > have[chip]) {
                return null;
            }
        }
        return take;
    }

    private Price() {}
}
