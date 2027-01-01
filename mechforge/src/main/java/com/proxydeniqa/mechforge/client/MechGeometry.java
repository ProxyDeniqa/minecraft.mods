package com.proxydeniqa.mechforge.client;

import com.proxydeniqa.mechforge.Build;
import com.proxydeniqa.mechforge.Limbs;
import com.proxydeniqa.mechforge.MechTuning;
import com.proxydeniqa.mechforge.Patina;

/**
 * Модель робота по сборке: каждая деталь - свой метод с точкой крепления, поэтому любые сочетаются.
 * Не зависит от Minecraft. Y вверх, перёд -Z, X вправо, единица = пиксель модели.
 */
public final class MechGeometry extends Backs {
    private static final float[] BACK = {0, 0, 1};
    private static final float PI = (float) Math.PI;

    /** Чья деталь рисуется сейчас: своя сборка или сборка с чужой деталью. */
    private Build build;
    private final Build own;
    private Build[] grafts;
    private final MechPose pose;
    private final Build.Torso torso;
    private final float waist;
    /** Где сейчас кулак, остриё или бур, правый и левый. */
    private final float[][] tips = new float[2][];
    /** Дуло головы, концы крыльев, конец хвоста, ядро в груди. */
    private final float[][] ends = new float[5][];
    /** Вид из кабины: корпус качается слабее, чтобы не укачивало. */
    private final float calm;
    /** Поворот головы: держит цель, даже когда торс крутит удар. */
    private float look;
    /** Чего не хватает, по биту на номер из Limbs. */
    private int gone;

    private MechGeometry(Build build, MechPose pose, boolean inside, Sink sink) {
        super(sink);
        this.build = build;
        this.own = build;
        this.grafts = pose.grafts;
        this.pose = pose;
        this.torso = build.torsoPart();
        this.waist = mix(torso.waist, build.stump(), pose.sunk);
        this.gone = pose.gone;
        this.calm = inside ? 0.3F : 1;
        float beat = 0.86F + 0.14F * sin(pose.time * 0.11F);
        // Сломанный робот искрит неоном, спящий почти погашен.
        float flicker = pose.slump > 0.5F ? sin(pose.time * 1.7F) * sin(pose.time * 0.63F) > 0.55F ? 0.8F : 0.12F : 0;
        neon = Math.max(mix(0.16F, beat, pose.power), flicker);
        shade = 1 + 0.9F * pose.flash;
        rime = inside ? 0 : pose.frost;
        far = inside ? 0 : pose.far;
        hull();
    }

    public static void build(Build build, MechPose pose, Sink sink) {
        MechGeometry mech = new MechGeometry(build, pose, false, sink);
        if (pose.built < 1) {
            mech.crane();
        }
        mech.legs();
        mech.torsoFrame();
        mech.torso();
        mech.lift();
        if (mech.has(Limbs.HEAD)) {
            mech.head();
        }
        if (mech.has(Limbs.ARM_RIGHT)) {
            mech.arm(1);
        }
        if (mech.has(Limbs.ARM_LEFT)) {
            mech.arm(-1);
        }
        if (mech.has(Limbs.WING_RIGHT)) {
            mech.wing(1);
        }
        if (mech.has(Limbs.WING_LEFT)) {
            mech.wing(-1);
        }
        mech.stumps();
        mech.pop();
        if (mech.has(Limbs.TAIL)) {
            mech.tail();
        }
    }

    // ---------- Чужие детали ----------

    /** Цвета по номерам красок: сначала свои пять, потом по пять на каждую чужую деталь. */
    public static int[] palette(Build build, Build[] grafts) {
        int[] all = new int[5 * (1 + Limbs.COUNT)];
        for (int i = 0; i <= Limbs.COUNT; i++) {
            Build from = i > 0 && grafts != null && grafts[i - 1] != null ? grafts[i - 1] : build;
            all[i * 5] = 0xFFFFFF;
            all[i * 5 + 1] = Build.matte(from.armor());
            all[i * 5 + 2] = Build.matte(from.trim());
            all[i * 5 + 3] = from.neon();
            all[i * 5 + 4] = build.coreColor();
        }
        return all;
    }

    /** Дальше рисуется эта деталь: чужая берёт свой вариант, уровень и краски. */
    private void take(int limb) {
        int slot = Limbs.slot(limb);
        Build from = grafts == null ? null : grafts[limb];
        build = from == null ? limb == Limbs.ARM_LEFT || limb == Limbs.ARM_RIGHT ? own.sided(limb == Limbs.ARM_LEFT) : own : own.grafted(slot, from).colored(from);
        dye = from == null ? 0 : 5 * (limb + 1);
        dress(slot);
    }

    /** Дальше рисуется корпус. */
    private void body() {
        build = own;
        dye = 0;
        dress(1);
    }

    private void dress(int slot) {
        coat = build.trophy(slot) ? GILDED : coat(build.look());
        lace = build.trophy(slot) ? GOLD : Patina.spotted(build.trim()) ? PATINA : null;
    }

    private boolean has(int limb) {
        return (gone >> limb & 1) == 0;
    }

    /** Обрывы на месте оторванного: гнездо, рваный металл и провода, которые ещё искрят. */
    private void stumps() {
        body();
        float w = torso.wide / 2F;
        float d = torso.deep / 2F;
        if (!has(Limbs.HEAD)) {
            stump(0, torso.high + 0.4F, -0.6F, 0, 0, 3.2F);
        }
        for (int s = -1; s <= 1; s += 2) {
            if (!has(s > 0 ? Limbs.ARM_RIGHT : Limbs.ARM_LEFT)) {
                stump(s * (torso.armX - 5 * torso.arm), torso.armY, 1, 0, -s * 90, 3.4F * torso.arm);
            }
            if (build.flies() && !has(s > 0 ? Limbs.WING_RIGHT : Limbs.WING_LEFT)) {
                stump(s * w * 0.72F, torso.high - 4.5F, d + 1.2F, 90, 0, 2.6F);
            }
        }
        if (build.tailed() && !has(Limbs.TAIL)) {
            stump(0, 2.6F, d - 1, 90, 0, 3.4F);
        }
    }

    /** Одно гнездо: наружу смотрит его Y. */
    private void stump(float x, float y, float z, float tip, float roll, float r) {
        push();
        move(x, y, z);
        turnZ(roll);
        turnX(tip);
        prism(TRIM, -0.6F, 0.9F, r, r * 0.9F, 8);
        prism(DARK, 0.9F, 1.1F, r * 0.74F, r * 0.74F, 8);
        for (int i = 0; i < 5; i++) { // рваные края
            push();
            turnY(i * 72 + 20 * sin(i * 5.3F));
            taper(STEEL, 0.6F, -r * 0.3F, r * 0.62F, r * 0.3F, r * 0.92F, 2 + 1.3F * (i % 3), -0.2F, r * 0.8F, 0.3F, r * 1.05F);
            pop();
        }
        float was = neon;
        for (int i = 0; i < 3; i++) { // провода: каждый мигает сам
            neon = sin(pose.time * (0.9F + 0.37F * i) + i * 2.1F) * sin(pose.time * 0.31F + i) > 0.45F ? was : was * 0.2F;
            push();
            turnY(i * 120 + 30);
            move(0, 1, r * 0.34F);
            turnX(16 + 9 * i);
            box(DARK, -0.3F, 0, -0.3F, 0.3F, 1.8F + i * 0.5F, 0.3F);
            box(NEON, -0.35F, 1.8F + i * 0.5F, -0.35F, 0.35F, 2.4F + i * 0.5F, 0.35F);
            pop();
        }
        neon = was;
        pop();
    }

    // Детали для физики (fx/Bodies): тяжёлые первыми, в этом порядке робот и собирается обратно.
    public static final int PART_TORSO = 0;
    public static final int PART_LEGS = 1;
    public static final int PART_LEG_LEFT = 2;
    public static final int PART_TAIL = 3;
    public static final int PART_ARM_RIGHT = 4;
    public static final int PART_ARM_LEFT = 5;
    public static final int PART_WING_RIGHT = 6;
    public static final int PART_WING_LEFT = 7;
    public static final int PART_HEAD = 8;
    public static final int PARTS = 9;

    /** Одна деталь отдельно, на своём месте в роботе. Ноги - две детали. Чего нет, то пусто. */
    public static void part(Build build, MechPose pose, int part, Sink sink) {
        MechGeometry mech = new MechGeometry(build, pose, false, sink);
        mech.gone = 0; // деталь нужна, даже если её только что оторвали
        mech.grafts = null; // и ровно такая, какую просят
        if (part == PART_LEGS || part == PART_LEG_LEFT) {
            mech.leg(part == PART_LEGS ? 1 : -1);
            return;
        }
        if (part == PART_TORSO) {
            mech.hips();
        }
        mech.torsoFrame();
        switch (part) {
            case PART_TORSO -> mech.torso();
            case PART_ARM_RIGHT -> mech.arm(1);
            case PART_ARM_LEFT -> mech.arm(-1);
            case PART_WING_RIGHT -> mech.wing(1);
            case PART_WING_LEFT -> mech.wing(-1);
            case PART_HEAD -> mech.head();
            default -> {
                mech.pop();
                mech.tail();
            }
        }
    }

    /** Вид глазами пилота: кабина, руки и ноги, корпус снаружи не мешает. */
    public static void inside(Build build, MechPose pose, Sink sink) {
        MechGeometry mech = new MechGeometry(build, pose, true, sink);
        mech.legs();
        mech.torsoFrame();
        mech.cockpit();
        if (mech.has(Limbs.ARM_RIGHT)) {
            mech.arm(1);
        }
        if (mech.has(Limbs.ARM_LEFT)) {
            mech.arm(-1);
        }
        mech.stumps();
        mech.pop();
    }

    /** Концы рук в пикселях модели: туда бьют искры. */
    public static float[][] tips(Build build, MechPose pose) {
        MechGeometry mech = new MechGeometry(build, pose, false, (xyz, uv, nx, ny, nz, shade, glow, paint) -> { });
        mech.torsoFrame();
        mech.arm(1);
        mech.arm(-1);
        return mech.tips;
    }

    public static final int MUZZLE = 0;
    public static final int WING_RIGHT = 1;
    public static final int WING_LEFT = 2;
    public static final int TAIL = 3;
    public static final int CORE = 4;

    /** Дуло головы, концы крыльев и хвоста, ядро: отсюда идут луч, разряды и удары. Чего нет, то null. */
    public static float[][] ends(Build build, MechPose pose) {
        MechGeometry mech = new MechGeometry(build, pose, false, (xyz, uv, nx, ny, nz, shade, glow, paint) -> { });
        mech.torsoFrame();
        mech.ends[CORE] = mech.point(0, 3, -mech.torso.deep / 2F - 3);
        mech.head();
        if (mech.has(Limbs.WING_RIGHT)) {
            mech.wing(1);
        }
        if (mech.has(Limbs.WING_LEFT)) {
            mech.wing(-1);
        }
        mech.pop();
        if (mech.has(Limbs.TAIL)) {
            mech.tail();
        }
        return mech.ends;
    }

    /** Две точки на плечевой балке: между ними у ядра Грозы прыгает разряд. */
    public static float[][] coils(Build build, MechPose pose) {
        MechGeometry mech = new MechGeometry(build, pose, false, (xyz, uv, nx, ny, nz, shade, glow, paint) -> { });
        mech.torsoFrame();
        float w = mech.torso.wide * 0.34F;
        return new float[][] {mech.point(w, mech.torso.high + 5, 5), mech.point(-w, mech.torso.high + 5, 5)};
    }

    // Летящие части приёмов: рисуются отдельно от робота, в нуле, вдоль Y.

    /** Кулак на цепи: костяшками вниз. */
    public static void hook(Build build, Sink sink) {
        MechPose pose = new MechPose();
        pose.grip = 0.5F;
        MechGeometry mech = new MechGeometry(build, pose, false, sink);
        mech.size(build.torsoPart().arm);
        mech.prism(STEEL, 0, 1.8F, 2.6F, 1.2F, 8);
        mech.workerHand(1, pose.grip);
    }

    /** Кошка на конце троса, лапами вдоль -Y. shut 1 - вцепилась. */
    public static void grapple(Build build, float shut, Sink sink) {
        MechGeometry mech = new MechGeometry(build, new MechPose(), false, sink);
        mech.size(build.torsoPart().arm);
        mech.grapple(shut);
    }

    /** Звено цепи длиной long от нуля вверх. */
    public static void link(Build build, float length, Sink sink) {
        MechGeometry mech = new MechGeometry(build, new MechPose(), false, sink);
        mech.box(STEEL, -1.1F, -0.4F, -0.35F, -0.45F, length + 0.4F, 0.35F);
        mech.box(STEEL, 0.45F, -0.4F, -0.35F, 1.1F, length + 0.4F, 0.35F);
        mech.box(TRIM, -1.1F, -0.7F, -0.4F, 1.1F, 0, 0.4F);
        mech.box(TRIM, -1.1F, length, -0.4F, 1.1F, length + 0.7F, 0.4F);
    }

    /** Ракета носом вверх. */
    public static void rocket(Build build, Sink sink) {
        MechGeometry mech = new MechGeometry(build, new MechPose(), false, sink);
        mech.prism(HEAVY, -3, 2, 1.2F, 1.2F, 8);
        mech.prism(TRIM, -0.6F, 0.2F, 1.4F, 1.4F, 8);
        mech.prism(HEART, 2, 4.4F, 1.2F, 0.1F, 8);
        mech.prism(DARK, -4, -3, 0.7F, 1, 8);
        for (int i = 0; i < 4; i++) {
            mech.push();
            mech.turnY(i * 90 + 45);
            mech.taper(STEEL, -3.8F, -0.15F, 1, 0.15F, 3, -1, -0.15F, 1, 0.15F, 1.4F);
            mech.pop();
        }
    }

    // ---------- Сборка в ангаре ----------

    /** Ход одной детали: 0 = ещё не приехала, 1 = на месте. */
    private float arrive(float from, float to) {
        float t = clamp01((pose.built - from) / (to - from));
        float k = 1 - t;
        return pose.built >= 1 ? 1 : 1 - k * k * k;
    }

    /** Две мачты с каретками: держат деталь, пока она встаёт. */
    private void crane() {
        float up = smooth(0, 0.10F, pose.built) * (1 - smooth(0.88F, 1, pose.built));
        float tall = (waist + torso.high + 18) * up;
        float far = torso.wide / 2F + 15;
        float at = mix(waist * 0.6F, waist + torso.high * 0.5F, smooth(0.24F, 0.46F, pose.built)) + (torso.high * 0.5F + 6) * smooth(0.66F, 0.8F, pose.built);
        float was = neon;
        neon = 1;
        box(DARK, -far, 0, -9, far, 0.8F * up, 9);
        box(LINE, -far + 2, 0.8F * up, -8, far - 2, 0.9F * up, -7.2F);
        box(LINE, -far + 2, 0.8F * up, 7.2F, far - 2, 0.9F * up, 8);
        for (int s = -1; s <= 1; s += 2) {
            if (tall < 1) {
                continue;
            }
            side(HAZARD, s, far - 3.5F, 0, 1, far + 3.5F, 3 * up, 9);
            side(DARK, s, far - 1.6F, 0, 3.4F, far + 1.6F, tall, 6.6F);
            side(LINE, s, far - 0.4F, 3 * up, 3, far + 0.4F, tall - 1, 3.4F);
            side(TRIM, s, far - 2.4F, tall, 2.6F, far + 2.4F, tall + 1.4F, 7.4F);
            float y = Math.min(at, tall - 3);
            side(HEAVY, s, far - 2.8F, y - 2.4F, 2, far + 2.8F, y + 2.4F, 8);
            float reach = mix(far - 4, torso.wide / 2F + 1.5F, up * (0.55F + 0.45F * sin(pose.built * 40 + s)));
            side(JOINT, s, reach, y - 0.8F, 4.2F, far - 2, y + 0.8F, 5.8F);
            side(LINE, s, reach - 0.8F, y - 1.2F, 3.8F, reach, y + 1.2F, 6.2F);
        }
        neon = was;
    }

    // ---------- Общий каркас ----------

    /** На сколько пикселей корпус сейчас выше или ниже обычного: вместе с ним едет пилот. */
    public static float bob(Build build, MechPose pose) {
        return new MechGeometry(build, pose, false, null).bob();
    }

    private float bob() {
        float beat = 1.5F * cos(pose.step * 4 * PI + 0.6F);
        return (-beat * torso.leg * pose.stride * (0.7F + 0.5F * pose.run) + 0.22F * sin(pose.time * 0.06F) * pose.power) * calm
                - (pose.squash * 6 * calm + pose.slump * 8) * torso.leg * (1 - 0.72F * pose.sunk)
                + pose.sag * calm;
    }

    /** Где стоит нога в покое: вправо и назад, единицы модели. 0 - правая. */
    static float[] stand(Build build, int leg) {
        return new float[] {(leg % 2 == 0 ? 1 : -1) * build.torsoPart().hip * 1.08F, -0.6F};
    }

    /** Нога не длиннее своих костей: не достаёт до земли - висит, а не растягивается. */
    private static void within(float[] hip, float[] ankle, float lift, float bones) {
        if (lift < 0) {
            float x = ankle[0] - hip[0];
            float z = ankle[2] - hip[2];
            float most = hip[1] - (float) Math.sqrt(Math.max(0, bones * bones - x * x - z * z));
            ankle[1] = Math.max(ankle[1], Math.min(ankle[1] - lift, most));
        }
    }

    /** В полёте весь робот наклоняется вокруг пояса. Из кабины это почти не видно, чтобы не укачивало. */
    private void hull() {
        float lean = pose.tilt * (calm < 1 ? 0.12F : 1);
        if (Math.abs(lean) < 0.01F) {
            return;
        }
        move(0, waist, 0);
        turnX(-lean);
        move(0, -waist, 0);
    }

    /** Дальше всё в системе торса: начало в поясе, поворот к цели, наклоны. */
    private void torsoFrame() {
        push();
        float sway = sin(pose.step * 2 * PI) * pose.stride;
        move(1.1F * sway * calm, waist + bob(), 0);
        if (pose.built < 1) {
            float t = arrive(0.24F, 0.46F);
            move(0, (1 - t) * 46, 0);
        }
        float swing = 6 * cos(pose.step * 2 * PI) * pose.stride;
        turnY(-pose.twist - (pose.twistHit + swing) * calm);
        turnZ((pose.bank - 1.8F * sway) * -calm);
        turnX(-(pose.lean * calm + pose.slump * 15 + (1 - pose.power) * 3 * calm));
    }

    // ---------- Торс ----------

    private void torso() {
        body();
        if (pose.built < 0.24F) {
            return;
        }
        float w = torso.wide / 2F;
        float h = torso.high;
        float d = torso.deep / 2F;
        frame(true);
        if (build.carries()) {
            backpack();
        }
        if (pose.marine > 0.5F && pose.built >= 1) {
            marine(w, h, d);
        }
        if (pose.fury > 0.1F) {
            fury(w, h, d);
        }
    }

    /** Сам каркас с рычагами. outside - вид снаружи. */
    private void frame(boolean outside) {
        int level = build.level(1);
        switch (torso) {
            case SCOUT -> scoutTorso(level, pose.hatch, pose.power);
            case WORKER -> workerTorso(level, build.motor(), pose.hatch, pose.power, pose.time);
            case GIANT -> giantTorso(level, pose.hatch, pose.pods, pose.power, outside);
        }
        record(torso.floor + 12.4F, -torso.seat - 6, pose.time, pose.music);
        for (int s = -1; s <= 1; s += 2) { // рычаг ходит за своей рукой робота
            lever(s * 5, torso.floor + 13, -torso.seat - 7, Math.max(-24, Math.min(26, (pose.raise[s > 0 ? 0 : 1] - 20) * 0.35F)));
        }
    }

    /** Сундук на спине. */
    private void backpack() {
        if (pose.built < 0.8F) {
            return;
        }
        behind();
        chest(pose.lid, pose.full, pose.power);
        pop();
    }

    // ---------- Спина ----------

    /** Своя половина спины: крыло, бак ранца или две лопасти. Общую середину рисует та половина, что цела. */
    private void wing(int s) {
        take(s > 0 ? Limbs.WING_RIGHT : Limbs.WING_LEFT);
        if (!build.flies() || pose.built < 0.80F) {
            return;
        }
        int level = build.level(4);
        boolean middle = s > 0 || !has(Limbs.WING_RIGHT);
        float open = pose.spread;
        behind();
        ends[s > 0 ? WING_RIGHT : WING_LEFT] = switch (build.backPart()) {
            case JET -> {
                if (middle) {
                    jetPlate(level, pose.power);
                }
                yield jetTank(s, open, (30 * pose.vector - 6) * open, open * (0.45F + 0.55F * Math.min(1, pose.effort)), pose.time);
            }
            case ROTOR -> {
                float mast = Math.max(27, (torso.high * 0.75F + 17 * torso.face) / torso.bulk) + 2.4F * open; // выше головы, в полёте мачта ещё выдвигается
                if (middle) {
                    rotorBody(level, mast, pose.power, open * pose.effort);
                }
                rotorTank(s);
                rotorBlades(s, mast, open, pose.rotor);
                yield point(s * 7, 2, 5);
            }
            default -> {
                if (middle) {
                    wingPlate(level);
                }
                yield wingSide(s, open, pose.flap, pose.sweep);
            }
        };
        pop();
    }

    /** Место крепления на спине: сюда же встаёт сундук. */
    private void behind() {
        push();
        move(0, torso.high * 0.25F, torso.deep / 2F + 1 + (1 - arrive(0.80F, 0.93F)) * 34);
        size(torso.bulk);
    }

    private void tail() {
        take(Limbs.TAIL);
        if (!build.tailed() || pose.built < 0.80F) {
            return;
        }
        torsoFrame();
        behind();
        ends[TAIL] = toolTail(build.level(4), pose.tailRise - 20 * pose.sunk, pose.tailCurl, pose.tail, pose.claw, pose.nip, pose.torch, pose.power);
        pop();
        pop();
    }

    // ---------- Подножка: поднимает пилота на двух штангах ----------

    private void lift() {
        if (pose.slide <= 0.02F || pose.built < 1) {
            return;
        }
        float z = mix(-torso.seat, -torso.exit, pose.slide);
        float step = mix(torso.floor, 1 - waist - bob(), pose.drop);
        for (int s = -1; s <= 1; s += 2) {
            side(GREY, s, 5.6F, -2, z, 6.6F, -1, 2);
            side(STEEL, s, 5.7F, Math.min(step, -1.5F), z - 0.4F, 6.5F, -1, z + 0.4F);
        }
        push();
        move(0, step, z);
        workerStep();
        pop();
    }

    // ---------- Головы ----------

    private void head() {
        take(Limbs.HEAD);
        if (pose.built < 0.66F) {
            return;
        }
        push();
        move(0, torso.high + 0.6F + (1 - arrive(0.66F, 0.80F)) * 34, torso == Build.Torso.GIANT ? -3 : -0.6F);
        look = pose.headYaw - pose.twistHit * 0.8F;
        // Голова держит цель, даже когда робот лежит в полёте.
        float down = Math.max(-62, pose.headPitch - pose.tilt - pose.lean * pose.fly) + pose.slump * 26 + (1 - pose.power) * 16;
        size(torso.face);
        cyl(SHADOW, 0, -2.6F, 2, 3.4F, 4.6F, 'y'); // шея
        turnY(-look);
        turnX(-down * 0.9F);
        int level = build.level(0);
        ends[MUZZLE] = switch (build.headPart()) {
            case DRAGON -> {
                workerDragon(level, Math.min(1.25F, 0.12F * pose.power + pose.jaw), clamp01(pose.burn), pose.power);
                yield point(0, 1.6F, -11);
            }
            case KNIGHT -> point(0, knightHead(level, clamp01(pose.jaw), pose.gather, pose.power), 2.2F);
            case CYCLOPS -> {
                cyclopsHead(level, within1(pose.headYaw / 40), within1(down / 34), pose.gather, pose.power, pose.time * 5 * pose.power);
                yield point(0, 5.2F, -8.5F);
            }
            case RAVEN -> {
                float beat = pose.jaw > 0.5F ? 0.5F + 0.5F * sin(pose.time * 2.4F) : 0;
                ravenHead(level, clamp01(pose.jaw), Math.max(pose.gather, clamp01(pose.jaw)), beat, pose.power);
                yield point(0, 2.4F, -11);
            }
        };
        pop();
    }

    private static float within1(float v) {
        return Math.max(-1, Math.min(1, v));
    }

    // ---------- Руки ----------

    private void arm(int s) {
        take(s > 0 ? Limbs.ARM_RIGHT : Limbs.ARM_LEFT);
        if (pose.built < 0.46F) {
            return;
        }
        int i = s > 0 ? 0 : 1;
        int level = build.level(2);
        push();
        move(s * (torso.armX + (1 - arrive(0.46F, 0.66F)) * 44), torso.armY, 1);
        size(torso.arm);
        push();
        move(0, pose.jolt * (s > 0 ? 1 : 0.75F), 0);
        turnZ(s * (-8 + 0.2F * pose.out[i]));
        turnX(Math.max(-10, Math.min(26, pose.raise[i] * 0.2F)));
        workerShoulder(level, s);
        pop();
        move(s * 0.8F, -1, 0);
        turnX(pose.raise[i]);
        turnZ(s * pose.out[i]);
        workerUpper();
        move(0, -9, 0);
        turnX(pose.bend[i]);
        workerElbow();
        switch (build.armsPart()) {
            case FISTS -> {
                float out = 2.6F + 6.5F * Math.max(0, pose.piston[i]);
                workerFist(out);
                move(0, -12 - out, 0);
                tips[i] = point(0, -7, 0);
                if (s > 0 && pose.fired > 0.5F) { // кулак улетел на цепи
                    tips[i] = point(0, -1, 0);
                    cyl(STEEL, 0, -1.4F, 0, 3, 1.6F, 'y');
                } else {
                    workerHand(s, pose.grip);
                }
            }
            case DRILL -> {
                workerDrill(level, s, pose.spin * s);
                tips[i] = point(0, -25, 0);
            }
            case BLADES -> tips[i] = point(0, bladeArm(level, s, pose.piston[i]), 0);
            case CANNONS -> tips[i] = point(0, cannonArm(level, s, pose.piston[i], pose.hot[i], pose.power), 0);
            case CLAWS -> tips[i] = point(0, clawArm(level, pose.grip, pose.heat), 0);
            case HOOK -> tips[i] = point(0, hookArm(level, pose.winch, 1 - pose.paid, pose.hooked == i + 1, pose.piston[i]), 0);
            case MAGNETS -> tips[i] = point(0, magnetArm(level, s, pose.pull, pose.time), 0);
        }
        pop();
    }

    // ---------- Подводный набор ----------

    /** Два винта в кольцах у пояса и гарпунная пушка на правом плече торса. */
    private void marine(float w, float h, float d) {
        for (int s = -1; s <= 1; s += 2) {
            push();
            move(s * (w - 1.2F), 4.6F, d + 3.4F);
            box(TRIM, -1, -1, -4, 1, 1, 0); // кронштейн
            turnX(90); // Y назад
            prism(DARK, -2, 2.4F, 1.5F, 1, 8);
            prism(LINE, 2.4F, 2.7F, 0.6F, 0.6F, 6);
            for (int i = 0; i < 8; i++) { // кольцо
                push();
                turnY(i * 45 + 22.5F);
                box(i % 2 == 0 ? HEAVY : TRIM, -1.9F, -1.6F, -4.4F, 1.9F, 1.6F, -3.7F);
                pop();
            }
            for (int i = 0; i < 2; i++) {
                push();
                turnY(i * 90);
                box(STEEL, -3.8F, -0.9F, -0.25F, 3.8F, -0.4F, 0.25F);
                pop();
            }
            turnY(s * pose.screw);
            for (int i = 0; i < 3; i++) {
                push();
                turnY(i * 120);
                move(0, 0.7F, -2.2F);
                taper(TRIM, -0.6F, -1.3F, -1.3F, 0.2F, 1.2F, 0.6F, -0.2F, -1.3F, 1.3F, 1.2F);
                pop();
            }
            pop();
        }
        push();
        launcher(w, h, d);
        box(DARK, -1.7F, -2.2F, -2.4F, 1.7F, 0, 3);
        box(HEAVY, -1.5F, -0.4F, -3.4F, 1.5F, 2.4F, 4);
        box(TRIM, -1.8F, 0.4F, 1.8F, 1.8F, 2.8F, 3);
        side(HAZARD, 1, 1.4F, 0, -2.6F, 1.7F, 1.8F, 1.4F);
        move(0, 1.2F, -3.4F);
        turnX(-90); // Y вперёд
        prism(STEEL, 0, 5.4F, 1.25F, 1.05F, 8);
        prism(TRIM, 4.6F, 5.8F, 1.4F, 1.4F, 8);
        prism(DARK, 5.7F, 5.9F, 0.9F, 0.9F, 8);
        if (pose.spear > 0.03F) {
            move(0, 6 * pose.spear - 3, 0);
            barb();
        }
        pop();
    }

    /** Начало координат гарпунной пушки: перед торса справа, сверху, ствол смотрит туда же, куда пилот. */
    private void launcher(float w, float h, float d) {
        move(w - 2.6F, h + 1.6F, -d * 0.35F);
        turnX(Math.max(-26, Math.min(24, -(pose.aim - pose.lean) * 0.8F)));
    }

    /** Наконечник гарпуна: остриём вдоль Y. */
    private void barb() {
        prism(STEEL, -2, 2.4F, 0.5F, 0.5F, 6);
        taper(STEEL, 2.2F, -0.9F, -0.35F, 0.9F, 0.35F, 5.4F, -0.05F, -0.05F, 0.05F, 0.05F);
        for (int s = -1; s <= 1; s += 2) {
            push();
            move(s * 0.7F, 2.6F, 0);
            turnZ(s * 150);
            taper(STEEL, 0, -0.35F, -0.3F, 0.35F, 0.3F, 2.2F, -0.05F, -0.1F, 0.05F, 0.1F);
            pop();
        }
    }

    /** Летящий гарпун: остриём вверх по Y. */
    public static void spear(Build build, Sink sink) {
        MechGeometry mech = new MechGeometry(build, new MechPose(), false, sink);
        mech.prism(TRIM, -6, -4.6F, 0.9F, 0.9F, 8);
        mech.prism(STEEL, -4.6F, 0, 0.5F, 0.5F, 6);
        mech.barb();
    }

    /** Откуда вылетает гарпун. */
    public static float[] muzzle(Build build, MechPose pose) {
        MechGeometry mech = new MechGeometry(build, pose, false, (xyz, uv, nx, ny, nz, shade, glow, paint) -> { });
        mech.torsoFrame();
        mech.launcher(mech.torso.wide / 2F, mech.torso.high, mech.torso.deep / 2F);
        return mech.point(0, 1.2F, -9);
    }

    // ---------- Титан в бешенстве ----------

    /** Лопнувшая броня: жар в трещинах на груди и боках, в третьей фазе ещё и вырванные листы. */
    private void fury(float w, float h, float d) {
        float beat = 0.85F + 0.25F * sin(pose.time * (0.25F + 0.3F * pose.fury));
        float was = neon;
        neon = Math.max(neon, 0.6F) * beat;
        boolean last = pose.fury > 0.75F;
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < (last ? 4 : 2); i++) {
                push();
                move(s * (w * (0.52F + 0.11F * (i % 2)) + 1.6F), h * (0.24F + 0.17F * i), -d - 2.9F - 0.3F * i);
                turnZ(s * (34 - 41 * (i % 2)) + 11 * i);
                box(DARK, -2.9F, -0.7F, -0.4F, 2.9F, 0.7F, 2.4F);
                box(NEON, -2.5F, -0.3F, -0.6F, 2.5F, 0.3F, 0);
                pop();
                push();
                move(s * (w + 0.7F), h * (0.2F + 0.17F * i), (i % 2 == 0 ? -1 : 1) * d * 0.4F);
                turnX(28 - 60 * (i % 2));
                side(DARK, s, -0.6F, -0.7F, -2.8F, 0.6F, 0.7F, 2.8F);
                side(NEON, s, 0.4F, -0.3F, -2.4F, 0.8F, 0.3F, 2.4F);
                pop();
            }
            if (last) { // листы брони торчат наружу
                for (int i = 0; i < 2; i++) {
                    push();
                    move(s * (w - 1 - 3 * i), h * (0.5F + 0.36F * i), -d - 1.4F);
                    turnY(-s * (34 + 18 * i));
                    turnX(16 - 40 * i);
                    box(TRIM, -2.4F, -0.4F, -2.6F, 2.4F, 3, -2.1F);
                    pop();
                }
            }
        }
        neon = was;
    }

    // ---------- Ноги ----------

    /**
     * Ступня в шаге: сколько вперёд по ходу (от 1 до -1) и насколько поднята (0..1).
     * Полцикла стоит на земле и едет назад ровно со скоростью робота, поэтому не скользит.
     */
    static float[] stepAt(float phase) {
        float p = phase - (float) Math.floor(phase);
        if (p < 0.5F) {
            return new float[] {1 - 4 * p, 0};
        }
        float u = (p - 0.5F) * 2;
        return new float[] {-1 + 2 * u * u * (3 - 2 * u), sin(PI * u)};
    }

    /** Полушаг в единицах модели. */
    static float strideLength(Build build, float run) {
        return build.torsoPart().leg * mix(10, 15, run);
    }

    private void legs() {
        if (pose.built < 0.06F) {
            return;
        }
        hips();
        if (!has(Limbs.LEGS)) {
            return;
        }
        float t = arrive(0.06F, 0.26F);
        for (int s = -1; s <= 1; s += 2) {
            push();
            move(s * (1 - t) * 40, 0, 0);
            leg(s);
            pop();
        }
    }

    private void hips() {
        body();
        if (pose.built < 0.2F) {
            return;
        }
        push();
        move(1.1F * sin(pose.step * 2 * PI) * pose.stride, waist + bob(), 0);
        turnY(3.6F * cos(pose.step * 2 * PI) * pose.stride);
        switch (torso) {
            case SCOUT -> scoutHips();
            case WORKER -> workerHips();
            case GIANT -> giantHips();
        }
        pop();
    }

    private void leg(int s) {
        take(Limbs.LEGS);
        Build.Legs kind = build.legsPart();
        float k = torso.leg;
        int i = s > 0 ? 0 : 1;
        float[] go = stepAt(pose.step + i * 0.5F);
        float far = go[0] * pose.stride * strideLength(own, pose.run);
        float high = go[1] * pose.stride * mix(4.5F, 7, pose.run) * k;
        float ground = 1 - pose.air;
        float sway = 1.1F * sin(pose.step * 2 * PI) * pose.stride;
        float bones = 20.7F * k;
        float[] hip = {s * torso.hip + sway, waist - 2.4F * k + bob(), 0.6F};
        // В воздухе ноги поджаты: одна вперёд, другая назад.
        float[] ankle = {s * torso.hip * 1.08F + pose.side * far * ground, 0.1F + high * ground + pose.air * (s > 0 ? 6.5F : 3) * k, (-pose.ahead * far - 0.6F) * ground + pose.air * (s > 0 ? -5 : 4.5F) * k};
        // В полёте вытянуты назад.
        ankle[1] = mix(ankle[1], waist + (s > 0 ? -19.1F : -20.5F) * k, pose.fly);
        ankle[2] = mix(ankle[2], (s > 0 ? 7 : 10.5F) * k, pose.fly);
        ankle[1] += pose.lift[i];
        within(hip, ankle, pose.lift[i], bones);
        // Широкий шаг: нога не растягивается, пятка отрывается от земли.
        float x = ankle[0] - hip[0];
        float z = ankle[2] - hip[2];
        float least = hip[1] - (float) Math.sqrt(Math.max(9, bones * bones - x * x - z * z));
        float heel = Math.max(0, least - ankle[1]);
        ankle[1] += heel;
        float[] front = {s * 0.12F, 0, -1};
        float[] knee = knee(hip, ankle, 9.6F * k, 11.2F * k, front);
        push();
        float l = bone(knee, hip, front);
        move(0, l, 0);
        size(k);
        workerThigh(s, l / k);
        if (kind == Build.Legs.HEAVY) {
            heavyThigh(s);
        }
        pop();
        push();
        l = bone(ankle, knee, front);
        move(0, l, 0);
        size(k);
        workerShin(build.level(3), l / k, kind != Build.Legs.SPRING);
        if (kind == Build.Legs.SPRING) {
            float y = hip[1] - ankle[1];
            springShin(l / k, clamp01((1 - (float) Math.sqrt(x * x + y * y + z * z) / bones) * 4));
        } else if (kind == Build.Legs.HEAVY) {
            heavyShin(s);
        }
        pop();
        push();
        move(ankle[0], ankle[1], ankle[2]);
        turnY(-s * 5);
        turnX((z > 0 ? -5 : 5) * Math.min(6, heel) - 14 * pose.air);
        size(k);
        workerFoot(kind != Build.Legs.SPRING);
        if (kind == Build.Legs.SPRING) {
            springFoot();
        } else if (kind == Build.Legs.HEAVY) {
            heavyFoot(clamp01(pose.siege));
        }
        pop();
    }

    // ---------- Кабина изнутри ----------

    /** Кабина открытая: пилот видит саму раму и рычаги. */
    private void cockpit() {
        body();
        frame(false);
    }

    private static float cos(double v) {
        return (float) Math.cos(v);
    }
}
