package com.proxydeniqa.mechforge;

import java.util.List;
import java.util.Random;

/**
 * Дикие титаны: из чего собраны, насколько сильны и что делают в бою. Не зависит от Minecraft.
 * Хозяин логова крупнее числами и несёт три трофея и сердце, бродячий слабее и с трофеем приходит редко.
 */
public final class Titans {
    // Что титан решил делать
    public static final int REST = 0;
    /** Бьёт или стреляет руками. */
    public static final int ARMS = 1;
    /** Оружие головы. */
    public static final int GUN = 2;
    public static final int TAIL = 3;
    /** Дальше приёмы: SKILL + клавиша. */
    public static final int SKILL = 4;

    private static final int[] TRIMS = {0x5E3C28, 0x3E4A3A, 0x2B2E38, 0x6B4A2A};
    private static final int[] EYES = {0xFF4646, 0xFF7A30, 0xFFB52E, 0xB8FF4A, 0xFF4F8B};
    /** Слоты, которые отрываются: только они бывают трофеями в бою. */
    private static final int[] LOOT = {0, 2, 3, 4};
    /** Сколько имён в lang: titan.mechforge.0 и дальше. */
    public static final int NAMES = 12;

    /**
     * Клан титанов: где живёт и из чего собран. Приходит из data/mechforge/robots/titans.
     * biomes - имена биомов или теги с #, parts - для каждого слота веса вариантов по порядку, null = как у всех.
     */
    public record Clan(String name, Build.Look look, List<String> biomes, int[][] parts) {}

    public static final Clan PLAIN = new Clan("rust", Build.Look.RUST, List.of(), new int[Build.SLOTS][]);

    private static int[] eyes(Build.Look look) {
        return switch (look) {
            case RUST -> EYES;
            case SAND -> new int[] {0xFFB52E, 0xFFE94A};
            case MOSS -> new int[] {0xB8FF4A, 0x4CFF7A};
            case ICE -> new int[] {0x5CF2FF, 0xFFFFFF};
            case SEA -> new int[] {0x3DFFC0, 0x3FB4FF};
            case ABYSS -> new int[] {0xD05CFF, 0x9A6BFF};
        };
    }

    /** Титан этого клана: вид и любимые детали его, всё остальное случайно. */
    public static Build roll(Random random, boolean lord, Clan clan) {
        Build build = roll(random, lord);
        int parts = build.parts();
        for (int slot = 0; slot < Build.SLOTS; slot++) {
            int[] weights = clan.parts()[slot];
            int all = 0;
            for (int option = 0; weights != null && option < weights.length && option < Build.options(slot); option++) {
                all += Math.max(0, weights[option]);
            }
            if (all == 0) {
                continue;
            }
            int at = random.nextInt(all);
            int pick = 0;
            while (at >= Math.max(0, weights[pick])) {
                at -= Math.max(0, weights[pick++]);
            }
            boolean empty = build.trophy(slot) && slot == 4 && pick == 0; // трофею нужна сама деталь
            if (!empty && !(lord && slot == 7 && pick == 0)) { // у хозяина всегда есть сердце
                parts = parts & ~(15 << slot * 4) | pick << slot * 4;
            }
        }
        int[] eyes = eyes(clan.look());
        return Build.of(parts, build.levels(), clan.look().armor[random.nextInt(clan.look().armor.length)], build.trim(), eyes[random.nextInt(eyes.length)]);
    }

    /** Новый титан из случайных деталей. */
    public static Build roll(Random random, boolean lord) {
        int parts = random.nextInt(4) | (lord ? 1 + random.nextInt(2) : random.nextInt(2)) << 4 | random.nextInt(6) << 8 | random.nextInt(3) << 12
                | (random.nextInt(lord ? 6 : 4) == 0 ? 0 : 1 + random.nextInt(4)) << 16
                | random.nextInt(3) << 24 | (lord ? 1 + random.nextInt(4) : random.nextInt(5)) << 28;
        int levels = 0;
        for (int slot = 0; slot < Build.SLOTS; slot++) {
            levels |= (lord ? 2 + random.nextInt(2) : random.nextInt(2)) << slot * 3;
        }
        Build build = Build.of(parts, levels, Build.Look.RUST.armor[random.nextInt(Build.Look.RUST.armor.length)], TRIMS[random.nextInt(TRIMS.length)], EYES[random.nextInt(EYES.length)]);
        int count = lord ? MechTuning.TROPHIES : random.nextFloat() < MechTuning.TROPHY_CHANCE ? 1 : 0;
        for (int tries = 0; count > 0 && tries < 100; tries++) {
            int slot = LOOT[random.nextInt(LOOT.length)];
            if (!build.trophy(slot) && !(slot == 4 && build.slot(slot) == 0)) {
                build = build.leveled(build.levels() | 1 << 24 + slot);
                count--;
            }
        }
        return build;
    }

    /** На каком расстоянии от цели титан хочет стоять: с пушками дальше, с кулаками вплотную. gap - половины ширины обоих. */
    public static double distance(Build build, Build.Arms arms, double gap) {
        if (arms == Build.Arms.CANNONS) {
            return 15;
        }
        if (arms != null) {
            return gap + arms.reach * 0.55;
        }
        // Без рук бьёт хвостом, а если и его нет, держится там, откуда достаёт голова.
        return build.tailed() ? gap + build.tailReach() * 0.6 : 11;
    }

    /**
     * Что делать дальше. far - расстояние до цели, reach - достают ли руки, ready - какие приёмы готовы (бит на клавишу),
     * head, tail - целы и готовы ли голова и хвост. Чем дальше цель, тем охотнее стреляет и прыгает.
     */
    public static int choose(Build build, double far, double gap, boolean arms, boolean shoots, boolean head, boolean tail, int ready, boolean stands, Random random) {
        return choose(build, far, gap, arms, shoots, head, tail, ready, stands, 1, random);
    }

    /** То же с учётом фазы хозяина логова: во второй лезет в ближний бой, в третьей бережётся, стреляет и жжёт ядро. */
    public static int choose(Build build, double far, double gap, boolean arms, boolean shoots, boolean head, boolean tail, int ready, boolean stands, int phase, Random random) {
        double[] weight = new double[SKILL + Skill.KEYS];
        double near = far - gap;
        if (arms && (shoots ? near < 34 : near < build.armsPart().reach)) {
            weight[ARMS] = 6;
        }
        if (head) {
            weight[GUN] = switch (build.headPart()) {
                case KNIGHT -> near < 7 ? 3 : 0;
                case RAVEN -> near < 13 ? 2.4 : 0;
                default -> near > 6 && near < 40 ? 3 : 0.4;
            };
        }
        if (tail && near < build.tailReach() * 0.9) {
            weight[TAIL] = 2;
        }
        for (int key = 0; key < Skill.KEYS; key++) {
            if ((ready >> key & 1) != 0) {
                weight[SKILL + key] = switch (Skill.of(build, key)) {
                    case HARPOON -> near > 5 && near < 20 ? 3 : 0;
                    case DASH -> near > 4 && near < 14 ? 3 : 0;
                    case QUAKE -> stands && near < 15 ? 2 : 0;
                    case VOLLEY -> near < 26 ? 2 : 0;
                    case GRAB -> near < 5 ? 2.5 : 0;
                    case GRAPPLE -> 0; // крюка у титанов нет
                    case HURL -> near > 3 && near < 30 ? 2.6 : 0;
                    case LEAP -> stands && near > 5 && near < 17 ? 2.5 : 0;
                    case POUNCE -> stands && near > 5 && near < 15 ? 3 : 0;
                    case SIEGE -> stands && near < build.armsPart().reach ? 1.2 : 0;
                    case PHANTOM -> near > 6 ? 0.8 : 0;
                    case SHIELD -> near < 18 ? 0.9 : 0;
                    case ROCKETS -> near < 38 ? 1.8 : 0;
                    default -> near < 22 ? 8 : 0; // ультимейт не бережёт
                };
            }
        }
        if (phase == 2) { // рывки и удары вблизи, головой почти не пользуется
            weight[ARMS] *= 1.4;
            weight[GUN] *= 0.4;
            weight[SKILL] *= near > 4 ? 1.8 : 1;
            weight[SKILL + 1] *= 2.2;
        } else if (phase == 3) { // раскрытое ядро: голова и торс вместо кулаков
            weight[ARMS] *= 0.6;
            weight[GUN] *= 2;
            weight[SKILL + 2] *= 2.5;
        }
        double all = 0;
        for (double one : weight) {
            all += one;
        }
        double at = random.nextDouble() * all;
        for (int act = 0; act < weight.length; act++) {
            at -= weight[act];
            if (weight[act] > 0 && at < 0) {
                return act;
            }
        }
        return REST;
    }

    /** Сколько тиков держать кнопку. Приёмы и хвост нажимаются один раз, это время до следующего решения. */
    public static int hold(Build build, int act, Random random) {
        return switch (act) {
            case ARMS -> 26 + random.nextInt(26);
            case GUN -> switch (build.headPart()) {
                case DRAGON -> MechTuning.BEAM_CHARGE + 50 + random.nextInt(30);
                case CYCLOPS -> MechTuning.LASER_CHARGE + 30 + random.nextInt(20);
                default -> 26;
            };
            case TAIL -> MechTuning.TAIL_PERIOD;
            case REST -> 10;
            default -> Skill.of(build, act - SKILL).busy + 4;
        };
    }

    /** Передышка после атаки: в неё титана и бьют. */
    public static int pause(boolean lord, Random random) {
        return (lord ? 12 : 22) + random.nextInt(lord ? 16 : 24);
    }

    // ---------- Три фазы хозяина логова ----------

    /** С какой доли прочности начинается следующая фаза. После третьей следующей нет. */
    public static float gate(int phase) {
        return phase == 1 ? MechTuning.PHASE_TWO : phase == 2 ? MechTuning.PHASE_THREE : 0;
    }

    /** Выше этой доли в своей фазе уже не починится. */
    public static float top(int phase) {
        return phase <= 1 ? 1 : gate(phase - 1);
    }

    /** Передышка: вторая фаза почти без неё. */
    public static int pause(boolean lord, int phase, Random random) {
        int ticks = pause(lord, random);
        return phase == 2 ? ticks / 2 + 2 : ticks;
    }

    /**
     * Что титан сбрасывает, входя в фазу: номера Limbs по порядку. whole - что на нём ещё держится, бит на номер.
     * Вторая фаза - крылья и хвост, а если их нет, рука. Третья - рука. Последнюю руку не трогает, тогда отлетают ноги. Голова всегда остаётся.
     */
    public static int[] sheds(int phase, int whole) {
        boolean both = (whole >> Limbs.ARM_RIGHT & 1) != 0 && (whole >> Limbs.ARM_LEFT & 1) != 0;
        if (phase == 2) {
            int[] light = java.util.Arrays.stream(new int[] {Limbs.WING_RIGHT, Limbs.TAIL, Limbs.WING_LEFT}).filter(limb -> (whole >> limb & 1) != 0).toArray();
            return light.length > 0 ? light : both ? new int[] {Limbs.ARM_LEFT} : new int[0];
        }
        return both ? new int[] {Limbs.ARM_LEFT} : (whole >> Limbs.LEGS & 1) != 0 ? new int[] {Limbs.LEGS} : new int[0];
    }

    /** Цвет глаз и вставок: с каждой фазой титан раскаляется. */
    public static int glow(int phase, int now) {
        return phase == 2 ? 0xFF7A30 : phase == 3 ? 0xFFE3B0 : now;
    }

    private Titans() {}
}
