package com.proxydeniqa.kairos.client;

import com.proxydeniqa.kairos.SuitTuning;
import com.proxydeniqa.kairos.client.SuitGeometry.Part;

/**
 * Движение одного костюма: пружины с замахом и отдачей, позы и точки сопел. Не зависит от Minecraft.
 * Перед tick() заполняются поля раздела «Что происходит».
 */
public final class SuitMotion {
    private static final class Spring {
        private float was;
        private float now;
        private float velocity;

        /** stiff - как быстро тянется к цели, keep - сколько инерции остаётся. */
        private void pull(float to, float stiff, float keep) {
            was = now;
            velocity = (velocity + (to - now) * stiff) * keep;
            now += velocity;
        }

        private void kick(float speed) {
            velocity += speed;
        }

        private float at(float t) {
            return was + (now - was) * t;
        }
    }

    private static final float PI = (float) Math.PI;
    private static final float RAD = PI / 180;

    // ---------- Что происходит ----------
    public boolean on;
    public boolean flying;
    public boolean boost;
    public boolean aim;
    public boolean fire;
    public boolean shield;
    public boolean slam;
    public boolean blade;
    /** Какой сейчас тик «Сверхновой», 0 = не идёт. */
    public int nova;
    /** Скорость в блоках за тик: вперёд, вправо, вверх относительно тела. */
    public float forward;
    public float right;
    public float up;
    /** Насколько повернулось тело за тик, градусы. */
    public float turning;

    // ---------- Помнит клиент ----------
    /** Углы из последнего рисования модели и её возраст в тот момент. */
    public final float[][] live = new float[6][3];
    public float liveAge = -99;
    /** Дыры в броне: часть, x, y, z, радиус. Зарастают сами. */
    public final java.util.List<float[]> wounds = new java.util.ArrayList<>();
    public final java.util.List<com.proxydeniqa.kairos.client.fx.SuitScene.Hit> hits = new java.util.ArrayList<>();
    public int chargeTicks;
    public float stored;
    public float storedWas;
    public boolean wasHurt;
    public float yawWas;

    // ---------- Состояние ----------
    private float progressWas;
    private float progress;
    private final Spring fly = new Spring();
    private final Spring thrust = new Spring();
    private final Spring open = new Spring();
    private final Spring lean = new Spring();
    private final Spring roll = new Spring();
    private final Spring aiming = new Spring();
    private final Spring recoil = new Spring();
    private final Spring guard = new Spring();
    private final Spring diving = new Spring();
    private final Spring landing = new Spring();
    private final Spring casting = new Spring();
    private final Spring raise = new Spring();
    private float bladeWas;
    private float bladeNow;
    private int slashAge = 99;
    private int combo;
    /** Сколько тиков ещё длится рывок. */
    public int dash;
    private float cannonWas;
    private float cannon;
    private float shieldWas;
    private float shieldNow;
    private float spinWas;
    private float spin;
    private int landed;
    private int launched;
    private int cast;
    /** Сколько тиков рука ещё целится после выстрела. */
    private int hold;
    /** Сколько тиков зажат луч. */
    public int beamTicks;
    public int fadeTicks = 99;
    private float lastPower;

    public void tick() {
        progressWas = progress;
        progress = clamp(progress + (on ? 1F / SuitTuning.ASSEMBLE_TICKS : -1F / SuitTuning.DISSOLVE_TICKS), 0, 1);
        boolean ready = on && progress >= 1;
        boolean air = ready && (flying || nova > 0);
        float speed = (float) Math.sqrt(forward * forward + right * right + up * up);
        landed = Math.max(0, landed - 1);
        launched = Math.max(0, launched - 1);
        cast = Math.max(0, cast - 1);
        hold = Math.max(0, hold - 1);

        fly.pull(air ? 1 : 0, 0.20F, 0.62F);
        float push = !air || slam ? 0 : boost ? 1.25F : clamp(0.42F + 0.5F * Math.max(0, up) + 0.45F * speed, 0.3F, 0.95F);
        thrust.pull(launched > 0 ? 1.35F : push, 0.34F, 0.62F);
        open.pull(boost || launched > 0 ? 1 : air ? clamp(0.25F + 0.4F * speed, 0, 0.8F) : 0, 0.22F, 0.66F);
        // Тело ложится вдоль скорости: вперёд - почти лёжа, вверх - стоя, вниз - головой.
        float fast = boost && speed > 0.1F ? 1 : clamp(speed / 1.1F, 0, 1);
        float down = (float) Math.atan2(-up, Math.abs(forward) + 1.0E-3F) / RAD;
        float want = !air ? 0 : forward < -0.05F ? -24 * fast : fast * (78 + 0.85F * down);
        lean.pull(slam ? 0 : clamp(want, -28, 150), 0.15F, 0.66F);
        roll.pull(air && !slam ? clamp(-right * 34 - turning * 1.6F * fast, -48, 48) : 0, 0.13F, 0.70F);
        aiming.pull(aim || fire || hold > 0 ? 1 : 0, 0.36F, 0.60F);
        recoil.pull(fire ? 0.35F + 0.15F * power(1) : 0, 0.30F, 0.60F);
        guard.pull(shield ? 1 : 0, 0.34F, 0.62F);
        diving.pull(slam ? 1 : 0, 0.30F, 0.60F);
        landing.pull(landed > 0 ? 1 : 0, landed > 0 ? 0.60F : 0.12F, 0.58F);
        casting.pull(cast > 0 ? 1 : 0, 0.35F, 0.60F);
        raise.pull(nova > 4 ? 1 : 0, nova > 4 ? 0.16F : 0.45F, 0.62F);
        bladeWas = bladeNow;
        bladeNow = clamp(bladeNow + (blade && ready && !aim && !fire ? 0.12F : -0.16F), 0, 1);
        slashAge = Math.min(99, slashAge + 1);
        dash = Math.max(0, dash - 1);
        cannonWas = cannon;
        cannon = clamp(cannon + (aim || fire || hold > 0 ? 0.17F : -0.10F), 0, 1);
        shieldWas = shieldNow;
        shieldNow = clamp(shieldNow + (shield ? 0.13F : -0.16F), 0, 1);
        spinWas = spin;
        spin += 0.02F + 0.55F * shieldNow;
        if (fire) {
            beamTicks++;
            fadeTicks = 0;
            lastPower = power(0);
        } else {
            fadeTicks++;
            beamTicks = 0;
        }
    }

    // ---------- Толчки ----------

    public void shot() {
        recoil.kick(1.3F);
        hold = 9;
    }

    public void hit(float strong) {
        guard.kick(-0.5F * strong);
    }

    public void land() {
        landed = 11;
    }

    public void launch() {
        launched = 13;
    }

    /** kind: 0 сверху вниз, 1 обратный, 2 широкий. */
    public void slash(int kind) {
        slashAge = 0;
        combo = kind;
    }

    /** side и ahead: куда рывок относительно тела, -1..1. */
    public void dash(float side, float ahead) {
        dash = SuitTuning.DASH_TICKS;
        roll.kick(-side * 15);
        lean.kick(ahead * 14);
        thrust.kick(0.8F);
    }

    public void swarm() {
        cast = 9;
    }

    // ---------- Для рисования ----------

    public float progress(float t) {
        return progressWas + (progress - progressWas) * t;
    }

    public float thrust(float t) {
        return Math.max(0, thrust.at(t));
    }

    public float open(float t) {
        return Math.max(-0.1F, open.at(t));
    }

    public float aiming(float t) {
        return aiming.at(t);
    }

    public float recoil(float t) {
        return recoil.at(t);
    }

    public float cannon(float t) {
        return cannonWas + (cannon - cannonWas) * t;
    }

    public float blade(float t) {
        return bladeWas + (bladeNow - bladeWas) * t;
    }

    public float shield(float t) {
        return shieldWas + (shieldNow - shieldWas) * t;
    }

    public float spin(float t) {
        return spinWas + (spin - spinWas) * t;
    }

    public float lean(float t) {
        return lean.at(t);
    }

    /** Мощность луча 0..1 растёт, пока держишь. */
    public float power(float t) {
        return clamp((beamTicks + t - 1) / SuitTuning.BEAM_GROW, 0, 1);
    }

    public float beamPower(float t) {
        return fire ? power(t) : lastPower;
    }

    public float beamFade(float t) {
        return fire ? clamp((beamTicks + t) / 3, 0, 1) : clamp(1 - (fadeTicks + t - 1) / 6, 0, 1);
    }

    /** Наклон вперёд, крен (градусы) и насколько тело опустилось (пиксели). */
    public float[] root(float t) {
        float k = landing.at(t);
        float rise = (float) Math.sin(progress(t) * PI) * (on ? 2.5F : 0);
        return new float[] {lean.at(t) + 24 * k, roll.at(t), 6.5F * k - rise};
    }

    /**
     * Меняет углы частей тела (x, y, z в радианах, порядок как в Part). На входе обычная поза игры,
     * headYaw и headPitch - куда смотрит игрок. swing - идёт удар рукой, тогда правая рука свободна.
     */
    public void pose(float[][] a, float t, float time, float headYaw, float headPitch, boolean swing) {
        float bend = lean.at(t) * RAD;
        float f = clamp(fly.at(t), 0, 1);
        float fast = clamp(Math.abs(lean.at(t)) / 78, 0, 1);
        float drift = (float) Math.sin(time * 0.09F);
        float shiver = (float) Math.sin(time * 1.9F) * 0.02F * thrust.at(t);
        if (f > 0.001F) {
            mix(a, Part.HEAD, clamp(headPitch - bend, -1.5F, 1.5F), headYaw * (1 - 0.3F * fast), 0, f);
            if (!swing) {
                mix(a, Part.RIGHT_ARM, lerp(-0.12F + 0.06F * drift, 0.30F, fast) + shiver, 0, lerp(0.50F + 0.05F * drift, 0.24F, fast), f);
            }
            mix(a, Part.LEFT_ARM, lerp(-0.12F - 0.06F * drift, 0.30F, fast) - shiver, 0, -lerp(0.50F + 0.05F * drift, 0.24F, fast), f);
            mix(a, Part.RIGHT_LEG, lerp(0.22F + 0.07F * drift, 0.05F, fast) + shiver, 0, 0.07F, f);
            mix(a, Part.LEFT_LEG, lerp(-0.34F - 0.07F * drift, 0.10F, fast) - shiver, 0, -0.07F, f);
        }
        float grow = on ? (float) Math.sin(clamp(progress(t), 0, 1) * PI) : 0;
        if (grow > 0.001F) { // раскинул руки, частицы ложатся на тело
            mix(a, Part.HEAD, headPitch * 0.5F - 0.32F, headYaw, 0, grow * 0.8F);
            mix(a, Part.RIGHT_ARM, -0.20F, 0, 0.85F, grow);
            mix(a, Part.LEFT_ARM, -0.20F, 0, -0.85F, grow);
        }
        float c = clamp(casting.at(t), 0, 1.15F);
        if (c > 0.001F) {
            mix(a, Part.RIGHT_ARM, -0.95F, 0.25F, 0.95F, c);
            mix(a, Part.LEFT_ARM, -0.95F, -0.25F, -0.95F, c);
        }
        float d = clamp(diving.at(t), 0, 1);
        if (d > 0.001F) {
            mix(a, Part.RIGHT_ARM, 0.65F, 0, 0.75F, d);
            mix(a, Part.LEFT_ARM, 0.65F, 0, -0.75F, d);
            mix(a, Part.RIGHT_LEG, -1.05F, 0, 0.08F, d);
            mix(a, Part.LEFT_LEG, 0.18F, 0, -0.05F, d);
        }
        float k = clamp(landing.at(t), 0, 1.1F);
        if (k > 0.001F) { // приземление на кулак
            mix(a, Part.HEAD, headPitch - 0.45F, headYaw, 0, k * 0.8F);
            mix(a, Part.RIGHT_LEG, -1.45F, 0.15F, 0.10F, k);
            mix(a, Part.LEFT_LEG, 0.75F, 0, -0.12F, k);
            mix(a, Part.RIGHT_ARM, -0.75F, 0, -0.10F, k);
            mix(a, Part.LEFT_ARM, 0.95F, 0, -0.65F, k);
        }
        float n = clamp(raise.at(t), 0, 1.1F);
        if (n > 0.001F) { // держит звезду над головой
            float tremble = nova > 0 ? 0.03F * (float) Math.sin(time * 2.9F) * n : 0;
            mix(a, Part.HEAD, -0.75F, 0, 0, n * 0.8F);
            mix(a, Part.RIGHT_ARM, -2.75F + tremble, 0, -0.30F, n);
            mix(a, Part.LEFT_ARM, -2.75F - tremble, 0, 0.30F, n);
            mix(a, Part.RIGHT_LEG, 0.18F, 0, 0.10F, n);
            mix(a, Part.LEFT_LEG, -0.45F, 0, -0.06F, n);
        }
        float cut = (slashAge + t) / 8;
        if (cut < 1) { // быстрый разрез и мягкое возвращение
            float k2 = clamp(cut / 0.42F, 0, 1);
            k2 = 1 - (1 - k2) * (1 - k2) * (1 - k2);
            float w = clamp((1 - cut) / 0.45F, 0, 1);
            float[][] from = {{-2.7F, 0.45F, 0.35F}, {-0.55F, -1.0F, 0}, {-1.5F, 1.15F, 0.1F}};
            float[][] to = {{-0.45F, -0.95F, 0}, {-2.5F, 0.75F, 0.3F}, {-1.6F, -1.35F, 0}};
            mix(a, Part.RIGHT_ARM, lerp(from[combo][0], to[combo][0], k2) - bend, lerp(from[combo][1], to[combo][1], k2), lerp(from[combo][2], to[combo][2], k2), w);
            mix(a, Part.LEFT_ARM, 0.45F, 0, -0.55F, w * 0.8F);
            a[Part.BODY.ordinal()][1] += w * (combo == 1 ? -1 : 1) * lerp(0.28F, -0.28F, k2);
        }
        float g = clamp(guard.at(t), 0, 1.15F);
        if (g > 0.001F) {
            mix(a, Part.LEFT_ARM, -1.42F + 0.7F * headPitch - bend, 0.55F + 0.7F * headYaw, 0, g);
        }
        float m = clamp(aiming.at(t), 0, 1.1F);
        if (m > 0.001F) {
            float shake = fire ? (float) Math.sin(time * 3.1F) * 0.018F * (0.4F + power(t)) : 0;
            mix(a, Part.RIGHT_ARM, -PI / 2 + headPitch - bend - 0.42F * recoil.at(t) * (fire ? 0.2F : 1) + shake, headYaw - 0.06F + shake, 0, m);
        }
    }

    private static void mix(float[][] a, Part part, float x, float y, float z, float k) {
        float[] p = a[part.ordinal()];
        p[0] += (x - p[0]) * k;
        p[1] += (y - p[1]) * k;
        p[2] += (z - p[2]) * k;
    }

    // ---------- Точки в мире ----------

    /**
     * Переводит точку части тела (пиксели) в блоки относительно ног игрока, так же, как её рисует Minecraft.
     * way = true переводит направление, без сдвигов.
     */
    public static double[] point(Part part, float[] angles, float[] root, float yaw, float x, float y, float z, boolean way) {
        double px = x;
        double py = y;
        double pz = z;
        double c = Math.cos(angles[0]);
        double s = Math.sin(angles[0]);
        double v = py * c - pz * s;
        pz = py * s + pz * c;
        py = v;
        c = Math.cos(angles[1]);
        s = Math.sin(angles[1]);
        v = px * c + pz * s;
        pz = -px * s + pz * c;
        px = v;
        c = Math.cos(angles[2]);
        s = Math.sin(angles[2]);
        v = px * c - py * s;
        py = px * s + py * c;
        px = v;
        double k = 0.9375 / 16;
        if (way) {
            px *= -k;
            py *= -k;
            pz *= k;
        } else {
            px = -(px + part.px) * k;
            py = -((py + part.py) / 16 - 1.501) * 0.9375 - root[2] / 16;
            pz = (pz + part.pz) * k;
        }
        // Наклон и крен вокруг пояса.
        double pivot = way ? 0 : PIVOT;
        py -= pivot;
        c = Math.cos(root[1] * RAD);
        s = Math.sin(root[1] * RAD);
        v = px * c - py * s;
        py = px * s + py * c;
        px = v;
        c = Math.cos(-root[0] * RAD);
        s = Math.sin(-root[0] * RAD);
        v = py * c - pz * s;
        pz = py * s + pz * c;
        py = v + pivot;
        c = Math.cos((180 - yaw) * RAD);
        s = Math.sin((180 - yaw) * RAD);
        return new double[] {px * c + pz * s, py, -px * s + pz * c};
    }

    /** Высота, вокруг которой наклоняется тело, в блоках. */
    public static final float PIVOT = 0.95F;

    /** Обычная стойка, если модель в этом кадре не рисовалась (вид из глаз). */
    public static float[][] still() {
        return new float[][] {{0, 0, 0}, {0, 0, 0}, {0, 0, 0.05F}, {0, 0, -0.05F}, {0, 0, 0}, {0, 0, 0}};
    }

    static float clamp(float v, float a, float b) {
        return v < a ? a : Math.min(v, b);
    }

    static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
