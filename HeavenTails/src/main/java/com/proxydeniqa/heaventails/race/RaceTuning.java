package com.proxydeniqa.heaventails.race;

/** Настройки рас: меняй числа и пересобирай мод. Время в тиках, 20 тиков = 1 секунда. */
public final class RaceTuning {
    /** Сколько длится превращение после съеденного семени. */
    public static final int TRANSFORM_TICKS = 90;
    /** С этого тика превращения вокруг тела растёт кокон из крыльев. */
    public static final int COCOON_AT = 34;
    /** Сколько силы даёт второе семя своей расы. */
    public static final int SEED_POWER = 60;

    // Ангел
    public static final float ANGEL_VS_UNDEAD = 1.25F;
    public static final double PILLAR_RANGE = 28;
    public static final double PILLAR_RADIUS = 3;
    public static final int PILLAR_DELAY = 16;
    public static final float PILLAR_DAMAGE = 10;
    public static final float PILLAR_DAMAGE_UNDEAD = 18;
    public static final int PILLAR_COOLDOWN = 160;
    public static final double GRACE_RADIUS = 6;
    public static final int GRACE_TICKS = 120;
    public static final int GRACE_COOLDOWN = 500;

    // Дьявол
    public static final float DEVIL_KILL_HEAL = 3;
    public static final double RIFT_RANGE = 14;
    public static final double RIFT_BURST = 3;
    public static final float RIFT_DAMAGE = 5;
    public static final int RIFT_COOLDOWN = 100;
    public static final int RAGE_TICKS = 160;
    public static final float RAGE_COST = 4;
    public static final float RAGE_LIFESTEAL = 0.3F;
    public static final int RAGE_COOLDOWN = 500;

    // Ультимейты
    public static final int ULTIMATE_COOLDOWN = 1800;
    public static final int JUDGEMENT_PILLARS = 14;
    public static final int JUDGEMENT_INTERVAL = 7;
    public static final double JUDGEMENT_RANGE = 20;
    public static final int GATE_TICKS = 90;
    public static final double GATE_RADIUS = 9;
    public static final float GATE_DAMAGE = 3;
    public static final float GATE_BURST = 16;

    /** Перезарядка спасения от смерти у Серафима: 5 минут. */
    public static final int LAST_STAND_COOLDOWN = 6000;

    private RaceTuning() {}
}
