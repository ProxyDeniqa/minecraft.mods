package com.proxydeniqa.kairos;

/** Настройки костюма: меняй числа и пересобирай мод. Энергия измеряется от 0 до 100, 20 тиков = 1 секунда. */
public final class SuitTuning {
    /** За сколько тиков костюм собирается и рассыпается. */
    public static final int ASSEMBLE_TICKS = 42;
    public static final int DISSOLVE_TICKS = 30;

    public static final float ENERGY = 100;
    public static final float ENERGY_REGEN = 0.25F;
    /** После полного разряда способности ждут, пока накопится столько. */
    public static final float RESTART_AT = 20;

    public static final double ARMOR = 20;
    public static final double TOUGHNESS = 12;
    public static final double KNOCKBACK_RESISTANCE = 0.6;
    public static final double PUNCH_DAMAGE = 6;
    public static final float FLY_SPEED = 0.07F;

    // Короткое нажатие C: импульс. Дольше стольких тиков: луч.
    public static final int TAP_TICKS = 6;
    public static final double PULSE_RANGE = 40;
    public static final float PULSE_DAMAGE = 9;
    /** Взрывная волна вокруг попадания. */
    public static final double PULSE_BLAST = 2.6;
    public static final double PULSE_PUSH = 1.3;
    public static final float PULSE_COST = 2.5F;
    public static final int PULSE_COOLDOWN = 9;

    public static final double BEAM_RANGE = 48;
    /** Зарядка перед лучом и за сколько тиков он разгорается до полной силы. */
    public static final int BEAM_CHARGE = 16;
    public static final int BEAM_GROW = 80;
    public static final float BEAM_DAMAGE = 2.5F;
    public static final float BEAM_DAMAGE_FULL = 7;
    public static final int BEAM_INTERVAL = 5;
    public static final float BEAM_COST = 0.2F;
    public static final float BEAM_COST_FULL = 0.37F;

    public static final float SHIELD_COST = 0.11F;
    /** За каждый отбитый удар плюс за каждую единицу урона. */
    public static final float SHIELD_COST_PER_HIT = 0.75F;
    public static final float SHIELD_COST_PER_DAMAGE = 0.55F;
    /** Щит копит поглощённый урон. Когда его отпускаешь, накопленное бьёт вперёд. */
    public static final float SHIELD_STORE = 40;
    public static final float SHIELD_RELEASE_FROM = 5;
    public static final double SHIELD_RELEASE_RANGE = 11;

    public static final double SWARM_RANGE = 22;
    /** Сколько живёт рой и сколько ждать следующего. */
    public static final int SWARM_TICKS = 260;
    public static final int SWARM_COOLDOWN = 160;
    /** На сколько стай делится рой и сколько стай могут грызть одного врага. */
    public static final int SWARM_SQUADS = 5;
    public static final int SWARM_SHARE = 2;
    /** Лут: радиус поиска, сколько вокруг находки захватывает стая и с какой скоростью несёт, блоков за тик. */
    public static final double LOOT_RANGE = 24;
    public static final double LOOT_GRAB = 2.5;
    public static final int LOOT_CARGO = 24;
    public static final double LOOT_SPEED = 0.85;
    /** Рой долетает до новой цели и потом грызёт её раз в столько тиков. */
    public static final int SWARM_TRAVEL = 9;
    public static final int SWARM_BITE = 7;
    public static final float SWARM_DAMAGE = 3;
    public static final float SWARM_COST = 15;

    /** Форсаж: скорость в блоках за тик. */
    public static final double BOOST_SPEED = 2.1;
    public static final float BOOST_COST = 0.175F;
    public static final float BOOST_RAM = 10;

    public static final double LAUNCH_SPEED = 1.7;
    public static final double SLAM_SPEED = 2.6;
    public static final int SLAM_WINDUP = 7;
    /** Удар о землю: радиус и урон растут с высотой. */
    public static final double SLAM_RADIUS = 4;
    public static final double SLAM_RADIUS_MAX = 11;
    public static final float SLAM_DAMAGE = 8;
    public static final float SLAM_DAMAGE_MAX = 34;
    public static final float SLAM_COST = 7;

    /** Рывок: сколько тиков летишь, скорость, неуязвимость и пауза. */
    public static final int DASH_TICKS = 5;
    public static final double DASH_SPEED = 1.55;
    public static final int DASH_SAFE = 8;
    public static final int DASH_COOLDOWN = 16;
    public static final float DASH_COST = 2.5F;

    /** Наноклинок. Каждый третий взмах шире и сильнее. Дуга летит BLADE_LIFE тиков по BLADE_SPEED блоков. */
    public static final float BLADE_DAMAGE = 11;
    public static final float BLADE_DAMAGE_THIRD = 18;
    public static final double BLADE_SPEED = 1.7;
    public static final int BLADE_LIFE = 15;
    public static final double BLADE_WIDE = 1.7;
    public static final double BLADE_WIDE_THIRD = 2.8;
    public static final int BLADE_COOLDOWN = 7;
    public static final float BLADE_COST = 1;

    /** Костюм-страж. Пока он снаружи, энергия тратится каждый тик, на нуле он возвращается. */
    public static final double GUARD_HEALTH = 80;
    public static final double GUARD_ARMOR = 14;
    public static final float GUARD_COST = 0.03F;
    public static final double GUARD_RANGE = 20;
    public static final float GUARD_PULSE = 6;
    /** Если стража сломали, костюм чинится столько тиков. */
    public static final int GUARD_REPAIR = 600;

    /** Сверхновая: взлёт, сжатие, взрыв. */
    public static final int NOVA_RISE = 18;
    public static final int NOVA_CHARGE = 44;
    public static final double NOVA_RADIUS = 15;
    public static final float NOVA_DAMAGE = 60;
    public static final float NOVA_COST = 40;
    public static final int NOVA_COOLDOWN = 900;

    private SuitTuning() {}
}
