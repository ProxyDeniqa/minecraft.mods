package com.proxydeniqa.heaventails.client;

/**
 * Поза крыла в один момент времени. Не зависит от Minecraft.
 *
 * @param spread   0 = сложено за спиной, 1 = полностью раскрыто
 * @param shoulder подъём крыла у плеча, градусы (плюс = назад/вверх в полёте)
 * @param elbow    дополнительный подъём за локтем
 * @param wrist    дополнительный подъём за запястьем
 * @param raise    поворот всего крыла вверх в его плоскости: так машут, когда тело стоит вертикально
 * @param flex     изгиб перьев от сопротивления воздуха
 * @param wrap     1 = крылья сомкнуты перед телом, как щит
 */
public record WingPose(float spread, float shoulder, float elbow, float wrist, float raise, float flex, float wrap) {
    private static final float TAU = (float) (Math.PI * 2);
    /** Доля цикла, которую занимает рабочий ход вниз: он быстрее, чем подъём. */
    public static final float DOWNSTROKE = 0.45F;

    /**
     * @param open     насколько крылья раскрыты, 0..1
     * @param power    сила взмаха, 0..1 (плавно растёт и гаснет)
     * @param phase    положение в цикле взмаха, 0..1 (0 = верхняя точка)
     * @param time     возраст игрока в тиках, для спокойного движения
     * @param hover    насколько игрок парит, 0..1
     * @param wrap     щит, 0..1
     * @param gust     хлопок вперёд: 1 = крылья отведены назад, -1 = сведены впереди
     * @param heave    взлёт: 1 = крылья подняты, -1 = ударили вниз
     */
    public static WingPose of(float open, float power, float phase, float time, float hover,
            float wrap, float gust, float heave) {
        float angle = angle(phase);
        float calm = sin(time * 0.07F) * (1.5F + open * 1.5F);
        // На подъёме крыло немного складывается, как у настоящей птицы.
        float spread = open - power * open * 0.30F * Math.max(0, -sin(angle));
        float shoulder = lerp(50, 15, open) + calm + power * (32 * cos(angle) + 10);
        float elbow = lerp(8, -12, open) + calm * 0.6F + power * 20 * cos(angle - 0.8F);
        float wrist = lerp(8, 12, open) + calm * 0.6F + power * 24 * cos(angle - 1.5F);
        float flex = open * 0.10F + power * 0.22F * sin(angle);
        // Парение: взмахи сверху вниз с небольшим загребанием вперёд, кончики запаздывают.
        shoulder += hover * (6 + 14 * cos(angle + 0.7F));
        elbow += hover * 12 * cos(angle - 0.3F);
        wrist += hover * 16 * cos(angle - 1.1F);
        spread -= hover * 0.14F * Math.max(0, -sin(angle));
        float raise = hover * (6 + 30 * cos(angle));
        // Хлопок: кончики запаздывают за плечом, поэтому удар похож на хлыст.
        shoulder += gust > 0 ? gust * 48 : gust * 72;
        elbow += gust * 24;
        wrist += gust * 20;
        flex -= gust * 0.18F;
        // Взлёт: крылья вверх, потом мощно вниз.
        raise += heave > 0 ? heave * 46 : heave * 34;
        elbow -= heave * 8;
        flex -= heave * 0.10F;
        // Щит: плечо в сторону, предплечье вперёд вдоль тела, кисть поперёк перед лицом.
        float breath = sin(time * 0.15F) * 1.5F;
        shoulder = lerp(shoulder, 10 + breath, wrap);
        elbow = lerp(elbow, -104, wrap);
        wrist = lerp(wrist, -78 - breath, wrap);
        raise = lerp(raise, 15, wrap);
        flex = lerp(flex, 0.03F, wrap);
        spread = lerp(spread, 1, wrap);
        return new WingPose(spread, shoulder, elbow, wrist, raise, flex, wrap);
    }

    /** Тик, на котором волна бьёт, тик старта взлёта и общая длина этих анимаций. */
    public static final int WAVE_HIT = 8;
    public static final int LEAP_AT = 6;
    public static final int ACTION_TICKS = 18;

    public static float gust(float tick) {
        return keys(tick, 0, 0, 6, 1, 9, -1, 11, -1, ACTION_TICKS, 0);
    }

    public static float heave(float tick) {
        return keys(tick, 0, 0, 5, 1, 8, -1, 10, -1, ACTION_TICKS, 0);
    }

    /** Плавный переход между парами «время, значение». */
    private static float keys(float t, float... k) {
        for (int i = 2; i < k.length; i += 2) {
            if (t < k[i]) {
                float f = Math.max(0, (t - k[i - 2]) / (k[i] - k[i - 2]));
                return lerp(k[i - 1], k[i + 1], f * f * (3 - 2 * f));
            }
        }
        return k[k.length - 1];
    }

    private static float angle(float phase) {
        float cycle = phase < DOWNSTROKE
                ? phase / DOWNSTROKE * 0.5F
                : 0.5F + (phase - DOWNSTROKE) / (1 - DOWNSTROKE) * 0.5F;
        return cycle * TAU;
    }

    /** Куда взмах сдвигает тело, -1..1: удар вниз подбрасывает, на подъёме крыльев тело проседает. */
    public static float bodyWave(float phase) {
        return -cos(angle(phase) - 0.5F);
    }

    static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    static float sin(float v) {
        return (float) Math.sin(v);
    }

    static float cos(float v) {
        return (float) Math.cos(v);
    }
}
