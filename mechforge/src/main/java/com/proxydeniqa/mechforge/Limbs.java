package com.proxydeniqa.mechforge;

import java.util.Arrays;
import java.util.function.DoubleSupplier;

/**
 * Тело робота по частям: у каждой своя прочность, кончилась - деталь отлетает. Не зависит от Minecraft.
 * Прочность хранится долей 0..1, поэтому уровни и новый торс её не сбивают. 0 = оторвана.
 */
public final class Limbs {
    public static final int TORSO = -1;
    public static final int HEAD = 0;
    public static final int ARM_RIGHT = 1;
    public static final int ARM_LEFT = 2;
    public static final int LEGS = 3;
    public static final int WING_RIGHT = 4;
    public static final int WING_LEFT = 5;
    public static final int TAIL = 6;
    public static final int COUNT = 7;
    /** Всё на месте и цело: по 4 бита на деталь. */
    public static final int FULL = 0xFFFFFFF;
    /** Какую долю прочности всего робота выдерживает деталь. Торс не отрывается. */
    private static final float[] SHARE = {0.30F, 0.28F, 0.28F, 0.45F, 0.22F, 0.22F, 0.25F};
    /** Какие куски модели отлетают: номера MechGeometry.PART_*. У двуногих ноги падают порознь. */
    private static final int[][] PIECES = {{8}, {4}, {5}, {1, 2}, {6}, {7}, {3}};

    private final float[] left = new float[COUNT];

    public Limbs() {
        Arrays.fill(left, 1);
    }

    public static int[] pieces(int limb) {
        return PIECES[limb];
    }

    /** Слот сборки, к которому относится деталь. */
    public static int slot(int limb) {
        return switch (limb) {
            case HEAD -> 0;
            case ARM_RIGHT, ARM_LEFT -> 2;
            case LEGS -> 3;
            default -> 4;
        };
    }

    /** Есть ли такая деталь в сборке вообще. */
    public static boolean exists(Build build, int limb) {
        return limb == TAIL ? build.tailed() : limb != WING_RIGHT && limb != WING_LEFT || build.flies();
    }

    // ---------- Одним числом: так его видит клиент ----------

    public int packed() {
        int all = 0;
        for (int limb = 0; limb < COUNT; limb++) {
            all |= (left[limb] <= 0 ? 0 : Math.max(1, Math.min(15, (int) Math.ceil(left[limb] * 15 - 1.0E-3)))) << limb * 4;
        }
        return all;
    }

    public void unpack(int packed) {
        for (int limb = 0; limb < COUNT; limb++) {
            left[limb] = part(packed, limb);
        }
    }

    /** Доля прочности 0..1, 0 = оторвана. */
    public static float part(int packed, int limb) {
        return (packed >> limb * 4 & 15) / 15F;
    }

    // ---------- Урон и ремонт ----------

    /** Снимает прочность. true = деталь только что оторвалась. */
    public boolean hurt(int limb, float damage, float whole) {
        if (left[limb] <= 0) {
            return false;
        }
        left[limb] = Math.max(0, left[limb] - damage / (SHARE[limb] * whole));
        if (left[limb] < 0.01F) {
            left[limb] = 0;
        }
        return left[limb] == 0;
    }

    /** Чинит одну деталь, если она ещё держится. */
    public void mend(int limb, float part) {
        if (left[limb] > 0) {
            left[limb] = Math.min(1, left[limb] + part);
        }
    }

    public void set(int limb, float part) {
        left[limb] = part;
    }

    /** Чинит то, что ещё держится. Оторванное не отрастает. */
    public void heal(float part) {
        for (int limb = 0; limb < COUNT; limb++) {
            if (left[limb] > 0) {
                left[limb] = Math.min(1, left[limb] + part);
            }
        }
    }

    // ---------- Куда попали ----------
    // Пиксели модели: x вправо, y вверх, z назад, ноль между ступнями.

    /** Коробка детали: от и до. waist - высота пояса сейчас, spread - крылья раскрыты. */
    public static float[] box(Build build, int limb, float waist, boolean spread) {
        float w = build.torsoPart().wide / 2F;
        float d = build.torsoPart().deep / 2F;
        float top = waist + build.torsoPart().high;
        Build.Torso body = build.torsoPart();
        float k = body.face;
        float a = body.arm;
        float arm = waist + body.armY;
        boolean rotor = build.backPart() == Build.Back.ROTOR;
        spread &= build.backPart() != Build.Back.JET; // ранец не раскрывается
        return switch (limb) {
            case HEAD -> new float[] {-8 * k, top, -16 * k, 8 * k, top + 18 * k, 14 * k};
            case ARM_RIGHT -> new float[] {body.armX - 6.5F * a, arm - 34 * a, -18 * a, body.armX + 9.5F * a, arm + 11 * a, 9 * a};
            case ARM_LEFT -> new float[] {-body.armX - 9.5F * a, arm - 34 * a, -18 * a, 6.5F * a - body.armX, arm + 11 * a, 9 * a};
            case LEGS -> new float[] {-body.hip - 4.4F * body.leg, 0, -8 * body.leg, body.hip + 4.4F * body.leg, waist - 1, 8 * body.leg};
            case WING_RIGHT -> rotor ? new float[] {0, waist + 2, d, 24 * body.bulk, top + 18 * k, d + 14} : spread ? new float[] {w * 0.5F, top - 14, d, w + 50, top + 10, d + 26} : new float[] {2, waist - 4, d + 2, w + 12, top + 12, d + 18};
            case WING_LEFT -> rotor ? new float[] {-24 * body.bulk, waist + 2, d, 0, top + 18 * k, d + 14} : spread ? new float[] {-w - 50, top - 14, d, -w * 0.5F, top + 10, d + 26} : new float[] {-w - 12, waist - 4, d + 2, -2, top + 12, d + 18};
            // Хвост стоит дугой за спиной.
            case TAIL -> new float[] {-6, waist + 1, d, 6, waist + 40 * body.bulk, d + 26 * body.bulk};
            default -> new float[] {-w, waist - 1, -d - 3, w, top, d + 4};
        };
    }

    /** На каком расстоянии луч входит в коробку, -1 = мимо. */
    private static double enter(float[] box, double[] from, double[] dir) {
        double near = 0;
        double far = 1.0E9;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(dir[i]) < 1.0E-9) {
                if (from[i] < box[i] || from[i] > box[i + 3]) {
                    return -1;
                }
                continue;
            }
            double a = (box[i] - from[i]) / dir[i];
            double b = (box[i + 3] - from[i]) / dir[i];
            near = Math.max(near, Math.min(a, b));
            far = Math.min(far, Math.max(a, b));
        }
        return near <= far ? near : -1;
    }

    /** Насколько луч промахнулся мимо коробки. */
    private static double miss(float[] box, double[] from, double[] dir) {
        double t = 0;
        for (int i = 0; i < 3; i++) {
            t += ((box[i] + box[i + 3]) / 2 - from[i]) * dir[i];
        }
        double sum = 0;
        for (int i = 0; i < 3; i++) {
            double p = from[i] + dir[i] * Math.max(0, t);
            double off = Math.max(0, Math.max(box[i] - p, p - box[i + 3]));
            sum += off * off;
        }
        return Math.sqrt(sum);
    }

    /**
     * Во что попал удар вдоль луча. Прошёл чуть мимо - ближайшая деталь, совсем мимо (взрыв, волна, ток) - любая.
     * dir единичный, from и dir в осях модели.
     */
    public static int aim(Build build, int packed, float waist, boolean spread, double[] from, double[] dir, DoubleSupplier random) {
        int best = TORSO;
        double first = 1.0E9;
        int close = TORSO;
        double least = 1.0E9;
        for (int limb = TORSO; limb < COUNT; limb++) {
            if (limb != TORSO && (!exists(build, limb) || part(packed, limb) <= 0)) {
                continue;
            }
            float[] box = box(build, limb, waist, spread);
            double t = enter(box, from, dir);
            if (t >= 0 && t < first) {
                first = t;
                best = limb;
            }
            double off = miss(box, from, dir);
            if (off < least) {
                least = off;
                close = limb;
            }
        }
        return first < 1.0E8 ? best : least < 16 ? close : any(build, packed, random);
    }

    /** Любая деталь: чем она крепче, тем чаще достаётся ей. */
    public static int any(Build build, int packed, DoubleSupplier random) {
        float all = 0.5F;
        for (int limb = 0; limb < COUNT; limb++) {
            all += exists(build, limb) && part(packed, limb) > 0 ? SHARE[limb] : 0;
        }
        double at = random.getAsDouble() * all - 0.5;
        for (int limb = 0; limb < COUNT && at >= 0; limb++) {
            if (exists(build, limb) && part(packed, limb) > 0) {
                at -= SHARE[limb];
                if (at < 0) {
                    return limb;
                }
            }
        }
        return TORSO;
    }
}
