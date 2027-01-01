package com.proxydeniqa.mechforge.client;

/**
 * Руки Клинок, Пушка, Клешня и Магнит. Формы из mechforge_refs/ref3.py. Ноль в локте, рука висит вниз, перёд -Z.
 * Каждый метод возвращает, на какой высоте конец руки. Кулак и бур лежат в Worker.
 */
abstract class Hands extends Heads {
    Hands(Sink sink) {
        super(sink);
    }

    /** Клинок: в ударе выезжает из ножен, out 0..1. */
    final float bladeArm(int level, int s, float out) {
        b(SHADOW, 0, -12, 0, 5, 11, 6);
        b(IRON, 0, -11, 0.6F, 7, 8.6F, 7.4F);
        bit(IRON, 0, -3, 4.6F, -8, 0, 0, 0, -9, 0, 4, 10, 2);
        b(GREY, 0, -13.4F, -0.6F, 5, 2, 10);
        cyl(COPPER, -2.9F, -12.4F, -3.4F, 1.5F, 5.8F, 'x');
        cyl(COPPER, -2.9F, -12.4F, 3, 1.5F, 5.8F, 'x');
        b(WARN, s * 3.6F, -8, 0.6F, 0.7F, 3, 4);
        pips(level, 0, -5, -3.3F);
        float y = 4 * (1 - clamp01(out)); // убранный клинок сидит глубже
        cyl(STEEL, s * 1.6F, -14, 2, 0.6F, 1 + 4 - y, 'y');
        at(0, y, 0, 0, 0, 0);
        b(SHADOW, 0, -28, 0, 1.7F, 15, 2.4F);
        b(STEEL, 0, -28, -2.4F, 1.2F, 15, 2.6F);
        b(STEEL, 0, -27, 2.2F, 1.2F, 14, 2.2F);
        for (int i = 0; i < 4; i++) {
            b(STEEL, 0, -30 - i * 2, -1.8F + i * 0.35F, 1.2F, 2.2F, 5.6F - i * 1.5F);
        }
        for (int i = 0; i < 3; i++) { // зубья на спинке
            b(STEEL, 0, -17 - i * 3.4F, 3.7F, 1, 1.8F, 1.4F);
        }
        pop();
        return y - 34;
    }

    /** Пушка: ствол откатывается (kick), катушки краснеют от дула к казённику (hot). */
    final float cannonArm(int level, int s, float kick, float hot, float power) {
        b(SHADOW, 0, -9, 0, 6.4F, 8, 6.6F);
        b(IRON, 0, -8.6F, 0.4F, 8.6F, 6.6F, 8.6F);
        b(SHADOW, 0, -7, -5.6F, 3, 8, 2);
        b(COPPER, 0, -2.4F, -6.2F, 1.4F, 2, 2);
        b(COPPER, 0, -7, -6.2F, 1.4F, 1.6F, 2);
        pips(level, s * 0.2F, -4, -4.1F);
        at(0, 3.4F * kick, 0, 0, 0, 0);
        cyl(BLACK, 0, -19, 0, 2.7F, 10.4F, 'y');
        for (int i = 0; i < 4; i++) {
            cyl(lit(hot, 3 - i, 4) ? FIRE : COPPER, 0, -11.4F - i * 2.1F, 0, 4 - i * 0.12F, 1.15F, 'y');
        }
        cyl(GREY, 0, -20.6F, 0, 3.6F, 2.2F, 'y');
        cyl(power > 0.3F ? NEON : LAMP_OFF, 0, -20.9F, 0, 2.1F, 1, 'y');
        cyl(power > 0.3F ? BLAZE : LAMP_OFF, 0, -21.1F, 0, 1.2F, 1, 'y');
        for (int a = 0; a < 4; a++) {
            push();
            turnY(a * 90 + 45);
            b(IRON, 3.6F, -22.4F, 0, 1.2F, 5, 2.4F);
            pop();
        }
        pop();
        // Колба с плазмой сбоку: в залпе пустеет и наливается снова.
        at(s * 5.6F, -8.4F, 1, 0, 0, 0);
        cyl(BLACK, 0, 0, 0, 1.5F, 6, 'y');
        cyl(power > 0.3F ? NEON : LAMP_OFF, 0, 0, 0, 1.7F, 6 - 4 * clamp01(kick), 'y');
        cyl(SHADOW, 0, -0.8F, 0, 2.3F, 1.4F, 'y');
        cyl(SHADOW, 0, 5.4F, 0, 2.3F, 1.4F, 'y');
        b(SHADOW, 0, 0, 2, 0.8F, 6, 0.8F);
        b(SHADOW, 0, 0, -2, 0.8F, 6, 0.8F);
        pop();
        return -22.4F + 3.4F * kick;
    }

    /** Клешня: grip 0..1 - сжата. Полосы на предплечье растут с разгоном rage 0..1. */
    final float clawArm(int level, float grip, float rage) {
        b(SHADOW, 0, -10, 0, 5.6F, 9, 6);
        b(IRON, 0, -9.6F, 0.4F, 8.4F, 7.4F, 8.6F);
        for (int i = 0; i < 3; i++) {
            float y = -8.4F + i * 1.9F;
            float fill = clamp01(rage * 3 - i);
            b(BLACK, 0, y, -4.1F, 5.4F, 1.2F, 0.6F);
            b(fill > 0.05F ? FIRE : BUTTON, 0, y + 0.1F, -4.2F, 1.2F + 3.8F * fill, 1, 0.8F);
        }
        pips(level, 0, -3, -4);
        cyl(SHADOW, 0, -12.4F, 0, 4.4F, 2.8F, 'y');
        float open = mix(58, 16, clamp01(grip));
        for (int a = 0; a < 3; a++) {
            at(0, -12, 0, 0, a * 120, 0);
            cyl(GREY, -1.5F, -0.6F, -3.4F, 1.7F, 3, 'x');
            at(0, -0.6F, -3.6F, open, 0, 0);
            b(IRON, 0, -6.4F, 0, 2.8F, 6.6F, 3);
            b(COPPER, 0, -5, 1.6F, 1, 4.4F, 1);
            cyl(SHADOW, -1.6F, -6.6F, 0, 1.4F, 3.2F, 'x');
            at(0, -6.6F, 0, -50, 0, 0);
            b(STEEL, 0, -4.6F, 0, 2.2F, 4.6F, 2.4F);
            at(0, -4.6F, 0, -22, 0, 0);
            b(rage > 0.66F ? FIRE : STEEL, 0, -3.6F, 0, 1.4F, 3.8F, 1.5F);
            pop();
            pop();
            pop();
            pop();
        }
        return -23;
    }

    /** Магнит: pull 0..1 - обмотка под током, полюса светятся и держат между собой камень. */
    final float magnetArm(int level, int s, float pull, float time) {
        b(SHADOW, 0, -9, 0, 6, 8, 6);
        b(IRON, 0, -8.4F, 0.3F, 8.8F, 6, 8.6F);
        b(RED, 0, -11.6F, 0, 12.4F, 3.4F, 5.4F);
        b(SHADOW, 0, -9.6F, 0, 8, 1.6F, 6.4F);
        b(WARN, 0, -7.2F, -4.2F, 4, 2.4F, 0.7F);
        pips(level, 0, -4, -4.1F);
        for (int p = -1; p <= 1; p += 2) {
            b(RED, p * 4.8F, -17, 0, 3.8F, 6, 5.4F);
            for (int i = 0; i < 2; i++) {
                b(lit(pull, i, 2) ? FIRE : COPPER, p * 4.8F, -13.6F - i * 2, 0, 4.7F, 1.1F, 6.3F);
            }
            b(STEEL, p * 4.8F, -20, 0, 3.8F, 3.2F, 5.4F);
            if (pull > 0.1F) {
                b(NEON, p * 4.8F, -20.3F, 0, 2.6F * pull, 0.5F, 4 * pull);
            }
            cyl(COPPER, p * 3.2F, -9.6F, 4, 0.7F, 5, 'y');
        }
        if (pull > 0.1F) { // ухваченный камень и железный лом вокруг него
            float a = time * 0.35F;
            bit(ROCK, 0, -19.5F + 0.5F * sin(a), 0, 22, 35 + time * 6 * s, 14, 0, -2, 0, 4 * pull, 4 * pull, 4 * pull);
            for (int i = 0; i < 2; i++) {
                float c = a * 1.6F + i * 3.14F;
                bit(i == 0 ? COPPER : GREY, 2.6F * sin(c), -23 + 1.2F * sin(c * 0.7F), 3 * sin(c + 1.57F), time * 13, time * 9, 14, 0, 0, 0, 1.2F, 1.1F, 1.2F);
            }
        }
        return -22;
    }
}
