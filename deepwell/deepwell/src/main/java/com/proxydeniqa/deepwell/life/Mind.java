package com.proxydeniqa.deepwell.life;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Ум зверя. Чувства дают не цель, а подозрение 0..1: насторожился, проверяет, уверен.
 * Потребности спорят между собой, побеждает самая сильная. Не зависит от Minecraft: его гоняет MindTest.
 */
public final class Mind {
    public enum Act { REST, SLEEP, WANDER, EAT, HOME, WATCH, CHECK, WARN, HUNT, FLEE }

    /** С такого подозрения зверь поднимает голову, идёт проверять, уверен. */
    public static final float ALERT = 0.25F;
    public static final float CURIOUS = 0.5F;
    public static final float SURE = 0.9F;
    /** Номер для звука, у которого не видно хозяина. */
    public static final int GHOST = -1;

    /** Кого зверь мог бы заметить. weight - размер относительно себя не нужен: сравнивается с Nature.weight. */
    public record Seen(int id, double x, double y, double z, float weight, float speed, boolean sneaks, boolean clear,
            /** Свет на нём 0..1 и свет, который он несёт сам. */
            float lit, float glow, float blood, boolean kin, boolean prey) {}

    /** loud - на сколько блоков звук слышно обычному уху. */
    public record Noise(double x, double y, double z, float loud) {}

    public static final class Trace {
        public final int id;
        public float level;
        public double x, y, z;
        /** Сколько тиков о нём ничего нового. */
        public int stale;
        public float weight = 1;
        public float glow;
        public boolean prey;
        public double far;
        Trace(int id) { this.id = id; }
    }

    public final Nature nature;
    /** Память переживает сон и перезаход: кто бил и кто кормил, -1..1. */
    public final Map<Integer, Float> trust = new HashMap<>();
    private final Map<Integer, Trace> traces = new HashMap<>();
    public float hunger = 0.3F;
    public float fatigue;
    public float fear;
    public float anger;
    /** Доля здоровья. */
    public float health = 1;
    public Act act = Act.REST;
    public int held;
    /** О ком сейчас думает: null = ни о ком. */
    public Trace focus;
    /** Только что понял, что рядом опасность: пора кричать своим. */
    public boolean cries;
    private boolean cried;

    public Mind(Nature nature) {
        this.nature = nature;
    }

    /** Подозрение сильнейшего следа: его видно по позе. */
    public float alarm() {
        return focus == null ? 0 : focus.level;
    }

    /** ticks - сколько прошло с прошлой мысли. Голова смотрит вдоль hx, hz. food - рядом есть еда, dark - пора спать. */
    public Act think(int ticks, double x, double y, double z, double hx, double hz, List<Seen> seen, List<Noise> noises, boolean food, double homeFar, boolean dark) {
        float dt = ticks / 20F;
        for (Trace trace : traces.values()) {
            trace.stale += ticks;
            trace.level -= dt * (trace.stale < 40 ? 0.03F : 0.09F);
        }
        for (Seen one : seen) {
            look(one, dt, x, y, z, hx, hz);
        }
        for (Noise noise : noises) {
            hear(noise, x, y, z, seen);
        }
        for (Iterator<Trace> i = traces.values().iterator(); i.hasNext();) {
            Trace trace = i.next();
            trace.far = Math.sqrt(sq(trace.x - x) + sq(trace.y - y) + sq(trace.z - z));
            if (trace.level <= 0) {
                i.remove();
            }
        }
        hunger = clamp(hunger + dt * nature.appetite() / 180);
        boolean effort = act == Act.HUNT || act == Act.FLEE;
        fatigue = clamp(fatigue + dt * (act == Act.SLEEP ? -1 / 40F : act == Act.REST ? -1 / 160F : effort ? 1 / 50F : 1 / 400F));
        anger = Math.max(0, anger - dt / 25);
        feel();
        choose(ticks, food, homeFar, dark);
        return act;
    }

    private void look(Seen one, float dt, double x, double y, double z, double hx, double hz) {
        double dx = one.x - x, dy = one.y - y, dz = one.z - z;
        double far = Math.sqrt(dx * dx + dy * dy + dz * dz);
        float sees = 0;
        if (!one.kin && nature.sight() > 0 && one.clear && far < nature.sight() && act != Act.SLEEP) {
            double flat = Math.max(1.0E-3, Math.hypot(dx, dz) * Math.hypot(hx, hz));
            double angle = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, (dx * hx + dz * hz) / flat))));
            // На краю обзора видно хуже, со спины не видно совсем.
            double side = far < 1.5 ? 1 : Math.max(0, Math.min(1, (nature.angle() - angle) / 25));
            float light = Math.max(0.12F, Math.max(one.lit, one.glow));
            sees = (float) ((1 - far / nature.sight()) * side) * light * (one.sneaks ? 0.4F : 1) * (0.55F + Math.min(0.9F, one.speed * 4));
        }
        float smells = one.kin || far > nature.nose() * (1 + one.blood) ? 0 : (float) (1 - far / (nature.nose() * (1 + one.blood))) * (0.22F + 0.5F * one.blood);
        // Дотронулся - заметил, даже если слеп и глух.
        float touch = !one.kin && far < 1.6 + one.weight * 0.3 ? 0.8F : 0;
        float gain = (sees * 1.9F + smells + touch) * dt;
        Trace trace = traces.get(one.id);
        if (gain <= 0 && trace == null) {
            return;
        }
        if (trace == null) {
            traces.put(one.id, trace = new Trace(one.id));
        }
        trace.weight = one.weight;
        trace.prey = one.prey;
        trace.glow = one.glow;
        if (gain > 0) {
            trace.level = Math.min(1, trace.level + gain);
            trace.stale = 0;
            place(trace, one.x, one.y, one.z);
        }
    }

    private void hear(Noise noise, double x, double y, double z, List<Seen> seen) {
        double far = Math.sqrt(sq(noise.x - x) + sq(noise.y - y) + sq(noise.z - z));
        double reach = noise.loud * nature.ears() * (act == Act.SLEEP ? 0.5 : 1);
        if (far >= reach) {
            return;
        }
        float strong = (float) (1 - far / reach);
        // Звук рядом с тем, о ком уже знаем или кого можем узнать, приписываем ему.
        int id = GHOST;
        double best = 3.5;
        Seen owner = null;
        for (Seen one : seen) {
            double d = Math.sqrt(sq(one.x - noise.x) + sq(one.y - noise.y) + sq(one.z - noise.z));
            if (d < best + one.weight) {
                best = d;
                owner = one;
            }
        }
        if (owner != null) {
            if (owner.kin) {
                return; // свои шумят - не страшно
            }
            id = owner.id;
        }
        Trace trace = traces.computeIfAbsent(id, Trace::new);
        // Незнакомый звук один раз только настораживает. Слепой доверяет ушам полностью.
        float most = nature.sight() <= 0 ? 1 : id == GHOST ? 0.7F : 0.85F;
        float push = (0.12F + 0.5F * strong) * (nature.sight() <= 0 ? 1.15F : 0.8F);
        trace.level = Math.max(trace.level, Math.min(most, trace.level + push));
        trace.stale = 0;
        if (owner != null) {
            trace.weight = owner.weight;
            trace.prey = owner.prey;
        }
        place(trace, noise.x, noise.y, noise.z);
    }

    private static void place(Trace trace, double x, double y, double z) {
        trace.x = x;
        trace.y = y;
        trace.z = z;
    }

    /** Страх и о ком думать. */
    private void feel() {
        focus = null;
        float most = 0;
        float worst = 0;
        for (Trace trace : traces.values()) {
            float known = trust.getOrDefault(trace.id, 0F);
            float weigh = trace.level * (known > 0.3F ? 0.3F : 1) * (trace.id == GHOST ? 0.9F : 1);
            if (weigh > most) {
                most = weigh;
                focus = trace;
            }
            if (known > 0.3F) {
                continue;
            }
            float big = clamp((trace.weight / nature.weight() - 0.3F) * 0.75F);
            float near = clamp((float) (1.25 - trace.far / 14));
            float scare = trace.level * near * (nature.hunter() ? Math.max(0, big - 0.55F) * 1.8F : 0.35F + 0.65F * big);
            scare += trace.level * nature.shy() * trace.glow * near;
            scare += -Math.min(0, known) * trace.level * 0.5F;
            worst = Math.max(worst, scare);
        }
        worst += (1 - health) * 0.45F * most;
        fear = clamp(Math.max(worst, fear - 0.04F));
    }

    private void choose(int ticks, boolean food, double homeFar, boolean dark) {
        float level = focus == null ? 0 : focus.level;
        boolean friend = focus != null && trust.getOrDefault(focus.id, 0F) > 0.3F;
        float[] want = new float[Act.values().length];
        want[Act.REST.ordinal()] = 0.12F + 0.2F * fatigue;
        want[Act.WANDER.ordinal()] = 0.24F - 0.2F * fatigue;
        want[Act.SLEEP.ordinal()] = level > ALERT ? 0 : fatigue * (dark ? 0.9F : 0.62F);
        want[Act.EAT.ordinal()] = food ? 0.15F + 0.65F * hunger : 0;
        want[Act.HOME.ordinal()] = homeFar > nature.range() ? 0.45F : 0;
        if (focus != null && !friend) {
            want[Act.WATCH.ordinal()] = level > ALERT ? 0.3F + 0.28F * level : 0;
            want[Act.CHECK.ordinal()] = level > CURIOUS && fear < 0.5F ? 0.3F + 0.42F * nature.curiosity() * level + (nature.hunter() ? 0.04F : 0) : 0;
            float hate = Math.max(anger, -trust.getOrDefault(focus.id, 0F) * level);
            // Крупного зверь сперва отпугивает, чтобы не драться.
            want[Act.WARN.ordinal()] = level > SURE && focus.far < 7 && nature.courage() > 0.4F && fear < 0.75F ? (nature.hunter() ? 0.3F : 0.72F) : 0;
            want[Act.HUNT.ordinal()] = focus.id != GHOST && level > SURE - (act == Act.HUNT ? 0.45F : 0)
                    ? nature.hunter() ? (focus.prey ? 0.68F + 0.4F * hunger : 0) + 0.7F * hate : 0.95F * hate * nature.courage() : 0;
            want[Act.FLEE.ordinal()] = fear * (1.45F - nature.courage()) + (act == Act.FLEE ? 0.15F : 0);
        }
        Act best = act;
        float top = want[act.ordinal()] + 0.08F; // не дёргается между равными желаниями
        for (Act one : Act.values()) {
            if (want[one.ordinal()] > top) {
                top = want[one.ordinal()];
                best = one;
            }
        }
        held += ticks;
        boolean urgent = best == Act.FLEE || best == Act.HUNT || best == Act.WATCH && level > ALERT;
        if (best != act && (held >= 30 || urgent)) {
            act = best;
            held = 0;
        }
        boolean danger = act == Act.FLEE || act == Act.WARN;
        cries = nature.pack() && danger && !cried;
        cried = danger;
    }

    /** Ударили: id - кто, power - доля здоровья. Помнит долго. */
    public void hit(int id, double x, double y, double z, float power) {
        anger = Math.min(1, anger + 0.35F + power * 2);
        fear = Math.min(1, fear + power * 1.6F);
        Trace trace = traces.computeIfAbsent(id, Trace::new);
        trace.level = 1;
        trace.stale = 0;
        place(trace, x, y, z);
        trust.merge(id, -0.45F, (a, b) -> Math.max(-1, a + b));
        focus = trace;
    }

    public void fed(int id) {
        hunger = Math.max(0, hunger - 0.5F);
        trust.merge(id, 0.4F, (a, b) -> Math.min(1, a + b));
        anger = 0;
    }

    /** Свой крикнул: подозрение передаётся, но слабее, чем увидеть самому. */
    public void warned(Trace from) {
        Trace trace = traces.computeIfAbsent(from.id, Trace::new);
        trace.level = Math.max(trace.level, 0.75F);
        trace.weight = from.weight;
        trace.stale = 0;
        place(trace, from.x, from.y, from.z);
        fear = Math.max(fear, 0.45F);
    }

    public void ate(float much) {
        hunger = Math.max(0, hunger - much);
    }

    public void forget(int id) {
        traces.remove(id);
    }

    public List<Trace> traces() {
        return new ArrayList<>(traces.values());
    }

    private static double sq(double v) {
        return v * v;
    }

    private static float clamp(float v) {
        return Math.max(0, Math.min(1, v));
    }
}
