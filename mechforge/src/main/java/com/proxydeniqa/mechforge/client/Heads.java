package com.proxydeniqa.mechforge.client;

/**
 * Головы Рыцарь, Циклоп и Ворон. Формы из mechforge_refs/ref3.py, числа те же. Ноль - верх шеи, поворот уже сделан.
 * Каждая показывает свою способность заранее: gather 0..1 - голова копит заряд. Дракон лежит в Worker.
 */
abstract class Heads extends Frames {
    /** Красная эмаль магнита. */
    static final Mat RED = new Mat(208, 96, 8, 8, 0, 0);

    static final Mat ROCK = new Mat(216, 96, 8, 8, 0, 0);

    Heads(Sink sink) {
        super(sink);
    }

    /** Брусок со своим сдвигом и поворотом: bx из эскиза. */
    final void bit(Mat mat, float px, float py, float pz, float rx, float ry, float rz, float x, float y, float z, float w, float h, float d) {
        at(px, py, pz, rx, ry, rz);
        b(mat, x, y, z, w, h, d);
        pop();
    }

    /** Насколько горит ступень i из count, когда всего набрано fill. */
    static boolean lit(float fill, int i, int count) {
        return fill * count > i + 0.15F;
    }

    /** Рыцарь: громоотвод на темени. Заряд поднимается по кольцам к шару, забрало раскрывается. Возвращает высоту шара. */
    final float knightHead(int level, float open, float gather, float power) {
        b(IRON, 0, 0, 2, 8.6F, 7.4F, 8);
        b(IRON, 0, 7, 2.2F, 6.6F, 1.8F, 6.6F);
        b(open > 0.4F && power > 0.3F ? FIRE : BLACK, 0, 0.6F, -2.1F, 3, 3.4F, 0.8F);
        b(BLACK, 0, 4.4F, -2, 7.8F, 1.9F, 1);
        b(NEON, 0, 4.6F, -2.2F, 7.6F, 1.5F, 1);
        for (int s = -1; s <= 1; s += 2) {
            at(s * (2.3F + 1.3F * open), 0, -3, 0, -s * (24 + 14 * open), 0); // створка забрала: расходятся в стороны
            b(IRON, 0, -0.6F, 0, 5.4F, 4.8F, 1.6F);
            for (int i = 0; i < 3; i++) {
                b(BLACK, 0, 0.6F + i * 1.2F, -0.9F, 3, 0.6F, 0.5F);
            }
            pop();
            bit(IRON, s * 2.3F, 6 + open, -2.6F, 0, -s * 24, 0, 0, 0, 0, 5.6F, 2, 1.8F);
            cyl(SHADOW, s * 4.7F - 0.8F, 3.6F, 2.4F, 2.6F, 1.6F, 'x');
            cyl(COPPER, s * 5.6F - 0.5F, 3.6F, 2.4F, 1.4F, 1, 'x');
            bit(IRON, s * 5, 5, 4.4F, 24, 0, -s * 12, 0, 0, 0, 1, 6, 2.6F);
        }
        pips(level, 0, 7.6F, -1.4F);
        cyl(SHADOW, 0, 8.6F, 2.2F, 1.9F, 1.2F, 'y');
        float up = 2 * gather; // штырь выдвигается
        cyl(COPPER, 0, 9.6F, 2.2F, 0.8F, 7 + up, 'y');
        for (int i = 0; i < 3; i++) {
            boolean hot = lit(gather, i, 4) && power > 0.3F;
            cyl(hot ? NEON : COPPER, 0, 10.4F + i * (1.7F + up * 0.3F), 2.2F, hot ? 1.9F : 1.7F, 0.8F, 'y');
        }
        float ball = 2.8F + 0.5F * gather;
        b(lit(gather, 3, 4) && power > 0.3F ? NEON : COPPER, 0, 16 + up, 2.2F, ball, ball, ball);
        return 17.4F + up;
    }

    /** Циклоп: объектив из колец. Перед лазером кольца выезжают вперёд и сходятся в точку. x, y - куда глядит зрачок, -1..1. */
    final void cyclopsHead(int level, float x, float y, float gather, float power, float dish) {
        b(IRON, 0, 0.6F, 3, 9.6F, 9.4F, 7);
        b(IRON, 0, 9.6F, 3.4F, 7, 1.4F, 5.4F);
        cyl(IRON, 0, 5.2F, -4, 5.2F, 4.4F, 'z');
        float g = gather * 1.3F;
        cyl(SHADOW, 0, 5.2F, -5 - g * 0.5F, 4.5F, 1.6F + g * 0.5F, 'z');
        cyl(COPPER, 0, 5.2F, -6.4F - g, 3.9F - 0.5F * gather, 1.6F + g * 0.5F, 'z');
        cyl(BLACK, 0, 5.2F, -6.6F - g * 1.5F, 3.2F - 0.6F * gather, 1 + g * 0.5F, 'z');
        at(x * 0.6F, 5.2F - y * 0.6F, -6.9F - g * 1.6F, 0, 0, 0);
        if (power > 0.3F) {
            cyl(NEON, 0, 0, 0, 2.3F - 0.8F * gather, 1, 'z');
            cyl(BLAZE, 0, 0, -0.2F, 1.4F - 0.5F * gather, 1, 'z');
        } else {
            cyl(LAMP_OFF, 0, 0, 0, 2.3F, 1, 'z');
        }
        pop();
        bit(IRON, 0, 9.6F, -3.4F, -14 - 8 * gather, 0, 0, 0, 0, -1.6F, 8, 1.5F, 6); // козырёк
        for (int s = -1; s <= 1; s += 2) {
            cyl(SHADOW, s * 5.6F - 1, 5, 3, 3, 2, 'x');
            cyl(GREY, s * 6.8F - 0.6F, 5, 3, 1.7F, 1.2F, 'x');
            bit(SHADOW, s * 4.2F, 1.2F, -4, 0, 0, s * 30, 0, -1, 0, 1.6F, 1.8F, 4);
        }
        pips(level, 0, 1, -0.8F);
        // Тарелка радара: крутится, пока робот не спит.
        b(SHADOW, -3, 11, 5, 1.2F, 3, 1.2F);
        at(-3, 14, 5, 0, 35 + dish, 0);
        turnX(-30);
        cyl(IRON, 0, 0, 0, 3.4F, 0.9F, 'y');
        cyl(SHADOW, 0, 0.8F, 0, 2.4F, 0.5F, 'y');
        b(COPPER, 0, 1, 0, 0.7F, 2.6F, 0.7F);
        pop();
    }

    /** Ворон: перья встают дыбом, рупоры на висках дрожат от крика. crest 0..1 - перья, beat - дрожь рупора. */
    final void ravenHead(int level, float open, float crest, float beat, float power) {
        b(IRON, 0, 0, 2.4F, 7.6F, 6.8F, 7.6F);
        b(IRON, 0, 6.4F, 2.8F, 5.6F, 1.6F, 6);
        at(0, 4, -1, 5 * open, 0, 0); // клюв: верх чуть задирается, низ падает
        bit(SHADOW, 0, 0, 0, -6, 0, 0, 0, -0.8F, -2.6F, 5, 3.4F, 5);
        bit(SHADOW, 0, 0, 0, -9, 0, 0, 0, -1, -6.6F, 3.6F, 2.6F, 3.6F);
        bit(STEEL, 0, 0, 0, -13, 0, 0, 0, -1.6F, -9.4F, 2.2F, 2.2F, 2.6F);
        pop();
        bit(SHADOW, 0, 1.6F, -1, -6 - 22 * open, 0, 0, 0, -1, -3.4F, 3.4F, 1.4F, 6.4F);
        b(open > 0.15F && power > 0.3F ? FIRE : BUTTON, 0, 1.4F, -2, 2.6F, 2, 3);
        for (int s = -1; s <= 1; s += 2) {
            b(NEON, s * 3, 4.4F, -1.7F, 1.8F, 1.6F, 1);
            bit(IRON, s * 2.9F, 6.2F, -1.6F, 12, 0, -s * 18, 0, 0, 0, 3, 1.3F, 3.4F);
            at(s * 4, 3, 3, 0, -s * 62, 0); // рупор
            cyl(SHADOW, 0, 0, -1.6F, 2, 2, 'z');
            cyl(WARN, 0, 0, -3, 3, 1.6F, 'z');
            cyl(WARN, 0, 0, -4 - 0.5F * beat, 3.9F + 0.3F * beat, 1.2F, 'z');
            cyl(BLACK, 0, 0, -4.15F - 0.5F * beat, 2.9F, 0.6F, 'z');
            cyl(open > 0.5F ? NEON : GREY, 0, 0, -4.5F - 1.2F * beat, 1 + 0.8F * beat, 1, 'z');
            pop();
        }
        for (int i = -2; i <= 2; i++) {
            int side = Math.abs(i);
            float tall = (8 - side * 1.4F) * (1 + 0.06F * (level - 1));
            at(i * 1.2F, 7, 4, 58 - side * 7 - 44 * crest, 0, -i * (13 + 7 * crest));
            b(i % 2 == 0 ? IRON : SHADOW, 0, 0, 0, 1.8F, tall, 0.9F);
            b(STEEL, 0, tall, 0, 1, 1.6F, 0.8F);
            pop();
        }
        pips(level, 0, 7, -0.6F);
    }
}
