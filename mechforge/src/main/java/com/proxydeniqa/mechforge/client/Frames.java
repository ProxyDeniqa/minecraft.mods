package com.proxydeniqa.mechforge.client;

/**
 * Каркасы Разведчика (3,5 блока) и Гиганта (5 блоков), пружинные и тяжёлые ноги. Рабочий и обычные ноги - в Worker.
 * Формы перенесены из mechforge_refs/ref2.py: scout() и titan(). Высота здесь = высота в эскизе минус 19 у Разведчика и минус 26 у Гиганта,
 * подробности (решётки, трубки, фары) в духе ref3.py. Ноль в поясе. Не зависит от Minecraft.
 */
abstract class Frames extends Worker {
    /** Рёбра и блики стекла: само стекло прозрачное, как у ванильного блока. */
    static final Mat GLASS = new Mat(200, 96, 8, 8, 0, 0);

    Frames(Sink sink) {
        super(sink);
    }

    /** Круглая фара с козырьком: x, y - середина, z - перёд корпуса. */
    private void lamp(float x, float y, float z, float r, float power) {
        cyl(SHADOW, x, y, z - 1.4F, r + 0.8F, 1.6F, 'z');
        cyl(power > 0.3F ? LAMP : LAMP_OFF, x, y, z - 1.9F, r, 1, 'z');
        at(x, y + r + 0.9F, z, -12, 0, 0);
        b(SHADOW, 0, 0, -1.2F, r * 2 + 1.8F, 0.9F, 3);
        pop();
    }

    // ---------- Разведчик ----------

    final void scoutHips() {
        b(BLACK, 0, -2, 1, 10, 5, 7);
        b(IRON, 0, -3.4F, -3.4F, 5, 5.4F, 2);
        b(WARN, 0, -1.6F, -4.6F, 2.4F, 2, 0.8F);
        for (int s = -1; s <= 1; s += 2) {
            cyl(COPPER, s * 3.6F, 0, 4.4F, 0.9F, 5, 'y');
        }
    }

    /** Открытая рама: спина, две наклонные стойки и дуга над головой пилота. */
    final void scoutTorso(int level, float hatch, float power) {
        b(SHADOW, 0, 1, 4.4F, 8, 24, 3);
        b(IRON, 0, 6, 6, 5.6F, 8, 1.4F);
        for (int i = 0; i < 3; i++) {
            b(BLACK, 0, 7.4F + i * 2, 6.8F, 4, 1, 0.6F);
        }
        b(WOOL, 0, 5, 2.6F, 6.6F, 16, 0.8F);
        for (int s = -1; s <= 1; s += 2) {
            at(s * 5, 3, 1, 0, 0, -s * 16);
            b(IRON, 0, 0, 2, 2.6F, 22, 3);
            b(GREY, 0, 2, -3.6F, 1.8F, 18, 1.8F);
            for (int i = 0; i < 3; i++) { // распорки рамы
                b(SHADOW, 0, 3 + i * 6.4F, -0.8F, 1.2F, 1.3F, 4.4F);
            }
            cyl(COPPER, s * 1.8F, 3, 1.4F, 0.8F, 14, 'y');
            pop();
            b(SHADOW, s * 8.5F, 21.4F, 2, 8, 4, 7);
            b(IRON, s * 7, 23, -3.6F, 2, 2, 7.6F);
            lamp(s * 9.4F, 22.8F, -1.4F, 1.5F, power);
        }
        // Поручень: при посадке откидывается вперёд.
        at(0, 1.6F, -3.4F, -100 * hatch, 0, 0);
        b(IRON, 0, 0, -1, 9, 4, 2.6F);
        for (int i = 0; i < 3; i++) {
            b(BLACK, -2 + i * 2, 0.8F, -2.4F, 1, 2.2F, 0.5F);
            b(HEART, -2 + i * 2, 1.3F, -2.55F, 0.4F, 1.2F, 0.4F);
        }
        b(GREY, 0, 4, -1, 10.4F, 1.2F, 1.8F);
        pips(level, 0, 4, -2.2F);
        pop();
        // Дуга над головой.
        b(IRON, 0, 24, 4, 18, 3, 6);
        b(SHADOW, 0, 23.2F, -5.4F, 12, 1, 1.4F);
        b(IRON, 0, 24.2F, -6, 15.6F, 2, 2.2F);
        b(SHADOW, 0, 24.6F, 0, 5, 1.6F, 10);
    }

    // ---------- Гигант ----------

    final void giantHips() {
        b(BLACK, 0, -3, 1, 20, 7, 14);
        b(IRON, 0, -5, -7, 9, 9, 3);
        b(WARN, 0, -2.6F, -8.8F, 4.4F, 3.4F, 0.8F);
        for (int s = -1; s <= 1; s += 2) {
            at(s * 8.4F, 2, -5.6F, -10, 0, s * 8);
            b(IRON, 0, -8, 0, 7, 8, 2.6F);
            b(SHADOW, 0, -7, -1.4F, 4, 1.4F, 0.6F);
            pop();
            cyl(COPPER, s * 7, -1, 8.6F, 1.6F, 8, 'y');
        }
    }

    /** Корпус с кабиной за стеклом. glints - рисовать блики: из самой кабины они мешают. */
    final void giantTorso(int level, float hatch, float pods, float power, boolean glints) {
        b(SHADOW, 0, 3, 6, 24, 33, 12);
        b(WOOL, 0, 6, -0.6F, 11, 20, 1.4F);
        b(SHADOW, 0, 1, 0, 20, 2.4F, 13);
        for (int s = -1; s <= 1; s += 2) {
            at(s * 12, 3, 0, 0, 0, -s * 11);
            b(IRON, 0, 0, 0, 7, 32, 22);
            b(IRON, s * 3.2F, 22.6F, 0, 2.4F, 8, 17);
            b(SHADOW, s * 2, 5.4F, 0, 5, 16.6F, 14.6F);
            for (int i = 0; i < 4; i++) {
                b(BLACK, s * 4.4F, 7.6F + i * 3.6F, 0, 1, 1.8F, 12);
            }
            b(IRON, s * 3.4F, 0.4F, 0, 1.6F, 4, 18);
            cyl(COPPER, s * 4, 3, -9.6F, 1.3F, 19, 'y');
            cyl(SHADOW, s * 4, 12, -9.6F, 1.8F, 1.6F, 'y');
            b(GREY, -s * 2.4F, 3, -11.4F, 2.2F, 26, 1.6F);
            pop();
            b(IRON, s * 14.6F, 26.6F, -9.6F, 8.6F, 8, 5);
            lamp(s * 14.6F, 30.6F, -12, 2.5F, power);
            // Выхлопные трубы за плечами.
            cyl(SHADOW, s * 13, 38, 9, 2.8F, 11, 'y');
            cyl(COPPER, s * 13, 47.6F, 9, 3.6F, 2.2F, 'y');
            cyl(BLACK, s * 13, 49.7F, 9, 2.2F, 0.4F, 'y');
            pod(s, pods);
        }
        // Нижний борт: при посадке откидывается вперёд.
        at(0, 1.8F, -7, -100 * hatch, 0, 0);
        b(IRON, 0, 0, -2.4F, 20, 6, 5.4F);
        b(SHADOW, 0, 5.2F, -2.4F, 17, 1, 6);
        b(WARN, 0, 1.8F, -5.4F, 10, 2, 0.8F);
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 2; i++) {
                b(BLACK, s * (6.8F + i * 1.8F), 1.2F, -5.2F, 1, 3.4F, 0.6F);
                b(HEART, s * (6.8F + i * 1.8F), 1.9F, -5.35F, 0.4F, 2, 0.5F);
            }
        }
        pips(level, 0, 4.2F, -5.2F);
        pop();
        // Козырёк со стеклом: поднимается вверх.
        at(0, 27, -10, 82 * hatch, 0, 0);
        glass(glints);
        pop();
        b(IRON, 0, 27, -9, 21, 4.4F, 6);
        b(SHADOW, 0, 30.6F, -9.4F, 15, 3.6F, 4);
        // Балка плеч.
        b(IRON, 0, 34, 1, 40, 5, 20);
        b(IRON, 0, 38.4F, 1, 31, 1.6F, 17);
        b(SHADOW, 0, 39.4F, 2, 22, 1.8F, 14);
        b(SHADOW, 0, 33.2F, 1, 36, 1, 17);
    }

    /** Окно 17 на 20 с тонкой рамой и косыми бликами. Ноль - верхний край. */
    private void glass(boolean glints) {
        for (int s = -1; s <= 1; s += 2) {
            b(GLASS, s * 8.6F, -19.4F, -0.6F, 0.8F, 19.4F, 0.8F);
        }
        b(GLASS, 0, -0.8F, -0.6F, 17, 0.8F, 0.8F);
        b(GLASS, 0, -19.4F, -0.6F, 17, 0.8F, 0.8F);
        if (glints) { // пиксельная лесенка, как на ванильном стекле
            for (int i = 0; i < 4; i++) {
                b(GLASS, -6.6F + i, -6 + i, -0.6F, 1, 1, 0.3F);
            }
            for (int i = 0; i < 3; i++) {
                b(GLASS, 4.4F + i, -17.4F + i, -0.6F, 1, 1, 0.3F);
            }
        }
    }

    /** Ракетница в плече: крышка сдвигается, пакет из трёх труб поднимается. */
    private void pod(int s, float up) {
        push();
        move(s * 15.4F, 38.8F, -2);
        b(SHADOW, 0, 0, 0, 7, 1.2F, 8);
        if (up > 0.02F) {
            float k = Math.min(1, up);
            b(IRON, 0, -4.6F + 6 * k, 0, 6, 5, 7);
            for (int i = 0; i < 3; i++) {
                cyl(BLACK, 0, 0.2F + 6 * k, -2.2F + i * 2.2F, 1, 0.4F, 'y');
                cyl(HEART, 0, 0.1F + 6 * k, -2.2F + i * 2.2F, 0.5F, 0.6F, 'y');
            }
        }
        b(IRON, s * 5 * Math.min(1, up), 1, 0, 5.4F, 0.8F, 6.4F);
        pop();
    }

    // ---------- Ноги: чем отличаются от обычных ----------

    /** Пружинная голень вместо поршней: витки сжимаются, когда нога гнётся. squeeze 0..1. */
    final void springShin(float l, float squeeze) {
        float top = -1.6F - 1.8F * squeeze;
        float low = -l + 0.8F;
        cyl(SHADOW, 0, low, 4.4F, 0.8F, top - low + 1, 'y');
        cyl(WARN, 0, top, 4.4F, 2.7F, 1, 'y');
        cyl(SHADOW, 0, low - 0.6F, 4.4F, 2.7F, 1, 'y');
        int coils = 5;
        float pitch = (top - low - 0.4F) / coils;
        for (int i = 0; i < coils; i++) {
            at(0, low + 0.5F + pitch * i, 4.4F, 7, 0, 0);
            cyl(i % 2 == 0 ? STEEL : GREY, 0, 0, 0, 2.2F, pitch * 0.62F, 'y');
            pop();
        }
    }

    /** Рессора под пяткой: ступня стоит на носке. */
    final void springFoot() {
        at(0, 2.2F, 3, 24, 0, 0);
        b(STEEL, 0, 0, 2.4F, 4.4F, 0.9F, 7);
        pop();
        b(GREY, 0, 0, 7.6F, 5, 1, 3);
    }

    /** Накладки и толстый поршень снаружи голени. */
    final void heavyShin(int s) {
        b(IRON, s * 4.8F, -9.6F, -0.6F, 1.8F, 10.6F, 7);
        b(SHADOW, s * 5.6F, -8, -0.6F, 0.8F, 6, 3.6F);
        b(IRON, 0, -9.8F, -5.6F, 7.4F, 6, 1.8F);
        b(WARN, 0, -5.4F, -6.6F, 4.4F, 1, 0.6F);
        cyl(STEEL, -s * 4.6F, -9.4F, 2.4F, 0.9F, 9, 'y');
        cyl(COPPER, -s * 4.6F, -5, 2.4F, 1.5F, 5, 'y');
    }

    /** Широкая подошва и упоры по бокам: down 0..1 - вбиты в землю. */
    final void heavyFoot(float down) {
        b(SHADOW, 0, 0, 0, 11, 1.6F, 12.4F);
        for (int i = -1; i <= 1; i += 2) {
            at(i * 5.2F, 2.2F, 1.6F, 0, 0, i * (168 - 118 * down));
            b(GREY, 0, -5.4F * (0.6F + 0.4F * down), 0, 1.6F, 5.4F * (0.6F + 0.4F * down), 3.4F);
            b(STEEL, 0, -6.2F * (0.6F + 0.4F * down), 0, 1, 1.6F, 2);
            pop();
        }
    }

    /** Накладка на бедро тяжёлой ноги. */
    final void heavyThigh(int s) {
        b(IRON, s * 1, -8.2F, -4.6F, 5.6F, 6, 1.6F);
        b(IRON, s * 5, -7, -0.6F, 1.6F, 6.4F, 6.4F);
    }

    /** Рычаг в руке пилота: ноль у пола кабины, lean - наклон вперёд в градусах. */
    /** Пластинка на пульте: выезжает и крутится, пока в машине играет музыка. */
    final void record(float y, float z, float time, float music) {
        if (music < 0.02F) {
            return;
        }
        at(0, y + music * 1.4F, z, 14, time * 9, 0);
        cyl(BLACK, 0, 0, 0, 2.8F, 0.5F, 'y');
        cyl(BUTTON, 0, 0.3F, 0, 1.1F, 0.5F, 'y');
        b(WARN, 1.9F, 0.3F, 0, 1, 0.3F, 0.5F);
        pop();
    }

    final void lever(float x, float y, float z, float lean) {
        at(x, y, z, -lean, 0, 0);
        b(SHADOW, 0, 0, 0, 0.9F, 4.6F, 0.9F);
        b(BUTTON, 0, 4.4F, 0, 1.7F, 1.7F, 1.7F);
        pop();
        b(BLACK, x, y - 0.8F, z, 2.4F, 1.2F, 2.4F);
    }
}
