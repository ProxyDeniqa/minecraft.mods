package com.proxydeniqa.heaventails.race;

import net.minecraft.network.chat.Component;

/** Ступень развития, 1..4. С рангом растут крылья и облик, открываются способности. */
public final class Rank {
    public static final int MAX = 4;
    /** Сколько силы нужно для рангов 1-4. */
    static final int[] NEEDED = {0, 60, 200, 500};

    /** С какого ранга доступны: щит, вторая способность, волна, ультимейт. */
    public static final int SHIELD = 2;
    public static final int SECOND = 2;
    public static final int WAVE = 3;
    public static final int ULTIMATE = 4;

    private static final double[] HEALTH_ANGEL = {4, 6, 8, 12};
    private static final double[] HEALTH_DEVIL = {0, 2, 4, 8};
    private static final double[] DAMAGE_ANGEL = {0, 1, 2, 4};
    private static final double[] DAMAGE_DEVIL = {2, 3, 5, 7};
    private static final float[] WING_SIZE = {0.72F, 0.86F, 1.0F, 1.16F};

    public static int of(int power) {
        int rank = 1;
        while (rank < MAX && power >= NEEDED[rank]) {
            rank++;
        }
        return rank;
    }

    /** Доля пути до следующего ранга, 0..1. */
    public static float progress(int power) {
        int rank = of(power);
        if (rank == MAX) {
            return 1;
        }
        return (float) (power - NEEDED[rank - 1]) / (NEEDED[rank] - NEEDED[rank - 1]);
    }

    static double health(Race race, int rank) {
        return race == Race.ANGEL ? HEALTH_ANGEL[rank - 1] : race == Race.DEVIL ? HEALTH_DEVIL[rank - 1] : 0;
    }

    static double damage(Race race, int rank) {
        return race == Race.ANGEL ? DAMAGE_ANGEL[rank - 1] : race == Race.DEVIL ? DAMAGE_DEVIL[rank - 1] : 0;
    }

    public static float wingSize(int rank) {
        return WING_SIZE[Math.max(1, Math.min(MAX, rank)) - 1];
    }

    public static Component name(Race race, int rank) {
        return Component.translatable("rank.heaventails." + (race == Race.DEVIL ? "devil" : "angel") + "." + rank);
    }

    private Rank() {}
}
