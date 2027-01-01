package com.proxydeniqa.deepwell.land;

import static com.proxydeniqa.deepwell.land.Edge.noise;
import static com.proxydeniqa.deepwell.land.Edge.step;

import java.io.IOException;
import java.io.InputStream;

/**
 * Вход в бездну на острове Деницы: форма дыры на месте озера. Почти отвесные стены от берега до дна. Без Minecraft.
 * Берег лежит в deepwell_pit.bin (снят с её карты, tools/deep/pit/mask.py): на каждый столбец расстояние до берега, внутри больше нуля.
 */
public final class Pit {
    /** Угол и размер карты берега, середина дыры. */
    public static final int X0 = -240, Z0 = -56, W = 288, L = 248, MID_X = -98, MID_Z = 63;
    /** RIM - прежняя вода, TOP - выше не копаем, DARK - чёрная гладь внизу, GO - ниже этого забирает слой 1. */
    public static final int RIM = 62, TOP = 76, DARK = -57, GO = -51;
    /** Тропа начинается здесь и за TURN оборота доходит до восточного пляжа: только оттуда можно пешком выйти на остров. */
    private static final double FOOT = -46, RISE = (RIM + 1 - FOOT), TURN = 0.8, FROM = 1.14;
    private static final byte[] SHORE = read();

    private static byte[] read() {
        try (InputStream in = Pit.class.getResourceAsStream("/deepwell_pit.bin")) {
            return in.readAllBytes();
        } catch (IOException | NullPointerException e) {
            throw new IllegalStateException("deepwell_pit.bin", e);
        }
    }

    /** Блоков до берега: внутри больше нуля, снаружи меньше, дальше 9 не считаем. */
    public static double shore(int x, int z) {
        int a = x - X0, b = z - Z0;
        return a < 0 || b < 0 || a >= W || b >= L ? -10 : ((SHORE[a * L + b] & 255) - 20) / 2.0;
    }

    /** Доля оборота вокруг середины от начала тропы, 0..1. */
    private static double around(double x, double z) {
        double t = (Math.atan2(z - MID_Z, x - MID_X) - FROM) / (2 * Math.PI);
        return t - Math.floor(t);
    }

    /** Насколько стена выступает от берега внутрь на этой высоте. Целые полки шириной до 7 - тропа и уступы. */
    static double wall(int x, int y, int z) {
        double rough = 1.4 + 1.5 * noise(x / 11.0 + y * 0.09, z / 11.0 - y * 0.12, 911) + 0.8 * noise(x / 4.0, z / 4.0 + y * 0.3, 912) + 3 * step(10, -57, y);
        double at = around(x, z);
        // тропа: полка шесть блоков, снизу подпёрта скосом
        double floor = FOOT + RISE * at / TURN, under = Math.floor(floor) - y;
        if (at < TURN && under >= 0 && under < 6) {
            rough = Math.max(rough, 8.6 - Math.max(0, under - 2) * 1.8 + noise(x / 5.0, z / 5.0, 913));
        }
        if (at < TURN && under < 0 && under > -9) {
            return Math.min(rough, 2.2); // над тропой ничего не нависает
        }
        // уступы для робота: три дороги вокруг стены, каждый следующий на 4 блока выше и на прыжок в сторону
        for (int way = 0; way < 3; way++) {
            double s = (at + way / 3.0 + 0.16) % 1 * 88;
            int k = (int) Math.floor(s);
            double low = -50 + 4 * k - y;
            if (k < 28 && low >= 0 && low < 3) {
                rough = Math.max(rough, 7.4 - low * 1.7 + 1.2 * noise(x / 4.0, z / 4.0, 914 + k));
            }
        }
        return rough;
    }

    /** Пусто ли здесь: внутри дыры, не выступ. */
    public static boolean open(int x, int y, int z) {
        double shore = shore(x, z);
        return shore > 0 && shore > (y > RIM ? 0 : wall(x, y, z));
    }

    /** Внутренность дыры для перехода и темноты. */
    public static boolean inside(double x, double y, double z) {
        return y < RIM && shore((int) Math.floor(x), (int) Math.floor(z)) > 0;
    }

    /** Идёт ли под этим местом берега тропа. */
    public static boolean trail(int x, int z) {
        return around(x, z) < TURN + 0.03;
    }

    /** Начало тропы внизу: сюда выходят из слоя 1. {x, y ног, z, поворот}. */
    public static double[] foot() {
        double a = FROM + 0.035 * 2 * Math.PI;
        for (double r = 150; r > 20; r -= 0.5) {
            int x = (int) Math.floor(MID_X + Math.cos(a) * r), z = (int) Math.floor(MID_Z + Math.sin(a) * r);
            if (shore(x, z) >= 5.4) {
                return new double[] {x + 0.5, Math.floor(FOOT + RISE * around(x, z) / TURN) + 1, z + 0.5, Math.toDegrees(a) + 0};
            }
        }
        throw new IllegalStateException();
    }

    private Pit() {}
}
