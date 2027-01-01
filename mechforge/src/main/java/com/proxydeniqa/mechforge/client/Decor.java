package com.proxydeniqa.mechforge.client;

/**
 * Что вырастает на деталях с уровнем. Общее правило: 2 - вторая броня, 3 - по броне бегут светящиеся дорожки,
 * 4 - шипы и лезвия, 5 - силовые части из света. Каждый метод рисует в системе координат своей детали.
 */
abstract class Decor extends Rig {
    static final Mat PLATE = new Mat(0, 64, 16, 16, 1, 0, 8);
    /** Незерит: свой цвет, краской не красится. */
    static final Mat HEAVY = new Mat(0, 80, 16, 16, 0, 0, 8);
    static final Mat TRIM = new Mat(0, 96, 16, 16, 2, 0, 8);
    static final Mat DARK = new Mat(0, 112, 16, 16, 0, 0, 8);
    static final Mat JOINT = new Mat(0, 16, 8, 8, 0, 0);
    /** Неон: только глаза, ядро и пара линий. */
    static final Mat NEON = new Mat(8, 16, 8, 8, 3, 1);
    /** Там, где раньше светился неон: полоска медного среза без света. */
    static final Mat LINE = new Mat(8, 24, 8, 8, 2, 0);
    /** Свет ядра: у Импульса цветом неона, у остальных своим. */
    static final Mat HEART = new Mat(8, 16, 8, 8, 4, 1);
    static final Mat STEEL = new Mat(16, 16, 16, 16, 0, 0);
    static final Mat HAZARD = new Mat(32, 24, 16, 8, 0, 0);
    /** Броня дикого титана: ржавчина и мох поверх металла. */
    static final Mat RUSTY = new Mat(64, 0, 16, 16, 1, 0, 4);
    private static final Mat SANDY = new Mat(64, 16, 16, 16, 1, 0, 4);
    private static final Mat MOSSY = new Mat(64, 32, 16, 16, 1, 0, 4);
    private static final Mat SUNKEN = new Mat(64, 48, 16, 16, 1, 0, 4);
    private static final Mat ICY = new Mat(0, 0, 16, 16, 1, 0, 4);
    private static final Mat CURSED = new Mat(16, 48, 16, 16, 1, 0, 1);

    /** Броня клана титанов. */
    static Mat coat(com.proxydeniqa.mechforge.Build.Look look) {
        return look == null ? null : switch (look) {
            case RUST -> RUSTY;
            case SAND -> SANDY;
            case MOSS -> MOSSY;
            case ICE -> ICY;
            case SEA -> SUNKEN;
            case ABYSS -> CURSED;
        };
    }

    /** Трофей: чёрный металл с золотыми жилами, краской не красится. */
    static final Mat GILDED = new Mat(32, 48, 16, 16, 0, 0, 1);
    /** Золотая оправа трофея вместо медных вставок. */
    static final Mat GOLD = new Mat(48, 48, 16, 16, 0, 0, 1);
    /** Медь с зелёными пятнами: см. Patina. */
    static final Mat PATINA = new Mat(48, 32, 16, 16, 2, 0, 1);

    Decor(Sink sink) {
        super(sink);
    }
}
