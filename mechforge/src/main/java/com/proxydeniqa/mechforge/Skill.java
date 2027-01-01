package com.proxydeniqa.mechforge;

import java.util.Locale;

/**
 * Приёмы робота: клавиша 1 - руки, 2 - ноги, 3 - торс, 4 - ультимейт ядра. Не зависит от Minecraft.
 * Что приём делает, решает Skills на сервере, движение пилота - Mech.steer, позу - MechMotion, картинку - SkillFx.
 */
public enum Skill {
    // Руки
    HARPOON(0, 72, 140, 30), DASH(0, 80, 120, 16), QUAKE(0, 96, 160, 22), VOLLEY(0, 88, 150, 20), GRAB(0, 80, 160, 30), HURL(0, 88, 160, 34),
    /** Крюк живёт сам по себе: см. Hook. Клавиша 1 делает то же, что V. */
    GRAPPLE(0, 24, 8, 0),
    // Ноги
    LEAP(1, 104, 180, 70), POUNCE(1, 80, 140, 24), SIEGE(1, 72, 400, 12),
    // Торс
    PHANTOM(2, 88, 300, 10), SHIELD(2, 112, 400, 14), ROCKETS(2, 112, 300, 26),
    // Ультимейты
    ORBIT(3, 0, 40, 40), METEORS(3, 0, 40, 30), ICE_AGE(3, 0, 40, 26), TEMPEST(3, 0, 40, 34), BLACK_HOLE(3, 0, 40, 34);

    public static final int KEYS = 4;
    public static final int ULTIMATE = 3;

    /** Номер клавиши, с нуля. */
    public final int key;
    public float cost;
    /** Перезарядка в тиках. Ультимейт вместо неё копит заряд уроном. */
    public int cooldown;
    /** Во сколько раз сильнее обычного: 1, пока в файле приёма не сказано другое. */
    public float power = 1;
    /** Сколько тиков робот занят движением: другой приём в это время не начать. */
    public final int busy;

    Skill(int key, float cost, int cooldown, int busy) {
        this.key = key;
        this.cost = cost;
        this.cooldown = cooldown;
        this.busy = busy;
    }

    /** Слот детали, которая даёт приём на этой клавише. */
    public static int slot(int key) {
        return switch (key) {
            case 0 -> 2;
            case 1 -> 3;
            case 2 -> 1;
            default -> 7;
        };
    }

    /** Клавиша приёма этого слота или -1: голова, спина и мотор приёмов не дают. */
    public static int key(int slot) {
        for (int key = 0; key < KEYS; key++) {
            if (slot(key) == slot) {
                return key;
            }
        }
        return -1;
    }

    public static Skill of(Build build, int key) {
        return switch (key) {
            case 0 -> switch (build.armsPart()) {
                case FISTS -> HARPOON;
                case BLADES -> DASH;
                case DRILL -> QUAKE;
                case CANNONS -> VOLLEY;
                case CLAWS -> GRAB;
                case MAGNETS -> HURL;
                case HOOK -> GRAPPLE;
            };
            case 1 -> switch (build.legsPart()) {
                case COMMON -> LEAP;
                case SPRING -> POUNCE;
                case HEAVY -> SIEGE;
            };
            case 2 -> switch (build.torsoPart()) {
                case SCOUT -> PHANTOM;
                case WORKER -> SHIELD;
                case GIANT -> ROCKETS;
            };
            default -> switch (build.corePart()) {
                case PULSE -> ORBIT;
                case FLAME -> METEORS;
                case FROST -> ICE_AGE;
                case STORM -> TEMPEST;
                case VOID -> BLACK_HOLE;
            };
        };
    }

    /** Имя для lang: skill.mechforge.* */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
