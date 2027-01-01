package com.proxydeniqa.mechforge.client;

import com.proxydeniqa.mechforge.Build;
import com.proxydeniqa.mechforge.Limbs;
import com.proxydeniqa.mechforge.MechTuning;
import com.proxydeniqa.mechforge.Skill;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Движения робота на пружинах: у каждой части есть вес, замах, перелёт и отдача.
 * Не зависит от Minecraft, вызывается раз в тик.
 */
public final class MechMotion {
    // Что происходит в этом тике. Заполняется перед tick().
    public Build build = Build.DEFAULT;
    /** Скорость относительно корпуса, блоков за тик: вправо, вперёд, вверх. */
    public double right;
    public double ahead;
    public double rise;
    public boolean air;
    /** Поворот корпуса за тик. */
    public float turn;
    /** Куда смотрит торс и голова относительно ног, и куда целится пилот. */
    public float twist;
    public float headYaw;
    public float headPitch;
    public float aim;
    /** Номер удара: сменился - начался новый. */
    public int swing;
    public boolean drilling;
    public boolean powered = true;
    public boolean broken;
    public boolean piloted;
    public boolean pain;
    /** Сборка в ангаре: осталось тиков, 0 = готов. */
    public int assembling;
    /** Подаёт голос: осталось тиков. */
    public int voice;
    /** Крылья раскрыты и держат робота. */
    public boolean flying;
    /** Меню ангара показывает крылья раскрытыми, стоя на месте. */
    public boolean display;
    /** Номер удара хвостом. */
    public int tailHit;
    /** Крюк: какая рука его бросила, 0 = правая, -1 = смотан. Куда смотрит трос (вправо и вверх, градусы), сколько его вышло и держит ли. */
    public int hookArm = -1;
    public float hookYaw;
    public float hookPitch;
    public float hookFar;
    public boolean hookHolds;
    private float rotor;
    private float rotorWas;
    private int hookWas = -1;
    private int hookLast;
    private float paid;
    private float paidWas;
    private float winch;
    private float winchWas;
    /** Броня вспыхнула после прокачки: осталось тиков из FLASH. */
    public int flash;
    public static final int FLASH = 22;
    /** Луч: тиков с нажатия, -1 = не стреляет. */
    public int beam = -1;
    /** Электрошок: тиков с начала, -1 = нет. */
    public int shock = -1;
    /** Приём: какой и сколько тиков идёт, null = нет. */
    public Skill skill;
    public int skillAge = -1;
    /** Стоит в осаде на упорах. */
    public boolean siege;
    /** Кулак ещё летает на цепи: осталось тиков, обновляет SkillFx. */
    public int fired;
    /** Паук висит на стене или ползёт по ней. */
    /** Разгон клешней 0..1: ставит удар, сам остывает. */
    public float heat;
    private float heatWas;
    /** Подводный набор, сколько тиков гарпун ещё в полёте и крутятся ли винты. */
    public boolean marine;
    public int spear;
    public boolean swims;
    /** Играет пластинка: робот кивает в такт. */
    public boolean music;
    /** Фаза титана: 0, 0.5, 1. */
    public float fury;
    private float screw;
    private float screwWas;
    /** Заряд ультимейта 0..1. */
    public float charge;
    /** Чем вооружены руки, правая и левая. null = обе как в сборке. */
    public Build.Arms[] hands;
    /** Чужие детали: уходят в позу как есть. */
    public Build[] grafts = new Build[Limbs.COUNT];
    /** Оторванные детали, по биту на номер из Limbs, и насколько корпус осел без ног. */
    public int gone;
    public float sunk;
    private float sunkWas;
    private float sunkNow;
    public float hatch;
    public float slide;
    public float drop;
    /** Высота земли в точке модели (вправо, назад) над опорой робота, пиксели. Нет опоры рядом - 0. */
    public interface Ground {
        float at(float x, float z);
    }

    /** Земля под ногами. null = ровный пол: меню ангара и роботы вдалеке. */
    public Ground ground;
    /** На сколько пикселей за тик поднялся сам робот: стоящая нога при этом остаётся на месте. */
    public float hoist;

    // Что случилось в этом тике: читает Mech, чтобы дать звук и эффект.
    /** Какие ноги встали на землю, по биту на ногу. */
    public int landed;
    public boolean swung;
    public boolean woke;
    public boolean slept;
    /** Деталь встала на место при сборке. */
    public boolean docked;
    /** Начал разминаться или осматриваться. */
    public boolean quirked;
    public boolean tailSwung;
    /** Крыло пошло вниз: взмах. */
    public boolean flapped;
    public boolean opened;
    public boolean closed;

    /** На каких долях сборки детали встают на место. */
    private static final float[] DOCKS = {0.24F, 0.45F, 0.65F, 0.79F, 0.92F};
    private static final int LOOK = 1;
    private static final int HANDS = 2;
    private static final int STRETCH = 3;

    private static final class Spring {
        private float was;
        private float now;
        private float velocity;

        Spring(List<Spring> all, float start) {
            all.add(this);
            was = start;
            now = start;
        }

        /** stiff - насколько быстро тянется к цели, keep - сколько инерции остаётся. */
        private void pull(float to, float stiff, float keep) {
            was = now;
            velocity = (velocity + (to - now) * stiff) * keep;
            now += velocity;
        }

        private float at(float t) {
            return was + (now - was) * t;
        }
    }

    private final Random random = new Random();
    private final List<Spring> springs = new ArrayList<>();
    private final Spring stride = new Spring(springs, 0);
    private final Spring run = new Spring(springs, 0);
    private final Spring side = new Spring(springs, 0);
    private final Spring front = new Spring(springs, 1);
    private final Spring turned = new Spring(springs, 0);
    private final Spring hit = new Spring(springs, 0);
    private final Spring lean = new Spring(springs, 0);
    private final Spring bank = new Spring(springs, 0);
    private final Spring squash = new Spring(springs, 0);
    private final Spring fly = new Spring(springs, 0);
    private final Spring yaw = new Spring(springs, 0);
    private final Spring pitch = new Spring(springs, 0);
    private final Spring jaw = new Spring(springs, 0);
    private final Spring aimed = new Spring(springs, 0);
    private final Spring grip = new Spring(springs, 0.75F);
    private final Spring whirl = new Spring(springs, 0);
    private final Spring power = new Spring(springs, 1);
    private final Spring slump = new Spring(springs, 0);
    private final Spring[] raise = {new Spring(springs, 8), new Spring(springs, 8)};
    private final Spring[] out = {new Spring(springs, 12), new Spring(springs, 12)};
    private final Spring[] bend = {new Spring(springs, 34), new Spring(springs, 34)};
    private final Spring[] piston = {new Spring(springs, 0), new Spring(springs, 0)};

    private final Spring air2 = new Spring(springs, 0);
    private final Spring tilt = new Spring(springs, 0);
    private final Spring spread = new Spring(springs, 0);
    private final Spring flap = new Spring(springs, 0);
    private final Spring sweep = new Spring(springs, 18);
    private final Spring vector = new Spring(springs, 0);
    private final Spring rise0 = new Spring(springs, 12);
    private final Spring curl = new Spring(springs, -50);
    private final Spring[] tail = {new Spring(springs, 0), new Spring(springs, 0), new Spring(springs, 0)};
    private final Spring claw = new Spring(springs, 0);
    private final Spring nip = new Spring(springs, 0.35F);
    private final Spring torch = new Spring(springs, 0);
    private final Spring effort = new Spring(springs, 0.15F);
    private final Spring brace = new Spring(springs, 0);
    private final Spring pods = new Spring(springs, 0);
    private final Spring[] lift = new Spring[2];
    private final Spring sag = new Spring(springs, 0);
    private final Spring jolt = new Spring(springs, 0);
    private final Spring screwed = new Spring(springs, 0);
    private final Spring loaded = new Spring(springs, 1);
    private final Spring pull = new Spring(springs, 0);
    private final Spring beat = new Spring(springs, 0);
    private boolean stoodWas;
    private float fan;
    private float fanWas;
    private float wave;
    private int tailSeen = Integer.MIN_VALUE;
    /** Тиков с начала удара хвостом, -1 = нет. */
    private int tailAge = -1;

    private float step;
    private float stepWas;
    private float spin;
    private float spinWas;
    private float hatchWas;
    private float slideWas;
    private float dropWas;
    private float built = 1;
    private float builtWas = 1;
    /** Стоп-кадр: сколько тиков ещё стоять, сила отдачи после него и пауза до следующего. */
    private int hold;
    private float recoil;
    /** Сундук: открыт ли сейчас и есть ли в нём вещи. */
    public boolean lid;
    public boolean full;
    private float lidNow;
    private float lidWas;
    /** Заряд головы и жар катушек: см. MechPose. */
    private float gather;
    private float gatherWas;
    private final float[] hot = new float[2];
    private final float[] hotWas = new float[2];
    private float burnNow;
    private float burnWas;
    private int holdRest;
    private int swingSeen = Integer.MIN_VALUE;
    /** Тиков с начала удара, -1 = нет. */
    private int swingAge = -1;
    private int quirk;
    private int quirkAge;
    private int quirkWait = 120;
    private double speedWas;
    private boolean airWas;
    private double fall;

    public MechMotion() {
        for (int leg = 0; leg < 2; leg++) {
            lift[leg] = new Spring(springs, 0);
        }
    }

    /** Значение по ключам: пары (тик, величина), между ними плавно. */
    private static float keys(float t, float... k) {
        if (t <= k[0]) {
            return k[1];
        }
        for (int i = 2; i < k.length; i += 2) {
            if (t <= k[i]) {
                float u = (t - k[i - 2]) / (k[i] - k[i - 2]);
                return k[i - 1] + (k[i + 1] - k[i - 1]) * u * u * (3 - 2 * u);
            }
        }
        return k[k.length - 1];
    }

    /** Удар дошёл: поза замирает на несколько тиков, потом отдача. kick - сила, плюс = назад. */
    public void stop(int ticks, float kick) {
        if (holdRest == 0 && assembling == 0) {
            hold = ticks;
            recoil = kick;
            holdRest = ticks + 7;
        }
    }

    /** Все пружины стоят, их скорость сохраняется: после паузы движение продолжится с того же места. */
    private void still() {
        lidWas = lidNow;
        burnWas = burnNow;
        for (Spring spring : springs) {
            spring.was = spring.now;
        }
        stepWas = step;
        spinWas = spin;
        screwWas = screw;
        fanWas = fan;
        hatchWas = hatchNow;
        slideWas = slideNow;
        dropWas = dropNow;
        sunkWas = sunkNow;
        heatWas = heat;
    }

    private boolean lost(int limb) {
        return (gone >> limb & 1) != 0;
    }

    /** Какой рукой бьёт этот удар: 0 = правая. */
    public int hand() {
        return Math.floorMod(swing, 2);
    }

    private Build.Arms holds(int i) {
        return hands == null ? build.armsPart() : hands[i];
    }

    public void tick() {
        landed = 0;
        flash = Math.max(0, flash - 1);
        swung = woke = slept = docked = quirked = tailSwung = flapped = opened = closed = false;
        holdRest = Math.max(0, holdRest - 1);
        if (hold > 0) {
            still();
            if (--hold == 0) {
                lean.velocity -= recoil * 3.4F;
                hit.velocity += recoil * (hand() == 0 ? 3 : -3);
                squash.velocity += Math.abs(recoil) * 0.10F;
                jolt.velocity += 0.9F * Math.min(1.6F, Math.abs(recoil));
            }
            return;
        }
        sunkWas = sunkNow;
        sunkNow = sunk;
        lidWas = lidNow;
        lidNow += ((lid ? 1 : 0) - lidNow) * 0.28F;
        warm();
        burnWas = burnNow;
        burnNow = Math.max(0, Math.min(1, burnNow + (beam >= 0 ? 0.012F : -0.008F))); // остывает дольше, чем греется
        heatWas = heat;
        heat = Math.max(0, heat - 0.025F);
        screwed.pull(marine && swims ? 1 : 0, 0.10F, 0.70F);
        screwWas = screw;
        screw += Math.max(0, screwed.now) * 41;
        if (screw > 36000) {
            screw -= 36000;
            screwWas -= 36000;
        }
        spear = Math.max(0, spear - 1);
        loaded.pull(spear > 0 ? 0 : 1, spear > 0 ? 0.9F : 0.10F, 0.56F);
        pull.pull(skill == Skill.HURL && skillAge < MechTuning.HURL_AT + MechTuning.HURL_EVERY * MechTuning.HURL_BLOCKS || swingAge >= 0 && holds(hand()) == Build.Arms.MAGNETS ? 1 : 0, 0.2F, 0.6F);
        beat.pull(music && !broken ? 1 : 0, 0.08F, 0.6F);
        Build.Legs legs = build.legsPart();
        Build.Arms arms = holds(hand());
        boolean crawls = lost(Limbs.LEGS);

        // ---------- Ноги ----------
        double speed = Math.sqrt(right * right + ahead * ahead);
        boolean walks = speed > 0.02 && !air;
        boolean turns = Math.abs(turn) > 0.8F && !air && !walks;
        stride.pull(walks ? (float) Math.min(1, 0.45 + speed * 2.2) : turns ? 0.32F : 0, 0.22F, 0.62F);
        run.pull(walks ? (float) Math.max(0, Math.min(1, (speed - legs.walk) / Math.max(0.05, legs.run - legs.walk))) : 0, 0.15F, 0.6F);
        if (walks) {
            side.pull((float) (right / speed), 0.3F, 0.55F);
            front.pull((float) (ahead / speed), 0.3F, 0.55F);
        } else {
            side.pull(turns ? 0 : side.now, 0.3F, 0.5F);
            front.pull(turns ? 0 : front.now, 0.3F, 0.5F);
        }
        stepWas = step;
        // Полцикла ступня едет назад на два полушага: столько же должен пройти робот.
        float cycle = 4 * MechGeometry.strideLength(build, run.now) * Build.PIXEL * Math.max(0.3F, stride.now);
        step += walks ? (float) speed / cycle : turns ? Math.min(0.07F, 0.03F + Math.abs(turn) * 0.006F) : stride.now > 0.06F ? 0.035F : 0;
        if (step > 1000) {
            step -= 1000;
            stepWas -= 1000;
        }
        if (stride.now > 0.12F && !air) {
            for (int leg = 0; leg < 2; leg++) {
                float phase = leg * 0.5F;
                if (Math.floor(step + phase) > Math.floor(stepWas + phase)) {
                    landed |= 1 << leg;
                    squash.velocity += 0.07F * (0.6F + run.now);
                }
            }
        }
        terrain(crawls);

        // ---------- Корпус ----------
        fly.pull(air ? 1 : 0, 0.24F, 0.62F);
        if (air) {
            fall = flying ? Math.max(-0.35, rise) : Math.min(fall, rise);
        }
        if (airWas && !air) { // приземлился: ноги приняли вес
            squash.velocity += (float) Math.min(0.75, 0.18 - fall * 0.42);
            jolt.velocity += (float) Math.min(1.4, 0.4 - fall * 0.8);
            fall = 0;
            landed = 3;
        }
        airWas = air;
        if (crawls && sunk >= 1 && sunkWas < 1) { // корпус рухнул на землю
            squash.velocity += 0.5F;
        }
        squash.pull(crouch() ? 0.95F : air && !flying && rise > 0.3 ? -0.25F : siege ? 0.35F : 0, crouch() ? 0.3F : 0.13F, 0.76F);
        float push = (float) (ahead - speedWas);
        speedWas = ahead;
        lean.velocity -= push * 26;
        lean.pull(flying ? stance() : (float) ahead * (7 + 9 * run.now) + (air && !flying ? 6 : 0) + (crawls && !air ? 13 : 0) + stance() + skillLean(), 0.12F, 0.72F);
        bank.pull(-turn * (float) Math.min(1, speed * 2) * 1.5F - (float) right * 10, 0.12F, 0.7F);
        turned.pull(twist, 0.34F, 0.56F);
        jolt.pull(0, 0.75F, 0.74F);
        aimed.pull(aim, 0.35F, 0.5F);
        flight();
        tailTick();
        hookTick();
        skillBody();
        if (pain) {
            lean.velocity -= 1.6F;
            jolt.velocity += 0.5F;
            hit.velocity += random.nextFloat() * 6 - 3;
        }

        // ---------- Питание ----------
        boolean on = powered && !broken && assembling == 0;
        if (on && power.now < 0.1F && power.velocity <= 0.001F) {
            woke = true;
        }
        if (!on && !broken && assembling == 0 && power.now > 0.97F) {
            slept = true;
        }
        power.pull(on ? 1 : 0, 0.05F, 0.72F);
        slump.pull(broken ? 1 : 0, 0.05F, broken ? 0.8F : 0.68F);

        // ---------- Привычки без пилота ----------
        boolean idle = on && !piloted && !walks && power.now > 0.9F && hatch < 0.01F;
        if (quirk > 0 && (++quirkAge > 60 || !idle)) {
            quirk = 0;
        }
        if (idle && quirk == 0 && --quirkWait <= 0) {
            quirk = 1 + random.nextInt(3);
            quirkAge = 0;
            quirked = true;
            quirkWait = 90 + random.nextInt(220);
        }
        float look = quirk == LOOK ? keys(quirkAge, 0, 0, 12, 34, 26, 34, 38, -30, 50, -30, 60, 0) : 0;
        float torso = quirk == STRETCH ? keys(quirkAge, 0, 0, 14, 24, 24, 24, 40, -24, 48, -24, 60, 0) : 0;
        float hands = quirk == HANDS ? keys(quirkAge, 0, 0, 10, 1, 46, 1, 60, 0) : 0;
        yaw.pull(headYaw + look, 0.26F, 0.58F);
        pitch.pull(headPitch + (quirk == LOOK ? 4 : 0) - (voice > 6 ? 16 : 0) - (beam >= 0 && beam < MechTuning.charge(build) ? 6 : 0) + scream(), 0.26F, 0.58F);

        // ---------- Удары ----------
        if (swingSeen == Integer.MIN_VALUE) {
            swingSeen = swing;
        }
        if (swing != swingSeen) {
            swingSeen = swing;
            swingAge = 0;
            swung = true;
        } else if (swingAge >= 0 && ++swingAge > arms.swing() + 4) {
            swingAge = -1;
        }
        int hand = hand();
        float torsoHit = 0;
        // Рука бьёт в цель и тогда, когда робот в полёте наклонён.
        float aimAt = aimed.now - tilt.now;
        for (int i = 0; i < 2; i++) {
            // Покой и ходьба: рука качается навстречу ноге.
            float swingArm = (float) Math.cos(step * 2 * Math.PI) * stride.now * (i == 0 ? -1 : 1);
            Build.Arms held = holds(i);
            float toRaise = (held == Build.Arms.FISTS ? 6 : 10) + swingArm * (18 + 14 * run.now) + 9 * run.now;
            float toBend = (held == Build.Arms.DRILL ? 38 : held == Build.Arms.BLADES ? 46 : 34) + 30 * run.now + swingArm * 8;
            float toOut = 12 + 1.2F * (float) Math.sin(quirkWait * 0.05F + i);
            float toPiston = 0;
            if (air) {
                toOut += 16;
                toRaise += 12;
            }
            if (crawls && !air) { // подтягивается на руках, на месте опирается на них
                float pull = (float) Math.cos(step * 2 * Math.PI) * (i == 0 ? -1 : 1) * Math.min(1, stride.now * 1.6F);
                toRaise = 58 + 40 * pull;
                toBend = 34 - 26 * pull;
                toOut = 24;
            }
            if (hands > 0) { // рассматривает руку и проверяет оружие
                toRaise += (i == 0 ? 34 : 6) * hands;
                toBend += (i == 0 ? 62 : 10) * hands;
            }
            if (broken || !on) {
                toRaise = broken ? 2 : 3;
                toBend = held == Build.Arms.BLADES ? broken ? 84 : 48 : broken ? 6 : 10; // клинки не втыкаются в землю
                toOut = 7;
            }
            float stiff = 0.2F;
            float keep = 0.64F;
            if (flying && !broken) { // руки прижаты назад потоком
                toRaise = 4 - 26 * speedRatio();
                toBend = 24;
                toOut = 20;
            }
            if (held == Build.Arms.CANNONS && on && !broken && !flying && !crawls) { // стволы держит у пояса, смотрят вперёд
                toRaise = 24 + swingArm * 8;
                toBend = 58 + swingArm * 5;
            }
            if (beam >= 0) { // упёрся: кулаки у пояса, локти назад
                toRaise = -22;
                toBend = 84;
                toOut = 26 + 2 * (float) Math.sin(beam * 1.9 + i);
                stiff = 0.3F;
            } else if (shock >= 0 && build.headPart() == Build.Head.RAVEN) { // руки назад, как крылья перед криком
                boolean loads = shock < MechTuning.SCREAM_CHARGE;
                toRaise = loads ? -26 : -38;
                toBend = loads ? 64 : 16;
                toOut = loads ? 24 : 56;
                stiff = loads ? 0.24F : 0.5F;
            } else if (shock >= 0) { // скрестил руки, потом рывком развёл
                boolean loads = shock < MechTuning.SHOCK_CHARGE;
                toRaise = loads ? 44 + 0.6F * shock : 26;
                toBend = loads ? 108 : 12;
                toOut = loads ? -16 : 74;
                stiff = loads ? 0.2F : 0.55F;
                keep = 0.6F;
            }
            if (held == Build.Arms.DRILL && drilling) {
                toRaise = 82 - aimAt;
                toBend = 6;
                toOut = -4;
                stiff = 0.3F;
                keep = 0.55F;
            } else if (swingAge >= 0 && (arms == Build.Arms.FISTS || arms == Build.Arms.DRILL || arms == Build.Arms.MAGNETS || arms == Build.Arms.HOOK)) {
                float t = swingAge;
                if (i == hand) { // замах назад, прямой удар, отдача
                    toRaise = keys(t, 0, 0, 4, -34, 7, 88 - aimAt, 11, 84 - aimAt, 18, 20);
                    toBend = keys(t, 0, 50, 4, 118, 7, 0, 11, 6, 18, 50);
                    toOut = keys(t, 0, 14, 4, 24, 7, -6, 11, -6, 18, 14);
                    toPiston = arms == Build.Arms.HOOK ? t >= 7 && t <= 13 ? 1 : 0 : arms != Build.Arms.MAGNETS && t >= 6 && t <= 11 ? 1.15F : 0;
                } else { // вторая рука прикрывает грудь
                    toRaise = 38;
                    toBend = 104;
                    toOut = 6;
                }
                stiff = 0.62F;
                keep = 0.6F;
            } else if (swingAge >= 0 && arms == Build.Arms.BLADES) {
                float t = swingAge;
                if (i == hand) { // рубит сверху наискось
                    toRaise = keys(t, 0, 60, 5, 168, 9, 58 - aimAt, 13, 26 - aimAt, 22, 20);
                    toBend = keys(t, 0, 50, 5, 44, 9, 4, 13, 10, 22, 46);
                    toOut = keys(t, 0, 20, 5, 34, 9, -22, 13, -36, 22, 10);
                    toPiston = t >= 4 && t <= 15 ? 1 : 0; // клинок выезжает на замахе
                } else {
                    toRaise = -18;
                    toBend = 40;
                    toOut = 30;
                }
                stiff = 0.6F;
                keep = 0.58F;
            } else if (swingAge >= 0 && arms == Build.Arms.CANNONS) { // оба ствола на цель, стрелявший отбрасывает
                boolean mine = i == hand;
                float kick = mine ? keys(swingAge, 3, 0, 5, 1, 12, 0) : 0;
                toRaise = 88 - aimAt + 20 * kick;
                toBend = 2 + 16 * kick;
                toOut = 1;
                toPiston = kick;
                stiff = 0.55F;
                keep = 0.56F;
            } else if (swingAge >= 0 && arms == Build.Arms.CLAWS) { // хватает сбоку, клешня щёлкает в цели
                float t = swingAge;
                if (i == hand) {
                    toRaise = keys(t, 0, 40, 2, 34, 4, 90 - aimAt, 6, 86 - aimAt, 10, 44);
                    toBend = keys(t, 0, 60, 2, 92, 4, 6, 6, 12, 10, 64);
                    toOut = keys(t, 0, 26, 2, 52, 4, -8, 6, -26, 10, 20);
                } else {
                    toRaise = 44;
                    toBend = 84;
                    toOut = 32;
                }
                stiff = 0.62F;
                keep = 0.58F;
            }
            float[] act = swingAge >= 0 || drilling ? null : skillArm(i, aimAt);
            if (act != null) {
                toRaise = act[0];
                toBend = act[1];
                toOut = act[2];
                toPiston = Math.max(toPiston, skill == Skill.DASH ? 1 : 0);
                stiff = 0.46F;
                keep = 0.6F;
            }
            if (hookArm == i && !broken) { // рука тянется за тросом
                toRaise = Math.max(-30, Math.min(176, 90 + hookPitch));
                toBend = 3;
                toOut = Math.max(-34, Math.min(84, i == 0 ? hookYaw - twisted() : twisted() - hookYaw));
                toPiston = hookHolds ? 1 : 0;
                stiff = 0.5F;
                keep = 0.55F;
            }
            raise[i].pull(toRaise, stiff, keep);
            bend[i].pull(toBend, stiff, keep);
            out[i].pull(toOut, stiff, keep);
            piston[i].pull(toPiston, 0.7F, 0.6F);
        }
        if (swingAge >= 0) {
            float to = hand == 0 ? 1 : -1;
            torsoHit = to * (arms == Build.Arms.CANNONS ? keys(swingAge, 3, 0, 5, 9, 12, 0) : arms == Build.Arms.CLAWS ? keys(swingAge, 0, 0, 2, 16, 4, -18, 6, -16, 10, 0) : arms == Build.Arms.BLADES ? keys(swingAge, 0, 0, 5, 24, 9, -20, 14, -22, 22, 0) : keys(swingAge, 0, 0, 4, 22, 7, -22, 11, -20, 18, 0));
            if (swingAge == arms.lands() - 1) {
                lean.velocity += arms == Build.Arms.CANNONS ? -2.6F : 2.4F; // пушка толкает назад
            }
        }
        hit.pull(torsoHit + torso, 0.45F, 0.6F);
        voice = Math.max(0, voice - 1);
        jaw.pull(voice > 6 || beam >= 0 ? 1.1F : shock >= MechTuning.burstCharge(build) ? 1.25F : swingAge >= 2 && swingAge < 14 || drilling ? 1 : quirk == STRETCH && quirkAge > 14 && quirkAge < 44 ? 0.7F : 0, 0.3F, 0.58F);
        grip.pull(broken || !on ? 0.25F : arms == Build.Arms.CLAWS && (swingAge >= 0 && swingAge < 3 || skill == Skill.GRAB && (skillAge < MechTuning.GRAB_AT || skillAge >= MechTuning.GRAB_THROW)) ? 0 : skill == Skill.GRAB ? 1 : swingAge >= 0 || drilling ? 1.08F : hands > 0 ? 0.5F + 0.55F * (float) Math.sin(quirkAge * 0.45F) : 0.72F, 0.34F, 0.55F);
        whirl.pull(drilling || swingAge >= 0 && arms == Build.Arms.DRILL || skill == Skill.QUAKE ? 1 : hands > 0.5F && arms == Build.Arms.DRILL ? 0.45F : 0, 0.07F, 0.76F);
        spinWas = spin;
        spin += Math.max(0, whirl.now) * 47;
        if (spin > 36000) {
            spin -= 36000;
            spinWas -= 36000;
        }

        // ---------- Люк и сборка ----------
        hatchWas = hatchNow;
        slideWas = slideNow;
        dropWas = dropNow;
        hatchNow = hatch;
        slideNow = slide;
        dropNow = drop;
        builtWas = built;
        built = assembling <= 0 ? 1 : 1 - assembling / (float) MechTuning.ASSEMBLE;
        if (built < builtWas && assembling > 0) {
            builtWas = built; // началась новая сборка
        }
        for (float dock : DOCKS) {
            if (builtWas < dock && built >= dock && (dock < 0.9F || build.flies())) {
                docked = true;
                squash.velocity += 0.10F;
            }
        }
    }

    // ---------- Приёмы ----------

    /** Поза руки в приёме: вперёд, локоть, в сторону. i = 0 правая. null = рука свободна. */
    private float[] skillArm(int i, float aimAt) {
        float t = skillAge;
        if (skill == null) {
            return fired > 0 ? i == 0 ? new float[] {86 - aimAt, 2, -4} : new float[] {30, 90, 10}
                    : siege ? new float[] {16, 62, 34} : null;
        }
        return switch (skill) {
            case HARPOON -> i == 0 // выстрелил кулаком и держит цепь
                    ? new float[] {keys(t, 0, 0, 4, -34, 6, 90 - aimAt, 26, 86 - aimAt), keys(t, 0, 50, 4, 112, 6, 0), keys(t, 0, 14, 4, 24, 6, -4)}
                    : new float[] {38, 104, 6};
            case DASH -> new float[] { // клинки назад, потом крест-накрест
                    keys(t, 0, 10, 3, -44, 8, -36, 11, 96 - aimAt, 16, 24), keys(t, 0, 46, 3, 8, 8, 8, 11, 4, 16, 46), keys(t, 0, 12, 3, 52, 8, 60, 11, -34, 16, 12)};
            case QUAKE, ICE_AGE -> new float[] { // двумя руками в землю
                    keys(t, 0, 20, 5, 158, 8, 34, 18, 30, 24, 10), keys(t, 0, 40, 5, 30, 8, 4, 18, 6, 24, 38), keys(t, 0, 12, 5, 14, 8, 4, 24, 12)};
            case VOLLEY -> { // оба ствола вперёд и чуть в стороны, залп подбрасывает
                float kick = keys(t, 7, 0, 10, 1, 20, 0);
                yield new float[] {keys(t, 0, 24, 5, 88 - aimAt) + 34 * kick, keys(t, 0, 58, 5, 2) + 20 * kick, keys(t, 0, 12, 5, 8)};
            }
            case GRAB -> new float[] { // распахнул, сомкнул, поднял над головой, швырнул
                    keys(t, 0, 30, 4, 74 - aimAt, 6, 88 - aimAt, 15, 172, 19, 186, 23, 58, 30, 16), keys(t, 0, 50, 4, 30, 6, 10, 15, 16, 19, 30, 23, 4, 30, 36), keys(t, 0, 14, 4, 50, 6, -10, 19, -8, 23, 4, 30, 12)};
            case HURL -> { // тянет блоки из земли вверх, потом швыряет руками по очереди
                float throwing = t < MechTuning.HURL_AT ? 0 : (float) Math.max(0, Math.sin((t - MechTuning.HURL_AT) / MechTuning.HURL_EVERY * Math.PI + (i == 0 ? Math.PI / 2 : -Math.PI / 2)));
                yield new float[] {keys(t, 0, 24, 4, 34, 12, 150, 15, 158, 18, 104 - aimAt, 31, 92 - aimAt, 34, 24) - 26 * throwing, keys(t, 0, 50, 4, 8, 12, 24, 18, 14, 34, 44) + 30 * throwing, keys(t, 0, 12, 4, 34, 12, 26, 18, 10, 34, 12)};
            }
            case LEAP -> t < MechTuning.LEAP_AT ? new float[] {-40, 60, 22}
                    : t < MechTuning.LEAP_FALL ? i == 0 ? new float[] {168, 14, 6} : new float[] {-20, 30, 26} : new float[] {58, 96, 8};
            case POUNCE -> t < MechTuning.POUNCE_AT ? new float[] {-30, 70, 20} : t < 15 ? new float[] {112, 14, 24} : new float[] {52, 10, 12};
            case SIEGE -> new float[] {-10, 80, 40};
            case PHANTOM -> new float[] {52, 112, -16};
            case SHIELD -> new float[] {keys(t, 0, 30, 5, 118, 14, 100), 52, keys(t, 0, -10, 5, 50, 14, 40)};
            case ROCKETS -> new float[] {-12, 92, 30};
            case ORBIT -> i == 0 ? new float[] {174, 4, 4} : new float[] {-14, 70, 26};
            case METEORS -> new float[] {keys(t, 0, 20, 8, 158, 22, 162, 30, 60), 24, 26};
            case TEMPEST -> new float[] {70 + 6 * (float) Math.sin(t * 1.9 + i), 8, 82};
            case GRAPPLE -> null; // рукой управляет сам трос
            case BLACK_HOLE -> new float[] {92 - aimAt + 3 * (float) Math.sin(t * 2.3 + i), 12, -8};
        };
    }

    /** Наклон корпуса в приёме. */
    private float skillLean() {
        float t = skillAge;
        if (skill == null) {
            return siege ? 5 : 0;
        }
        return switch (skill) {
            case HARPOON -> keys(t, 0, 0, 4, -8, 7, 14, 30, -9);
            case DASH -> keys(t, 0, 0, 3, 22, 10, 26, 13, -6, 16, 0);
            case QUAKE, ICE_AGE -> keys(t, 0, 0, 5, -18, 8, 30, 18, 26, 24, 0);
            case LEAP -> t < MechTuning.LEAP_AT ? 16 : t < MechTuning.LEAP_FALL ? -6 : 30;
            case POUNCE -> t < MechTuning.POUNCE_AT ? -8 : 20;
            case ROCKETS -> 16;
            case VOLLEY -> keys(t, 0, 0, 6, 9, 8, 9, 11, -20, 20, 0);
            case GRAB -> keys(t, 0, 0, 4, -6, 7, 16, 15, -12, 19, -20, 23, 24, 30, 0);
            case HURL -> keys(t, 0, 0, 4, 18, 12, -13, 16, -14, 19, 10, 30, 8, 34, 0);
            case ORBIT, METEORS -> -9;
            case TEMPEST -> -12;
            case BLACK_HOLE -> 9;
            default -> 0;
        };
    }

    /** Присел перед прыжком. */
    private boolean crouch() {
        return skill == Skill.LEAP && skillAge < MechTuning.LEAP_AT || skill == Skill.POUNCE && skillAge < MechTuning.POUNCE_AT;
    }

    private void skillBody() {
        fired = Math.max(0, fired - 1);
        brace.pull(siege && !broken ? 1 : 0, 0.24F, 0.66F);
        pods.pull(skill == Skill.ROCKETS ? 1 : 0, skill == Skill.ROCKETS ? 0.36F : 0.14F, 0.64F);
        if (skill == null) {
            return;
        }
        if ((skill == Skill.QUAKE || skill == Skill.ICE_AGE) && skillAge == 8) {
            squash.velocity += 0.42F;
        }
        if (skill == Skill.HARPOON && skillAge == 6) {
            lean.velocity += 3;
        }
        if (skill == Skill.SIEGE && skillAge == 5) {
            squash.velocity += 0.3F;
        }
        if (skill == Skill.ROCKETS && skillAge >= 6 && skillAge % 2 == 0 && skillAge < 6 + 2 * MechTuning.ROCKETS) { // отдача каждого пуска
            lean.velocity -= 2.2F;
            hit.velocity += skillAge % 4 == 0 ? 3 : -3;
        }
    }

    // ---------- Ноги по земле ----------

    /** Ниже этого нога не тянется и выше не ступает, пиксели: у двух ног поменьше, колени не гнутся до пола. */
    static final float LOW = -9;

    /** На ступеньку какой высоты нога встаёт сама, единицы модели. */
    static float highest(Build build) {
        return build.torsoPart().waist * 0.55F;
    }

    /** Земля под ногой, которая вынесена на far вперёд по ходу. */
    private float under(float[] rest, float far, float high) {
        return Math.max(LOW, Math.min(high, ground.at(rest[0] + side.now * far, rest[1] - front.now * far)));
    }

    /** Каждая ступня находит свой блок, корпус опускается за нижней ногой и наклоняется по склону. */
    private void terrain(boolean crawls) {
        boolean stands = ground != null && !air && !flying && !crawls && assembling == 0;
        float high = highest(build);
        float shift = stands && stoodWas ? hoist : 0;
        stoodWas = stands;
        for (int leg = 0; leg < lift.length; leg++) {
            float to = 0;
            if (stands) {
                float[] rest = MechGeometry.stand(build, leg);
                float phase = step + leg * 0.5F;
                float size = MechGeometry.strideLength(build, run.now) * Math.max(0, stride.now);
                to = under(rest, MechGeometry.stepAt(phase)[0] * size, high);
                float u = (phase - (float) Math.floor(phase) - 0.5F) * 2;
                if (u >= 0 && stride.now > 0.12F) { // нога в воздухе: целится туда, куда встанет, и не задевает край блока
                    float next = under(rest, size * (3 - 2 * u), high);
                    to = u < 0.6F ? Math.max(to, next) : next;
                }
            }
            float was = lift[leg].now;
            lift[leg].now -= shift;
            lift[leg].pull(to, 0.55F, 0.5F);
            lift[leg].was = was;
        }
        float low = Math.min(lift[0].now, lift[1].now);
        float mean = (lift[0].now + lift[1].now) / 2;
        float before = sag.now;
        sag.now -= shift * 0.5F;
        sag.pull(Math.max(-7, Math.min(6, mean * 0.35F + low * 0.65F)), 0.24F, 0.58F);
        sag.was = before;
    }

    /** На какой высоте стоит нога, пиксели модели: для пыли и звука шага. */
    public float lifted(int leg) {
        return lift[leg].now;
    }

    // ---------- Полёт ----------

    /** Скорость вперёд относительно крейсерской, 0..1.6. */
    private float speedRatio() {
        return (float) Math.max(-0.4, Math.min(1.6, ahead / Math.max(0.3, build.cruise())));
    }

    /** Луч толкает корпус назад, заряд тянет вперёд. */
    private float stance() {
        if (beam >= 0) {
            return beam < MechTuning.charge(build) ? 7 : -7 - 8 * MechTuning.beamPower(build, beam);
        }
        if (shock >= 0 && build.headPart() == Build.Head.RAVEN) {
            return shock < MechTuning.SCREAM_CHARGE ? -9 : 15;
        }
        return shock < 0 ? 0 : shock < MechTuning.SHOCK_CHARGE ? 9 : -8;
    }

    /** Ворон запрокидывает голову и кричит, вытянув шею. */
    private float scream() {
        return shock < 0 || build.headPart() != Build.Head.RAVEN ? 0 : shock < MechTuning.SCREAM_CHARGE ? -26 : -6 + 2.5F * (float) Math.sin(shock * 2.6);
    }

    private void flight() {
        boolean was = spread.now > 0.5F;
        Build.Back wings = build.backPart();
        boolean open = flying && build.flies() && !broken;
        air2.pull(open ? 1 : 0, 0.12F, 0.66F);
        spread.pull(open || display && build.flies() ? 1 : 0, open ? 0.16F : 0.10F, 0.70F);
        opened = !was && spread.now > 0.5F;
        closed = was && spread.now <= 0.5F;
        float fast = speedRatio();
        float most = wings == Build.Back.ROTOR ? 20 : 34; // винт держит корпус ровнее
        tilt.pull(open ? Math.max(-12, Math.min(most * 1.25F, most * fast)) - (float) Math.max(-14, Math.min(10, rise * 24)) : 0, 0.07F, 0.74F);
        // Взмах: тяжёлый вниз, лёгкий вверх. Винт и ранец не машут.
        boolean works = open && (rise > 0.12 || fast > 0.2F && rise > -0.1);
        float before = wave;
        boolean still = wings != Build.Back.WINGS;
        float beat = still ? 0.02F : rise > 0.12 ? 0.062F : 0.034F;
        wave += open ? beat : 0;
        if (wave >= 1000) {
            wave -= 1000;
            before -= 1000;
        }
        float phase = wave - (float) Math.floor(wave);
        // Вниз за 40% времени, вверх за 60%.
        float stroke = phase < 0.4F ? (float) Math.cos(Math.PI * phase / 0.4) : -(float) Math.cos(Math.PI * (phase - 0.4) / 0.6);
        float wide = still ? 2.5F : works ? rise > 0.12 ? 27 : 12 : 5;
        flapped = !still && works && rise > 0.12 && Math.floor(wave) > Math.floor(before);
        if (flapped) {
            squash.velocity -= 0.03F;
        }
        // Перегрузка: на снижении и вираже крылья выгибает вверх.
        flap.pull(open ? wide * stroke + 6 + (float) Math.max(-8, Math.min(16, -rise * 14)) : 0, 0.34F, 0.58F);
        sweep.pull(open ? 12 + 30 * Math.max(0, fast - 0.4F) : 18, 0.12F, 0.7F);
        vector.pull(open ? Math.max(0, Math.min(1, fast * 1.15F)) : 0, 0.10F, 0.72F);
        rotorWas = rotor;
        rotor += 50 * Math.max(0, air2.now);
        if (rotor > 36000) {
            rotor -= 36000;
            rotorWas -= 36000;
        }
        boolean on = powered && !broken && assembling == 0;
        effort.pull(!on ? 0 : beam >= 0 || shock >= 0 && shock < MechTuning.burstCharge(build) ? 1.1F : open ? 0.55F + 0.45F * Math.min(1, Math.max(0, fast) + (rise > 0.12 ? 0.5F : 0)) : drilling ? 0.6F : 0.12F + 0.35F * run.now, 0.05F, 0.75F);
        fanWas = fan;
        fan += 58 * Math.max(0, effort.now);
        if (fan > 36000) {
            fan -= 36000;
            fanWas -= 36000;
        }
    }

    // ---------- Хвост ----------

    private void tailTick() {
        if (tailSeen == Integer.MIN_VALUE) {
            tailSeen = tailHit;
        }
        if (tailHit != tailSeen) {
            tailSeen = tailHit;
            tailAge = 0;
            tailSwung = true;
        } else if (tailAge >= 0 && ++tailAge > MechTuning.TAIL_PERIOD + 3) {
            tailAge = -1;
        }
        // Покой: дугой за спиной, покачивается в такт шагам, на повороте отстаёт от корпуса.
        float idle = 9 * (float) Math.sin(step * 2 * Math.PI) * stride.now + 8 * (float) Math.sin((quirkWait + quirkAge) * 0.045F) - turn * 4;
        float base = -12;
        float bend = -122 + 5 * (float) Math.sin((quirkWait + quirkAge) * 0.031F);
        float long0 = 0;
        float open = 0.35F;
        float glow = 0;
        float stiff = 0.14F;
        if (broken || !powered && assembling == 0) {
            base = 30;
            bend = 24;
            idle = 0;
            open = 0;
        }
        if (tailAge >= 0) { // отвёлся назад, выстрелил звеньями через голову, клюнул и убрался
            float t = tailAge;
            stiff = 0.5F;
            idle = 0;
            base = keys(t, 0, -12, 6, 0, 10, -92, 14, -90, 22, -12);
            bend = keys(t, 0, -122, 6, -160, 10, -104, 14, -106, 22, -122);
            long0 = keys(t, 0, 0, 6, 0, 10, 1, 14, 1, 21, 0);
            open = keys(t, 0, 0.35F, 6, 1, 9, 1, 11, 0, 16, 0, 22, 0.35F);
            glow = keys(t, 6, 0, 9, 1, 14, 1, 20, 0);
        }
        rise0.pull(base, stiff * 0.9F, 0.62F);
        curl.pull(bend, stiff, 0.62F);
        // Середина догоняет основание, кончик догоняет середину: хлыст.
        tail[0].pull(idle, stiff, 0.6F);
        tail[1].pull(tail[0].now, stiff * 1.3F, 0.64F);
        tail[2].pull(tail[1].now * 1.12F, stiff * 1.2F, 0.7F);
        claw.pull(long0, 0.5F, 0.5F);
        nip.pull(open, 0.5F, 0.5F);
        torch.pull(glow, 0.5F, 0.4F);
    }

    // ---------- Крюк ----------

    /** Рука, которая бросила крюк последней: пока он сматывается, трос идёт к ней. 0 = правая. */
    public int hookArm() {
        return hookArm >= 0 ? hookArm : hookLast;
    }

    private void hookTick() {
        paidWas = paid;
        winchWas = winch;
        float to = hookArm >= 0 ? Math.min(1, hookFar / (float) MechTuning.HOOK_REACH) : 0;
        paid += Math.max(-0.16F, Math.min(0.16F, to - paid)); // назад сматывает за пять-шесть тиков
        winch += (paid - paidWas) * 2600; // барабан крутится вместе с тросом
        if (hookArm != hookWas) {
            if (hookArm >= 0) { // отдача выстрела
                hookLast = hookArm;
                lean.velocity -= 1.6F;
            }
            hookWas = hookArm;
        }
    }

    /** Насколько хвост занят ударом: на это время его не дёргаем. */
    public boolean tailBusy() {
        return tailAge >= 0;
    }

    /** Скорость потока на крыльях 0..1: от неё звук ветра. */
    public float windy() {
        double v = Math.sqrt(right * right + ahead * ahead + rise * rise);
        return spread.now < 0.4F ? 0 : (float) Math.max(0, Math.min(1, (v - 0.25) / 1.1));
    }

    private float hatchNow;
    private float slideNow;
    private float dropNow;

    public float whirl() {
        return whirl.now;
    }

    public float running() {
        return run.now;
    }

    public float squashed() {
        return squash.velocity;
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    /** То, что копится и остывает: заряд головы, катушки пушек. */
    private void warm() {
        gatherWas = gather;
        float to = beam >= 0 ? Math.min(1, (beam + 1F) / MechTuning.charge(build)) : shock >= 0 ? Math.min(1, (shock + 1F) / MechTuning.burstCharge(build)) : 0;
        gather = to > gather ? to : Math.max(to, gather - 0.06F);
        for (int i = 0; i < 2; i++) {
            hotWas[i] = hot[i];
            boolean shot = swingAge == Build.Arms.CANNONS.lands() && i == hand() || skill == Skill.VOLLEY && skillAge % 4 == 0;
            hot[i] = Math.max(0, Math.min(1, hot[i] + (shot && holds(i) == Build.Arms.CANNONS ? 0.34F : -0.008F)));
        }
    }

    /** Куда торс повёрнут прямо сейчас относительно ног, в градусах. */
    public float twisted() {
        return turned.at(1);
    }

    public MechPose pose(float time, float t) {
        MechPose p = new MechPose();
        p.time = time;
        p.step = mix(stepWas, step, t);
        p.stride = Math.max(0, stride.at(t));
        p.run = Math.max(0, run.at(t));
        p.side = side.at(t);
        p.ahead = front.at(t);
        p.twist = turned.at(t);
        p.twistHit = hit.at(t);
        p.lean = lean.at(t) + Math.max(-6, Math.min(14, aimed.at(t) * (swingAge >= 0 || drilling ? 0.3F : 0)));
        p.bank = bank.at(t);
        p.squash = Math.max(-0.5F, Math.min(1.25F, squash.at(t)));
        p.air = Math.max(0, Math.min(1, fly.at(t)));
        p.headYaw = yaw.at(t);
        float nod = Math.max(0, beat.at(t)) * (1 - Math.min(1, Math.max(0, stride.at(t)))) * Math.max(0, power.at(t));
        p.headPitch = pitch.at(t) + 5 * nod * (float) Math.sin(time * 0.42F);
        p.headYaw += 3 * nod * (float) Math.sin(time * 0.21F);
        p.fly = Math.max(0, Math.min(1, air2.at(t)));
        p.air *= 1 - p.fly;
        p.tilt = tilt.at(t);
        p.spread = Math.max(0, Math.min(1.06F, spread.at(t)));
        p.flap = flap.at(t);
        p.sweep = sweep.at(t);
        p.vector = Math.max(0, Math.min(1, vector.at(t)));
        p.tailRise = rise0.at(t);
        p.tailCurl = curl.at(t);
        for (int i = 0; i < 3; i++) {
            p.tail[i] = tail[i].at(t);
        }
        p.claw = Math.max(0, claw.at(t));
        p.nip = Math.max(0, nip.at(t));
        p.torch = Math.max(0, torch.at(t));
        p.hooked = hookArm >= 0 || paid > 0.02F ? hookArm() + 1 : 0;
        p.winch = mix(winchWas, winch, t);
        p.paid = mix(paidWas, paid, t);
        p.fan = mix(fanWas, fan, t);
        p.rotor = mix(rotorWas, rotor, t);
        p.effort = Math.max(0, Math.min(1.1F, effort.at(t)));
        p.jaw = Math.max(0, jaw.at(t));
        p.aim = aimed.at(t);
        for (int i = 0; i < 2; i++) {
            float shake = Math.max(0, whirl.at(t)) * (float) Math.sin(time * 3.1F + i * 2) * 1.1F;
            p.raise[i] = raise[i].at(t) + shake;
            p.out[i] = out[i].at(t) + shake * 0.6F;
            p.bend[i] = bend[i].at(t);
            p.piston[i] = Math.max(0, piston[i].at(t));
        }
        p.grip = grip.at(t);
        p.spin = mix(spinWas, spin, t);
        p.whirl = Math.max(0, Math.min(1, whirl.at(t)));
        p.power = Math.max(0, Math.min(1, power.at(t)));
        p.slump = Math.max(0, slump.at(t));
        p.hatch = mix(hatchWas, hatchNow, t);
        p.lid = mix(lidWas, lidNow, t);
        p.full = full;
        p.burn = mix(burnWas, burnNow, t);
        p.gather = mix(gatherWas, gather, t);
        for (int i = 0; i < 2; i++) {
            p.hot[i] = mix(hotWas[i], hot[i], t);
        }
        p.slide = mix(slideWas, slideNow, t);
        p.drop = mix(dropWas, dropNow, t);
        p.built = mix(builtWas, built, t);
        float left = Math.max(0, flash - t) / FLASH;
        p.flash = left * left;
        p.charge = charge;
        p.siege = Math.max(0, Math.min(1.05F, brace.at(t)));
        p.gone = gone;
        p.grafts = grafts;
        for (int leg = 0; leg < 2; leg++) {
            p.lift[leg] = lift[leg].at(t);
        }
        p.sag = sag.at(t);
        p.jolt = Math.max(-1.5F, Math.min(1.5F, jolt.at(t)));
        p.sunk = mix(sunkWas, sunkNow, t);
        p.heat = mix(heatWas, heat, t);
        p.pods = Math.max(0, Math.min(1.1F, pods.at(t)));
        p.fired = fired > 0 ? 1 : 0;
        p.marine = marine ? 1 : 0;
        p.screw = mix(screwWas, screw, t);
        p.spear = Math.max(0, Math.min(1, loaded.at(t)));
        p.music = Math.max(0, Math.min(1, beat.at(t)));
        p.pull = Math.max(0, Math.min(1, pull.at(t)));
        p.fury = fury;
        return p;
    }
}
