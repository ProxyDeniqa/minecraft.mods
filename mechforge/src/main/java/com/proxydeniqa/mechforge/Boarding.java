package com.proxydeniqa.mechforge;

/**
 * Посадка в кабину: грудь раскрывается, площадка с креслом выезжает вперёд и опускается на тросах.
 * Ход посадки p идёт от 0 до 1, при выходе назад. Без Minecraft.
 */
public final class Boarding {
    /** За сколько тиков садимся и выходим целиком. */
    public static final float IN = 1 / 64F;
    public static final float OUT = 1 / 56F;
    /** Кресло стоит на земле: здесь пилот встаёт при выходе. */
    public static final float GROUND = 0.42F;
    /** С этого места пилот уже внутри и снаружи не виден. */
    public static final float INSIDE = 0.86F;

    private static float smooth(float a, float b, float p) {
        float t = Math.max(0, Math.min(1, (p - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    /** Створки груди, 1 = распахнуты. */
    public static float hatch(float p) {
        return smooth(0, 0.13F, p) * (1 - smooth(0.87F, 1, p));
    }

    /** Площадка выехала вперёд из груди. */
    public static float slide(float p) {
        return smooth(0.08F, 0.18F, p) * (1 - smooth(0.74F, 0.86F, p));
    }

    /** Площадка опущена на землю. */
    public static float drop(float p) {
        return smooth(0.17F, 0.34F, p) * (1 - smooth(0.46F, 0.75F, p));
    }

    /** Насколько пилот подошёл к креслу. */
    public static float walk(float p) {
        return smooth(0.14F, 0.40F, p);
    }

    private Boarding() {}
}
