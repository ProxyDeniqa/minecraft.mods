package com.proxydeniqa.mechforge;

/**
 * Перевод старых роботов: номера деталей меняются вместе с самими деталями. Не зависит от Minecraft.
 * Данные до 2.0 узнаются по отсутствию поля версии, их коды - по началу MECH. Версия 2 - это 2.0 и 2.1, её коды с началом EXO. Таблицы не менять: они описывают прошлое.
 */
public final class Legacy {
    /** Версия номеров, которую пишут сохранения. Сменились номера в Build - прибавь единицу и допиши перевод. */
    public static final int VERSION = 3;

    /** Лёгкий, средний, танк, чешуя, Рабочий. */
    private static final int[] TORSO = {0, 1, 2, 1, 1};
    /** Сколько вариантов было в слотах. */
    private static final int[] OPTIONS = {4, 5, 6, 4, 6, 4, 3, 5};
    /** Цены того, у чего нет прямой замены: средний торс, чешуя, лапы, гусеницы, паук. */
    private static final int[] MEDIUM = {Price.IRON, 12, Price.DIAMOND, 5};
    private static final int[] SCALE = {Price.SCALE, 4, Price.NETHERITE, 1};
    private static final int[][] LEGS = {{}, {Price.IRON, 10, Price.DIAMOND, 4}, {Price.IRON, 16, Price.NETHERITE, 1}, {Price.IRON, 14, Price.DIAMOND, 5}};

    /** Есть ли такие детали в старых версиях. */
    static boolean known(int parts) {
        for (int slot = 0; slot < OPTIONS.length; slot++) {
            if ((parts >>> slot * 4 & 15) >= OPTIONS[slot]) {
                return false;
            }
        }
        return true;
    }

    /** Детали старой сборки новыми номерами: торс по таблице, все ноги - обычные. */
    public static int parts(int parts) {
        return parts & ~0xF0F0 | TORSO[(parts >> 4 & 15) % TORSO.length] << 4;
    }

    /** То же для оплаченных деталей и трофеев: биты Price.bit. */
    public static long bits(long bits) {
        long now = bits & ~(255L << 8 | 255L << 24);
        for (int option = 0; option < TORSO.length; option++) {
            now |= (bits & Price.bit(1, option)) != 0 ? Price.bit(1, TORSO[option]) : 0;
        }
        return now | ((bits >> 24 & 255) != 0 ? Price.bit(3, 0) : 0);
    }

    /** Что вернуть за оплаченное, чего больше нет. Лёгкий, танк и Рабочий остаются своими наследниками, поэтому за них не платим. */
    public static int[] refund(long owned) {
        int[] back = new int[Price.KINDS];
        if ((owned & Price.bit(1, 1)) != 0 && (owned & Price.bit(1, 4)) != 0) { // оба стали Рабочим
            add(back, MEDIUM);
        }
        if ((owned & Price.bit(1, 3)) != 0) {
            add(back, SCALE);
        }
        for (int option = 1; option < LEGS.length; option++) {
            if ((owned & Price.bit(3, option)) != 0) {
                add(back, LEGS[option]);
            }
        }
        return back;
    }

    // ---------- Версия 2 -> 3: старые крылья и хвосты стали одним местом на спине ----------

    /** Крылья 2.0: нет, планер, турбины, плазма, ранец, сундук. */
    private static final int[] BACK = {0, 1, 2, 1, 4, 5};
    private static final int TAIL = 3;
    private static final int[] OPTIONS_2 = {4, 3, 6, 3, 6, 4, 3, 5};
    private static final int[] PLASMA = {Price.IRON, 8, Price.NETHERITE, 2};
    /** Булава, секира, жало. */
    private static final int[][] TAILS = {{}, {Price.IRON, 10, Price.COPPER, 6}, {Price.IRON, 8, Price.DIAMOND, 3}, {Price.IRON, 8, Price.NETHERITE, 1}};

    static boolean known2(int parts) {
        for (int slot = 0; slot < OPTIONS_2.length; slot++) {
            if ((parts >>> slot * 4 & 15) >= OPTIONS_2[slot]) {
                return false;
            }
        }
        return true;
    }

    /** Детали версии 2 новыми номерами. Были и крылья (или сундук), и хвост - на спине остаются крылья. tail - нужен именно хвост: он оторван и лежит отдельно. */
    public static int parts2(int parts, boolean tail) {
        int wings = BACK[(parts >> 16 & 15) % BACK.length];
        boolean tailed = (parts >> 20 & 15) != 0;
        return parts & ~0xFF0000 | (tailed && (tail || wings == 0) ? TAIL : wings) << 16;
    }

    /** Уровни версии 2: у спины больший из двух, чтобы оплаченное не пропало. Трофей - от той детали, что осталась. parts - ещё старые. */
    public static int levels2(int parts, int levels, boolean tail) {
        boolean kept = (parts2(parts, tail) >> 16 & 15) == TAIL;
        int level = Math.max(levels >> 12 & 7, levels >> 15 & 7);
        int trophy = levels >> (kept ? 29 : 28) & 1;
        return levels & ~(63 << 12 | 3 << 28) | level << 12 | trophy << 28;
    }

    /** Оплаченные детали и трофеи версии 2. */
    public static long bits2(long bits) {
        long now = bits & ~(255L << 32 | 255L << 40);
        for (int option = 0; option < BACK.length; option++) {
            now |= (bits & Price.bit(4, option)) != 0 ? Price.bit(4, BACK[option]) : 0;
        }
        return now | ((bits >> 40 & 254) != 0 ? Price.bit(4, TAIL) : 0);
    }

    /** Что вернуть: плазму, если был и планер, и все хвосты, кроме первого. */
    public static int[] refund2(long owned) {
        int[] back = new int[Price.KINDS];
        if ((owned & Price.bit(4, 1)) != 0 && (owned & Price.bit(4, 3)) != 0) {
            add(back, PLASMA);
        }
        boolean first = true;
        for (int option = 1; option < TAILS.length; option++) {
            if ((owned & Price.bit(5, option)) != 0) {
                if (!first) {
                    add(back, TAILS[option]);
                }
                first = false;
            }
        }
        return back;
    }

    private static void add(int[] to, int[] pairs) {
        for (int i = 0; i < pairs.length; i += 2) {
            to[pairs[i]] += pairs[i + 1];
        }
    }

    private Legacy() {}
}
