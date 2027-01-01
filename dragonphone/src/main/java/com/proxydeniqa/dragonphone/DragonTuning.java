package com.proxydeniqa.dragonphone;

/** Все числа мода. 20 тиков = 1 секунда. */
public final class DragonTuning {
    /** Во сколько раз дракон крупнее своей модели: 2.6 = размах крыльев около 29 блоков. */
    public static final float SCALE = 2.6F;
    public static final double HEALTH = 400;
    public static final double ARMOR = 10;

    // Полёт, блоков за тик
    public static final double WALK = 0.45;
    /** Бег по земле с Ctrl. */
    public static final double RUN = 0.72;
    /** Шаг, когда сам идёт за хозяином. */
    public static final double STROLL = 0.3;
    public static final double CRUISE = 1.45;
    public static final double BOOST = 3.3;
    public static final double CLIMB = 0.85;
    public static final float TURN = 6.5F;
    /** Как быстро дракон набирает скорость, 0..1. */
    public static final double GRIP = 0.12;

    // Запас плазмы
    public static final float FUEL_MAX = 100;
    public static final float FUEL_BACK = 0.6F;
    /** Без всадника стреляет с такого расстояния и ближе. */
    public static final double FIGHT_RANGE = 48;

    // Плазменный луч НОКС-9
    public static final double BEAM_RANGE = 1440;
    /** Расход запаса: полного хватает примерно на 46 секунд вместе с зарядкой. */
    public static final float BEAM_USE = 100 / 920F;
    /** Урон четыре раза в секунду: в начале и на полной мощности. */
    public static final float BEAM_DAMAGE = 4;
    public static final float BEAM_DAMAGE_MAX = 280;
    public static final float BURST_DAMAGE = 680;
    /** false - луч не трогает блоки. То же делает команда /gamerule mobGriefing false. */
    public static final boolean BEAM_BREAKS = true;

    // Электрошок (ЭМИ): аура вокруг дракона, всё живое внутри парализует и убивает
    public static final int EMP_COOLDOWN = 400;
    /** Сколько тиков дракон копит заряд и сколько потом держится аура. */
    public static final int EMP_CHARGE = 18;
    public static final int EMP_FIELD = 110;
    public static final double EMP_RADIUS = 18;
    /** Удар каждые 8 тиков: не меньше числа и не меньше доли здоровья цели, поэтому не выживает никто. */
    public static final float EMP_DAMAGE = 10;
    public static final float EMP_PART = 0.14F;
    /** true - аура верхом не трогает мирных животных и жителей. */
    public static final boolean EMP_SPARES_PEACEFUL = false;

    // Рёв
    public static final int ROAR_COOLDOWN = 240;
    public static final double ROAR_RADIUS = 26;

    // Метеор
    public static final int SLAM_COOLDOWN = 300;
    /** Сколько тиков складывает крылья перед падением. */
    public static final int SLAM_WINDUP = 9;
    public static final double SLAM_SPEED = 4.2;
    public static final double SLAM_RADIUS = 17;
    public static final float SLAM_DAMAGE = 70;
    /** Радиус кратера: с малой высоты и с большой. */
    public static final double CRATER_MIN = 5;
    public static final double CRATER_MAX = 11;
    /** false - метеор не ломает землю. То же делает команда /gamerule mobGriefing false. */
    public static final boolean SLAM_BREAKS = true;

    // Привычки
    /** Через сколько тиков покоя рядом с хозяином дракон сам ложится. */
    public static final int LIE_AFTER = 900;

    // Телефон
    public static final int RING_TICKS = 60;
    /** Шанс, что дракон занят и перезвонит сам. */
    public static final float BUSY_CHANCE = 0.12F;
    /** Отдых после того, как дракона побили. */
    public static final int HURT_COOLDOWN = 20 * 180;
    /** Ближе этого дракон по звонку подходит сам, а не прилетает заново. */
    public static final double PICKUP_RANGE = 40;
    /** На каком расстоянии от хозяина дракон замечает врагов. */
    public static final double GUARD_RANGE = 40;

    private DragonTuning() {}
}
