package com.proxydeniqa.mechforge;

/**
 * Сборка робота: номера восьми деталей, их уровни и три цвета. Не зависит от Minecraft.
 * Здесь же считаются все характеристики: их видят и меню, и сам робот.
 */
public record Build(int head, int torso, int arms, int legs, int back, int motor, int core, int levels, int armor, int trim, int neon, int left) {
    // Числа деталей ниже - запасные. Настоящие лежат в data/mechforge/robots/parts и подставляются через Numbers, поэтому поля не final. Руками их не менять.
    public enum Head {
        DRAGON(7, 14, 36), KNIGHT(21, 20, 28), CYCLOPS(4, 10, 60), RAVEN(8, 9, 46);

        public int health;
        public int weight;
        /** На сколько блоков видит радар. */
        public int range;

        Head(int health, int weight, int range) {
            this.health = health;
            this.weight = weight;
            this.range = range;
        }
    }

    /** Каркасы экзоскелетов. Единица модели - 1/16 блока, рост вместе с головой 3,5, 4 и 5 блоков. */
    public enum Torso {
        /** Разведчик: открытая рама, быстрый и хрупкий. */
        SCOUT(95, 6, 26, 22, 26, 10, 20, 20, 0.93F, 6.5F, 0.85F, 16, 21, 0.95F, 0.9F, -8, 0, 0.65, 0.92),
        /** Рабочий: средний во всём. */
        WORKER(125, 11, 42, 27, 32, 14, 22, 22, 1, 7.6F, 1, 20, 22, 1, 1, -7.25F, 0, 0.75, 0.8),
        /** Гигант: пилот за стеклом, крепче всех. */
        GIANT(165, 15, 76, 40, 40, 26, 28, 36, 1.3F, 10.5F, 1.45F, 29, 30, 1.2F, 1.35F, -6, 7, 1, 0.8);

        public int health;
        public int armor;
        public int weight;
        /** Ширина, высота и глубина в единицах модели. */
        public final int wide;
        public final int high;
        public final int deep;
        /** Высота пояса над землёй и вынос подножки вперёд. */
        public final int waist;
        public final int exit;
        /** Ноги: во сколько раз крупнее, чем у Рабочего, и расстояние от середины до бедра. */
        public final float leg;
        public final float hip;
        /** Руки: размер и место плеча (вправо, вверх от пояса). */
        public final float arm;
        public final float armX;
        public final float armY;
        /** Размер головы и всего, что крепится сзади. */
        public final float face;
        public final float bulk;
        /** Пол под пилотом относительно пояса и вынос вперёд. */
        public final float floor;
        public final float seat;
        /** Доля обычной дальности удара и скорости шага. */
        public final double span;
        public final double pace;

        Torso(int health, int armor, int weight, int wide, int high, int deep, int waist, int exit, float leg, float hip, float arm, float armX, float armY, float face, float bulk, float floor, float seat, double span, double pace) {
            this.health = health;
            this.armor = armor;
            this.weight = weight;
            this.wide = wide;
            this.high = high;
            this.deep = deep;
            this.waist = waist;
            this.exit = exit;
            this.leg = leg;
            this.hip = hip;
            this.arm = arm;
            this.armX = armX;
            this.armY = armY;
            this.face = face;
            this.bulk = bulk;
            this.floor = floor;
            this.seat = seat;
            this.span = span;
            this.pace = pace;
        }
    }

    public enum Arms {
        FISTS(13, 24, 6, 2.0, 18, 8), BLADES(10.5F, 16, 7, 3.2, 22, 9), DRILL(4, 30, 6, 1.7, 5, 5),
        /** Плазма летит на 40 блоков, поэтому урон в секунду ниже, чем у ближних рук. Клешни разгоняются: см. MechTuning.CLAW_STEP. */
        CANNONS(6, 26, 40, 0.35, 13, 4), CLAWS(5.5F, 20, 5.5, 2.0, 10, 4),
        /** Магниты бьют волной и тянут врага к себе. Приём швыряет блоки: см. HurledBlock. */
        MAGNETS(10.5F, 25, 7.5, 2.2, 18, 8),
        /** Кошка на лебёдке: бьёт лапами, а главное - цепляется за стены. См. Hook. */
        HOOK(9.5F, 22, 6.2, 2.0, 18, 8);

        public float damage;
        public int weight;
        /** Дальность и толщина удара в блоках. */
        public double reach;
        public double wide;
        /** Сколько тиков длится удар и на каком он попадает. У бура - пауза между укусами. */
        public int period;
        public int hitAt;

        Arms(float damage, int weight, double reach, double wide, int period, int hitAt) {
            this.damage = damage;
            this.weight = weight;
            this.reach = reach;
            this.wide = wide;
            this.period = period;
            this.hitAt = hitAt;
        }

        /** Длина удара и на каком тике попадает. Один бур рядом с другой рукой бьёт им, как кулаком. */
        public int swing() {
            return this == DRILL ? 16 : period;
        }

        public int lands() {
            return this == DRILL ? 8 : hitAt;
        }
    }

    /** Все ноги двуногие. Отличия видны на голени: пружина вместо поршней или толстые накладки с упорами. */
    public enum Legs {
        COMMON(0.31, 0.54, 0.92, 120, 2.1F), SPRING(0.35, 0.64, 1.12, 105, 2.1F), HEAVY(0.28, 0.47, 0.78, 200, 2.1F);

        /** Скорость шага и бега, прыжок: блоков за тик. */
        public double walk;
        public double run;
        public double jump;
        /** Какой вес держат без потери скорости. */
        public int capacity;
        /** На уступ какой высоты просто заходят. */
        public float step;

        Legs(double walk, double run, double jump, int capacity, float step) {
            this.walk = walk;
            this.run = run;
            this.jump = jump;
            this.capacity = capacity;
            this.step = step;
        }
    }

    /** Спина: одно место на всё, что сзади. Числа полёта нужны только тому, что летает. */
    public enum Back {
        NONE(0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
        /** Перья на двух костях: лёгкие, быстрые и дешёвые, вверх тянут слабо. */
        WINGS(10, 130, 0.88, 1.35, 0.38, 0.045, 0.07, 0.8F, 1.5F, 0),
        /** Винт на мачте: поднимает даже Гиганта и висит на месте, но медленный. */
        ROTOR(24, 215, 0.56, 0.8, 0.52, 0, 0.13, 0.9F, 1.3F, 0.65F),
        /** Хвост-инструмент: клюёт через голову, подваривает помятое и держит равновесие. Числа в MechTuning. */
        TAIL(13, 0, 0, 0, 0, 0, 0, 0, 0, 0),
        /** Реактивный ранец: лучше всех набирает высоту, есть рывок в сторону (Mech.dodge) и аварийная тяга над бездной. */
        JET(20, 175, 0.84, 1.4, 0.78, 0, 0.17, 1.2F, 1.5F, 0.75F),
        /** Сундук: либо груз, либо полёт. Вещи хранит Garage. */
        CHEST(9, 0, 0, 0, 0, 0, 0, 0, 0, 0);

        public int weight;
        /** Какой вес поднимают без потерь. */
        public int lift;
        /** Скорость вперёд и с Ctrl, набор высоты и спуск, если ничего не нажато: блоков за тик. */
        public double cruise;
        public double boost;
        public double climb;
        public double sink;
        /** Насколько охотно слушается: меньше - плавнее и дольше летит по инерции. */
        public double grip;
        /** Энергия за тик: вперёд, вверх, висение. */
        public float cruiseCost;
        public float climbCost;
        public float hoverCost;

        Back(int weight, int lift, double cruise, double boost, double climb, double sink, double grip, float cruiseCost, float climbCost, float hoverCost) {
            this.weight = weight;
            this.lift = lift;
            this.cruise = cruise;
            this.boost = boost;
            this.climb = climb;
            this.sink = sink;
            this.grip = grip;
            this.cruiseCost = cruiseCost;
            this.climbCost = climbCost;
            this.hoverCost = hoverCost;
        }
    }

    /** Мотор: сколько топлива влезает и во сколько раз меньше он ест. */
    public enum Motor {
        BASIC(6, 2000, 1), TURBINE(16, 2400, 0.6F), REACTOR(32, 5600, 0.9F);

        public int weight;
        public float energy;
        public float thrift;

        Motor(int weight, float energy, float thrift) {
            this.weight = weight;
            this.energy = energy;
            this.thrift = thrift;
        }
    }

    /** Ядро: меняет каждый удар и даёт ультимейт. Числа ударов лежат в MechTuning, раздел «Ядра». */
    public enum Core {
        PULSE(-1), FLAME(0xFF7426), FROST(0x86E4FF), STORM(0x7C9CFF), VOID(0x9A4DFF);

        /** Цвет света ядра, -1 = как неон робота. */
        public int color;

        Core(int color) {
            this.color = color;
        }
    }

    public static final int SLOTS = 8;
    /** Высший уровень детали. */
    public static final int TOP = 5;
    /** Здесь раньше был хвост, теперь он на спине. Номер места занят сохранениями и кодами, поэтому остался пустым. */
    public static final int EMPTY = 5;
    private static final int[] OPTIONS = {4, 3, 7, 3, 6, 1, 3, 5};

    /** Сколько вариантов в слоте: кнопки меню подстраиваются сами. */
    public static int options(int slot) {
        return OPTIONS[slot];
    }

    /** Краски, из которых выбирают в меню: по 16 на броню, вставки и неон. */
    public static final int[][] PAINTS = {
            {0xF2F4F8, 0xAEB6C2, 0x5C6472, 0x2B2E38, 0xC8323C, 0xE8742C, 0xF2B632, 0x9BC53D, 0x2F9E5B, 0x2A9D9D, 0x3E8FE0, 0x3450B8, 0x7B3FD6, 0xB868E8, 0xE86AAE, 0x8A5A3C},
            {0xF2F4F8, 0xAEB6C2, 0x5C6472, 0x2B2E38, 0x8E2430, 0xC05A20, 0xD9A441, 0x6F8F2E, 0x1F6B40, 0x1E6E72, 0x2A62A8, 0x26357E, 0x4A2390, 0x8748B8, 0xB54886, 0x5E3C28},
            {0x5CF2FF, 0x3FB4FF, 0x5A78FF, 0x9A6BFF, 0xD05CFF, 0xFF4FD8, 0xFF4F8B, 0xFF4646, 0xFF7A30, 0xFFB52E, 0xFFE94A, 0xB8FF4A, 0x4CFF7A, 0x3DFFC0, 0xFFFFFF, 0xFFC9A0},
    };
    /** Запасная сборка, пока настоящая не пришла с сервера: фиолетовая с розовым неоном, как у НОКС-9. */
    public static final Build DEFAULT = new Build(1, 1, 0, 0, 0, 0, 0, 0, 0x7B3FD6, 0x2B2E38, 0xFF4FD8);

    /** Первая сборка нового игрока - Рабочий без краски: дракон, бур справа, кулак слева, сундук. Свет тёплый, жёлтый. */
    public static final Build START = new Build(0, 1, 2, 0, 5, 0, 0, 0, 0xF2F4F8, 0xC05A20, 0xFFE94A, 1);

    /** Обе руки одинаковые. */
    public Build(int head, int torso, int arms, int legs, int back, int motor, int core, int levels, int armor, int trim, int neon) {
        this(head, torso, arms, legs, back, motor, core, levels, armor, trim, neon, 0);
    }

    /** Чужим числам из сети и файлов не верим. */
    public Build {
        head = Math.floorMod(head, OPTIONS[0]);
        torso = Math.floorMod(torso, OPTIONS[1]);
        arms = Math.floorMod(arms, OPTIONS[2]);
        legs = Math.floorMod(legs, OPTIONS[3]);
        back = Math.floorMod(back, OPTIONS[4]);
        motor = Math.floorMod(motor, OPTIONS[6]);
        core = Math.floorMod(core, OPTIONS[7]);
        int clean = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            clean |= slot == EMPTY ? 0 : Math.min(TOP - 1, levels >> slot * 3 & 7) << slot * 3;
        }
        clean |= levels & (0xFF000000 & ~(1 << 24 + EMPTY)); // трофеи: по биту на слот
        levels = clean;
        armor &= 0xFFFFFF;
        trim &= 0xFFFFFF;
        neon &= 0xFFFFFF;
        left = left <= 0 || left > OPTIONS[2] || left - 1 == arms ? 0 : left;
    }

    // ---------- Левая рука ----------
    // left: 0 = такая же, как правая, иначе номер варианта плюс один. Уровень у слота рук общий.

    /** Вариант левой руки. Правая - это arms. */
    public int leftArm() {
        return left == 0 ? arms : left - 1;
    }

    public Build withLeft(int option) {
        return of(parts(), levels, armor, trim, neon, option + 1);
    }

    /** Сборка глазами одной руки: обе руки такие, как она. */
    public Build sided(boolean leftOne) {
        return of(parts() & ~(15 << 8) | (leftOne ? leftArm() : arms) << 8, levels, armor, trim, neon, 0);
    }

    // ---------- Размер ----------

    /** Сколько блоков в единице модели. */
    public static final float PIXEL = 1 / 16F;

    /** Высота пояса, когда ног нет. */
    public float stump() {
        return MechTuning.STUMP * torsoPart().leg;
    }

    /** Дальность удара рукой: у маленьких каркасов руки короче, пушкам всё равно. */
    public double reach() {
        return armsPart() == Arms.CANNONS ? armsPart().reach : armsPart().reach * torsoPart().span;
    }

    public boolean carries() {
        return backPart() == Back.CHEST;
    }

    public Head headPart() {
        return Head.values()[head];
    }

    public Torso torsoPart() {
        return Torso.values()[torso];
    }

    public Arms armsPart() {
        return Arms.values()[arms];
    }

    public Legs legsPart() {
        return Legs.values()[legs];
    }

    public Back backPart() {
        return Back.values()[back];
    }

    public Motor motorPart() {
        return Motor.values()[motor];
    }

    public Core corePart() {
        return Core.values()[core];
    }

    /** Цвет ядра в груди и ультимейта. */
    public int coreColor() {
        return corePart().color < 0 ? neon : corePart().color;
    }

    // ---------- Слоты по номерам: так их листает меню ----------

    public int slot(int slot) {
        return switch (slot) {
            case 0 -> head;
            case 1 -> torso;
            case 2 -> arms;
            case 3 -> legs;
            case 4 -> back;
            case EMPTY -> 0;
            case 6 -> motor;
            default -> core;
        };
    }

    public Build with(int slot, int option) {
        // Трофей - это сама деталь, а не слот: у другого варианта его нет.
        return of(parts() & ~(15 << slot * 4) | option << slot * 4, option == slot(slot) ? levels : levels & ~(1 << 24 + slot), armor, trim, neon, left);
    }

    public int paint(int channel) {
        return channel == 0 ? armor : channel == 1 ? trim : neon;
    }

    public Build painted(int channel, int color) {
        return of(parts(), levels, channel == 0 ? color : armor, channel == 1 ? color : trim, channel == 2 ? color : neon, left);
    }

    /** Краска на металле: чуть глуше, чем в палитре, чтобы броня смотрелась рядом с ванильными блоками. */
    public static int matte(int color) {
        int r = color >> 16 & 255;
        int g = color >> 8 & 255;
        int b = color & 255;
        int grey = (r * 3 + g * 6 + b) / 10;
        return (r * 3 + grey) / 4 << 16 | (g * 3 + grey) / 4 << 8 | (b * 3 + grey) / 4;
    }

    public static String part(int slot, int option) {
        Enum<?>[] all = switch (slot) {
            case 0 -> Head.values();
            case 1 -> Torso.values();
            case 2 -> Arms.values();
            case 3 -> Legs.values();
            case 4, EMPTY -> Back.values();
            case 6 -> Motor.values();
            default -> Core.values();
        };
        return all[option].name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Все детали одним числом. Старые роботы без новых слотов читаются как «без крыльев, без хвоста, базовый мотор, ядро Импульс». */
    public int parts() {
        return head | torso << 4 | arms << 8 | legs << 12 | back << 16 | motor << 24 | core << 28;
    }

    public static Build of(int parts, int armor, int trim, int neon) {
        return of(parts, 0, armor, trim, neon);
    }

    public static Build of(int parts, int levels, int armor, int trim, int neon) {
        return of(parts, levels, armor, trim, neon, 0);
    }

    public static Build of(int parts, int levels, int armor, int trim, int neon, int left) {
        return new Build(parts & 15, parts >> 4 & 15, parts >> 8 & 15, parts >> 12 & 15, parts >> 16 & 15, parts >> 24 & 15, parts >> 28 & 15, levels, armor, trim, neon, left);
    }

    // ---------- Уровни 1..5 ----------
    // Уровень принадлежит слоту, а не варианту: сменил клинки на буры - уровень остался.
    // levels - по 3 бита на слот, там уровень минус один. Поэтому у старых роботов без этого числа всё первого уровня.

    public int level(int slot) {
        return (levels >> slot * 3 & 7) + 1;
    }

    /** Та же сборка с чужими уровнями: их решает сервер. */
    public Build leveled(int levels) {
        return of(parts(), levels, armor, trim, neon, left);
    }

    public Build raised(int slot) {
        return level(slot) >= TOP ? this : leveled(levels + (1 << slot * 3));
    }

    // ---------- Трофеи и чужие детали ----------
    // Трофей - деталь титана: работает так, будто её уровень на один выше. Старшие 8 бит levels.

    public boolean trophy(int slot) {
        return (levels >> 24 + slot & 1) != 0;
    }

    /** Отмечает трофеями те детали, которые игрок добыл. bits - как в Price.bit. */
    public Build crowned(long bits) {
        int now = levels & 0xFFFFFF;
        for (int slot = 0; slot < SLOTS; slot++) {
            now |= (bits & Price.bit(slot, slot(slot))) != 0 && (slot != 2 || (bits & Price.bit(2, leftArm())) != 0) ? 1 << 24 + slot : 0;
        }
        return leveled(now);
    }

    /** В этот слот встаёт деталь другого робота: вариант, уровень и трофей её, краски свои. */
    public Build grafted(int slot, Build from) {
        int mask = 7 << slot * 3 | 1 << 24 + slot;
        Build both = slot == 2 ? sided(false) : this; // чужая рука рисуется и бьёт сама по себе
        return both.with(slot, from.slot(slot)).leveled(levels & ~mask | from.levels & mask);
    }

    /** Те же детали в красках другого робота. */
    public Build colored(Build from) {
        return of(parts(), levels, from.armor, from.trim, from.neon, left);
    }

    /** Кланы диких титанов по виду брони. В палитре ангара этих красок нет, поэтому по ним титана и узнают. ABYSS - для титанов из порталов. */
    public enum Look {
        RUST(0x9A8573, 0x8C8E78, 0xA67E62, 0x77777C), SAND(0xC8AE80, 0xB3946A), MOSS(0x84946A, 0x6F8060), ICE(0xC4D2DA, 0xA9BDC9), SEA(0x6C9088, 0x7A8C96), ABYSS(0x4A4258, 0x5A4A6C);

        public final int[] armor;

        Look(int... armor) {
            this.armor = armor;
        }
    }

    /** Чей это титан, null = обычный робот. */
    public Look look() {
        for (Look look : Look.values()) {
            for (int color : look.armor) {
                if (armor == color) {
                    return look;
                }
            }
        }
        return null;
    }

    public boolean wild() {
        return look() != null;
    }

    /** Пустую спину и сундук не прокачать. */
    public boolean upgradable(int slot) {
        return level(slot) < TOP && slot != EMPTY && !(slot == 4 && (back == 0 || carries()));
    }

    /** Множитель: 1 на первом уровне, плюс per за каждый следующий. */
    private float grow(int slot, float per) {
        return 1 + per * (level(slot) - (trophy(slot) ? 0 : 1));
    }

    // ---------- Характеристики ----------

    /** Прокачанная деталь тяжелее на 4% за уровень: ноги и крылья нельзя забывать. */
    private float heavy(int slot, int weight) {
        return weight * grow(slot, 0.04F);
    }

    public int weight() {
        return Math.round(heavy(0, headPart().weight) + heavy(1, torsoPart().weight) + heavy(2, (armsPart().weight + Arms.values()[leftArm()].weight) / 2) + heavy(4, backPart().weight) + heavy(6, motorPart().weight));
    }

    /** Сколько держат ноги вместе с противовесом хвоста. */
    public int capacity() {
        return Math.round(legsPart().capacity * grow(3, 0.10F) + (tailed() ? MechTuning.TAIL_BALANCE * grow(4, 0.10F) : 0));
    }

    /** Нагрузка на ноги: 1 = ровно столько, сколько они держат. */
    public float load() {
        return weight() / (float) capacity();
    }

    private double pace() {
        return Math.max(0.6, Math.min(1.12, 1.3 - 0.52 * load())) * torsoPart().pace;
    }

    public double walk() {
        return legsPart().walk * pace() * grow(3, 0.04F);
    }

    public double run() {
        return legsPart().run * pace() * grow(3, 0.04F);
    }

    public double jump() {
        return legsPart().jump * Math.max(0.6, Math.min(1.1, 1.25 - 0.45 * load())) * grow(3, 0.03F);
    }

    public boolean flies() {
        return backPart().lift > 0;
    }

    /** На спине хвост-инструмент. */
    public boolean tailed() {
        return backPart() == Back.TAIL;
    }

    /** Нагрузка на крылья: 1 = ровно столько, сколько они поднимают. */
    public float airLoad() {
        return flies() ? weight() / (backPart().lift * grow(4, 0.09F)) : 0;
    }

    /** Слишком тяжёлый для своих крыльев: вверх не тянут, только планирует. */
    public boolean onlyGlides() {
        return airLoad() > 1.25F;
    }

    private double airPace() {
        return Math.max(0.55, Math.min(1.1, 1.35 - 0.42 * airLoad()));
    }

    public double cruise() {
        return backPart().cruise * airPace() * grow(4, 0.04F);
    }

    public double boost() {
        return backPart().boost * airPace() * grow(4, 0.04F);
    }

    public double climb() {
        return onlyGlides() ? 0 : backPart().climb * Math.max(0.35, Math.min(1.15, 1.7 - 1.05 * airLoad())) * grow(4, 0.04F);
    }

    /** Во сколько раз полёт дороже из-за перегруза. Хорошие крылья экономнее. */
    public float airCost() {
        return Math.max(0.85F, airLoad()) * grow(4, -0.06F);
    }

    public float energy() {
        return motorPart().energy * grow(6, 0.15F);
    }

    /** На сколько умножается расход: меньше - экономнее. */
    public float thrift() {
        return motorPart().thrift * grow(6, -0.06F);
    }

    public int health() {
        return Math.round(headPart().health * grow(0, 0.10F) + torsoPart().health * grow(1, 0.15F));
    }

    public int armorPoints() {
        return torsoPart().armor + (headPart() == Head.KNIGHT ? 3 : 0) + level(1) - 1;
    }

    /** На сколько блоков видит радар. */
    public float range() {
        return headPart().range * grow(0, 0.10F);
    }

    /** Во сколько раз сильнее оружие головы. */
    public float gunGrow() {
        return grow(0, 0.15F);
    }

    /** Урон оружия головы в секунду: луч на полной мощности, лазер, купол тока в среднем. */
    public float gun() {
        return gunGrow() * switch (headPart()) {
            case DRAGON -> (MechTuning.BEAM_DAMAGE + MechTuning.BEAM_DAMAGE_MORE) * 4;
            case CYCLOPS -> MechTuning.LASER_DAMAGE * 4;
            case KNIGHT -> (MechTuning.SHOCK_DAMAGE + 6 * MechTuning.SHOCK_DAMAGE_MORE) * 20 / MechTuning.SHOCK_FIELD;
            case RAVEN -> MechTuning.SCREAM_DAMAGE * 20 / MechTuning.SCREAM_COOLDOWN;
        };
    }

    /** Урон одного удара рукой и укуса бура. */
    public float hit() {
        return armsPart().damage * grow(2, 0.15F);
    }

    /** Сколько тиков бур грызёт слой с такой твёрдостью: на первом уровне как алмазная кирка. */
    public float drillTime(float hardness) {
        return hardness * MechTuning.DRILL_PACE * grow(2, -0.10F);
    }

    /** От середины до края прохода: 3 на 3, на пятом уровне 5 на 5. */
    public int drillSize() {
        return MechTuning.DRILL_SIZE + (level(2) == TOP ? 1 : 0);
    }

    public float tailDamage() {
        return MechTuning.TAIL_DAMAGE * grow(4, 0.15F);
    }

    public double tailReach() {
        return MechTuning.TAIL_REACH * grow(4, 0.04F);
    }

    /** Урон хвоста в секунду. */
    public float tailPower() {
        return tailed() ? tailDamage() * 20 / MechTuning.TAIL_PERIOD : 0;
    }

    /** Урон в секунду. */
    public float power() {
        return hit() * 20 / armsPart().period;
    }

    /** Во сколько раз уровень усиливает приём этого слота: 1 торс, 2 руки, 3 ноги. */
    public float force(int slot) {
        return grow(slot, 0.15F);
    }

    /** Во сколько раз уровень усиливает ядро: и добавку к ударам, и ультимейт. */
    public float coreForce() {
        return grow(7, 0.12F);
    }

    /** Полная высота в единицах модели: пояс, торс и голова. */
    public float tall() {
        return torsoPart().waist + torsoPart().high + 10 * torsoPart().face;
    }
}
