package com.proxydeniqa.deepwell.client;

import com.proxydeniqa.deepwell.life.Mind.Act;
import java.util.Random;

/**
 * Живое движение одного зверя: шаг без скольжения по рельефу и по стене, пружины, взгляд, замах, вздрагивание, хромота, падение.
 * Работает раз в тик, между тиками поза смешивается. Не зависит от Minecraft: его гоняет GaitTest.
 */
public final class Gait {
    /** Верх опоры рядом с высотой y или NaN, если под лапой пусто. */
    public interface Ground {
        double top(double x, double y, double z);
    }

    /** Что происходит со зверем в этот тик. */
    public static final class In {
        public double x, y, z;
        public float yaw;
        public Act act = Act.REST;
        public float alarm;
        /** Куда смотрит, null = никуда. */
        public double[] gaze;
        /** Тики с начала удара, -1 = не бьёт. */
        public int strike = -1;
        public boolean climbs;
        /** По биту на раненую ногу. */
        public int wounds;
        public boolean air;
        public float halfWidth = 0.5F;
        public Ground ground;
    }

    /** Замах, удар и отдача: сервер бьёт на тике HIT. */
    public static final int HIT = 11;
    public static final int STRIKE = 26;

    // Поза одним массивом: так её легко смешивать.
    static final int OX = 0, OY = 1, OZ = 2, PITCH = 3, ROLL = 4, TWIST = 5, BEND = 6, NECK_YAW = 7, NECK_PITCH = 8, HEAD_ROLL = 9, JAW = 10, EAR = 11, BREATH = 12,
            CLIMB = 13, SHIFT = 14, RAISE = 15, GLOW = 16, TAIL = 17;

    private static final class Spring {
        float x, v;

        void pull(float to, float stiff, float keep) {
            v = (v + (to - x) * stiff) * keep;
            x += v;
        }
    }

    private static final class Foot {
        double x, y, z, fx, fy, fz, tx, ty, tz;
        int swing = -1;
        int time = 6;
        float high;
    }

    private final Anatomy body;
    private final Random random;
    private final Foot[] feet;
    private float[] now;
    private float[] old;
    private final Spring[] s = new Spring[TAIL];
    private final Spring[][] tail;
    private boolean started;
    private double px, py, pz;
    private float pyaw;
    private float climb;
    private float breath;
    private int clock;
    private int quirk = 60;
    private int quirkKind;
    private int quirkAge = 99;
    private float idleYaw, idlePitch;
    private Fall fall;
    /** Сколько ступней встало в этот тик и насколько сильно: по ним звучат шаги. */
    public int steps;

    public Gait(Anatomy body, long seed) {
        this.body = body;
        random = new Random(seed);
        feet = new Foot[body.legs.length];
        for (int i = 0; i < feet.length; i++) {
            feet[i] = new Foot();
        }
        for (int i = 0; i < s.length; i++) {
            s[i] = new Spring();
        }
        tail = new Spring[body.tails][2];
        for (Spring[] one : tail) {
            one[0] = new Spring();
            one[1] = new Spring();
        }
        now = new float[TAIL + body.tails * 2 + feet.length * 3];
        old = now.clone();
        quirk = 20 + random.nextInt(100);
        breath = random.nextFloat() * 6;
    }

    public float[] pose(float t) {
        float[] out = new float[now.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = old[i] + (now[i] - old[i]) * t;
        }
        return out;
    }

    int foot(int leg) {
        return TAIL + body.tails * 2 + leg * 3;
    }

    // ---------- Система зверя: вправо, вверх от спины, вперёд ----------

    private final double[] origin = new double[3];
    private final double[] right = new double[3];
    private final double[] up = new double[3];
    private final double[] ahead = new double[3];

    private void frame(In in) {
        double a = Math.toRadians(in.yaw);
        double fx = -Math.sin(a), fz = Math.cos(a);
        double phi = Math.toRadians(88 * climb);
        double c = Math.cos(phi), n = Math.sin(phi);
        set(right, -fz, 0, fx);
        set(ahead, fx * c, n, fz * c);
        set(up, -fx * n, c, -fz * n);
        double shift = in.halfWidth * climb;
        set(origin, in.x + fx * shift, in.y + body.stand / 8 * climb, in.z + fz * shift);
    }

    private static void set(double[] v, double x, double y, double z) {
        v[0] = x;
        v[1] = y;
        v[2] = z;
    }

    /** Из единиц модели в мир. */
    private double[] world(double x, double y, double z) {
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) {
            out[i] = origin[i] + (right[i] * x + up[i] * y - ahead[i] * z) / 8;
        }
        return out;
    }

    private float[] local(double x, double y, double z) {
        double dx = x - origin[0], dy = y - origin[1], dz = z - origin[2];
        return new float[] {(float) (8 * (dx * right[0] + dy * right[1] + dz * right[2])), (float) (8 * (dx * up[0] + dy * up[1] + dz * up[2])), (float) (-8 * (dx * ahead[0] + dy * ahead[1] + dz * ahead[2]))};
    }

    // ---------- Тик ----------

    public void tick(In in) {
        clock++;
        steps = 0;
        old = now;
        now = new float[old.length];
        if (fall != null) {
            frame(in);
            fall.tick(in.ground);
            fall.write();
            return;
        }
        if (!started || Math.abs(in.x - px) + Math.abs(in.y - py) + Math.abs(in.z - pz) > 6) {
            place(in);
        }
        climb += Math.max(-0.12F, Math.min(0.12F, (in.climbs ? 1 : 0) - climb));
        frame(in);
        double vx = in.x - px, vy = in.y - py, vz = in.z - pz;
        float turn = wrap(in.yaw - pyaw);
        px = in.x;
        py = in.y;
        pz = in.z;
        pyaw = in.yaw;
        // Скорость вдоль тела и вбок.
        double fast = Math.sqrt(vx * vx + vz * vz + (climb > 0.5F ? vy * vy : 0));
        walk(in, vx, climb > 0.5F ? vy : 0, vz, fast);
        lean(in, (float) fast, turn);
        look(in, (float) fast);
        wag(in, turn, (float) fast);
        write();
        if (!started) {
            old = now.clone();
            started = true;
        }
    }

    private void place(In in) {
        started = false;
        px = in.x;
        py = in.y;
        pz = in.z;
        pyaw = in.yaw;
        climb = in.climbs ? 1 : 0;
        frame(in);
        for (int i = 0; i < feet.length; i++) {
            double[] at = home(in, i, 0, 0, 0);
            Foot f = feet[i];
            f.x = at[0];
            f.y = at[1];
            f.z = at[2];
            f.swing = -1;
        }
    }

    /** Где лапа хочет стоять. Под ней пусто - ставит её ближе к телу. */
    private double[] home(In in, int leg, double vx, double vy, double vz) {
        Anatomy.Leg l = body.legs[leg];
        double wide = in.act == Act.WARN ? 1.25 : 1.1;
        double[] at = null;
        for (int i = 0; i < 4; i++) {
            double k = 1 - i * 0.22;
            at = world(l.x() * wide * k, 0, (l.z() + (l.knee() < 0 ? 0.6 : -0.4)) * k);
            at[0] += vx;
            at[1] += vy;
            at[2] += vz;
            if (climb > 0.5F) {
                return at; // на стене опора - сама плоскость стены
            }
            double top = in.air ? Double.NaN : in.ground.top(at[0], in.y, at[2]);
            if (!Double.isNaN(top)) {
                at[1] = top;
                return at;
            }
        }
        at = world(l.x(), 0, l.z());
        at[1] = in.y - 0.18;
        return at;
    }

    private void walk(In in, double vx, double vy, double vz, double fast) {
        int swinging = -1;
        for (int i = 0; i < feet.length; i++) {
            if (feet[i].swing >= 0) {
                swinging = body.legs[i].beat();
            }
        }
        float stride = (float) Math.min(body.stride, 0.12 + fast * 3.2);
        // Самая отставшая лапа решает, чья очередь шагать.
        double worst = 0;
        int beat = -1;
        double[][] homes = new double[feet.length][];
        for (int i = 0; i < feet.length; i++) {
            homes[i] = home(in, i, vx * 2, vy * 2, vz * 2);
            double off = dist(feet[i], homes[i]);
            if (feet[i].swing < 0 && off > worst) {
                worst = off;
                beat = body.legs[i].beat();
            }
        }
        boolean go = worst > stride && (swinging < 0 || worst > stride * 2.2);
        int time = (int) Math.max(3, Math.min(8, 8 - fast * 18));
        for (int i = 0; i < feet.length; i++) {
            Foot f = feet[i];
            boolean hurt = (in.wounds >> i & 1) != 0;
            if (f.swing < 0 && go && body.legs[i].beat() == beat && dist(f, homes[i]) > stride * 0.35) {
                f.fx = f.x;
                f.fy = f.y;
                f.fz = f.z;
                f.swing = 0;
                f.time = hurt ? time + 2 : time; // раненую несёт дольше, а стоит на ней меньше
                f.high = (float) Math.min(0.42, 0.1 + dist(f, homes[i]) * 0.3);
            }
            if (f.swing < 0) {
                if (in.air && climb < 0.5F) { // в воздухе лапы висят под телом
                    f.x += (homes[i][0] - f.x) * 0.5;
                    f.y += (homes[i][1] - f.y) * 0.5;
                    f.z += (homes[i][2] - f.z) * 0.5;
                }
                continue;
            }
            f.swing++;
            float left = f.time - f.swing;
            double[] to = home(in, i, vx * (left + f.time * 0.55), vy * (left + f.time * 0.55), vz * (left + f.time * 0.55));
            float p = Math.min(1, f.swing / (float) f.time);
            float e = p * p * (3 - 2 * p);
            double lift = Math.sin(Math.PI * Math.pow(p, 0.8)) * f.high;
            f.x = f.fx + (to[0] - f.fx) * e + up[0] * lift;
            f.y = f.fy + (to[1] - f.fy) * e + up[1] * lift;
            f.z = f.fz + (to[2] - f.fz) * e + up[2] * lift;
            if (p >= 1) {
                f.swing = -1;
                steps++;
                Anatomy.Leg l = body.legs[i];
                float heavy = Math.min(1.4F, 0.35F + (float) fast * 5) * (hurt ? 2.4F : 1);
                s[OY].v -= 0.18F * heavy;
                s[ROLL].v += Math.signum(l.x()) * -0.5F * heavy;
                s[PITCH].v += Math.signum(l.z()) * 0.35F * heavy;
            }
        }
    }

    private static double dist(Foot f, double[] to) {
        double x = f.x - to[0], y = (f.y - to[1]) * 0.6, z = f.z - to[2];
        return Math.sqrt(x * x + y * y + z * z);
    }

    private void lean(In in, float fast, float turn) {
        float[] mean = new float[4]; // перёд, зад, лево, право
        int half = Math.max(1, feet.length / 2);
        float all = 0;
        float front = -99, back = 99;
        for (int i = 0; i < feet.length; i++) {
            Foot f = feet[i];
            float y = local(f.x, f.swing >= 0 ? f.fy : f.y, f.z)[1];
            if (climb > 0.5F) {
                y = 0;
            }
            y = Math.max(-7, Math.min(7, y));
            Anatomy.Leg l = body.legs[i];
            all += y / feet.length;
            mean[l.z() < 0 ? 0 : 1] += y / half;
            mean[l.x() < 0 ? 2 : 3] += y / half;
            front = Math.max(front, -l.z());
            back = Math.min(back, -l.z());
        }
        float slope = (float) Math.toDegrees(Math.atan2(mean[0] - mean[1], Math.max(4, front - back)));
        float cant = (float) Math.toDegrees(Math.atan2(mean[3] - mean[2], Math.max(4, Math.abs(body.legs.length == 0 ? 4 : body.legs[0].x() * 2))));
        float crouch = switch (in.act) {
            case SLEEP -> 1;
            case REST -> 0.12F;
            case EAT -> 0.3F;
            case CHECK -> 0.42F;
            case HUNT -> 0.3F;
            case WATCH -> 0.05F;
            case WARN -> -0.12F;
            default -> 0;
        };
        float down = body.stand - (body.stand - body.low) * crouch + all * 0.75F;
        float ox = 0, oz = 0, nod = 0;
        float stiff = 0.16F, keep = 0.68F;
        if (in.strike >= 0 && in.strike < STRIKE) {
            // Замах медленный и назад, удар резкий, потом тело догоняет себя.
            if (in.strike < HIT - 2) {
                float p = in.strike / (float) (HIT - 2);
                oz = body.lunge * 0.55F * p;
                down -= (body.stand - body.low) * 0.35F * p;
                nod = 7 * p;
            } else if (in.strike < HIT + 3) {
                oz = -body.lunge;
                nod = -9;
                stiff = 0.62F;
                keep = 0.62F;
            }
        }
        if (in.act == Act.WARN) { // топчется и бьёт лапами
            nod += 5 * (float) Math.max(0, Math.sin(clock * 0.35));
        }
        for (int i = 0; i < feet.length; i++) {
            if ((in.wounds >> i & 1) != 0 && feet[i].swing < 0) { // бережёт раненую: валится от неё
                cant += Math.signum(body.legs[i].x()) * 4;
                slope += body.legs[i].z() < 0 ? 3 : -3;
            }
        }
        float breathes = in.act == Act.HUNT || in.act == Act.FLEE ? 0.42F : in.act == Act.SLEEP ? 0.055F : 0.1F + 0.12F * in.alarm;
        breath += breathes;
        s[OY].pull(down, stiff, keep);
        s[OX].pull(ox, stiff, keep);
        s[OZ].pull(oz, stiff, keep);
        s[PITCH].pull(slope * 0.85F + nod - fast * 14, stiff, keep);
        s[ROLL].pull(cant * 0.7F + Math.max(-9, Math.min(9, turn * 1.1F)) * Math.min(1, fast * 8), 0.14F, 0.68F);
        s[BEND].pull(Math.max(-26, Math.min(26, -turn * 3.4F)), 0.18F, 0.62F);
        s[BREATH].x = (float) Math.sin(breath) * (in.act == Act.HUNT || in.act == Act.FLEE ? 1 : 0.7F);
    }

    private void look(In in, float fast) {
        if (--quirk <= 0) {
            quirk = 50 + random.nextInt(140);
            quirkKind = random.nextInt(4);
            quirkAge = 0;
            idleYaw = (random.nextFloat() - 0.5F) * 70;
            idlePitch = (random.nextFloat() - 0.6F) * 24;
        }
        quirkAge++;
        float yaw = idleYaw, pitch = idlePitch, roll = 0, jaw = 0.04F, ear = 0.15F;
        float stiff = 0.07F;
        if (in.gaze != null && in.act != Act.SLEEP && in.act != Act.EAT) {
            float[] to = local(in.gaze[0], in.gaze[1], in.gaze[2]);
            float hx = to[0], hy = to[1] - body.stand - body.neck[1], hz = to[2] - body.neck[2] - body.chestZ;
            yaw = Math.max(-78, Math.min(78, (float) Math.toDegrees(Math.atan2(-hx, -hz))));
            pitch = Math.max(-45, Math.min(50, (float) Math.toDegrees(Math.atan2(hy, Math.hypot(hx, hz)))));
            stiff = 0.1F + 0.14F * in.alarm; // встревожен - поворачивается резко
        } else if (fast > 0.02F) {
            yaw *= 0.35F;
        }
        switch (in.act) {
            case SLEEP -> {
                yaw = 24;
                pitch = -26;
                ear = -0.4F;
            }
            case EAT -> {
                yaw = 6 * (float) Math.sin(clock * 0.09);
                pitch = -36 + 7 * (float) Math.sin(clock * 0.55);
                jaw = 0.35F + 0.35F * (float) Math.sin(clock * 0.9);
            }
            case WATCH -> {
                ear = 0.6F + 0.4F * in.alarm;
                roll = 9 * (float) Math.sin(clock * 0.045);
            }
            case CHECK -> {
                ear = 1;
                roll = 13 * (float) Math.sin(clock * 0.07);
                jaw = 0.12F;
            }
            case WARN -> {
                ear = -1;
                jaw = 0.7F + 0.2F * (float) Math.sin(clock * 0.8);
                pitch += 8;
            }
            case HUNT -> {
                ear = 0.7F;
                jaw = 0.25F;
            }
            case FLEE -> {
                ear = -0.9F;
                pitch = 4;
            }
            default -> {}
        }
        if (in.strike >= 0 && in.strike < STRIKE) {
            stiff = 0.5F;
            jaw = in.strike < HIT ? 0.2F + 0.8F * in.strike / HIT : in.strike < HIT + 2 ? 0 : 0.1F;
            pitch += in.strike < HIT - 2 ? 16 : in.strike < HIT + 3 ? -14 : 0;
            ear = -0.6F;
        }
        // Мелкие случайные движения: встряхнуть головой, дёрнуть ухом, принюхаться, переступить.
        if (quirkAge < 14 && in.act != Act.SLEEP && in.act != Act.HUNT) {
            switch (quirkKind) {
                case 0 -> s[HEAD_ROLL].v += (quirkAge % 4 < 2 ? 5 : -5) * (1 - quirkAge / 14F);
                case 1 -> s[EAR].v += quirkAge == 1 || quirkAge == 5 ? -0.5F : 0;
                case 2 -> pitch += 10 + 4 * (float) Math.sin(quirkAge * 1.6);
                default -> s[ROLL].v += quirkAge == 1 ? 1.6F : 0;
            }
        }
        s[NECK_YAW].pull(yaw - s[BEND].x * 0.4F, stiff, 0.66F);
        s[NECK_PITCH].pull(pitch - s[PITCH].x * 0.7F, stiff, 0.66F);
        s[HEAD_ROLL].pull(roll, 0.12F, 0.7F);
        s[JAW].pull(jaw, in.strike >= HIT ? 0.8F : 0.3F, 0.6F);
        s[EAR].pull(ear, 0.22F, 0.72F);
        s[GLOW].pull(in.act == Act.SLEEP ? 0.15F : 0.45F + 0.55F * in.alarm, 0.08F, 0.6F);
    }

    private void wag(In in, float turn, float fast) {
        float lift = body.tailRest + switch (in.act) {
            case WARN -> 34;
            case FLEE -> -10;
            case HUNT -> 14;
            case WATCH, CHECK -> 9;
            case SLEEP -> -6;
            default -> 0;
        };
        float sway = in.act == Act.SLEEP ? 0 : in.act == Act.WARN ? 9 : 4 + fast * 20;
        float was = -s[BEND].x * 0.6F + turn * 1.6F;
        for (int i = 0; i < tail.length; i++) { // каждое звено догоняет предыдущее
            float to = was * 0.8F + sway * (float) Math.sin(clock * (0.07 + fast * 0.9) - i * 0.7) * (0.4F + i * 0.18F);
            tail[i][0].pull(to, 0.2F - i * 0.012F, 0.74F);
            was = tail[i][0].x * 0.55F;
            float curl = in.act == Act.SLEEP ? 0 : i * 2.2F;
            tail[i][1].pull(lift / Math.max(1, tail.length) * 1.6F + curl - s[PITCH].x / Math.max(1, tail.length) - s[OY].v * 3, 0.18F, 0.72F);
            if (in.act == Act.SLEEP) {
                tail[i][0].pull(16, 0.05F, 0.8F);
            }
        }
    }

    private void write() {
        for (int i = 0; i < TAIL; i++) {
            now[i] = s[i].x;
        }
        now[CLIMB] = climb;
        for (int i = 0; i < tail.length; i++) {
            now[TAIL + i * 2] = tail[i][0].x;
            now[TAIL + i * 2 + 1] = tail[i][1].x;
        }
        for (int i = 0; i < feet.length; i++) {
            float[] at = local(feet[i].x, feet[i].y, feet[i].z);
            System.arraycopy(at, 0, now, foot(i), 3);
        }
    }

    /** Ударили: dx, dz - куда толкнуло в мире, power 0..1. Тело качнётся туда же, голова дёрнется следом. */
    public void flinch(double dx, double dz, float power) {
        double l = Math.hypot(dx, dz);
        if (l < 1.0E-4 || fall != null) {
            return;
        }
        float k = 0.5F + power * 1.6F;
        float x = (float) ((dx * right[0] + dz * right[2]) / l), z = (float) ((dx * ahead[0] + dz * ahead[2]) / l);
        s[OX].v += x * 1.5F * k;
        s[OZ].v -= z * 1.5F * k;
        s[ROLL].v -= x * 7 * k;
        s[PITCH].v += z * -5 * k;
        s[OY].v -= 0.8F * k;
        s[NECK_YAW].v += x * 16 * k;
        s[NECK_PITCH].v += 9 * k;
        s[EAR].v -= 0.8F;
        s[JAW].v += 0.4F * k;
        for (Spring[] one : tail) {
            one[0].v += x * 8 * k;
        }
    }

    public boolean fell() {
        return fall != null;
    }

    /** Умер: дальше тело падает само. dx, dz - куда толкнул последний удар. */
    public void die(In in, double dx, double dz) {
        if (fall == null) {
            frame(in);
            fall = new Fall(dx, dz);
        }
    }

    static float wrap(float v) {
        v %= 360;
        return v > 180 ? v - 360 : v < -180 ? v + 360 : v;
    }

    // ---------- Падение: туловище - жёсткая коробка из шести точек, лапы привязаны к ней верёвками ----------

    private final class Fall {
        final double[][] p;
        final double[][] o;
        final int[][] links;
        final double[] rest;
        final float w, l, h;
        int age;

        Fall(double dx, double dz) {
            float wide = 2, longer = 3;
            for (Anatomy.Leg leg : body.legs) {
                wide = Math.max(wide, Math.abs(leg.x()));
                longer = Math.max(longer, Math.abs(leg.z()));
            }
            w = wide;
            l = longer;
            h = Math.max(2, body.stand - body.low) * 0.55F;
            p = new double[6 + feet.length][];
            float y = s[OY].x;
            for (int i = 0; i < 4; i++) {
                p[i] = world((i % 2 == 0 ? -w : w), y - h * 0.5F, i < 2 ? -l : l);
            }
            p[4] = world(0, y + h, -l * 0.8F);
            p[5] = world(0, y + h, l * 0.8F);
            for (int i = 0; i < feet.length; i++) {
                p[6 + i] = new double[] {feet[i].x, feet[i].y, feet[i].z};
            }
            o = new double[p.length][];
            double k = Math.max(1.0E-4, Math.hypot(dx, dz));
            // Валится на тот бок, куда толкнули: дальний край подбрасывает, верх уводит в сторону.
            double over = (dx * right[0] + dz * right[2]) / k;
            int way = Math.abs(over) < 0.15 ? random.nextBoolean() ? 1 : -1 : over > 0 ? 1 : -1;
            for (int i = 0; i < p.length; i++) {
                o[i] = p[i].clone();
                double push = i < 6 ? 0.06 : 0;
                double side = i == 4 || i == 5 ? 0.2 * way : 0;
                double lift = i < 4 && (i % 2 == 0) == (way > 0) ? 0.05 + 0.055 * w : 0;
                for (int c = 0; c < 3; c++) {
                    o[i][c] -= right[c] * side + up[c] * lift;
                }
                o[i][0] -= dx / k * push;
                o[i][2] -= dz / k * push;
            }
            links = new int[15][];
            rest = new double[15];
            int n = 0;
            for (int i = 0; i < 6; i++) {
                for (int j = i + 1; j < 6; j++) {
                    links[n] = new int[] {i, j};
                    rest[n++] = far(p[i], p[j]);
                }
            }
        }

        double far(double[] a, double[] b) {
            return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
        }

        void tick(Ground ground) {
            age++;
            for (int i = 0; i < p.length; i++) {
                for (int c = 0; c < 3; c++) {
                    double v = (p[i][c] - o[i][c]) * 0.97;
                    o[i][c] = p[i][c];
                    p[i][c] += v - (c == 1 ? 0.045 : 0);
                }
            }
            double[] tops = new double[p.length];
            for (int i = 0; i < p.length; i++) {
                tops[i] = ground.top(p[i][0], p[i][1], p[i][2]);
            }
            for (int pass = 0; pass < 8; pass++) {
                for (int i = 0; i < links.length; i++) {
                    hold(p[links[i][0]], p[links[i][1]], rest[i], 0.5, false);
                }
                for (int i = 0; i < feet.length; i++) {
                    Anatomy.Leg leg = body.legs[i];
                    int corner = (leg.z() < 0 ? 0 : 2) + (leg.x() < 0 ? 0 : 1);
                    hold(p[corner], p[6 + i], (leg.up() + leg.low()) * 0.9 / 8, 0.08, true);
                    if (far(p[corner], p[6 + i]) < 0.25) {
                        hold(p[corner], p[6 + i], 0.25, 0.1, false);
                    }
                }
                for (int i = 0; i < p.length; i++) {
                    if (!Double.isNaN(tops[i]) && p[i][1] < tops[i] + 0.04) {
                        p[i][1] = tops[i] + 0.04;
                        for (int c = 0; c < 3; c += 2) { // трение о землю
                            p[i][c] = o[i][c] + (p[i][c] - o[i][c]) * 0.6;
                        }
                        if (o[i][1] < p[i][1] - 0.02) {
                            o[i][1] = p[i][1] + 0.02;
                        }
                    }
                }
            }
        }

        void hold(double[] a, double[] b, double want, double share, boolean rope) {
            double d = Math.max(1.0E-5, far(a, b));
            if (rope && d < want) {
                return;
            }
            double k = (d - want) / d;
            for (int c = 0; c < 3; c++) {
                double m = (b[c] - a[c]) * k;
                a[c] += m * share;
                b[c] -= m * (1 - share);
            }
        }

        void write() {
            float[][] q = new float[p.length][];
            for (int i = 0; i < p.length; i++) {
                q[i] = local(p[i][0], p[i][1], p[i][2]);
            }
            float[] f = new float[3], r = new float[3], m = new float[3], t = new float[3];
            for (int c = 0; c < 3; c++) {
                f[c] = q[0][c] + q[1][c] - q[2][c] - q[3][c];
                r[c] = q[1][c] + q[3][c] - q[0][c] - q[2][c];
                m[c] = (q[0][c] + q[1][c] + q[2][c] + q[3][c]) / 4;
                t[c] = (q[4][c] + q[5][c]) / 2 - m[c];
            }
            unit(f);
            unit(r);
            unit(t);
            float twist = (float) Math.toDegrees(Math.atan2(-f[0], -f[2]));
            float pitch = (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, f[1]))));
            float roll = (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, r[1] / Math.max(0.05, Math.cos(Math.toRadians(pitch)))))));
            roll = t[1] < 0 ? 180 - roll : roll;
            for (int i = 0; i < s.length; i++) {
                now[i] = old[i];
            }
            now[OX] = m[0] + t[0] * h * 0.5F;
            now[OY] = m[1] + t[1] * h * 0.5F;
            now[OZ] = m[2] + t[2] * h * 0.5F;
            now[TWIST] = old[TWIST] + wrap(twist - old[TWIST]);
            now[PITCH] = pitch;
            now[ROLL] = old[ROLL] + wrap(roll - old[ROLL]);
            now[BEND] = old[BEND] * 0.9F;
            now[NECK_YAW] = old[NECK_YAW] * 0.92F;
            now[NECK_PITCH] += (-24 - old[NECK_PITCH]) * 0.12F;
            now[JAW] += (0.35F - old[JAW]) * 0.1F;
            now[EAR] += (-0.5F - old[EAR]) * 0.15F;
            now[GLOW] = old[GLOW] * 0.93F;
            now[BREATH] = old[BREATH] * 0.8F;
            for (int i = 0; i < tail.length; i++) {
                now[TAIL + i * 2] = old[TAIL + i * 2] * 0.96F;
                now[TAIL + i * 2 + 1] = old[TAIL + i * 2 + 1] + ((i == 0 ? -20 : 3) - old[TAIL + i * 2 + 1]) * 0.1F;
            }
            for (int i = 0; i < feet.length; i++) {
                System.arraycopy(q[6 + i], 0, now, foot(i), 3);
            }
        }

        void unit(float[] v) {
            float d = (float) Math.max(1.0E-4, Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]));
            v[0] /= d;
            v[1] /= d;
            v[2] /= d;
        }
    }
}
