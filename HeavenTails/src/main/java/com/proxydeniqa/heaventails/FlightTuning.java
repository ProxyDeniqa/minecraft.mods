package com.proxydeniqa.heaventails;

/** Настройки полёта: меняй числа и пересобирай мод. Скорости в блоках за тик (умножь на 20 = блоков в секунду). */
public final class FlightTuning {
    // --- Полёт и рывок ---
    /** Длительность одного взмаха в тиках (20 тиков = 1 секунда). */
    public static final int FLAP_TICKS = 14;
    /** Скорость, к которой разгоняет взмах. Ракета даёт примерно 1.5-1.7. */
    public static final double TOP_SPEED = 1.7;
    /** Резкость рывка: 0.2 мягко, 0.35 сильно, 0.5 как удар. */
    public static final double THRUST = 0.35;
    /** Дополнительная подъёмная сила: чем больше, тем дольше планируешь. 0 = как у элитр. */
    public static final double GLIDE_LIFT = 0.012;
    /** Наклон камеры в поворотах, градусы. 0 = выключить. */
    public static final float BANK = 8.0F;

    // --- Парение ---
    /** Скорость в стороны. 0.22 примерно равно ходьбе. */
    public static final double HOVER_SPEED = 0.22;
    /** Скорость вверх и вниз. */
    public static final double HOVER_CLIMB = 0.25;
    /** Размах покачивания вверх-вниз, в блоках. 0 = висеть неподвижно. */
    public static final double HOVER_BOB = 0.07;
    /** Во сколько раз слабее качает, пока ставишь или ломаешь блоки. */
    public static final double HOVER_STEADY = 0.2;
    /** Длительность спокойного взмаха в парении, тиков. */
    public static final float HOVER_FLAP_TICKS = 16;

    // --- Щит ---
    /** Полный запас щита. */
    public static final float SHIELD_ENERGY = 100;
    /** Расход за тик, пока щит поднят. 0.5 = держится 10 секунд без ударов. */
    public static final float SHIELD_DRAIN = 0.5F;
    /** Расход за каждую единицу поглощённого урона (2 единицы = 1 сердце). */
    public static final float SHIELD_COST_PER_DAMAGE = 2.5F;
    /** Восстановление за тик, пока щит опущен. */
    public static final float SHIELD_REGEN = 0.4F;
    /** Скорость ходьбы за щитом относительно обычной. */
    public static final float SHIELD_WALK = 0.4F;

    // --- Волна ---
    public static final double WAVE_RADIUS = 6;
    /** Перезарядка в тиках: 160 = 8 секунд. */
    public static final int WAVE_COOLDOWN = 160;
    /** Тик анимации, на котором крылья хлопают. Должен совпадать с WingPose.WAVE_HIT. */
    public static final int WAVE_HIT_TICK = 8;

    // --- Взлёт ---
    /** Начальная скорость вверх: 1.6 поднимает примерно на 13 блоков. */
    public static final double LEAP_SPEED = 1.6;
    public static final int LEAP_COOLDOWN = 40;

    private FlightTuning() {}
}
