package com.proxydeniqa.dragonphone;

/** Посадка внутрь дракона: из брюха выезжает кресло. Ход посадки p идёт от 0 до 1, при выходе назад. Без Minecraft. */
public final class Boarding {
    /** За сколько тиков садимся и выходим целиком. */
    public static final float IN = 1 / 46F;
    public static final float OUT = 1 / 40F;
    /** Кресло стоит на земле: здесь пассажир встаёт при выходе. */
    public static final float GROUND = 0.38F;
    /** С этого места пассажир уже внутри и снаружи не виден. */
    public static final float INSIDE = 0.80F;

    private static float smooth(float a, float b, float p) {
        float t = Math.max(0, Math.min(1, (p - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    /** Створки люка, 1 = распахнуты. */
    public static float hatch(float p) {
        return smooth(0, 0.16F, p) * (1 - smooth(0.86F, 1, p));
    }

    /** Кресло, 1 = на земле, 0 = внутри. */
    public static float drop(float p) {
        return smooth(0.08F, 0.32F, p) * (1 - smooth(0.42F, 0.84F, p));
    }

    /** Насколько игрок подошёл к креслу. */
    public static float walk(float p) {
        return smooth(0.12F, 0.36F, p);
    }

    private Boarding() {}
}
