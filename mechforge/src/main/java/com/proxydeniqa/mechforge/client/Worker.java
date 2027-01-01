package com.proxydeniqa.mechforge.client;

/**
 * Рабочий: экзоскелет в 4 блока с открытой кабиной. Формы перенесены из mechforge_refs/ref3.py, числа те же.
 * Единица здесь - 1/16 блока (см. Build.pixel), поэтому на неё приходится один пиксель текстуры: grain = 2.
 * b(материал, середина x, низ y, середина z, ширина, высота, глубина). Не зависит от Minecraft.
 */
abstract class Worker extends Decor {
    /** Некрашеное железо: красится бронёй. */
    static final Mat IRON = new Mat(128, 0, 16, 16, 1, 0, 8);
    /** Оно же темнее: пальцы, когти, рога. */
    static final Mat GREY = new Mat(128, 16, 16, 16, 1, 0, 8);
    static final Mat SHADOW = new Mat(128, 32, 16, 16, 0, 0, 8);
    static final Mat BLACK = new Mat(128, 48, 16, 16, 0, 0, 8);
    /** Медные трубки: красятся вставками. */
    static final Mat COPPER = new Mat(128, 64, 16, 16, 2, 0, 8);
    static final Mat WOOD = new Mat(128, 80, 16, 16, 0, 0, 8);
    static final Mat WARN = new Mat(128, 96, 8, 8, 0, 0);
    static final Mat WOOL = new Mat(136, 96, 8, 8, 0, 0);
    static final Mat BAND = new Mat(144, 96, 8, 8, 0, 0);
    static final Mat BONE = new Mat(152, 96, 8, 8, 0, 0);
    static final Mat BUTTON = new Mat(160, 96, 8, 8, 0, 0);
    /** Свет фар: тёплый, от неона не зависит. OFF - та же фара без питания. */
    static final Mat LAMP = new Mat(168, 96, 8, 8, 0, 1);
    static final Mat LAMP_OFF = new Mat(176, 96, 8, 8, 0, 0);
    /** Жар в горле дракона: кромка и середина. */
    static final Mat FIRE = new Mat(184, 96, 8, 8, 0, 1);
    static final Mat BLAZE = new Mat(192, 96, 8, 8, 0, 1);

    Worker(Sink sink) {
        super(sink);
    }

    // ---------- Кирпичики, как в ref3.py ----------

    final void b(Mat mat, float cx, float y, float cz, float w, float h, float d) {
        box(mat, cx - w / 2, y, cz - d / 2, cx + w / 2, y + h, cz + d / 2);
    }

    /** Сдвиг и поворот в том же порядке, что в эскизе. Закрывать pop(). */
    final void at(float x, float y, float z, float rx, float ry, float rz) {
        push();
        move(x, y, z);
        turnZ(rz);
        turnY(ry);
        turnX(rx);
    }

    /** Восьмигранный цилиндр: r - до плоской грани. axis: 'x', 'y' или 'z', растёт в плюс. */
    final void cyl(Mat mat, float x, float y, float z, float r, float h, char axis) {
        cone(mat, x, y, z, r, r, h, axis);
    }

    final void cone(Mat mat, float x, float y, float z, float r0, float r1, float h, char axis) {
        at(x, y, z, axis == 'z' ? 90 : 0, 0, axis == 'x' ? -90 : 0);
        prism(mat, 0, h, r0 * 1.0824F, r1 * 1.0824F, 8);
        pop();
    }

    /** Янтарные метки уровня: на одну меньше, чем уровень. */
    final void pips(int level, float x, float y, float z) {
        for (int i = 1; i < level; i++) {
            b(WARN, x + (i - level / 2F) * 1.8F, y, z, 1.2F, 1.2F, 0.6F);
        }
    }

    // ---------- Торс. Ноль в поясе ----------

    /** Таз двуногого. */
    final void workerHips() {
        b(BLACK, 0, -2, 1, 14, 5, 9);
        b(IRON, 0, -4, -4.6F, 6.6F, 6, 2);
        b(WARN, 0, -2.6F, -5.9F, 3, 2.6F, 0.8F);
        for (int s = -1; s <= 1; s += 2) {
            at(s * 6.4F, 1, -3.4F, -12, 0, s * 8);
            b(IRON, 0, -6, 0, 5, 6, 2);
            pop();
            cyl(COPPER, s * 5, 0, 5.4F, 1.1F, 6, 'y');
        }
    }

    /** hatch - поручень откинут, power - горят ли фары, heart - свет ядра за решёткой. */
    final void workerTorso(int level, int motor, float hatch, float power, float time) {
        b(SHADOW, 0, 2, 5.4F, 17, 25, 5); // спинка
        b(WOOL, 0, 6, 2.6F, 9, 18, 1);
        for (int s = -1; s <= 1; s += 2) {
            at(s * 7.6F, 1.6F, 0, 0, 0, -s * 13);
            b(IRON, 0, 0, 1.4F, 3.6F, 24, 12);
            b(IRON, s * 1.6F, 3, 1.6F, 2.6F, 9, 8.6F);
            b(SHADOW, s * 1.6F, 14, 1.6F, 2.4F, 7, 8.6F);
            for (int i = 0; i < 3; i++) {
                b(BLACK, s * 2.8F, 15 + i * 2, 1.6F, 0.8F, 1, 7.4F);
            }
            b(GREY, -s * 0.4F, 1, -5.2F, 1.8F, 22, 1.6F);
            cyl(COPPER, s * 3.4F, 5, -3.4F, 1, 15, 'y');
            pop();
            // Фары.
            b(IRON, s * 10, 18.6F, -5, 7.4F, 7.5F, 4);
            cyl(SHADOW, s * 10, 22.3F, -7.8F, 2.9F, 1.6F, 'z');
            cyl(power > 0.3F ? LAMP : LAMP_OFF, s * 10, 22.3F, -8.3F, 2.1F, 1, 'z');
            at(s * 10, 25.4F, -6.6F, -12, 0, 0);
            b(SHADOW, 0, 0, -1, 6.4F, 1, 4);
            pop();
            // Выхлоп мотора за плечами: турбина с кольцом, реактор светится.
            cyl(SHADOW, s * 11, 15, 8.2F, motor == 0 ? 1.2F : 1.7F, 17, 'y');
            cyl(motor == 0 ? COPPER : motor == 1 ? WARN : GREY, s * 11, 27, 8.2F, motor == 0 ? 1.6F : 2.2F, 1.6F, 'y');
            cyl(motor == 2 ? HEART : BLACK, s * 11, 31.8F, 8.2F, motor == 0 ? 0.8F : 1.2F, 0.4F, 'y');
        }
        // Поручень с решёткой: при посадке откидывается вперёд и вниз.
        at(0, 1.4F, -5, -100 * hatch, 0, 0);
        b(IRON, 0, 0, -1, 13, 4.4F, 4);
        b(IRON, 0, 3.8F, -1.6F, 15, 3, 3.2F);
        for (int i = 0; i < 4; i++) {
            b(BLACK, -3 + i * 2, 0.6F, -3.2F, 1, 2.8F, 0.6F);
            b(HEART, -3 + i * 2, 1.2F, -3.35F, 0.4F, 1.6F, 0.5F);
        }
        pips(level, 0, 4.6F, -3.3F);
        pop();
        // Балка плеч и ворот.
        b(IRON, 0, 26, 1, 27, 3.6F, 13.4F);
        b(IRON, 0, 29.2F, 2, 18, 2, 10);
        b(SHADOW, 0, 25, -5.4F, 12.6F, 1.8F, 2);
        at(0, 28.4F, -5, -16, 0, 0);
        b(IRON, 0, 0, -3, 12, 1, 6);
        pop();
    }

    /** Подножка: на ней пилот поднимается с земли. Верх в нуле. */
    final void workerStep() {
        b(SHADOW, 0, -1.4F, 0, 11, 1.4F, 10);
        b(WARN, 0, -1.6F, -5, 11.4F, 1.4F, 0.8F);
        for (int s = -1; s <= 1; s += 2) {
            b(GREY, s * 5.4F, -0.4F, 0, 1, 1, 10);
        }
    }

    // ---------- Сундук на спине. Ноль - крепление, назад +z ----------

    /** lid 0..1 - крышка, full - внутри что-то лежит. */
    final void chest(float lid, boolean full, float power) {
        b(SHADOW, 0, -1, 1.4F, 13, 15, 3);
        b(SHADOW, 0, -2.4F, 7, 17, 2, 11);
        b(WOOD, 0, -0.4F, 7.6F, 14, 8, 10.6F);
        b(BLACK, 0, 7, 7.6F, 12.4F, 0.8F, 9);
        if (full && lid > 0.03F) {
            at(-4, 6.6F, 5, 0, 30, 0);
            b(WARN, 0, 0, 0, 2.6F, 2.2F, 2.6F);
            pop();
            at(-1.6F, 6.6F, 9, 0, 30, 0);
            b(COPPER, 0, 0, 0, 2.6F, 2.2F, 2.6F);
            pop();
            at(2, 6.6F, 6, 0, 30, 0);
            b(STEEL, 0, 0, 0, 2.6F, 2.2F, 2.6F);
            pop();
            at(4.4F, 6.6F, 9.6F, 0, 30, 0);
            b(BUTTON, 0, 0, 0, 2.6F, 2.2F, 2.6F);
            pop();
        }
        at(0, 7.7F, 2.4F, -62 * lid, 0, 0);
        b(WOOD, 0, 0, 5.2F, 14.2F, 4.6F, 10.8F);
        for (int s = -1; s <= 1; s += 2) {
            b(SHADOW, s * 5.4F, -0.1F, 5.2F, 1.6F, 5, 11.2F);
        }
        b(BONE, 0, -1.8F, 10.8F, 2, 3.4F, 1);
        pop();
        for (int s = -1; s <= 1; s += 2) {
            b(SHADOW, s * 5.4F, -0.6F, 7.6F, 1.6F, 8.2F, 11);
            b(GREY, s * 7.4F, 2, 7.6F, 1, 2, 5);
        }
        // Скатка под сундуком и фонарь сбоку.
        cyl(WOOL, -7, -4.6F, 8, 2.2F, 14, 'x');
        cyl(BAND, -4.6F, -4.6F, 8, 2.5F, 1.2F, 'x');
        cyl(BAND, 3.4F, -4.6F, 8, 2.5F, 1.2F, 'x');
        b(SHADOW, 9.8F, 4, 5, 0.8F, 4, 0.8F);
        b(SHADOW, 8.6F, 6.6F, 5, 3.2F, 0.8F, 0.8F);
        b(power > 0.3F ? LAMP : LAMP_OFF, 9.8F, -1, 5, 3, 4, 3);
        b(BLACK, 9.8F, -1.7F, 5, 3.6F, 1, 3.6F);
        b(BLACK, 9.8F, 2.8F, 5, 3.6F, 1.2F, 3.6F);
    }

    // ---------- Голова дракона. Ноль - верх шеи, поворот уже сделан ----------

    /** open 0..1 - челюсть, heat 0..1 - жабры краснеют и в горле разгорается луч. */
    final void workerDragon(int level, float open, float heat, float power) {
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 3; i++) {
                at(s * 3.6F, -0.6F + i * 1.5F, 4 + i * 0.9F, 0, s * (18 + 14 * heat), 0);
                b(heat > 0.25F + i * 0.2F ? FIRE : COPPER, s * 1.2F, 0, 0, 2.6F, 0.8F, 5);
                pop();
            }
        }
        b(IRON, 0, 2, 2.5F, 8.4F, 6, 7.5F);
        b(IRON, 0, 7.6F, 3.4F, 5.4F, 1.6F, 6.6F);
        b(SHADOW, 0, 8.8F, 4.4F, 1.8F, 1.6F, 5);
        b(IRON, 0, 4, -3.6F, 6.8F, 3.6F, 5.4F);
        b(IRON, 0, 4, -8, 5.2F, 2.7F, 4.2F);
        b(SHADOW, 0, 6.6F, -6.4F, 2, 1, 6);
        b(SHADOW, 0, 3.1F, -5, 5.6F, 1.1F, 9);
        pips(level, 0, 8.2F, 0);
        for (int s = -1; s <= 1; s += 2) {
            at(s * 3.3F, 6.6F, -2.6F, 9, 0, -s * 16); // надбровье
            b(IRON, 0, 0, 0, 3.2F, 1.6F, 6);
            pop();
            b(NEON, s * 3.1F, 5.1F, -3.7F, 1.4F, 1.5F, 3);
            b(BLACK, s * 1.5F, 5.3F, -10, 1, 0.9F, 0.6F);
            for (int i = 0; i < 3; i++) {
                b(BONE, s * 2.3F, 1.9F, -9.2F + i * 2.3F, 0.9F, 1.5F, 0.9F);
            }
            cyl(SHADOW, s * 4.2F - 0.9F, 3, 1.4F, 2.1F, 1.8F, 'x');
            cyl(GREY, s * 4.9F - 0.5F, 3, 1.4F, 1, 1.2F, 'x');
            float horn = 1 + 0.1F * (level - 1); // рога растут с уровнем
            at(s * 3, 8, 5, 46, 0, -s * 20);
            b(SHADOW, 0, 0, 0, 2.4F, 4 * horn, 2.4F);
            at(0, 4 * horn, 0, 16, 0, 0);
            b(GREY, 0, -0.4F, 0, 1.9F, 4 * horn, 1.9F);
            at(0, 4 * horn - 0.4F, 0, 14, 0, 0);
            b(IRON, 0, -0.4F, 0, 1.2F, 3.6F * horn, 1.2F);
            pop();
            pop();
            pop();
        }
        at(0, 2.6F, 1.4F, -3 - 25 * open, 0, 0);
        b(IRON, 0, -1.8F, -4.6F, 6, 1.8F, 9.4F);
        b(SHADOW, 0, -2.3F, -3, 4, 0.8F, 7);
        for (int s = -1; s <= 1; s += 2) {
            b(BONE, s * 2.4F, -0.2F, -8.6F, 0.9F, 1.6F, 0.9F);
            b(BONE, s * 2.4F, -0.2F, -6, 0.9F, 1.2F, 0.9F);
        }
        pop();
        b(BLACK, 0, 0.7F, -1.4F, 4, 2.6F, 3);
        if (power > 0.3F && open > 0.08F) {
            cyl(FIRE, 0, 1.9F, -2.9F, 1.2F + 0.5F * heat, 1, 'z');
            cyl(BLAZE, 0, 1.9F, -3.2F, 0.7F + 0.6F * heat, 1, 'z');
        }
    }

    // ---------- Руки: висят вниз ----------

    /** Наплечник: ноль в плечевом суставе. */
    final void workerShoulder(int level, int s) {
        cyl(SHADOW, -s * 4 - 1.5F, 0, 0, 4.2F, 3, 'x');
        b(IRON, 0, -1.4F, 0, 10, 6, 11);
        b(IRON, s * 0.8F, 4.4F, 0, 8, 2.2F, 9);
        b(SHADOW, s * 1.4F, 6.4F, 0, 4, 1, 6);
        at(s * 3.6F, -2, 0, 0, 0, s * 14);
        b(IRON, 0, -4, 0, 4, 5.4F, 12);
        pop();
        b(WARN, s, 1, -5.8F, 5, 1.4F, 0.7F);
        for (int q = -1; q <= 1; q += 2) {
            b(SHADOW, s * 4, 3.4F, q * 4.6F, 1.4F, 1.4F, 1.4F);
        }
        pips(level, s * 0.6F, 2.8F, -5.6F);
    }

    /** Плечо до локтя: 9 единиц вниз. */
    final void workerUpper() {
        b(BLACK, 0, -8, 0, 4.8F, 8, 4.8F);
        cyl(STEEL, 0, -7, 3.2F, 1, 6, 'y');
        cyl(COPPER, 0, -4, 3.2F, 1.5F, 4, 'y');
    }

    final void workerElbow() {
        cyl(SHADOW, -3.1F, 0, 0, 3.1F, 6.2F, 'x');
        cyl(GREY, -3.6F, 0, 0, 1.6F, 7.2F, 'x');
    }

    /** Предплечье кулака с поршнями. out - на сколько они выдвинуты. Запястье на -12 - out. */
    final void workerFist(float out) {
        b(SHADOW, 0, -12, 0, 6, 11, 6);
        b(IRON, 0, -7.6F, 0, 9, 5.6F, 9.4F);
        b(IRON, 0, -11.4F, 0, 10, 4, 10.4F);
        b(WARN, 0, -7, -4.9F, 5, 3.6F, 0.8F);
        for (int s = -1; s <= 1; s += 2) {
            cyl(STEEL, s * 2.8F, -12 - out, 2, 1, out + 1, 'y');
            cyl(STEEL, s * 2.8F, -12 - out, -2, 1, out + 1, 'y');
            b(SHADOW, s * 5.3F, -10.4F, 0, 1, 6.6F, 3);
        }
    }

    /** Кисть: запястье в нуле. grip 0..1 - пальцы сжаты. */
    final void workerHand(int s, float grip) {
        b(SHADOW, 0, -1.6F, 0, 8, 2, 8.6F);
        b(IRON, 0, -5.8F, 0.6F, 8, 4.4F, 7.4F);
        for (int i = 0; i < 4; i++) {
            at(-3 + i * 2, -5, -2, -55 * (1 - clamp01(grip)), 0, 0);
            b(GREY, 0, -2.4F, -0.6F, 1.8F, 5, 3.6F);
            b(GREY, 0, -2.8F, 2.2F, 1.8F, 2, 3);
            pop();
        }
        at(-s * 4.4F, -2.4F, -2, -20, 0, 0);
        b(GREY, 0, -3.6F, 0, 1.8F, 4.4F, 2.4F);
        pop();
    }

    /** Бур: spin - поворот коронки в градусах. */
    final void workerDrill(int level, int s, float spin) {
        b(SHADOW, 0, -6, 0, 6, 5, 6);
        cyl(IRON, 0, -9.6F, 0, 5.2F, 5.4F, 'y');
        cyl(WARN, 0, -11, 0, 5.7F, 1.8F, 'y');
        cyl(BLACK, 0, -12.4F, 0, 4.6F, 1.6F, 'y');
        at(s * 5.4F, -7, 0, 0, 0, s * 20); // выброс породы
        b(COPPER, 0, -2, 0, 3, 5, 4.6F);
        pop();
        cyl(SHADOW, s * 5.6F, -3, 2.6F, 1, 4, 'y');
        push();
        turnY(spin);
        float k = 1 + 0.04F * (level - 1); // коронка толще с уровнем
        for (int i = 0; i < 8; i++) {
            float r = (4.6F - i * 0.56F) * k;
            cone(i % 2 == 0 ? STEEL : GREY, 0, -14 - i * 1.55F, 0, r - 0.3F, r, 1.65F, 'y');
        }
        for (int i = 0; i < 20; i++) {
            push();
            turnY(i * 40);
            b(STEEL, (4.5F - i * 0.21F) * k, -13.2F - i * 0.6F, 0, 1.5F, 1.2F, 1.9F);
            pop();
        }
        pop();
    }

    // ---------- Ноги ----------

    /** Бедро: ноль в тазу, колено на -l. */
    final void workerThigh(int s, float l) {
        cyl(SHADOW, -4, 0, 0, 4, 8, 'x');
        cyl(COPPER, s * 4.4F - 0.6F, 0, 0, 2.2F, 1.2F, 'x');
        b(BLACK, 0, -l, 0, 5, l, 5);
        b(IRON, s * 0.8F, -7.4F, -1, 6.8F, 7, 6.6F);
        b(IRON, s * 3.4F, -6, -1, 2.4F, 4.4F, 4.4F);
    }

    /** Голень: ноль в колене, вниз до щиколотки l. */
    final void workerShin(int level, float l, boolean pistons) {
        cyl(SHADOW, -3.5F, 0, 0, 3.1F, 7, 'x');
        b(IRON, 0, -2.8F, -3.8F, 5, 5.8F, 2);
        b(WARN, 0, -1, -4.9F, 2.6F, 2, 0.8F);
        b(BLACK, 0, -l, 0, 4.6F, l, 4.6F);
        for (int i = -1; pistons && i <= 1; i += 2) {
            cyl(STEEL, i * 1.6F, -8, 3.4F, 0.8F, 7, 'y');
            cyl(COPPER, i * 1.6F, -4, 3.4F, 1.3F, 4, 'y');
        }
        b(IRON, 0, -6.6F, -0.8F, 7.2F, 3.8F, 6.8F);
        b(IRON, 0, -9.4F, -0.8F, 9, 3.6F, 8.4F);
        b(SHADOW, 0, -9.2F, -5.2F, 4, 2.6F, 0.8F);
        pips(level, 0, -5.4F, -4.4F);
    }

    /** Ступня: подошва в нуле. heel - обычная пятка, у пружинных ног вместо неё рессора. */
    final void workerFoot(boolean heel) {
        cyl(SHADOW, -3.6F, 1.6F, 0.6F, 2.2F, 7.2F, 'x');
        b(SHADOW, 0, 0, 0.4F, 8.4F, 2.4F, 9);
        for (int i = -1; i <= 1; i += 2) {
            b(IRON, i * 2.5F, 0.05F, -5.6F, 4, 2.85F, 5);
            b(GREY, i * 2.5F, 0, -8.6F, 3, 1.8F, 1.6F);
        }
        if (heel) {
            b(IRON, 0, 0.05F, 6, 5, 2.4F, 3.4F);
        }
    }
}
