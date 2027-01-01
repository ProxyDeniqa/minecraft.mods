package com.proxydeniqa.dragonphone.client;

import static com.proxydeniqa.dragonphone.client.Geo.*;

/**
 * НОКС-9: кибервиверна (две лапы, спереди опирается на кисти крыльев) из бронепластин с неоновыми швами. Не зависит от Minecraft.
 * Морда в сторону -Z, Y вниз.
 */
public final class CyberGeometry extends BoxBuilder {
    /** Высота седла и сдвиг вперёд в пикселях модели. */
    public static final float SEAT_UP = 29.4F;
    public static final float SEAT_FORWARD = 5;
    /** Высота пола кабины над землёй. */
    public static final float CABIN = 13;
    /** На сколько пикселей опускается корпус, когда дракон лежит. */
    public static final float LIE_DROP = 11;
    /** Высота середины туловища над землёй: лапы короткие, корпус низкий. */
    private static final float STAND = 21;

    private static final float[] ARM_OPEN = {-26, 4};
    private static final float[] ARM_FOLDED = {62, -40};
    private static final float[] FINGER = {52, 47, 40, 32, 24};
    private static final float[] FINGER_OPEN = {-10, 12, 33, 54, 75};
    private static final float[] FINGER_FOLDED = {80, 83, 86, 89, 92};

    /** На сколько градусов сгибается каждый позвонок шеи, когда она сжата пружиной. */
    static final float[] COIL = {34, 30, 4, -26, -40};

    /** Точка седла: вокруг неё наклоняется корпус, поэтому всадник не съезжает. */
    static final float SEAT_Y = -SEAT_UP;
    static final float SEAT_Z = -SEAT_FORWARD;

    private final DragonPose pose;
    private final float lift;
    /** Неон дышит, а когда робот злится, горит ровно. */
    private final float pulse;
    private float[] jaws;
    /** Боевая стойка 0..1: броня раскрыта, крылья расправлены, лапы упёрты. */
    private final float brace;
    /** Яркость глаз: веки и сон. */
    private final float eye;
    private final float walk;

    private CyberGeometry(DragonPose pose, Sink sink) {
        super(leaning(pose, sink));
        this.pose = pose;
        this.brace = pose.charge();
        this.walk = pose.stride() * (1 - pose.air());
        this.eye = 1 - 0.93F * Math.max(pose.blink(), pose.doze());
        this.lift = (4 * brace + 7 * pose.squash()) * (1 - pose.air()) + 2 * pose.squash() * pose.air() + mix(-STAND + LIE_DROP * pose.rest(), -STAND, pose.air()) + sin(pose.time() * 0.05F) * 0.35F - 0.7F * pose.doze() * sin(pose.time() * 2 * PI / 78)
                + walk * 1.3F * cos(pose.step() * 4 + 1)
                - pose.air() * pose.power() * 1.5F * cos(pose.flap() * 2 * PI + 2.6F);
        this.pulse = mix(Math.max(pose.jaw(), 0.8F + 0.2F * sin(pose.time() * 0.12F)), 0.36F + 0.24F * sin(pose.time() * 2 * PI / 78), pose.doze());
    }

    static Sink leaning(DragonPose pose, Sink sink) {
        float[] moved = new float[12];
        return (xyz, uv, nx, ny, nz, shade, glow) -> {
            for (int i = 0; i < 4; i++) {
                float[] p = lean(pose, xyz[i * 3], xyz[i * 3 + 1] - SEAT_Y, xyz[i * 3 + 2] - SEAT_Z);
                moved[i * 3] = p[0];
                moved[i * 3 + 1] = p[1] + SEAT_Y;
                moved[i * 3 + 2] = p[2] + SEAT_Z;
            }
            float[] n = lean(pose, nx, ny, nz);
            sink.quad(moved, uv, n[0], n[1], n[2], shade, glow);
        };
    }

    /** Крен, затем подъём носа. */
    static float[] lean(DragonPose pose, float x, float y, float z) {
        float b = pose.bank() * RAD;
        float c = pose.climb() * RAD;
        float x1 = x * cos(b) + y * sin(b);
        float y1 = y * cos(b) - x * sin(b);
        return new float[] {x1, y1 * cos(c) + z * sin(c), z * cos(c) - y1 * sin(c)};
    }

    public static void build(DragonPose pose, Sink sink) {
        CyberGeometry dragon = new CyberGeometry(pose, sink);
        dragon.body();
        dragon.neckAndHead();
        dragon.tail();
        for (int s = -1; s <= 1; s += 2) {
            dragon.wing(s);
            dragon.leg(s);
        }
    }

    /** Где сейчас излучатель в пасти, в пикселях модели. */
    public static float[] mouth(DragonPose pose) {
        CyberGeometry dragon = new CyberGeometry(pose, (xyz, uv, nx, ny, nz, shade, glow) -> { });
        dragon.neckAndHead();
        float[] p = lean(pose, dragon.jaws[0], dragon.jaws[1] - SEAT_Y, dragon.jaws[2] - SEAT_Z);
        return new float[] {p[0], p[1] + SEAT_Y, p[2] + SEAT_Z};
    }

    // ---------- Материалы ----------

    private void armor(float[] p, float[] d, float[] w, float[] n, float l, float wide, float thick) {
        box(p, d, w, n, l, wide, thick, 0, 0, 16, 16, 1, 0, true);
    }

    private void dark(float[] p, float[] d, float[] w, float[] n, float l, float wide, float thick) {
        box(p, d, w, n, l, wide, thick, 16, 0, 16, 16, 1, 0, true);
    }

    private void joint(float[] p, float[] d, float[] w, float[] n, float l, float wide, float thick) {
        box(p, d, w, n, l, wide, thick, 32, 0, 8, 8, 1, 0, true);
    }

    private void trim(float[] p, float[] d, float[] w, float[] n, float l, float wide, float thick) {
        box(p, d, w, n, l, wide, thick, 44, 0, 4, 16, 1, 0, true);
    }

    private void claw(float[] p, float[] d, float[] w, float[] n, float l, float wide, float thick) {
        box(p, d, w, n, l, wide, thick, 48, 0, 4, 4, 1, 0, true);
    }

    private void pink(float[] p, float[] d, float[] w, float[] n, float l, float wide, float thick) {
        box(p, d, w, n, l, wide, thick, 40, 0, 4, 4, pulse, 1, true);
    }

    private void cyan(float[] p, float[] d, float[] w, float[] n, float l, float wide, float thick) {
        box(p, d, w, n, l, wide, thick, 52, 0, 4, 4, 1, 1, true);
    }

    private void sight(float[] p, float[] d, float[] w, float[] n, float l, float wide, float thick) {
        box(p, d, w, n, l, wide, thick, 52, 0, 4, 4, eye, 1, true);
    }

    /** Неон на позвоночнике: при зарядке по нему бежит волна от хвоста к пасти. where 0 = хвост, 1 = голова. */
    private void vein(float where, float[] p, float[] d, float[] w, float[] n, float l, float wide, float thick) {
        float wave = brace * Math.max(0, sin(where * 13 - pose.time() * (0.55F + 0.5F * pose.beam())));
        float more = 1 + 0.35F * wave;
        if (wave > 0.4F) {
            cyan(add(p, d, -l * 0.3F * wave), d, w, n, l * (1 + 0.6F * wave), wide * more, thick * more);
        } else {
            pink(p, d, w, n, l, wide * more, thick * more);
        }
    }

    private interface Material {
        void put(float[] p, float[] d, float[] w, float[] n, float l, float wide, float thick);
    }

    /** Брусок по границам вдоль корпуса. */
    private void part(Material material, float x0, float y0, float z0, float x1, float y1, float z1) {
        material.put(new float[] {(x0 + x1) / 2, lift + (y0 + y1) / 2, z0}, Z, X, Y, z1 - z0, x1 - x0, y1 - y0);
    }

    // ---------- Корпус ----------

    private void body() {
        part(this::dark, -6.4F, -6.6F, -14, 6.4F, 6.6F, 20);
        // Три секции брони, в щелях между ними светится неон.
        float gap = brace * 1.1F;
        part(this::armor, -8.8F - gap * 0.6F, -8, -15 - gap, 8.8F + gap * 0.6F, 4.5F, -5 - gap);
        part(this::armor, -7.9F - gap * 0.4F, -7.8F, -3.6F + gap, 7.9F + gap * 0.4F, 3.8F, 6 - gap * 0.4F);
        part(this::armor, -7, -7.4F, 7.4F + gap, 7, 3, 17 + gap);
        vein(0.62F, new float[] {0, lift, -4.8F - gap}, Z, X, Y, 1 + gap, 13.8F, 14);
        vein(0.5F, new float[] {0, lift, 6.2F - gap * 0.4F}, Z, X, Y, 1 + 0.7F * gap, 13.8F, 14);
        // Грудной клин и реактор.
        part(this::trim, -6, 4, -16.2F, 6, 7.4F, -7);
        part(this::trim, -4.6F, 6.6F, 5.5F, 4.6F, 8, 14);
        belly();
        part(this::joint, -4.6F, -2.6F, -16.4F, 4.6F, 4, -14.8F);
        part(this::cyan, -2.6F - gap, -1.2F - gap, -17 - gap, 2.6F + gap, 2.8F + gap, -16.2F);
        for (int s = -1; s <= 1; s += 2) {
            float[] side = {s * (9.2F + 2 * brace), lift - 5 - brace, -14.5F};
            // Наплечник: две пластины уступом и неоновая кромка.
            float[] back = unit(new float[] {s * 0.16F, -0.22F, 1});
            float[] out = unit(cross(back, new float[] {0, 1, 0}));
            float[] down = cross(back, out);
            armor(side, back, out, down, 13, 3, 8);
            trim(add(side, down, down[1] > 0 ? -4.4F : 4.4F), back, out, down, 15, 2.2F, 1.4F);
            pink(add(add(side, back, 1), out, out[0] * s > 0 ? 1.6F : -1.6F), back, out, down, 10, 0.5F, 0.9F);
            // Боковые линии корпуса.
            part(this::pink, s > 0 ? 7.7F : -8.1F, -1, -2.6F, s > 0 ? 8.1F : -7.7F, 0, 5);
            part(this::pink, s > 0 ? 6.8F : -7.2F, -1, 8.4F, s > 0 ? 7.2F : -6.8F, 0, 16);
            // Двигатели на спине, разгораются на взлёте.
            float[] jet = {s * 5.4F, lift - 8, 11};
            float[] aft = unit(new float[] {s * 0.1F, -0.12F, 1});
            float[] jn = unit(cross(aft, X));
            float[] jw = cross(jn, aft);
            dark(jet, aft, jw, jn, 9, 5, 5);
            trim(add(jet, aft, 7.5F), aft, jw, jn, 2.6F, 5.8F, 5.8F);
            // Сопла не выдвигаются: тлеют на земле, ярче горят в полёте и при луче.
            box(add(jet, aft, 9.8F), aft, jw, jn, 0.7F, 3.4F, 3.4F, 52, 0, 4, 4, Math.min(1, 0.72F + 0.28F * Math.max(pose.air(), brace)), 1, true);
        }
        saddle();
        for (int i = 0; i < 3; i++) {
            fin(new float[] {0, lift - 7.2F, 4.5F + i * 5}, 6.5F - i, 5);
        }
        fin(new float[] {0, lift - 7.8F, -13.5F}, 3.6F, 3);
    }

    /** Гребень-лезвие: тонкая пластина с неоновой кромкой. */
    private void fin(float[] p, float height, float deep) {
        float[] d = unit(new float[] {0, -0.72F - 0.5F * brace, 0.7F - 0.3F * brace});
        height *= 1 + 0.3F * brace;
        float[] f = {0, d[2], -d[1]};
        trim(p, d, X, f, height, 1, deep);
        trim(add(p, d, height), d, X, f, height * 0.45F, 0.8F, deep * 0.5F);
        pink(add(add(p, d, 0.6F), f, -deep / 2), d, X, f, height, 0.6F, 0.5F);
    }

    /** Вместо седла бронеколпак кабины со светящимися щелями. */
    private void saddle() {
        part(this::armor, -4.8F, -10.4F, -10, 4.8F, -7.8F, 1.5F);
        part(this::trim, -3.2F, -11.4F, -8, 3.2F, -10.2F, 0);
        for (int s = -1; s <= 1; s += 2) {
            part(this::cyan, s > 0 ? 4.6F : -5, -9.6F, -8.6F, s > 0 ? 5 : -4.6F, -8.9F, 0.2F);
        }
        part(this::cyan, -3.4F, -9.7F, -10.3F, 3.4F, -8.9F, -9.9F);
    }

    /** Люк в брюхе из двух створок и кресло на подъёмнике. */
    private void belly() {
        float open = pose.hatch();
        float z0 = -12;
        for (int s = -1; s <= 1; s += 2) {
            float turn = (90 - 104 * open) * RAD; // закрыта = лежит под брюхом, открыта = висит вниз и чуть наружу
            float[] w = {-s * sin(turn), cos(turn), 0};
            float[] n = {w[1], -w[0], 0};
            float[] hinge = {s * 5, lift + 7.2F, z0};
            trim(add(hinge, w, 2.5F), Z, w, n, 17, 5, 1);
            pink(add(add(hinge, w, 4.7F), Z, 1), Z, w, n, 15, 0.5F, 1.2F);
        }
        if (open <= 0.01F) {
            return;
        }
        // Свет из шахты.
        part(this::cyan, -4.6F, 6.6F, z0 + 0.6F, 4.6F, 6.8F, z0 + 16.4F);
        part(this::dark, -3.4F, 6.7F, z0 + 2, 3.4F, 6.95F, z0 + 15);
        float floor = mix(lift + 8, -1, pose.drop());
        float[] at = {0, floor, -SEAT_FORWARD - 4.4F};
        dark(at, Z, X, Y, 9.6F, 7.6F, 1);
        for (int s = -1; s <= 1; s += 2) {
            cyan(new float[] {s * 3.9F, floor, at[2]}, Z, X, Y, 9.6F, 0.4F, 0.6F);
            // Телескопические штанги до самого брюха.
            float tall = floor - (lift + 6);
            if (tall > 0.5F) {
                joint(new float[] {s * 3.2F, lift + 6, at[2] + 8.6F}, Y, X, Z, tall, 1.1F, 1.1F);
                trim(new float[] {s * 3.2F, lift + 6, at[2] + 8.6F}, Y, X, Z, tall * 0.55F, 1.6F, 1.6F);
            }
        }
        // Кресло: сиденье, спинка, подголовник, подлокотники.
        joint(new float[] {0, floor - 1.8F, at[2] + 3}, Z, X, Y, 4.6F, 3.6F, 2.6F);
        box(new float[] {0, floor - 3.3F, at[2] + 2.4F}, Z, X, Y, 5.4F, 4.6F, 0.8F, 56, 0, 8, 8, 1, 0, true);
        float[] up = unit(new float[] {0, -1, 0.16F});
        float[] back = {0, up[2], -up[1]};
        box(new float[] {0, floor - 3, at[2] + 7.6F}, up, X, back, 6.6F, 4.6F, 1, 56, 0, 8, 8, 1, 0, true);
        trim(add(new float[] {0, floor - 3, at[2] + 7.8F}, up, 6.4F), up, X, back, 2, 3, 1.2F);
        pink(add(new float[] {0, floor - 3, at[2] + 8.3F}, up, 0.5F), up, X, back, 7, 0.7F, 0.4F);
        for (int s = -1; s <= 1; s += 2) {
            trim(new float[] {s * 2.9F, floor - 5, at[2] + 2.6F}, Z, X, Y, 4.8F, 0.9F, 0.8F);
            cyan(new float[] {s * 2.9F, floor - 5.5F, at[2] + 2.6F}, Z, X, Y, 1.2F, 0.6F, 0.4F);
        }
    }

    /** Вид от первого лица изнутри: кабина вокруг глаз, снаружи свои крылья. Шею и корпус не рисуем, они закрыли бы обзор. */
    public static void inside(DragonPose pose, Sink sink) {
        CyberGeometry dragon = new CyberGeometry(pose, sink);
        dragon.wing(-1);
        dragon.wing(1);
        dragon.cockpit();
    }

    private void cockpit() {
        float y = lift - 1.9F; // глаза пилота
        float z = -SEAT_FORWARD;
        // Приборная доска с наклоном к пилоту.
        float[] tilt = unit(new float[] {0, 0.62F, 1});
        float[] face = {0, tilt[2], -tilt[1]};
        dark(new float[] {0, y + 4.6F, z - 9.6F}, tilt, X, face, 4.6F, 13, 1.4F);
        trim(new float[] {0, y + 4, z - 9.8F}, Z, X, Y, 1, 13.6F, 0.8F);
        cyan(new float[] {0, y + 3.6F, z - 9.5F}, Z, X, Y, 0.3F, 12.6F, 0.16F);
        for (int i = -1; i <= 1; i++) { // три экрана
            float[] at = add(new float[] {i * 4, y + 4.6F, z - 9.6F}, face, -0.8F);
            box(add(at, tilt, 0.8F), tilt, X, face, 2.9F, 3.2F, 0.16F, i == 0 ? 40 : 52, 0, 4, 4, 0.55F * pulse, 1, true);
            joint(add(add(at, tilt, 0.5F), face, 0.1F), tilt, X, face, 3.5F, 3.7F, 0.16F);
        }
        for (int s = -1; s <= 1; s += 2) {
            float[] foot = {s * 6.9F, y + 4.4F, z - 9.4F};
            float[] roof = {s * 4.4F, y - 5, z - 4.6F};
            float[] d = {roof[0] - foot[0], roof[1] - foot[1], roof[2] - foot[2]};
            float long_ = (float) Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
            d = unit(d);
            float[] w = unit(cross(d, Z));
            float[] n = cross(w, d);
            dark(foot, d, w, n, long_, 0.9F, 0.9F); // стойки лобового окна
            pink(add(add(foot, w, w[0] * s > 0 ? -0.5F : 0.5F), n, 0.1F), d, w, n, long_, 0.16F, 0.3F);
            armor(new float[] {s * 4.4F, y - 5.2F, z - 5}, Z, X, Y, 12, 1.2F, 1); // балка крыши
            armor(new float[] {s * 7.2F, y + 4.8F, z - 9}, Z, X, Y, 16, 1.4F, 2.2F); // борт
            cyan(new float[] {s * 6.5F, y + 3.6F, z - 8}, Z, X, Y, 13, 0.16F, 0.2F);
            dark(new float[] {s * 5.8F, y - 0.2F, z + 5.5F}, Z, X, Y, 1.2F, 1.4F, 11); // задняя стойка
        }
        armor(new float[] {0, y - 5.3F, z - 5}, Z, X, Y, 1.1F, 9.6F, 1);
        dark(new float[] {0, y + 9.4F, z - 10}, Z, X, Y, 17, 14.4F, 0.8F);
        dark(new float[] {0, y - 5.4F, z + 1}, Z, X, Y, 6, 9, 0.6F);
        armor(new float[] {0, y + 1, z + 6.6F}, Z, X, Y, 1, 14, 13);
    }

    // ---------- Шея и голова ----------

    private void neckAndHead() {
        float[] p = {0, lift - 3, -13.5F};
        float[] ground = {50, 64, 58, 36, 10};
        float[] flight = {20, 24, 16, 6, 0};
        float[] asleep = {2, -14, -16, -10, -2};
        float yaw = 0;
        for (int i = 0; i < 5; i++) {
            yaw += (pose.yaw() * (1 - pose.doze()) + 150 * pose.doze()) / 5 + walk * 2 * sin(pose.step() * 2 - i * 0.6F);
            float up = mix(mix(ground[i], asleep[i], pose.doze()), flight[i], pose.air()) - pose.pitch() * (i / 6F) * (1 - pose.doze()) + sin(pose.time() * 0.04F - i * 0.7F) * 1.2F
                    + pose.coil() * COIL[i] + shiver(pose.time(), i) * 0.75F * pose.beam();
            float[] d = forward(yaw, up);
            float[] w = {cos(yaw * RAD), 0, sin(yaw * RAD)};
            float[] n = cross(w, d);
            float size = 9.6F - i * 0.75F;
            joint(add(p, d, -1.5F), d, w, n, 9.4F, size * 0.66F, size * 0.66F);
            vein(0.7F + i * 0.06F, add(p, d, 5.7F), d, w, n, 0.8F, size * 0.76F, size * 0.76F);
            // Броневой воротник сверху и щиток горла снизу.
            armor(add(p, n, -size * 0.16F - 1.1F * brace), d, w, n, 5.6F, size, size * 0.74F);
            trim(add(add(p, d, 0.8F), n, size * 0.4F), d, w, n, 4.4F, size * 0.6F, 1.6F);
            // Чешуя-лезвие на загривке.
            float[] tip = unit(blend(d, n, -0.8F + 0.45F * brace, -0.6F - 0.3F * brace));
            float[] face = cross(w, tip);
            trim(add(add(p, n, -size * 0.48F), d, 4.6F), tip, w, face, 5, 1, 2.6F);
            for (int s = -1; s <= 1; s += 2) { // шланги по бокам
                joint(add(add(add(p, w, s * size * 0.44F), n, size * 0.3F), d, -1), d, w, n, 8.6F, 1.1F, 1.1F);
            }
            p = add(p, d, 7);
        }
        float up = -pose.pitch() * (1 - pose.doze()) + mix(-6 + 4 * pose.doze(), 0, pose.air()) + shiver(pose.time(), 9) * 0.6F * pose.beam();
        jaws = add(p, forward(yaw, up), 15);
        head(p, yaw, up);
    }

    private void head(float[] p, float yaw, float up) {
        float[] d = forward(yaw, up);
        float[] w = {cos(yaw * RAD), 0, sin(yaw * RAD)};
        float[] n = cross(w, d);
        dark(add(add(p, d, -3), n, -0.6F), d, w, n, 11, 8.4F, 7);
        armor(add(add(p, d, -3.6F), n, -3.6F), d, w, n, 11, 9.6F, 3);
        // Клиновидная морда: пластины сходятся уступами.
        armor(add(add(p, d, 7), n, -1.4F), d, w, n, 6.5F, 7.4F, 4.8F);
        armor(add(add(p, d, 13.2F), n, -0.7F), d, w, n, 5.6F, 5.4F, 3.6F);
        trim(add(add(p, d, 18.4F), n, 0.1F), d, w, n, 2.6F, 3, 2.4F);
        trim(add(add(p, d, 1), n, -5.2F), d, w, n, 15, 2, 1);
        pink(add(add(p, d, 8), n, -5.4F), d, w, n, 6, 0.8F, 1);
        // Излучатель в глотке.
        joint(add(add(p, d, 6), n, 1.8F), d, w, n, 7, 3.2F, 2.6F);
        cyan(add(add(p, d, 13), n, 1.8F), d, w, n, 0.9F, 2, 1.8F);
        for (int s = -1; s <= 1; s += 2) {
            // Визор: светящаяся полоса, сходится к носу.
            sight(add(add(add(p, w, s * 4.5F), d, 1.6F), n, -1.4F), d, w, n, 6.4F, 0.7F, 1.4F);
            sight(add(add(add(p, w, s * 3.7F), d, 8), n, -1), d, w, n, 3.4F, 0.6F, 0.8F);
            trim(add(add(add(p, w, s * 4.6F), d, 0), n, -2.7F), d, w, n, 9.4F, 1.6F, 1.1F);
            // Наушник-антенна.
            joint(add(add(p, w, s * 4.9F), d, -2.4F), d, w, n, 3.4F, 1.6F, 3.6F);
            pink(add(add(p, w, s * 5.8F), d, -1.6F), d, w, n, 1.8F, 0.5F, 1.8F);
            // Рога-лезвия: длинная верхняя пара и короткая скуловая.
            blade(add(add(add(p, w, s * 3.2F), d, -2), n, -4), d, w, n, s, 0.62F, 0.16F, 19, 3.4F);
            blade(add(add(add(p, w, s * 4.6F), d, -2), n, -0.4F), d, w, n, s, 0.12F, 0.5F, 12, 2.6F);
            blade(add(add(add(p, w, s * 4), d, -1), n, 2.6F), d, w, n, s, -0.3F, 0.34F, 7, 2);
            // Нижняя челюсть из двух половин: расходится вниз и в стороны.
            float drop = (3 + pose.jaw() * 26 + brace * 8) * RAD;
            float wide = (pose.jaw() * 22 + brace * 12) * RAD;
            float[] j = unit(new float[] {
                    d[0] * cos(drop) + n[0] * sin(drop) + w[0] * s * sin(wide),
                    d[1] * cos(drop) + n[1] * sin(drop) + w[1] * s * sin(wide),
                    d[2] * cos(drop) + n[2] * sin(drop) + w[2] * s * sin(wide)});
            float[] jw = unit(cross(j, n));
            float[] jn = cross(jw, j);
            float[] hinge = add(add(add(p, w, s * 2.1F), n, 3.1F), d, 1);
            dark(hinge, j, jw, jn, 9, 3, 2.4F);
            armor(add(hinge, j, 8), j, jw, jn, 7, 2.6F, 2);
            pink(add(add(hinge, j, 2), n, 1.1F), j, jw, jn, 10, 0.8F, 0.5F);
            for (int i = 0; i < 4; i++) {
                float[] rise = {-n[0], -n[1], -n[2]};
                claw(add(add(hinge, j, 6 + i * 2.6F), n, -0.8F), rise, w, d, i == 3 ? 2.4F : 1.5F, 0.7F, 0.9F);
                claw(add(add(add(p, w, s * (2.8F - i * 0.3F)), d, 9 + i * 2.8F), n, 0.8F), n, w, d, i == 3 ? 2.6F : 1.6F, 0.7F, 0.9F);
            }
        }
    }

    /** Рог-лезвие назад: rise поднимает, out отводит в сторону. */
    private void blade(float[] p, float[] d, float[] w, float[] n, int s, float rise, float out, float length, float wide) {
        float[] h = unit(new float[] {
                -d[0] - n[0] * rise + w[0] * s * out,
                -d[1] - n[1] * rise + w[1] * s * out,
                -d[2] - n[2] * rise + w[2] * s * out});
        float[] side = unit(cross(h, n));
        float[] face = cross(h, side);
        trim(p, h, side, face, length * 0.55F, 1.4F, wide);
        trim(add(p, h, length * 0.5F), h, side, face, length * 0.32F, 1.1F, wide * 0.65F);
        cyan(add(p, h, length * 0.8F), h, side, face, length * 0.2F, 0.7F, wide * 0.3F);
        pink(add(add(p, h, 1), face, wide / 2), h, side, face, length * 0.55F, 0.6F, 0.5F);
    }

    // ---------- Хвост ----------

    private void tail() {
        float[] p = {0, lift - 1, 19.5F};
        int parts = 12;
        for (int i = 0; i < parts; i++) {
            float f = i / (parts - 1F);
            float sway = sin(pose.time() * 0.07F - i * 0.45F) * (4 + 15 * f) * (1 - 0.7F * brace) + shiver(pose.time(), i) * 0.8F * pose.beam() + pose.coil() * 5 * sin(i * 0.7F) - pose.bank() * 0.5F * f + 132 * f * pose.doze() + walk * 9 * f * sin(pose.step() * 2 - i * 0.5F);
            float drop = mix(mix(i < 4 ? 28 : i < 6 ? 14 : -2, i < 3 ? 14 : 0, pose.rest()), 6 - 10 * f, pose.air()) + sin(pose.time() * 0.05F - i * 0.5F) * 3 * f - pose.lash() * f * (1 - 0.4F * f)
                    + pose.air() * 9 * f * pose.power() * sin(pose.flap() * 2 * PI - i * 0.55F);
            float[] d = {sin(sway * RAD), cos(sway * RAD) * sin(drop * RAD), cos(sway * RAD) * cos(drop * RAD)};
            float[] w = unit(new float[] {d[2], 0, -d[0]});
            float[] n = cross(d, w);
            float size = 9 - 6 * f;
            joint(p, d, w, n, 6.8F, size * 0.6F, size * 0.6F);
            vein(0.4F - 0.4F * f, add(p, d, 5), d, w, n, 0.7F, size * 0.7F, size * 0.7F);
            armor(p, d, w, n, 4.8F, size, size * 0.9F);
            float[] rise = n[1] > 0 ? new float[] {-n[0], -n[1], -n[2]} : n;
            float[] tip = unit(blend(rise, d, 0.8F, 1));
            trim(add(add(p, rise, size * 0.4F), d, 1.4F), tip, w, cross(w, tip), 4.6F - 1.6F * f, 0.8F, 2.4F - f);
            p = add(p, d, 6.2F);
            if (i == parts - 1) {
                // Наконечник: три лезвия вокруг плазменного жала.
                joint(p, d, w, n, 2, 3.4F, 3.4F);
                cyan(add(p, d, 1.6F), d, w, n, 9, 1, 1);
                for (int k = 0; k < 3; k++) {
                    float a = (90 + k * 120) * RAD;
                    float[] o = blend(w, n, cos(a), sin(a));
                    float[] b = unit(blend(d, o, 1, 0.42F));
                    float[] side = unit(cross(b, o));
                    trim(add(p, o, 1.4F), b, side, cross(b, side), 6, 1, 2.6F);
                    float[] in = unit(blend(d, o, 1, -0.25F));
                    float[] side2 = unit(cross(in, o));
                    trim(add(add(p, o, 1.4F), b, 5.6F), in, side2, cross(in, side2), 5, 0.8F, 1.6F);
                }
            }
        }
    }

    // ---------- Крылья: тонкий каркас и голограмма ----------

    private void wing(int s) {
        // На земле крылья - передние лапы: стреляя, упирается ими, а раскрывает только в полёте, потягиваясь или на электрошоке.
        float air = clamp01(Math.max(pose.air(), pose.spread()));
        float stand = 1 - air;
        float open = air * (1 - 0.6F * pose.dive());
        float a = pose.flap() * 2 * PI;
        float power = pose.power() * Math.max(pose.air(), 0.7F * pose.spread() * pose.power()) * (1 - 0.5F * brace);
        float shoulder = mix(36 - 24 * pose.doze(), 8, air) + 13 * brace + shiver(pose.time(), s) * 0.9F * pose.beam() - 9 * pose.squash() + power * 34 * cos(a) + pose.dive() * 14;
        float elbow = shoulder + mix(14, -4, air) + power * 15 * cos(a - 0.8F);
        float wrist = elbow + mix(8, 3, air) + power * 21 * cos(a - 1.4F) + 9 * pose.twitch() * air;
        float a0 = mix(ARM_FOLDED[0], ARM_OPEN[0], open);
        float a1 = mix(ARM_FOLDED[1], ARM_OPEN[1], open);
        float[] root = {s * 8, lift - 6.5F, -7};
        float[] d0 = span(s, a0, shoulder);
        float[] d1 = span(s, a1, elbow);
        float[] c0 = chord(s, a0, shoulder);
        float[] c1 = chord(s, a1, elbow);
        float[] n0 = top(s, shoulder);
        float[] n1 = top(s, elbow);
        if (stand > 0) {
            float[][] planted = plant(s, root);
            d0 = unit(blend(d0, planted[0], air, stand));
            d1 = unit(blend(d1, planted[1], air, stand));
            float[] outer = {s, -0.35F, 0};
            n0 = unit(blend(n0, outer, air, stand));
            c0 = unit(cross(n0, d0));
            n0 = cross(d0, c0);
            n1 = unit(blend(n1, outer, air, stand));
            c1 = unit(cross(n1, d1));
            n1 = cross(d1, c1);
        }
        float[] joint = add(root, d0, 17);
        float[] hand = add(joint, d1, 23);
        arm(root, d0, c0, n0, 17, 4.6F + 1.8F * stand);
        arm(joint, d1, c1, n1, 23, 3.4F + 1.4F * stand);
        joint(add(joint, d1, -2.4F), d1, c1, n1, 4.8F, 4.6F + stand, 4.6F + stand);
        if (stand > 0.5F) { // кисть стоит на земле: тяжёлый кулак с тремя когтями
            float[] ahead = {0, 0, -1};
            dark(new float[] {hand[0], hand[1] + 0.2F, hand[2] + 3}, ahead, X, Y, 6.4F, 5.6F, 3.4F);
            trim(new float[] {hand[0], hand[1] - 1.7F, hand[2] + 2.4F}, ahead, X, Y, 5, 3.6F, 1);
            for (int i = -1; i <= 1; i++) {
                claw(new float[] {hand[0] + i * 1.9F, hand[1] + 0.8F, hand[2] - 3}, ahead, X, Y, i == 0 ? 4.4F : 3.6F, 1.3F, 1.6F);
            }
        } else {
            claw(hand, span(s, a1 - 62, elbow), chord(s, a1 - 62, elbow), top(s, elbow), 6.5F, 1.6F, 1.4F);
        }

        float[][][] rays = new float[5][2][];
        for (int k = 0; k < 5; k++) {
            float theta = wrist - (wrist - elbow) * k * 0.2F;
            // Пальцы живые: веер чуть сжимается на взмахе вверх и подрагивает.
            float angle = mix(FINGER_FOLDED[k], FINGER_OPEN[k], open) + air * k * (3.2F * power * sin(a - 0.6F) + 1.1F * sin(pose.time() * 0.13F + k * 1.3F + s));
            float length = FINGER[k] * mix(0.8F, 1, air);
            float[] d = span(s, angle, theta);
            float[] w = chord(s, angle, theta);
            float[] n = top(s, theta);
            if (stand > 0) { // пальцы сложены вдоль бока веером: вверх и назад от кисти
                float lift = (56 - 9 * k + 5 * pose.twitch() + 1.5F * sin(pose.time() * 0.07F + k + s)) * RAD;
                d = unit(blend(d, new float[] {s * 0.10F, -sin(lift), cos(lift)}, air, stand));
                n = unit(blend(n, new float[] {s, 0, 0}, air, stand));
                w = unit(cross(n, d));
                w = w[2] < 0 && air < 0.5F ? new float[] {-w[0], -w[1], -w[2]} : w;
                n = unit(cross(d, w));
            }
            float[] p = add(hand, n, (k - 2) * 0.9F * (1 - open));
            trim(p, d, w, n, length * 0.6F, 2.2F, 1);
            trim(add(p, d, length * 0.58F), d, w, n, length * 0.34F, 1.3F, 0.8F);
            pink(add(add(p, d, 2), w, 1.1F), d, w, n, length * 0.74F, 0.5F, 0.6F);
            cyan(add(p, d, length * 0.92F), d, w, n, length * 0.08F, 0.7F, 0.6F);
            rays[k][0] = add(p, d, 3);
            rays[k][1] = add(p, d, length * 0.9F);
        }
        float[] facing = n1;
        for (int k = 0; k < 4; k++) {
            // Панели между лучами разной длины: край получается ступенькой.
            panel(rays[k][0], rays[k][1], rays[k + 1][0], rays[k + 1][1], 0.06F, 0.5F, 0.92F, facing);
            panel(rays[k][0], rays[k][1], rays[k + 1][0], rays[k + 1][1], 0.5F, 0.94F, 0.8F, facing);
        }
        // От руки к бедру: отдельные полосы, как жалюзи.
        float[] hip = {s * 7, lift - 4, 15};
        float[] tip = rays[4][1];
        int strips = 7;
        for (int i = 0; i < strips; i++) {
            float u0 = (i + 0.06F) / strips;
            float u1 = (i + 0.94F) / strips;
            float reach = i % 2 == 0 ? 0.96F : 0.84F;
            float[] t0 = edge(hand, joint, root, u0);
            float[] t1 = edge(hand, joint, root, u1);
            float[] b0 = blendPoint(t0, blendPoint(tip, hip, u0), reach);
            float[] b1 = blendPoint(t1, blendPoint(tip, hip, u1), reach);
            strip(t0, t1, b1, b0, n0);
        }
    }

    private static float clamp01(float v) {
        return Math.max(0, Math.min(1, v));
    }

    /** Куда смотрят плечо и предплечье, чтобы кисть стояла на земле. Локоть торчит вверх, назад и в сторону. */
    private float[][] plant(int s, float[] root) {
        float phase = pose.step() + DragonMotion.phase(s, true);
        float walk = pose.stride();
        float reach = sin(phase) * 8.5F * walk;
        float raise = Math.max(0, cos(phase)) * 5 * walk;
        if (s > 0) {
            reach += 6 * pose.paw();
            raise += Math.max(0, pose.paw()) * 7;
        }
        // Лапа, вынесенная вперёд, идёт к -Z.
        float[] goal = {s * (19 + 2 * brace + 2 * pose.rest()), -2 - raise, -13 - 4 * pose.rest() - 3 * brace - reach};
        float[] way = {goal[0] - root[0], goal[1] - root[1], goal[2] - root[2]};
        float far = Math.min(39.5F, Math.max(8, (float) Math.sqrt(way[0] * way[0] + way[1] * way[1] + way[2] * way[2])));
        float[] d = unit(way);
        float along = (17 * 17 - 23 * 23 + far * far) / (2 * far);
        float off = (float) Math.sqrt(Math.max(0, 17 * 17 - along * along));
        float[] pole = {s * 0.75F, -0.75F, 0.8F};
        float dot = pole[0] * d[0] + pole[1] * d[1] + pole[2] * d[2];
        float[] side = unit(new float[] {pole[0] - d[0] * dot, pole[1] - d[1] * dot, pole[2] - d[2] * dot});
        float[] elbow = blend(d, side, along, off);
        return new float[][] {unit(elbow), unit(new float[] {d[0] * far - elbow[0], d[1] * far - elbow[1], d[2] * far - elbow[2]})};
    }

    private void arm(float[] p, float[] d, float[] w, float[] n, float length, float thick) {
        dark(add(p, d, -1), d, w, n, length + 2, thick * 0.8F, thick * 0.7F);
        armor(add(add(p, d, 2), n, thick * 0.12F), d, w, n, length - 5, thick, thick * 0.8F);
        pink(add(add(p, d, 3), n, thick * 0.55F), d, w, n, length - 7, 0.7F, 0.4F);
    }

    private static float[] edge(float[] hand, float[] joint, float[] root, float u) {
        return u < 0.55F ? blendPoint(hand, joint, u / 0.55F) : blendPoint(joint, root, (u - 0.55F) / 0.45F);
    }

    private void panel(float[] a0, float[] a1, float[] b0, float[] b1, float from, float to, float reach, float[] facing) {
        strip(blendPoint(a0, b0, from), blendPoint(a0, b0, to),
                blendPoint(blendPoint(a0, b0, to), blendPoint(a1, b1, to), reach),
                blendPoint(blendPoint(a0, b0, from), blendPoint(a1, b1, from), reach), facing);
    }

    /** Полоса голограммы: a-b у каркаса, c-d свободный край. */
    private void strip(float[] a, float[] b, float[] c, float[] d, float[] facing) {
        int rows = 4;
        for (int r = 0; r < rows; r++) {
            float v0 = r / (float) rows;
            float v1 = (r + 1) / (float) rows;
            sheet(blendPoint(a, d, v0), blendPoint(b, c, v0), blendPoint(b, c, v1), blendPoint(a, d, v1), facing,
                    0, 16 + 32 * v0, 8, 16 + 32 * v1, pulse, 1);
        }
    }

    // ---------- Лапы ----------

    /** Короткая мощная задняя лапа. */
    private void leg(int s) {
        float air = pose.air();
        float phase = pose.step() + DragonMotion.phase(s, false);
        float swing = sin(phase) * 27 * pose.stride() * (1 - air);
        float raise = Math.max(0, cos(phase)) * 5 * pose.stride() * (1 - air);
        float rest = pose.rest() * (1 - air);
        float[] hip = {s * 7.8F, lift + 1, 10};
        // В полёте лапы не висят колом: качаются врозь, подтягиваются в такт взмахам и отстают на поворотах.
        float sway = air * (7 * sin(pose.time() * 0.085F + s * 1.3F) + 5 * pose.power() * sin(pose.flap() * 2 * PI + 1.2F) + pose.kick() * (s > 0 ? 1 : 0.55F));
        float upper = mix(mix(-34, -72, rest), 58, air) - swing + sway;
        float lower = mix(mix(32, 86, rest), 88, air) - swing * 0.6F + sway * 1.5F + air * 6 * sin(pose.time() * 0.13F + s * 2);
        float[] d1 = unit(new float[] {s * (0.2F + 0.2F * brace * (1 - air) + 0.4F * rest), cos(upper * RAD), sin(upper * RAD)});
        float[] d2 = {0, cos(lower * RAD), sin(lower * RAD)};
        float thigh = 11;
        float shin = mix(mix(Math.min(22, Math.max(4, (-hip[1] - raise - thigh * d1[1] - 2) / Math.max(0.3F, d2[1]))), 11, rest * rest), 10, air);
        float[] n1 = unit(cross(X, d1));
        float[] w1 = unit(cross(d1, n1));
        float[] n2 = unit(cross(X, d2));
        float[] w2 = unit(cross(d2, n2));
        float wide = 8.6F;
        joint(hip, d1, w1, n1, thigh + 1, wide * 0.6F, wide * 0.6F);
        armor(add(hip, d1, -3), d1, w1, n1, thigh - 0.5F, wide, wide * 1.15F);
        pink(add(add(hip, d1, 1), w1, w1[0] * s > 0 ? wide / 2 : -wide / 2), d1, w1, n1, thigh - 4, 0.6F, 1);
        float[] knee = add(hip, d1, thigh);
        // Колено, поршень и щиток голени.
        dark(add(knee, d2, -2.4F), d2, w2, n2, 4.8F, 5, 5);
        cyan(add(knee, w2, w2[0] * s > 0 ? 2.6F : -2.6F), d2, w2, n2, 1.4F, 0.5F, 1.4F);
        joint(knee, d2, w2, n2, shin + 0.5F, 2.8F, 2.8F);
        float[] ahead2 = n2[2] < 0 ? n2 : new float[] {-n2[0], -n2[1], -n2[2]};
        armor(add(add(knee, d2, 2.6F), ahead2, 1.4F), d2, w2, n2, Math.max(2, shin - 4), 4.8F, 2.6F);
        float[] foot = add(knee, d2, shin);
        float tilt = 70 * air * RAD;
        float[] ahead = {0, sin(tilt), -cos(tilt)};
        float[] sole = {0, cos(tilt), sin(tilt)};
        dark(add(foot, ahead, -3.4F), ahead, X, sole, 7.4F, 6.6F, 3.2F);
        trim(add(add(foot, ahead, -2.6F), sole, -1.6F), ahead, X, sole, 6, 4, 1);
        for (int i = -1; i <= 1; i++) {
            float[] toe = {foot[0] + i * 2.4F, foot[1], foot[2]};
            armor(add(toe, ahead, 3.6F), ahead, X, sole, 3, 1.9F, 2.4F);
            claw(add(add(toe, ahead, 6.4F), sole, 0.5F), ahead, X, sole, 3.2F, 1.2F, 1.5F);
        }
    }
}
