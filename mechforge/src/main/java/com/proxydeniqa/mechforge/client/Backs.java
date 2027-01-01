package com.proxydeniqa.mechforge.client;

/**
 * Спина: Ранец, Винт, Крылья, Хвост-инструмент, и рука-крюк с кошкой. Формы из mechforge_refs/ref3.py (b_*, a_hook), хвост свой в том же стиле.
 * Ноль на спине у пояса, назад +Z. open 0..1 - летит, s - сторона. Сундук лежит в Worker.
 */
abstract class Backs extends Hands {
    Backs(Sink sink) {
        super(sink);
    }

    // ---------- Ранец ----------

    /** Плита с насосом, на которой держатся оба бака. */
    final void jetPlate(int level, float power) {
        b(SHADOW, 0, 3, 1.6F, 10, 11, 3);
        b(IRON, 0, 5, 3.4F, 4, 7, 2.4F);
        cyl(COPPER, 0, 10, 4, 1.7F, 1.6F, 'z');
        cyl(power > 0.3F ? LAMP : LAMP_OFF, 0, 10, 4.8F, 1.1F, 1.2F, 'z');
        pips(level, 0, 6, 4.7F);
    }

    /** Бак с соплом: в полёте отходит от спины, сопло доворачивает по ходу. thrust 0..1 - длина огня. Возвращает срез сопла. */
    final float[] jetTank(int s, float open, float tip, float thrust, float time) {
        at(s * (6.2F + 1.6F * open), 0, 5 + 0.8F * open, tip, 0, s * 9);
        cyl(IRON, 0, 1, 0, 4, 12, 'y');
        cyl(SHADOW, 0, 4, 0, 4.35F, 1.3F, 'y');
        cyl(SHADOW, 0, 10, 0, 4.35F, 1.3F, 'y');
        cyl(IRON, 0, 13, 0, 3.1F, 1.8F, 'y');
        cyl(SHADOW, 0, 14.8F, 0, 1.9F, 1.6F, 'y');
        bit(COPPER, -s * 3, 7, 0, 0, 0, 0, 0, 0, 2.8F, 1.2F, 5, 1.2F);
        for (int i = 0; i < 2; i++) { // стабилизатор с жёлтой меткой
            bit(i == 0 ? IRON : WARN, s * 4, 1, 1, 0, 0, -s * 14, i == 0 ? s * 1.6F : s * 2.6F, i == 0 ? 0 : -2, 0, i == 0 ? 4 : 2.4F, i == 0 ? 6 : 3, 1);
        }
        at(0, 0, 0, tip * 0.8F, 0, 0);
        cyl(BLACK, 0, -0.8F, 0, 2.6F, 2, 'y');
        cyl(GREY, 0, -2.6F, 0, 3.2F, 2, 'y');
        cyl(SHADOW, 0, -4, 0, 3.8F, 1.7F, 'y');
        cyl(thrust > 0.04F ? NEON : LAMP_OFF, 0, -4.2F, 0, 2.7F, 0.6F, 'y');
        if (thrust > 0.04F) {
            float beat = thrust * (0.92F + 0.08F * sin(time * 2.7F + s));
            cyl(NEON, 0, -4 - 2.8F * beat, 0, 2.7F, 2.8F * beat, 'y');
            cyl(FIRE, 0, -4 - 6.4F * beat, 0, 1.9F, 3.8F * beat, 'y');
            cyl(BLAZE, 0, -4 - 9.6F * beat, 0, 1, 3.4F * beat, 'y');
        }
        float[] end = point(0, -5, 0);
        pop();
        pop();
        return end;
    }

    // ---------- Винт ----------

    /** Мотор, мачта и втулка. Мачта выше головы, чтобы лопасти её не задели. */
    final void rotorBody(int level, float mast, float power, float effort) {
        b(SHADOW, 0, 2, 2.6F, 10, 10, 5);
        b(IRON, 0, 3, 4, 8, 8, 5);
        for (int i = 0; i < 3; i++) { // щели мотора: чем больше тяга, тем больше светится
            b(lit(effort, i, 3) && power > 0.3F ? FIRE : BLACK, 0, 4.4F + 2 * i, 6.6F, 5, 1, 0.6F);
        }
        pips(level, 0, 3.4F, 6.6F);
        cyl(GREY, 0, 11.4F, 4, 2.6F, 3, 'y');
        cyl(SHADOW, 0, 14, 4, 1.5F, mast - 13, 'y');
        cyl(COPPER, 0, (15 + mast) / 2, 4, 2.3F, 1.4F, 'y');
        cyl(GREY, 0, mast, 4, 3.2F, 1.6F, 'y');
        cyl(COPPER, 0, mast + 1.6F, 4, 2.3F, 1.6F, 'y');
        cyl(SHADOW, 0, mast + 3, 4, 1.2F, 1.4F, 'y');
    }

    /** Медный бак и распорка своей стороны. */
    final void rotorTank(int s) {
        cyl(COPPER, s * 6.6F, 1.6F, 3.6F, 2.3F, 9, 'y');
        cyl(SHADOW, s * 6.6F, 4, 3.6F, 2.6F, 1, 'y');
        cyl(SHADOW, s * 6.6F, 8, 3.6F, 2.6F, 1, 'y');
        bit(GREY, s * 4, 11, 4, 0, 0, s * 21, 0, 0, 0, 1.2F, 10, 1.2F);
    }

    /** Две лопасти этой стороны. На земле стоят и чуть свисают, в полёте их поднимает вращение. */
    final void rotorBlades(int s, float mast, float open, float spin) {
        for (int i = 0; i < 2; i++) {
            at(0, mast + 0.6F, 4, 0, 20 + spin + (s > 0 ? 0 : 90) + i * 180, 0);
            at(2.4F, 0, 0, 0, 0, mix(-18, 4, open));
            b(SHADOW, 1.8F, -0.8F, 0, 4, 1.4F, 2);
            bit(IRON, 11, -0.6F, 0, 14, 0, 0, 0, 0, 0, 16, 0.8F, 4.2F);
            bit(WARN, 20.2F, -0.6F, 0, 14, 0, 0, 0, 0, 0, 2.8F, 0.85F, 4.2F);
            pop();
            pop();
        }
    }

    // ---------- Крылья ----------

    final void wingPlate(int level) {
        b(SHADOW, 0, 4, 1.6F, 7, 11, 3);
        b(IRON, 0, 6, 3.4F, 4, 7, 2);
        pips(level, 0, 7, 4.5F);
    }

    /**
     * Крыло из двух костей, на каждой два ряда перьев. open 0 - сложено за спиной, 1 - летит: перья веером и смотрят назад.
     * flap - взмах, sweep - кончики отведены назад, в градусах. Возвращает конец крыла.
     */
    final float[] wingSide(int s, float open, float flap, float sweep) {
        cyl(SHADOW, s * 4.4F, 13, 0, 2.6F, 4.4F, 'z');
        cyl(COPPER, s * 4.4F, 13, 3.6F, 1.4F, 1.4F, 'z');
        at(s * 4.4F, 13, 2, 0, s * mix(-12, 0, open) - s * sweep * 0.5F * open, 0);
        at(0, 0, 0, -66 * open, 0, 0); // в полёте плоскость крыла ложится по ветру
        // После наклона взмах - это поворот вокруг оси, вдоль которой висят перья.
        at(0, 0, 0, 0, -s * 0.55F * flap * open, s * mix(46, 16, open));
        b(IRON, s * 7, -1.4F, 0, 13, 3, 2.8F);
        cyl(COPPER, s * 6, -2.4F, 1, 0.8F, 2, 'y');
        cyl(SHADOW, s * 13.6F, 0, -1.8F, 2.1F, 3.8F, 'z');
        at(s * 13.6F, 0, 0, 0, -s * 0.5F * flap * open, -s * mix(98, 26, open));
        b(IRON, s * 7, -1.2F, 0, 13, 2.4F, 2.2F);
        b(STEEL, s * 13.6F, -1, 0, 2, 1.8F, 1.6F);
        float shut = 1 - open;
        for (int i = 0; i < 6; i++) { // длинный ряд
            float fan = -6 + i * 11;
            at(s * (1.4F + i * 2.4F), -0.6F, 0.4F + i * 0.05F, 0, 0, s * mix(46 + i * 3, fan, open));
            float l = 16 - i * 0.5F;
            b(i % 2 != 0 ? IRON : GREY, 0, -l, 0, 2.7F, l, 0.8F);
            b(SHADOW, 0, -l - 1.4F, 0, 1.7F, 1.6F, 0.75F);
            pop();
        }
        for (int i = 0; i < 6; i++) { // короткий поверх
            at(s * (1 + i * 2.4F), -0.4F, 1.3F, 0, 0, s * mix(48 + i * 2, -2 + i * 9, open));
            b(i % 2 != 0 ? SHADOW : IRON, 0, -6.4F, 0, 2.6F, 6.4F, 0.8F);
            pop();
        }
        float[] end = point(s * (14 + 12 * open), -14 - 4 * shut, 0);
        pop();
        for (int i = 0; i < 5; i++) {
            at(s * (2.4F + i * 2.5F), -0.8F, 0.3F, 0, 0, -s * mix(46 - i * 3, 16 - i * 2, open));
            b(i % 2 != 0 ? GREY : IRON, 0, -15, 0, 2.8F, 15, 0.8F);
            b(SHADOW, 0, -16.2F, 0, 1.8F, 1.4F, 0.75F);
            pop();
        }
        for (int i = 0; i < 5; i++) {
            at(s * (2.4F + i * 2.5F), -0.6F, 1.3F, 0, 0, -s * mix(44, 12, open));
            b(i % 2 != 0 ? IRON : SHADOW, 0, -6.2F, 0, 2.7F, 6.2F, 0.8F);
            pop();
        }
        pop();
        pop();
        pop();
        return end;
    }

    // ---------- Хвост-инструмент ----------

    static final int LINKS = 6;

    /**
     * Небольшой манипулятор: шесть звеньев на чёрных шарах, на конце клещи с горелкой. Каждое звено выдвигается на штоке, поэтому в ударе хвост длиннее.
     * rise - наклон основания, curl - общий изгиб, sway - увод в стороны у основания, середины и кончика. reach 0..1 - звенья выдвинуты,
     * jaws 0..1 - клещи раскрыты, heat - горелка. Возвращает конец горелки.
     */
    final float[] toolTail(int level, float rise, float curl, float[] sway, float reach, float jaws, float heat, float power) {
        b(SHADOW, 0, 2, 1.6F, 10, 10, 3);
        b(IRON, 0, 3, 3, 7, 8, 2.4F);
        b(WARN, 0, 9.2F, 4.3F, 4, 1, 0.5F);
        pips(level, 0, 3.6F, 4.3F);
        at(0, 6, 4.4F, 90 + rise, 0, 0); // дальше Y вдоль хвоста
        cyl(COPPER, 0, -0.6F, 0, 3.2F, 1.4F, 'y');
        for (int i = 0; i < LINKS; i++) {
            float k = i / (LINKS - 1F);
            turnZ((k < 0.5F ? mix(sway[0], sway[1], k * 2) : mix(sway[1], sway[2], k * 2 - 1)) / LINKS);
            turnX(curl * (0.7F + 0.6F * k) / LINKS);
            float r = mix(2.7F, 1.9F, k);
            float slide = 4.2F * clamp01(reach);
            cyl(BLACK, -r * 0.95F, 0.6F, 0, r * 0.8F, r * 1.9F, 'x');
            b(SHADOW, 0, 0.6F, 0, r * 1.1F, 5.4F, r * 1.1F);
            if (slide > 0.1F) {
                cyl(STEEL, 0, 5, 0, r * 0.5F, slide + 1, 'y');
            }
            b(i % 2 == 0 ? IRON : GREY, 0, 1.6F, 0, r * 1.9F, 3.6F, r * 1.8F);
            b(COPPER, 0, 0.6F, r * 1.05F, 0.9F, 5, 0.8F); // трубка к горелке
            move(0, 5.8F + slide, 0);
        }
        cyl(BLACK, 0, -0.4F, 0, 1.6F, 1.6F, 'y');
        cyl(IRON, 0, 1, 0, 2.9F, 2.6F, 'y');
        cyl(WARN, 0, 1.8F, 0, 3.05F, 0.8F, 'y');
        cyl(COPPER, 0, 3.4F, 0, 1.1F, 2.4F, 'y');
        cyl(heat > 0.1F ? FIRE : SHADOW, 0, 5.6F, 0, 0.8F, 1.2F, 'y');
        if (heat > 0.1F) {
            cyl(BLAZE, 0, 6.8F, 0, 0.4F, 2.4F * heat, 'y');
        }
        b(power > 0.3F ? LAMP : LAMP_OFF, 0, 2, -2.9F, 1.6F, 1.2F, 0.8F);
        for (int s = -1; s <= 1; s += 2) { // клещи
            at(s * 1.9F, 3.2F, 0, 0, 0, -s * mix(14, 52, clamp01(jaws)));
            cyl(GREY, 0, 0, -1.4F, 1.1F, 2.8F, 'z');
            b(STEEL, 0, 0.4F, 0, 1.5F, 4.8F, 2.2F);
            at(0, 5, 0, 0, 0, s * 46);
            b(STEEL, 0, -0.4F, 0, 1.3F, 4.2F, 1.9F);
            b(SHADOW, -s * 0.8F, 1, 0, 0.5F, 2.4F, 1.6F);
            pop();
            pop();
        }
        float[] end = point(0, 8, 0);
        pop();
        return end;
    }

    // ---------- Рука-крюк ----------

    /** Лебёдка на предплечье. wound 1..0 - сколько цепи на барабане, spin - поворот барабана, away - кошка улетела. */
    final float hookArm(int level, float spin, float wound, boolean away, float shut) {
        b(SHADOW, 0, -12, 0, 5.6F, 11, 5.6F);
        b(IRON, -1.6F, -9.4F, 0.4F, 5.4F, 7, 8.6F);
        b(IRON, 0, -12.4F, 0, 7.4F, 3.4F, 7.4F);
        pips(level, -1.6F, -4.6F, -4.1F);
        at(0, -6.4F, 0, spin, 0, 0);
        cyl(GREY, 2, 0, 0, 4.3F, 1, 'x');
        cyl(COPPER, 3, 0, 0, 3.1F, 3.4F, 'x');
        cyl(GREY, 6.2F, 0, 0, 4.3F, 1, 'x');
        cyl(WARN, 7, 0, 0, 1.3F, 0.8F, 'x');
        for (int i = 0; i < 3; i++) { // витки цепи: чем больше выпущено, тем их меньше
            if (wound > i / 3F) {
                cyl(SHADOW, 3.3F + i, 0, 0, 3.4F, 0.6F, 'x');
            }
        }
        for (int i = 0; i < 4; i++) { // болты: по ним видно, что барабан крутится
            at(0, 0, 0, i * 90, 0, 0);
            b(BLACK, 7.2F, 2.2F, 0, 0.7F, 1.2F, 1.2F);
            pop();
        }
        pop();
        cyl(BLACK, 0, -13.6F, 0, 2.6F, 1.4F, 'y');
        if (away) {
            return -14;
        }
        at(0, -14, 0, 0, 0, 0);
        grapple(shut);
        pop();
        return -22;
    }

    /** Кошка: четыре лапы, висит вниз от нуля. shut 1 - лапы сжаты. */
    final void grapple(float shut) {
        cyl(GREY, 0, -4.4F, 0, 1.5F, 4.8F, 'y');
        cyl(SHADOW, 0, -2.4F, 0, 2.3F, 1.4F, 'y');
        for (int a = 45; a < 360; a += 90) {
            at(0, -4, 0, 0, a, 0);
            at(0, 0, -0.8F, mix(62, 34, shut), 0, 0);
            b(STEEL, 0, -5, 0, 1.7F, 5.4F, 1.9F);
            at(0, -5, 0, mix(-66, -40, shut), 0, 0);
            b(STEEL, 0, -4, 0, 1.5F, 4.6F, 1.7F);
            at(0, -4, 0, -46, 0, 0);
            b(STEEL, 0, -3.2F, 0, 1.1F, 3.4F, 1.2F);
            pop();
            pop();
            pop();
            pop();
        }
    }
}
