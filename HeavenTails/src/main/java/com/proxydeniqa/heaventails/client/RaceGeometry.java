package com.proxydeniqa.heaventails.client;

import static com.proxydeniqa.heaventails.client.WingPose.cos;
import static com.proxydeniqa.heaventails.client.WingPose.lerp;
import static com.proxydeniqa.heaventails.client.WingPose.sin;

/** Черты расы: нимб у ангела, рога и живой хвост у дьявола. Не зависит от Minecraft. */
public final class RaceGeometry extends WingBuilder {
    private static final float[] X = {1, 0, 0};
    private static final float[] Y = {0, 1, 0};
    private static final float[] Z = {0, 0, 1};

    private RaceGeometry(Sink sink) {
        super(1, null, sink);
    }

    /**
     * Нимб над головой, координаты головы.
     *
     * @param grow 0 = ещё не появился, 1 = готов
     * @param time возраст игрока в тиках
     * @param rank 1..4: растёт кольцо, на третьем ранге появляется второе, на четвёртом лучи
     */
    public static void halo(float grow, float time, int rank, Sink sink) {
        new RaceGeometry(sink).halo(grow, time, rank);
    }

    /** Рога, координаты головы. */
    public static void horns(float grow, int rank, Sink sink) {
        RaceGeometry geometry = new RaceGeometry(sink);
        geometry.horn(1, grow, rank);
        geometry.horn(-1, grow, rank);
    }

    /** Рука, координаты руки. @param side 1 = левая, -1 = правая */
    public static void arm(boolean devil, int side, float grow, float time, int rank, Sink sink) {
        RaceGeometry geometry = new RaceGeometry(sink);
        if (devil) {
            geometry.claws(side, grow, rank);
        } else if (rank >= 2) {
            geometry.band(side, 6.6F + sin(time * 0.1F + side) * 0.3F, 2.9F, grow);
            if (rank >= 4) {
                geometry.band(side, 4.6F + sin(time * 0.1F + side + 1) * 0.3F, 2.7F, grow);
            }
        }
    }

    /** Нога ангела третьего ранга: кольцо света у щиколотки. */
    public static void leg(float grow, float time, int side, Sink sink) {
        new RaceGeometry(sink).band(0, 9.4F + sin(time * 0.1F + side * 2) * 0.3F, 2.8F, grow);
    }

    /** Квадратное кольцо света вокруг руки или ноги. */
    private void band(float x, float y, float half, float grow) {
        float h = half * grow;
        for (int s = -1; s <= 1; s += 2) {
            box(new float[] {x - h, y, s * h}, X, Y, Z, h * 2, 0.5F, 0.4F, 0, 0, 4, 4, 1, 1, true);
            box(new float[] {x + s * h, y, -h}, Z, Y, X, h * 2, 0.5F, 0.4F, 0, 0, 4, 4, 1, 1, true);
        }
    }

    private void claws(int s, float grow, int rank) {
        for (int i = 0; i < 4; i++) {
            float z = -1.6F + i * 1.07F;
            float length = (1.3F + rank * 0.3F) * grow;
            float[] d = {-s * 0.26F, 0.966F, 0};
            float[] w = {s * 0.966F, 0.26F, 0};
            box(new float[] {s * 2.6F, 9.4F, z}, d, w, Z, length, 0.7F, 0.6F, 8, 0, 4, 4, 1, 0, true);
            box(add(new float[] {s * 2.6F, 9.4F, z}, d, length), d, w, Z, length * 0.6F, 0.4F, 0.35F, 8, 8, 4, 4, 1, 0.8F, false);
        }
        if (rank >= 2) {
            for (int i = 0; i < rank - 1; i++) {
                spike(new float[] {s * 3.0F, 7.6F - i * 1.7F, 0.3F}, s, -0.55F, 1.7F * grow);
            }
        }
        if (rank >= 3) {
            // Наплечные шипы.
            spike(new float[] {s * 2.2F, -2.0F, -0.9F}, s * 0.55F, -0.83F, 2.4F * grow);
            spike(new float[] {s * 2.6F, -1.8F, 1.0F}, s * 0.75F, -0.66F, (rank == 4 ? 3.2F : 2.0F) * grow);
        }
    }

    private void spike(float[] p, float dx, float dy, float length) {
        float inv = 1 / (float) Math.sqrt(dx * dx + dy * dy);
        float[] d = {dx * inv, dy * inv, 0};
        float[] w = {-dy * inv, dx * inv, 0};
        box(p, d, w, Z, length, 0.9F, 0.9F, 8, 0, 4, 6, 1, 0, true);
        box(add(p, d, length), d, w, Z, length * 0.55F, 0.45F, 0.45F, 8, 8, 4, 4, 1, 0.9F, false);
    }

    /** Хвост, координаты туловища. @param motion скорость ходьбы 0..1 */
    public static void tail(float grow, float time, float motion, Sink sink) {
        new RaceGeometry(sink).tail(grow, time, motion);
    }

    private void halo(float grow, float time, int rank) {
        ring(grow, time * 0.8F, 3.7F + rank * 0.35F, 0, time);
        if (rank >= 3) {
            ring(grow, -time * 1.1F, 2.3F + rank * 0.2F, -1.5F, time);
        }
        if (rank >= 4) {
            rays(grow, time);
        }
    }

    /** Лучи короны, длинные и короткие через один. */
    private void rays(float grow, float time) {
        float height = -11.6F - (1 - grow) * 5 + sin(time * 0.08F) * 0.35F;
        for (int i = 0; i < 12; i++) {
            float a = (i * 30 + time * 0.8F) * RAD;
            float[] out = lean0(new float[] {cos(a), 0, sin(a)});
            float[] along = lean0(new float[] {-sin(a), 0, cos(a)});
            float[] p = lean(new float[] {cos(a) * 5.7F, 0, sin(a) * 5.7F}, height);
            float length = (i % 2 == 0 ? 2.6F : 1.4F) * grow;
            box(p, out, along, lean0(Y), length, 0.7F, 0.45F, 0, 0, 4, 4, 1, 1, true);
            box(add(p, out, length), out, along, lean0(Y), length * 0.4F, 0.35F, 0.3F, 4, 0, 4, 4, 1, 1, false);
        }
    }

    private void ring(float grow, float turn, float full, float up, float time) {
        int parts = 16;
        float radius = full * lerp(0.2F, 1, grow);
        float height = -11.6F - (1 - grow) * 5 + sin(time * 0.08F) * 0.35F + up;
        float step = 360F / parts;
        float size = 2 * radius * (float) Math.tan(Math.PI / parts) + 0.12F;
        for (int i = 0; i < parts; i++) {
            float a = (i * step + turn) * RAD;
            float[] out = {cos(a), 0, sin(a)};
            float[] along = {-sin(a), 0, cos(a)};
            // Кольцо чуть наклонено назад, спереди видно его целиком.
            float[] p = lean(new float[] {out[0] * radius, 0, out[2] * radius}, height);
            box(add(p, lean0(along), -size / 2), lean0(along), lean0(out), lean0(Y), size, 0.85F * grow, 0.7F * grow,
                    i % 4 == 0 ? 4 : 0, 0, 4, 4, 1, 1, true);
        }
        if (up != 0) {
            return;
        }
        // Четыре искры-кристалла снаружи кольца крутятся навстречу.
        for (int i = 0; i < 4; i++) {
            float a = (i * 90 - time * 1.4F) * RAD;
            float r = radius + 1.5F;
            float[] p = lean(new float[] {cos(a) * r, sin(time * 0.1F + i * 1.6F) * 0.5F, sin(a) * r}, height);
            float s = 0.8F * grow;
            float[] d = {0, cos(0.78F), sin(0.78F)};
            float[] n = {0, -sin(0.78F), cos(0.78F)};
            box(add(p, d, -s / 2), d, X, n, s, s, s, 4, 0, 4, 4, 1, 1, true);
        }
    }

    private static float[] lean(float[] p, float height) {
        float[] q = lean0(p);
        return new float[] {q[0], q[1] + height, q[2] + 0.8F};
    }

    private static float[] lean0(float[] p) {
        float c = cos(-0.2F);
        float s = sin(-0.2F);
        return new float[] {p[0], p[1] * c - p[2] * s, p[1] * s + p[2] * c};
    }

    private void horn(int s, float grow, int rank) {
        float big = 0.72F + rank * 0.14F;
        float[] p = {s * 2.7F, -7.4F, -2.6F};
        float side = 52;   // насколько рог смотрит в сторону
        float back = -10;  // минус = вперёд
        int parts = 6;
        for (int i = 0; i < parts; i++) {
            float shown = Math.max(0, Math.min(1, grow * parts - i));
            if (shown <= 0) {
                return;
            }
            float a = side * RAD;
            float b = back * RAD;
            float[] d = {s * sin(a), -cos(a) * cos(b), cos(a) * sin(b)};
            float[] w = {s * cos(a), sin(a) * cos(b), -sin(a) * sin(b)};
            float[] n = {0, sin(b), cos(b)};
            float thick = lerp(2.1F, 0.55F, i / (parts - 1F)) * lerp(0.5F, 1, shown) * lerp(1, big, 0.6F);
            float length = lerp(1.6F, 1.35F, i / (parts - 1F)) * big;
            box(p, d, w, n, length * shown + 0.25F, thick, thick, 8, i * 2, 4, 2, 1, i >= 4 ? (i - 3) * 0.5F : 0, i == 0);
            p = add(p, d, length * shown);
            side -= 17;
            back += 16;
        }
    }

    private void tail(float grow, float time, float motion) {
        float[] p = {0, 10.6F, 1.8F};
        int parts = 10;
        float down = 38;
        for (int i = 0; i < parts; i++) {
            float f = i / (parts - 1F);
            float shown = Math.max(0, Math.min(1, grow * (parts + 1) - i));
            if (shown <= 0) {
                return;
            }
            // Волна бежит от основания к кончику.
            float sway = (sin(time * 0.09F - i * 0.55F) * (12 + 10 * motion)) * (0.35F + f) * RAD;
            float pitch = (down + sin(time * 0.05F - i * 0.4F) * 5 * f) * RAD;
            float[] d = {sin(sway), cos(sway) * sin(pitch), cos(sway) * cos(pitch)};
            float[] w = {cos(sway), -sin(sway) * sin(pitch), -sin(sway) * cos(pitch)};
            float[] n = {0, cos(pitch), -sin(pitch)};
            float thick = lerp(1.5F, 0.7F, f);
            float length = 1.9F * shown;
            box(p, d, w, n, length + 0.3F, thick, thick, 12, i * 2 % 8, 4, 2, 1, 0, i == 0);
            p = add(p, d, length);
            down += i < 4 ? 9 : -24;
            if (i == parts - 1) {
                // Наконечник-сердце, острый и тлеющий.
                box(add(p, d, -0.2F), d, w, n, 1.0F, 2.0F, 0.7F, 12, 8, 4, 2, 1, 0.2F, true);
                box(add(p, d, 0.7F), d, w, n, 1.0F, 3.2F, 0.75F, 12, 10, 4, 2, 1, 0.5F, true);
                box(add(p, d, 1.6F), d, w, n, 0.9F, 1.9F, 0.65F, 12, 12, 4, 2, 1, 0.8F, false);
                box(add(p, d, 2.4F), d, w, n, 0.9F, 0.8F, 0.5F, 12, 14, 4, 2, 1, 1, false);
            }
        }
    }
}
