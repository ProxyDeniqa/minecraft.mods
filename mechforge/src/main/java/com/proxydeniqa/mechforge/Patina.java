package com.proxydeniqa.mechforge;

/** Медь на роботе: зеленеет, как ванильная. Голая медь - только оранжевые вставки, остальные краски её закрывают. Не зависит от Minecraft. */
public final class Patina {
    /** Краска вставок, под которой ничего нет. */
    public static final int COPPER = 0xC05A20;
    /** Последняя ступень. */
    public static final int MOST = 3;
    /** Цвет меди по ступеням. В палитре ангара зелёных из них нет, поэтому по ним модель и узнаёт пятна. */
    private static final int[] COLORS = {COPPER, 0xAE7657, 0x86957A, 0x4FA587};

    public static boolean bare(Build build) {
        return build.trim() == COPPER;
    }

    public static int stage(int aged) {
        return Math.max(0, Math.min(MOST, aged / MechTuning.PATINA_TIME));
    }

    /** Та же сборка, но медь уже потемнела. */
    public static Build on(Build build, int stage) {
        return stage > 0 && bare(build) ? build.painted(1, COLORS[Math.min(MOST, stage)]) : build;
    }

    /** Пошла пятнами: рисуется другой текстурой. */
    public static boolean spotted(int trim) {
        return trim == COLORS[2] || trim == COLORS[3];
    }

    private Patina() {}
}
