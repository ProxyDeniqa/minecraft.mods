package com.proxydeniqa.dragonphone.client;

import com.proxydeniqa.dragonphone.Melt;

/**
 * Движения дракона на пружинах: у каждой части есть вес, замах, перелёт и отдача.
 * Не зависит от Minecraft, вызывается раз в тик.
 */
public final class DragonMotion {
    /** Что происходит с драконом в этом тике. Заполняется перед tick(). */
    public boolean air;
    public boolean slam;
    public double speed;
    public double rise;
    public float turn;
    public float aimYaw;
    public float aimPitch;
    public boolean breath;
    /** Сколько тиков зажат луч, 0 = не зажат. */
    public int beamAge;
    /** Тиков с начала рёва, -1 = молчит. */
    public int roar = -1;
    public float bulk = 1;
    /** Сколько тиков длится падение метеором, 0 = нет, и сколько ещё приходит в себя после удара. */
    public int slamAge;
    public int settle;
    /** 0 = на ногах, 1 = лежит, 2 = спит. */
    public int rest;
    /** Чем занят от скуки, см. числа ниже. */
    public int act;
    /** Сколько тиков идёт электрошок, 0 = нет. */
    public int shock;
    /** Только что ударили. */
    public boolean pain;
    /** Люк и кресло, задаёт Nox. */
    public float hatch;
    public float hatchWas;
    public float drop;
    public float dropWas;

    public static final int STRETCH = 1;
    public static final int SHAKE = 2;
    public static final int DIG = 3;
    public static final int SNIFF = 4;
    public static final int YAWN = 5;
    public static final int SNORT = 6;
    /** Чистит крыло зубами. */
    public static final int PREEN = 7;
    /** Стучит хвостом. */
    public static final int TAIL = 8;
    /** Разминает крылья: пара взмахов на месте. */
    public static final int FLAPS = 9;
    /** Пробует говорить. Всегда последнее. */
    public static final int TALK = 10;
    /** Сколько тиков длится каждое занятие. */
    public static final int[] ACT_TICKS = {0, 62, 34, 52, 70, 44, 22, 76, 48, 58, 34};
    /** Фаза шага на блок пути: подобрана так, чтобы лапы не скользили. */
    private static final float STEPS_PER_BLOCK = 0.80F;

    private static final class Spring {
        private float was;
        private float now;
        private float velocity;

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

    private final Spring flight = new Spring();
    private final Spring power = new Spring();
    private final Spring yaw = new Spring();
    private final Spring pitch = new Spring();
    private final Spring jaw = new Spring();
    private final Spring bank = new Spring();
    private final Spring dive = new Spring();
    private final Spring climb = new Spring();
    private final Spring stride = new Spring();
    private final Spring brace = new Spring();
    private final Spring beam = new Spring();
    private final Spring coil = new Spring();
    private final Spring squash = new Spring();
    private final Spring lie = new Spring();
    private final Spring doze = new Spring();
    private final Spring spread = new Spring();
    private final Spring paw = new Spring();
    private final Spring blink = new Spring();
    private final Spring kick = new Spring();
    private final Spring twitch = new Spring();
    private final Spring lash = new Spring();
    /** Мелкие случайные движения: что и сколько тиков осталось. */
    private final java.util.Random whim = new java.util.Random();
    private int quirk;
    private int quirkLeft;
    private int quirkWait = 40;
    private int glide;
    /** Хвост ударил о землю, челюсть щёлкнула. */
    public boolean slapped;
    public boolean snapped;
    private float wiggle;
    private float wiggleWas;
    private int actAge;
    private int lastAct;
    private float flap;
    private float flapWas;
    private float step;
    private float stepWas;
    private boolean wasAir = true;
    private int tired;
    private int age;
    /** Крылья прошли верхнюю точку, пора звучать. */
    public boolean flapped;
    /** Лапы, вставшие на землю в этом тике: биты 0 правая передняя, 1 левая передняя, 2 правая задняя, 3 левая задняя. */
    public int landed;

    public DragonMotion() {
        flight.now = flight.was = 1;
    }

    private static float clamp(double v, double a, double b) {
        return (float) Math.max(a, Math.min(b, v));
    }

    public void tick() {
        age++;
        boolean fire = breath && beamAge >= Melt.CHARGE;
        boolean charge = breath && beamAge < Melt.CHARGE;
        float might = fire ? Melt.power(beamAge) : 0;
        if (!breath && beam.now > 0.4F && tired == 0) {
            tired = 30; // выдохся: голова падает, из сопел пар
        }
        tired = breath ? 0 : Math.max(0, tired - 1);

        flight.pull(air ? 1 : 0, 0.11F, 0.62F);
        flight.now = clamp(flight.now, 0, 1.04);
        if (wasAir && !air) {
            squash.velocity += slamAge > 0 || settle > 0 ? 2.1F : clamp(0.35 - rise * 0.9, 0.3, 1.2); // приземление продавливает корпус
        } else if (!wasAir && air) {
            squash.velocity -= 0.45F; // толчок лапами
        }
        wasAir = air;
        actAge = act != lastAct ? 0 : actAge + 1;
        lastAct = act;
        boolean fold = slam && slamAge < 9; // замах перед метеором
        boolean dives = slam && !fold;

        // Машет всегда, даже на скорости. Иногда на пару секунд замирает и планирует.
        if (air && !breath && glide == 0 && whim.nextInt(170) == 0 && rise < 0.2) {
            glide = 24 + whim.nextInt(22);
        }
        glide = air && rise < 0.4 ? Math.max(0, glide - 1) : 0;
        float effort = act == FLAPS || fold ? 1 : slam ? 0 : clamp(1.0 - speed * 0.13 + rise * 0.8, 0.58, 1.05) * (glide > 0 ? 0.22F : 1);
        float rush = air ? clamp((Math.hypot(speed, rise) - 1.7) / 1.4, 0, 1) : 0;
        power.pull(effort, 0.12F, 0.6F);
        flapWas = flap;
        // Вниз крыло бьёт резко, вверх идёт медленнее.
        flap += (0.034F + 0.024F * power.now + 0.012F * rush) * (1 + 0.42F * (float) Math.sin(flap * Math.PI * 2));
        flapped = air && !dives && (int) flap != (int) flapWas;
        dive.pull(dives ? 1 : air && rise < -0.45 ? 0.7F : 0.34F * rush, 0.18F, 0.62F);
        bank.pull(air ? clamp(turn * 7, -34, 34) : 0, 0.07F, 0.76F);
        float lean = fold ? 34 : slam ? -66 : air ? (float) Math.toDegrees(Math.atan2(rise, Math.max(0.5, speed))) * 0.6F : 0;
        float ease = act == 0 ? 0 : (float) Math.sin(Math.PI * Math.min(1, actAge / (float) ACT_TICKS[act]));
        // Потягивается по-кошачьи: грудь вниз, круп вверх. На электрошоке встаёт на дыбы.
        float pose = act == STRETCH ? -13 * ease : shock > 0 ? shock < 18 ? -5 : air ? 12 : 9 : 0;
        climb.pull(clamp(lean, -66, 34) + pose + (charge && air ? 9 : fire && air ? 4 : 0), dives ? 0.16F : 0.08F, 0.74F);

        stepWas = step;
        step += (float) speed * STEPS_PER_BLOCK / bulk;
        for (int leg = 0; leg < 4 && !air && stride.now > 0.2F; leg++) {
            // Лапа опускается, когда её фаза проходит четверть круга.
            double shift = phase(leg % 2 == 0 ? 1 : -1, leg < 2) - Math.PI / 2;
            if (Math.floor((step + shift) / (Math.PI * 2)) > Math.floor((stepWas + shift) / (Math.PI * 2))) {
                landed |= 1 << leg;
                squash.velocity += 0.045F;
            }
        }
        stride.pull(air ? 0 : clamp(speed * 4, 0, 1), 0.25F, 0.6F);

        float headYaw = aimYaw;
        float headPitch = aimPitch + climb.now;
        float open = breath ? 1 : 0;
        float neck = 0;
        if (roar >= 0) {
            if (roar < 7) { // набирает воздух, шея складывается
                neck = 1.15F;
                headPitch += 16;
                open = 0.12F;
            } else { // бросок вперёд и рёв с мотанием головы
                neck = -0.75F;
                headPitch -= 13;
                headYaw += 17 * (float) Math.sin(roar * 0.42);
                open = 1;
            }
            if (roar == 7) {
                coil.velocity -= 0.75F;
                squash.velocity += 0.28F;
            }
        }
        if (act == STRETCH) {
            neck = -0.5F * ease;
            headPitch -= 20 * ease;
            open = 0.9F * Math.max(0, (float) Math.sin(Math.PI * clamp((actAge - 14) / 34.0, 0, 1)));
        } else if (act == YAWN) {
            headPitch -= 26 * ease;
            neck = 0.5F * ease;
            open = ease * ease;
        } else if (act == SNIFF) { // водит носом у земли, принюхивается рывками
            headPitch += 50 * ease;
            headYaw = 34 * (float) Math.sin(actAge * 0.13);
            neck = -0.35F * ease + 0.08F * (float) Math.sin(actAge * 1.3);
        } else if (act == DIG) {
            headPitch += 34 * ease;
            headYaw = -14;
        } else if (act == SNORT) {
            headPitch += actAge < 7 ? -18 : 12;
            neck = actAge < 7 ? 0.5F : -0.3F;
            open = actAge < 7 ? 0 : 0.35F;
        }
        if (act == PREEN) { // голова назад к крылу, частые мелкие укусы
            headYaw = 78 * Math.min(1, ease * 1.6F);
            headPitch += 26 * ease;
            open = 0.30F * ease * (0.5F + 0.5F * (float) Math.sin(actAge * 1.7));
        } else if (act == TAIL) {
            headYaw += 14 * (float) Math.sin(actAge * 0.2);
            headPitch += 10 * ease;
        } else if (act == TALK) { // шевелит челюстью по слогам, наклоняет голову, будто сам удивлён
            open = Math.max(open, 0.12F + 0.42F * Math.max(0, (float) Math.sin(actAge * 0.95)) * (0.6F + 0.4F * (float) Math.sin(actAge * 0.37 + 1)));
            headPitch -= 9 * ease;
            headYaw += 13 * (float) Math.sin(actAge * 0.24);
        }
        // Мелочи без команды: повёл головой, щёлкнул челюстью, дёрнул лапами или крыльями.
        snapped = false;
        if (--quirkWait <= 0 && rest < 2 && !breath && !slam) {
            quirk = 1 + whim.nextInt(5);
            quirkLeft = quirk == 2 ? 5 : 16 + whim.nextInt(14);
            quirkWait = quirkLeft + 24 + whim.nextInt(80);
            snapped = quirk == 2;
        }
        quirkLeft = Math.max(0, quirkLeft - 1);
        boolean odd = quirkLeft > 0;
        if (odd && quirk == 1) {
            headYaw += 24 * (float) Math.sin(quirkLeft * 0.35);
            headPitch += 8;
        } else if (odd && quirk == 2) {
            open = Math.max(open, quirkLeft > 2 ? 0.55F : 0);
        }
        if (air) { // шея ведёт в такт взмахам и вглубь поворота
            headPitch += 5 * power.now * (float) Math.sin(flap * Math.PI * 2 + 0.8);
            headYaw -= clamp(turn * 3, -18, 18);
        }
        kick.pull(air && odd && quirk == 3 ? 24 * (float) Math.sin(quirkLeft * 0.8) : air ? clamp(-rise * 14 + speed * 5, -14, 16) : 0, 0.16F, 0.72F);
        twitch.pull(odd && quirk == 4 ? 1.1F * (float) Math.sin(quirkLeft * 1.1) : 0, 0.24F, 0.62F);
        double beat = act == TAIL ? Math.sin(actAge * 0.4) : 0;
        slapped = act == TAIL && beat < 0 && Math.sin((actAge - 1) * 0.4) >= 0 && actAge > 3;
        lash.pull(act == TAIL ? 26 * Math.max(-0.1F, (float) beat) : odd && quirk == 5 ? 12 * (float) Math.sin(quirkLeft * 0.5) : 0, 0.3F, 0.6F);
        if (shock > 0) {
            float k = clamp(shock / 18.0, 0, 1);
            headPitch -= shock < 18 ? -14 * k : 20;
            neck = shock < 18 ? 0.8F * k : -0.2F + 0.07F * (float) Math.sin(age * 2.3);
            open = shock < 18 ? 0.2F : 0.85F;
            if (shock == 19) {
                coil.velocity -= 0.8F;
                squash.velocity += 0.5F;
            }
        }
        if (fold) {
            neck = 0.9F;
            open = 0.7F;
        }
        if (pain) {
            headYaw += 16;
            neck = 0.4F;
            open = Math.max(open, 0.5F);
        }
        if (charge) {
            float k = beamAge / (float) Melt.CHARGE;
            neck = 0.35F + 0.95F * k; // отводит голову, как пружину
            open = 0.25F + 0.6F * k * k;
        } else if (fire) {
            neck = -0.45F + 0.12F * (float) Math.sin(age * 0.9) * might;
            if (beamAge == Melt.CHARGE) { // удар всем телом
                coil.velocity -= 1.0F;
                squash.velocity += 0.5F;
                beam.velocity += 0.5F;
            }
        } else if (tired > 0) {
            neck = 0.2F;
            headPitch += 24 * tired / 30F;
            open = 0.35F + 0.15F * (float) Math.sin(age * 0.8);
        }
        yaw.pull(clamp(headYaw, -80, 80), fire ? 0.30F : 0.14F, fire ? 0.52F : 0.68F);
        pitch.pull(clamp(headPitch, -50, 62), fire ? 0.30F : 0.14F, fire ? 0.52F : 0.68F);
        jaw.pull(open, 0.30F, 0.62F);
        jaw.now = clamp(jaw.now, 0, 1.12);
        coil.pull(neck, 0.15F, 0.72F);
        brace.pull(charge || fire || shock > 0 || settle > 14 ? 1 : 0, breath ? 0.13F : 0.06F, 0.72F);
        beam.pull(fire ? 0.3F + 0.7F * might : 0, fire ? 0.3F : 0.10F, 0.6F);
        squash.pull(0, 0.20F, 0.74F);
        lie.pull(rest > 0 && !air ? 1 : 0, 0.05F, 0.70F);
        lie.now = clamp(lie.now, 0, 1.03);
        doze.pull(rest == 2 && lie.now > 0.55F ? 1 : 0, rest == 2 ? 0.022F : 0.06F, 0.74F);
        float wings = act == STRETCH ? clamp(ease * 1.5, 0, 1) : act == SHAKE ? 0.30F * ease : act == FLAPS ? clamp(ease * 1.7, 0, 1) : shock > 0 ? 1 : 0;
        spread.pull(wings, 0.09F, 0.74F);
        boolean digs = act == DIG && actAge < ACT_TICKS[DIG] - 8;
        float scoop = digs ? (float) Math.sin(actAge * 0.52) : 0;
        paw.pull(digs ? Math.max(-0.35F, scoop) : 0, 0.42F, 0.55F);
        if (digs && scoop <= 0 && Math.sin((actAge - 1) * 0.52) > 0) {
            landed |= 1;
        }
        wiggleWas = wiggle;
        wiggle = act == SHAKE ? 15 * ease * (float) Math.sin(actAge * 1.15) : wiggle * 0.5F;
        // Моргает раз в несколько секунд, иногда дважды.
        int eye = (age + age / 97 * 31) % 97;
        blink.pull(rest == 2 && doze.now > 0.3F || eye < 3 || eye > 7 && eye < 10 || act == YAWN && ease > 0.5F ? 1 : rest == 1 ? 0.35F : 0, 0.45F, 0.5F);
    }

    /** Сдвиг фазы шага лапы: s = 1 правая, -1 левая. Лапы встают по очереди, как у настоящего зверя. */
    static float phase(int s, boolean front) {
        return (s > 0 ? 0 : (float) Math.PI) + (front ? 0 : (float) Math.PI / 2);
    }

    /** Пар из сопел после выстрела 0..1. */
    public float venting() {
        return tired / 30F;
    }

    public DragonPose pose(float time, float t) {
        return new DragonPose(time, clamp(flight.at(t), 0, 1.04), flapWas + (flap - flapWas) * t, clamp(power.at(t), 0, 1.1), yaw.at(t), pitch.at(t),
                clamp(jaw.at(t), 0, 1.12), bank.at(t) + wiggleWas + (wiggle - wiggleWas) * t, clamp(dive.at(t), 0, 1.1), climb.at(t), stepWas + (step - stepWas) * t, clamp(stride.at(t), 0, 1.1),
                clamp(brace.at(t), 0, 1.25), clamp(beam.at(t), 0, 1.3), coil.at(t), squash.at(t),
                clamp(lie.at(t), 0, 1.03), clamp(doze.at(t), 0, 1.03), clamp(spread.at(t), 0, 1.05), paw.at(t), clamp(blink.at(t), 0, 1),
                hatchWas + (hatch - hatchWas) * t, dropWas + (drop - dropWas) * t,
                kick.at(t), twitch.at(t), lash.at(t));
    }
}
