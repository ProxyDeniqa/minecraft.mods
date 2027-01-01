package com.proxydeniqa.mechforge.client.fx;

/** Числа плазменного луча: разгон, размер и прожигание блоков. Не зависит от Minecraft. */
public final class Melt {
    /** Зарядка перед выстрелом, тиков. */
    public static final int CHARGE = 18;
    /** За сколько тиков луч вырастает до полной мощности. */
    public static final int GROW = 300;
    /** Сколько тиков луч гаснет. */
    public static final int FADE = 8;
    /** Остывание блока за тик, 1 = полностью раскалён. */
    public static final float COOL = 0.011F;
    /** Выше этой мощности луч заканчивается взрывом. */
    public static final float OVERLOAD = 0.95F;
    public static final double BURST_RADIUS = 9.5;

    /** Мощность 0..1 по времени с нажатия кнопки. */
    public static float power(float ticks) {
        float t = Math.max(0, Math.min(1, (ticks - CHARGE) / GROW));
        return t * t * (3 - 2 * t);
    }

    /** Ступени накала. На каждой луч берёт всё более крепкие блоки, остальное пока только раскаляет. */
    private static final float[] STAGE_AT = {0, 0.10F, 0.32F, 0.60F, 0.86F};
    /** Самый крепкий блок каждой ступени: листва, земля и дерево, камень, руда и железо, обсидиан. */
    private static final float[] STAGE_BREAKS = {0.35F, 1, 2.6F, 6, 51};

    public static int stage(float power) {
        int stage = 0;
        while (stage + 1 < STAGE_AT.length && power >= STAGE_AT[stage + 1]) {
            stage++;
        }
        return stage;
    }

    /** Возьмёт ли луч такой блок прямо сейчас. */
    public static boolean breaks(float power, float hardness) {
        return hardness <= STAGE_BREAKS[stage(power)];
    }

    /** До какого жара доходит блок, который лучу ещё не по зубам. */
    public static float glowLimit(float power, float hardness) {
        return Math.min(0.92F, 0.30F + 0.62F * (float) Math.sqrt(STAGE_BREAKS[stage(power)] / hardness));
    }

    /** Гига-луч: с 31-й по 46-ю секунду луч раздувается ещё, 0..1. */
    public static final int GIANT_FROM = 620;
    public static final int GIANT_FULL = 900;

    public static float giant(float ticks) {
        float t = Math.max(0, Math.min(1, (ticks - GIANT_FROM) / (GIANT_FULL - GIANT_FROM)));
        return t * t * (3 - 2 * t);
    }

    /** В конце объём в 8 раз больше, то есть толщина в 2.83 раза. Объём растёт равномерно. */
    public static float width(float power, float giant) {
        return width(power) * (float) Math.sqrt(1 + 7 * giant);
    }

    public static float reach(float power, float giant) {
        return reach(power) + 8 * giant;
    }

    /** Радиус самого луча в блоках. */
    public static float width(float power) {
        // Последняя треть разгона раздувает луч больше чем вдвое.
        float late = power * power * power;
        return 0.22F + 2.3F * power + 3.1F * late * power;
    }

    /** Радиус прожигания в блоках. */
    public static float reach(float power) {
        return 0.95F + 6.1F * power;
    }

    /** Насколько глубоко назад от точки удара луч ещё расширяет туннель, в блоках. */
    public static final double BACK = 7;
    /** Финальный взрыв рвёт туннель на такую длину назад, до самой поверхности. */
    public static final double BURST_BACK = 26;
    /** Больше блоков за тик не ломается, чтобы игра не тормозила. */
    public static final int BREAKS_PER_TICK = 170;

    /** Ширина раскалённой кромки в радиусах прожигания: у толстого луча уже, чтобы не тормозило. */
    public static double edge(float power) {
        return 1.75 - 0.4 * power;
    }

    /** Насколько раскаляется, но не ломается кромка дыры. */
    public static float rim(float power, double distance) {
        double part = distance / reach(power);
        return part >= edge(power) ? 0 : (float) Math.min(0.8, (edge(power) - part) * 1.05);
    }

    /** Расстояние до конца луча: до точки удара и отрезка перед ней. d - направление луча. */
    public static double distance(double x, double y, double z, double dx, double dy, double dz, double back) {
        double along = Math.max(-back, Math.min(0, x * dx + y * dy + z * dz));
        x -= dx * along;
        y -= dy * along;
        z -= dz * along;
        return Math.sqrt(x * x + y * y + z * z);
    }

    /** Нагрев блока за тик. Неровный шум даёт рваные края дыры. */
    public static float heat(float power, double distance, float hardness, int x, int y, int z) {
        return heat(power, 0, distance, hardness, x, y, z);
    }

    public static float heat(float power, float giant, double distance, float hardness, int x, int y, int z) {
        double part = distance / reach(power, giant);
        if (part >= 1 || hardness < 0) {
            return 0;
        }
        double gain = (0.7 + 8.5 * power) * (1 - 0.8 * part * part) * (0.6 + 0.8 * noise(x, y, z));
        return (float) (gain / Math.min(90, 5 + hardness * 14));
    }

    public static float noise(int x, int y, int z) {
        long h = x * 73428767L ^ y * 912931L ^ z * 42317861L;
        h = (h ^ h >>> 13) * 1274126177L;
        return ((h ^ h >>> 16) & 1023) / 1023F;
    }

    private Melt() {}
}
