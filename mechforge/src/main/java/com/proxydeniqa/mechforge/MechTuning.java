package com.proxydeniqa.mechforge;

/** Общие числа мода. Характеристики деталей лежат в Build. 20 тиков = 1 секунда. */
public final class MechTuning {

    // Движение, блоков за тик
    public static final double GRAVITY = 0.08;
    public static final double SINK = 1.6;
    /** Как быстро робот разгоняется и тормозит, 0..1. */
    public static final double GRIP = 0.16;
    public static final double IN_WATER = 0.55;
    /** Поворот корпуса, градусов за тик. */
    public static final float TURN = 5.5F;
    /** На сколько торс поворачивается отдельно от ног. */
    public static final float TWIST = 48;

    // Расход энергии за тик. Мотор сам ничего не возвращает: ест топливо. Умножается на экономность мотора (Build.thrift).
    public static final float WALK_COST = 0.15F;
    public static final float RUN_COST = 0.45F;
    public static final float DRILL_COST = 0.9F;
    // Разовый расход
    public static final float JUMP_COST = 14;
    public static final float PUNCH_COST = 6;
    // Топливо лежит в файлах data/mechforge/robots/fuel
    /** Пустой мотор: робот еле идёт, оружие и приёмы молчат. */
    public static final double EMPTY_PACE = 0.45;
    /** С каким запасом выходит из ангара новый робот. */
    public static final float FRESH_FUEL = 0.5F;

    // Полёт
    /** Если держать Ctrl, расход больше во столько раз. */
    public static final float BOOST_COST = 2.1F;
    /** Быстрее этого вниз с раскрытыми крыльями не падает. */
    public static final double GLIDE_SINK = 0.16;
    /** Сколько скорости даёт пикирование. */
    public static final double DIVE = 0.55;

    // Луч головы: дракон прожигает блоки и разгорается, циклоп бьёт тонко, далеко и сразу
    public static final int BEAM_CHARGE = 18;
    public static final int LASER_CHARGE = 9;
    /** За сколько тиков луч дракона доходит до своей полной мощности. */
    public static final int BEAM_GROW = 170;
    /** Потолок мощности по шкале Melt: 0.62 берёт камень и руду, обсидиан только раскаляет. */
    public static final float BEAM_POWER = 0.62F;
    public static final float LASER_POWER = 0.05F;
    public static final int BEAM_FADE = 8;
    public static final double BEAM_RANGE = 64;
    public static final double LASER_RANGE = 110;
    /** Урон раз в 5 тиков: в начале и прибавка на полной мощности. */
    public static final float BEAM_DAMAGE = 1.5F;
    public static final float BEAM_DAMAGE_MORE = 3.5F;
    public static final float LASER_DAMAGE = 2.25F;
    /** Расход за тик: в начале и прибавка на полной мощности. */
    public static final float BEAM_COST = 1.7F;
    public static final float BEAM_COST_MORE = 1.1F;
    public static final float LASER_COST = 1.75F;
    /** false - луч дракона не ломает блоки. То же делает /gamerule mobGriefing false. */
    public static final boolean BEAM_BREAKS = true;

    // Электрошок рыцаря
    public static final int SHOCK_CHARGE = 24;
    public static final int SHOCK_FIELD = 70;
    public static final int SHOCK_COOLDOWN = 200;
    public static final double SHOCK_RADIUS = 10;
    public static final float SHOCK_COST = 120;
    /** Первый удар и каждые полсекунды внутри купола. */
    public static final float SHOCK_DAMAGE = 3.5F;
    public static final float SHOCK_DAMAGE_MORE = 1.5F;

    // Крик ворона: конус звука, отбрасывает и глушит. Мирных не трогает
    public static final int SCREAM_CHARGE = 13;
    /** Сколько тиков голова ещё кричит: только поза. */
    public static final int SCREAM_TIME = 16;
    public static final int SCREAM_COOLDOWN = 120;
    public static final float SCREAM_COST = 80;
    public static final double SCREAM_REACH = 18;
    /** Косинус половины угла конуса: 0.86 = 30 градусов в каждую сторону. */
    public static final double SCREAM_CONE = 0.86;
    public static final float SCREAM_DAMAGE = 8;
    public static final double SCREAM_PUSH = 1.9;
    /** Сколько тиков враг оглушён: моб теряет цель, робот не стреляет и не начинает приёмы. */
    public static final int SCREAM_DEAF = 50;

    // Пушки
    public static final double BOLT_SPEED = 2.4;
    public static final double BOLT_REACH = 40;
    public static final float CANNON_COST = 9;

    // Клешни: каждый следующий удар сильнее на 12%, до +60%. Полторы секунды без попадания - сначала
    public static final float CLAW_STEP = 0.12F;
    public static final int CLAW_MOST = 5;
    public static final int CLAW_REST = 30;

    // Магниты: с какого расстояния тянут предметы и насколько сильно дёргают врага ударом
    public static final double MAGNET_REACH = 11;
    public static final double MAGNET_PULL = 1.1;

    // Реактивный ранец
    /** Рывок в сторону: сколько тиков летит, блоков за тик, топливо и пауза. Пока летит, урон не проходит. */
    public static final int DODGE_TIME = 8;
    public static final double DODGE_SPEED = 2;
    public static final float DODGE_COST = 35;
    public static final int DODGE_REST = 40;
    /** Аварийная тяга: на такой высоте над дном мира включается сама и с такой скоростью тащит вверх. */
    public static final int RESCUE_HEIGHT = 8;
    public static final double RESCUE_UP = 1.3;

    // Дракон Края
    /** Сколько чешуи достаётся каждому, чей робот его ранил. */
    public static final int SCALES = 5;

    // Подводный набор
    /** Гарпун: дальность, урон, сколько топлива ест и сколько тиков перезаряжается. */
    public static final double SPEAR_REACH = 30;
    public static final float SPEAR_DAMAGE = 14;
    public static final float SPEAR_COST = 30;
    public static final int SPEAR_REST = 60;
    /** Винты: блоков за тик вверх, плавно вниз и вперёд с Ctrl. */
    public static final double SWIM_UP = 0.34;
    public static final double SWIM_SINK = 0.14;
    public static final double SWIM_FAST = 0.62;
    public static final float SWIM_COST = 0.5F;
    /** Сонар: сколько клеток вокруг смотрит (у кораблей клетка 24 чанка), с какого расстояния корабль считается найденным и пауза, тики. */
    public static final int SONAR_CELLS = 5;
    public static final double SONAR_FOUND = 28;
    public static final int SONAR_REST = 60;


    // Приземление с высоты: удар по земле вокруг
    public static final double STOMP_FROM = 2.5;
    public static final double STOMP_RADIUS = 5.5;
    public static final float STOMP_DAMAGE = 18;

    // Бур
    /** От середины до края прохода: 1 = 3 на 3 целиком с углами. */
    public static final int DRILL_SIZE = 1;
    /** Сколько тиков на единицу твёрдости: 30 / 8, как у алмазной кирки. */
    public static final float DRILL_PACE = 3.75F;
    /** Крепче обсидиана не берёт. */
    public static final float DRILL_HARDEST = 50;
    /** false - бур не ломает блоки. То же делает /gamerule mobGriefing false. */
    public static final boolean DRILL_BREAKS = true;

    // Сборка и ремонт
    public static final int ASSEMBLE = 110;
    /** Рядом с ангаром робот чинится сам: радиус и здоровье за 2 секунды. */
    public static final double REPAIR_RANGE = 14;
    public static final float REPAIR = 3;
    /** Железный слиток чинит столько. */
    public static final float INGOT = 15;
    /** Сломанный робот встаёт, когда починен на такую долю. */
    public static final float REVIVE = 0.25F;
    public static final int NAME_LENGTH = 24;

    // Тело по частям. Какую долю прочности робота держит деталь: Limbs.SHARE
    /** Высота пояса без ног, пиксели модели: робот лежит на животе. */
    public static final float STUMP = 6;
    /** Удар моба слабее этого портит деталь только на такую долю. */
    public static final float HEAVY_BLOW = 8;
    public static final float SCRATCH = 0.5F;
    /** Без ног ползёт на руках: во сколько раз медленнее шага. */
    public static final double CRAWL = 0.38;
    /** Оторванная деталь лежит 5 минут. */
    public static final int LOOSE_TIME = 6000;
    /** Сколько тиков деталь летит обратно, с какой прочностью встаёт и с какого расстояния притянется к роботу. */
    public static final int WELD_TIME = 24;
    public static final float WELD_HEALTH = 0.5F;
    public static final double WELD_REACH = 24;
    /** Из кабины: дальность притяжения и топливо. */
    public static final double WELD_REACH_PILOT = 12;
    public static final float WELD_COST = 60;
    /** У ангара пропавшая деталь отрастает раз в столько тиков. */
    public static final int REGROW = 200;
    /** Одной рукой бьёт с паузой: лишние тики. */
    public static final int ONE_ARM = 8;
    /** Стоп-кадр удара: сколько тиков замирает анимация. */
    public static final int STOP_HIT = 3;
    public static final int STOP_CUT = 2;

    // Дикие титаны. Из чего собраны и что делают, решает Titans
    /** Прочность: во сколько раз больше, чем у робота игрока из тех же деталей. Хозяин логова и бродячий. */
    public static final float LORD_HEALTH = 2.2F;
    public static final float ROAMER_HEALTH = 1.4F;
    /** Сила ударов и приёмов: их двое против одного не бывает, зато титан не чинится. */
    public static final float LORD_MIGHT = 0.6F;
    public static final float ROAMER_MIGHT = 0.5F;
    /** Хозяин логова дерётся в три фазы. На какой доле прочности начинаются вторая и третья. */
    public static final float PHASE_TWO = 0.66F;
    public static final float PHASE_THREE = 0.33F;
    /** Сколько тиков меняет фазу: стоит, сбрасывает детали, и урон по нему не проходит. */
    public static final int PHASE_TIME = 50;
    /** Вторая фаза: быстрее ходит. Третья: корпус раскрыт и получает больше, зато ядро само копит заряд за столько тиков. */
    public static final double PHASE_HASTE = 1.3;
    public static final float PHASE_OPEN = 1.25F;
    public static final int PHASE_CHARGE = 260;
    /** Детали отрываются легче, чем падает прочность: трофеи надо успевать срывать. */
    public static final float TITAN_LIMBS = 1.15F;
    /** Сколько трофеев у хозяина логова и как часто трофей есть у бродячего. */
    public static final int TROPHIES = 3;
    public static final float TROPHY_CHANCE = 0.3F;
    /** Замечает на таком расстоянии, спящий просыпается с такого, дальше такого от логова не уходит. */
    public static final double TITAN_SEES = 32;
    public static final double TITAN_WAKES = 17;
    public static final double TITAN_LEASH = 52;
    /** false - титаны не ломают блоки. То же делает /gamerule mobGriefing false. */
    public static final boolean TITAN_BREAKS = true;
    /** Самый крепкий блок, который титан проломит: железный блок и всё, что мягче. Обсидиан держит. */
    public static final float TITAN_HARDEST = 5;
    /** Сломанный титан разваливается столько тиков. */
    public static final int TITAN_FALL = 70;
    /** Бродячий: шанс раз в минуту на игрока (ночью вдвое чаще), расстояние появления и сколько тиков бродит впустую. */
    public static final float ROAMER_CHANCE = 0.035F;
    public static final int ROAMER_NEAR = 52;
    public static final int ROAMER_FAR = 84;
    public static final int ROAMER_LIFE = 12000;
    /** К ангару, кровати и точке появления мира титаны ближе не появляются. */
    public static final int HOME_SAFE = 110;
    /** Логова: сторона клетки (одно логово на клетку) и через сколько тиков придёт новый титан (3 дня игры). */
    public static final int LAIR_CELL = 560;
    public static final int LAIR_REST = 72000;
    /** Логово появляется, когда игрок на таком расстоянии: не на глазах и пока местность загружена. */
    public static final int LAIR_NEAR = 60;
    public static final int LAIR_FAR = 150;

    // Старые обломки роботов в мире
    /** Сторона клетки (один остов на клетку) и какая доля клеток пустая. */
    public static final int WRECK_CELL = 260;
    public static final float WRECK_NONE = 0.25F;
    /** Ближе этого к логову остова нет. */
    public static final int WRECK_APART = 60;
    /** Обломок чинит вдвое лучше железного слитка. */
    public static final float SCRAP = 30;

    // Износ
    /** Через сколько тиков медь темнеет на ступень: 2 дня игры, пока робот загружен. Под дождём втрое быстрее. */
    public static final int PATINA_TIME = 48000;
    public static final int PATINA_RAIN = 3;

    // Толчки и ток
    /** Во сколько раз удар толкает робота слабее, чем моба, при весе 100. */
    public static final double SHOVE = 0.5;
    /** Робот под током идёт медленнее. */
    public static final double SLOWED = 0.5;

    // Боссы (от 200 здоровья: дракон Края, иссушитель, хранитель) держатся против одного робота не меньше 30 секунд
    /** Какую долю здоровья робот снимает боссу за секунду и сколько может накопить на один сильный удар. */
    public static final float BOSS_PACE = 0.03F;
    public static final float BOSS_BURST = 0.1F;

    // Ядра: добавка к каждому удару. Уровень ядра усиливает её на 12% (Build.coreForce)
    /** Сколько урона надо нанести для ультимейта.  */
    public static final float CHARGE = 140;
    /** Импульс: доля урона, которая вернётся энергией, и потолок за удар. */
    public static final float PULSE_BACK = 0.25F;
    public static final float PULSE_MOST = 3;
    /** Пламя: сколько секунд горит враг и какую долю урона мотор робота теряет энергией. */
    public static final float FLAME_BURN = 5;
    public static final float FLAME_DRAIN = 3;
    /** Лёд: на каком ударе замораживает, на сколько тиков, и сколько потом заморозить нельзя. */
    public static final int FROST_HITS = 5;
    public static final int FROST_HOLD = 40;
    public static final int FROST_REST = 100;
    /** Гроза: на скольких соседей скачет ток, как далеко и какой долей урона. */
    public static final int STORM_JUMPS = 2;
    public static final double STORM_REACH = 7;
    public static final float STORM_SHARE = 0.35F;
    /** Бездна: сколько урона возвращает прочностью. */
    public static final float VOID_HEAL = 0.12F;
    /** Лёд и Гроза не чаще раза в столько тиков на цель: иначе луч и бур замораживали бы за секунду. */
    public static final int CORE_REST = 9;

    // Приёмы. Цена и перезарядка лежат в Skill, уровень детали даёт +15% урона (Build.force)
    public static final double HARPOON_REACH = 22;
    public static final float HARPOON_DAMAGE = 12;
    /** Рывок-рассечение: с какого по какой тик летит и блоков за тик. Всего 16 блоков. */
    public static final int DASH_FROM = 3;
    public static final int DASH_TILL = 11;
    public static final double DASH_SPEED = 2;
    public static final float DASH_DAMAGE = 17;
    public static final int QUAKE_LENGTH = 17;
    public static final int QUAKE_AT = 8;
    public static final float QUAKE_DAMAGE = 17;
    /** Метеорный прыжок: толчок вверх и вперёд, на каком тике падает и с какой скоростью. */
    public static final int LEAP_AT = 5;
    public static final double LEAP_UP = 1.6;
    public static final double LEAP_AHEAD = 0.75;
    public static final int LEAP_FALL = 25;
    public static final double LEAP_DOWN = 2.6;
    public static final double LEAP_RADIUS = 8.5;
    public static final float LEAP_DAMAGE = 33;
    /** Бросок хищника: дальность поиска цели, на каких тиках летит, на сколько прижимает. */
    public static final double POUNCE_REACH = 18;
    public static final int POUNCE_AT = 3;
    public static final int POUNCE_AIR = 12;
    public static final float POUNCE_DAMAGE = 16;
    public static final int POUNCE_HOLD = 40;
    /** Залп пушек: 6 зарядов веером, каждый со взрывом. */
    public static final int VOLLEY_AT = 8;
    public static final int VOLLEY_SHOTS = 6;
    public static final float VOLLEY_FAN = 9;
    public static final float VOLLEY_DAMAGE = 8;
    public static final double VOLLEY_RADIUS = 2.2;
    /** Захват: когда смыкаются клешни, когда бросают, урон захвата и урон броска по всем, в кого влетит. */
    public static final int GRAB_AT = 6;
    public static final int GRAB_THROW = 20;
    public static final double GRAB_REACH = 7.5;
    public static final float GRAB_DAMAGE = 8;
    public static final float THROW_DAMAGE = 14;
    public static final double THROW_SPEED = 1.9;
    public static final double THROW_RADIUS = 3;
    /** Швырок магнитов: на каком тике блоки вырывает из земли, когда и как часто они летят, сколько их и с какой скоростью. */
    public static final int HURL_LIFT = 4;
    public static final int HURL_AT = 16;
    public static final int HURL_EVERY = 3;
    public static final int HURL_BLOCKS = 5;
    public static final double HURL_SPEED = 1.7;
    public static final double HURL_REACH = 40;
    public static final float HURL_DAMAGE = 7.5F;
    public static final double HURL_RADIUS = 1.8;
    /** Крепче этого из земли не вырвать: камень и руда ещё идут. */
    public static final float HURL_HARDEST = 4.5F;
    /** false - магниты не берут блоки из земли, в бой летят их копии. То же делает /gamerule mobGriefing false. */
    public static final boolean HURL_BREAKS = true;
    public static final int SIEGE_TIME = 160;
    public static final float SIEGE_HIT = 1.5F;
    public static final float SIEGE_TAKE = 0.5F;
    public static final int PHANTOM_TIME = 80;
    public static final float PHANTOM_HIT = 2;
    public static final int SHIELD_TIME = 100;
    public static final float SHIELD_POWER = 50;
    public static final double SHIELD_RADIUS = 6.5;
    public static final int ROCKETS = 8;
    public static final float ROCKET_DAMAGE = 7;
    public static final double ROCKET_RADIUS = 3;
    public static final double ROCKET_REACH = 44;

    // Ультимейты. Блоки не ломают ни они, ни приёмы
    public static final double AIM_REACH = 64;
    /** Орбитальный удар: наводится, потом жжёт. Урон раз в 5 тиков. */
    public static final int ORBIT_AIM = 20;
    public static final int ORBIT_TIME = 64;
    public static final double ORBIT_RADIUS = 7;
    public static final float ORBIT_DAMAGE = 6;
    public static final int METEOR_COUNT = 12;
    /** Сколько тиков метеор падает. */
    public static final int METEOR_FALL = 16;
    public static final double METEOR_SPREAD = 12;
    public static final double METEOR_RADIUS = 4.5;
    public static final float METEOR_DAMAGE = 10;
    public static final double ICE_RADIUS = 16;
    public static final float ICE_DAMAGE = 12;
    public static final int ICE_HOLD = 80;
    public static final int TEMPEST_BOLTS = 14;
    public static final double TEMPEST_REACH = 26;
    public static final float TEMPEST_DAMAGE = 8;
    public static final double HOLE_REACH = 30;
    public static final int HOLE_TIME = 100;
    public static final double HOLE_RADIUS = 14;
    public static final float HOLE_DAMAGE = 1.25F;
    public static final float HOLE_END = 22;
    /** Робота противника мороз и захват держат не дольше этого. */
    public static final int MECH_HOLD = 40;

    /** Сколько тиков голова копит заряд перед лучом. */
    public static int charge(Build build) {
        return build.headPart() == Build.Head.CYCLOPS ? LASER_CHARGE : BEAM_CHARGE;
    }

    // Что даёт уровень головы. Прибавки остальных деталей лежат в Build
    public static final float BEAM_POWER_LEVEL = 0.03F;
    public static final double RANGE_LEVEL = 8;
    public static final double SHOCK_RADIUS_LEVEL = 1.25;
    public static final int SHOCK_COOLDOWN_LEVEL = 20;
    public static final int SCREAM_COOLDOWN_LEVEL = 10;
    public static final double SCREAM_REACH_LEVEL = 1.5;

    /** Полная мощность луча дракона: с уровнем он толще. Обсидиан берёт только голова высшего уровня. */
    public static float beamTop(Build build) {
        return BEAM_POWER + BEAM_POWER_LEVEL * (build.level(0) - 1);
    }

    /** Плавит ли луч обсидиан: пятый уровень и почти полный накал. */
    public static boolean melts(Build build, float power) {
        return build.level(0) == Build.TOP && power > 0.93F * beamTop(build);
    }

    public static double beamRange(Build build) {
        return (build.headPart() == Build.Head.CYCLOPS ? LASER_RANGE : BEAM_RANGE) + RANGE_LEVEL * (build.level(0) - 1);
    }

    public static double shockRadius(Build build) {
        return SHOCK_RADIUS + SHOCK_RADIUS_LEVEL * (build.level(0) - 1);
    }

    public static int shockCooldown(Build build) {
        return build.headPart() == Build.Head.RAVEN ? SCREAM_COOLDOWN - SCREAM_COOLDOWN_LEVEL * (build.level(0) - 1) : SHOCK_COOLDOWN - SHOCK_COOLDOWN_LEVEL * (build.level(0) - 1);
    }

    /** Голова бьёт разрядом с перезарядкой, а не лучом: рыцарь током, ворон криком. */
    public static boolean bursts(Build build) {
        return build.headPart() == Build.Head.KNIGHT || build.headPart() == Build.Head.RAVEN;
    }

    /** Замах разряда и сколько он длится. */
    public static int burstCharge(Build build) {
        return build.headPart() == Build.Head.RAVEN ? SCREAM_CHARGE : SHOCK_CHARGE;
    }

    public static int burstTime(Build build) {
        return build.headPart() == Build.Head.RAVEN ? SCREAM_TIME : SHOCK_FIELD;
    }

    public static double screamReach(Build build) {
        return SCREAM_REACH + SCREAM_REACH_LEVEL * (build.level(0) - 1);
    }

    /** Мощность луча 0..1 по шкале Melt. age - тиков с нажатия кнопки. */
    public static float beamPower(Build build, float age) {
        if (build.headPart() == Build.Head.CYCLOPS) {
            return LASER_POWER;
        }
        float t = Math.max(0, Math.min(1, (age - BEAM_CHARGE) / BEAM_GROW));
        return beamTop(build) * t * t * (3 - 2 * t);
    }

    private MechTuning() {}

    // Хвост-инструмент
    public static final float TAIL_DAMAGE = 13;
    /** Дальность от груди, блоков. */
    public static final double TAIL_REACH = 6.5;
    /** Сколько тиков длится удар и на каком попадает. */
    public static final int TAIL_PERIOD = 22;
    public static final int TAIL_HIT = 10;
    public static final float TAIL_COST = 9;
    /** Противовес: сколько веса помогает держать ногам. */
    public static final int TAIL_BALANCE = 26;
    /** Бить некого - подваривает самую помятую деталь: какую долю её прочности и за сколько топлива. */
    public static final float TAIL_MEND = 0.12F;
    public static final float TAIL_MEND_COST = 24;

    // Крюк. Топливо за выстрел лежит в Skill.GRAPPLE
    public static final double HOOK_REACH = 40;
    /** Блоков за тик летит кошка. */
    public static final double HOOK_SPEED = 5;
    /** Лебёдка: на сколько блоков за тик подтягивает и отпускает, короче чего трос не бывает. */
    public static final double HOOK_REEL = 0.55;
    public static final double HOOK_SLACK = 0.45;
    public static final double HOOK_SHORT = 2.2;
    /** Раскачка: толчок от W A S D за тик и сколько скорости остаётся. */
    public static final double HOOK_PUMP = 0.045;
    public static final double HOOK_KEEP = 0.995;
    public static final double HOOK_FAST = 2;
    /** Отцепился, подтягиваясь: подброс вверх, чтобы перемахнуть через край. */
    public static final double HOOK_HOP = 0.3;
    public static final double HOOK_VAULT = 1;
    /** Топливо за каждый блок, на который трос стал короче. */
    public static final float HOOK_REEL_COST = 1.6F;
    public static final float HOOK_DAMAGE = 8;
    /** До какого объёма (ширина * ширина * высота) зверя тянет к себе. Тяжелее - робот летит к нему сам. */
    public static final double HOOK_LIGHT = 3.5;
}
