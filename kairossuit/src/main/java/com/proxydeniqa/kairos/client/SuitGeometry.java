package com.proxydeniqa.kairos.client;

import com.proxydeniqa.kairos.client.VoxelGrid.Face;
import com.proxydeniqa.kairos.client.VoxelGrid.Voxel;

/**
 * Наноброня: плиты в 2-3 пикселя поверх поддоспешника и подвижные узлы (ранцевые двигатели, закрылки, пушка, щитовое кольцо).
 * Вся состоит из кубиков, поэтому собирается и ломается по кубику. Не зависит от Minecraft.
 * Координаты части тела в пикселях: Y вниз, лицо в сторону -Z.
 */
public final class SuitGeometry {
    /** Принимает четырёхугольник: 4 вершины xyz, 4 пары uv (0..1), нормаль, яркость и свечение 0..1. */
    public interface Sink {
        void quad(float[] xyz, float[] uv, float nx, float ny, float nz, float shade, float glow);
    }

    /** Часть тела: коробка и место крепления. */
    public enum Part {
        HEAD(-4, -8, -4, 8, 8, 8, 0, 0, 0),
        BODY(-4, 0, -2, 8, 12, 4, 0, 0, 0),
        RIGHT_ARM(-3, -2, -2, 4, 12, 4, -5, 2, 0),
        LEFT_ARM(-1, -2, -2, 4, 12, 4, 5, 2, 0),
        RIGHT_LEG(-2, 0, -2, 4, 12, 4, -1.9F, 12, 0),
        LEFT_LEG(-2, 0, -2, 4, 12, 4, 1.9F, 12, 0);

        final float[] from;
        final int[] size;
        public final float px;
        public final float py;
        public final float pz;

        Part(float x, float y, float z, int w, int h, int d, float px, float py, float pz) {
            from = new float[] {x, y, z};
            size = new int[] {w, h, d};
            this.px = px;
            this.py = py;
            this.pz = pz;
        }
    }

    /** Всё, что меняется от кадра к кадру. */
    public static final class Look {
        /** 0 = костюма нет, 1 = собран. */
        public float progress = 1;
        public boolean slim;
        public float time;
        /** Раскрытие ранца и закрылков, 0..1. */
        public float open;
        /** Пушка на правой руке собрана на столько. */
        public float cannon;
        /** Клинок вытек из руки на столько. */
        public float blade;
        /** Ствол отъехал назад от выстрела. */
        public float recoil;
        /** Поворот щитового кольца в радианах и раскрытие. */
        public float spin;
        public float ring;
        /** Дыры в броне: номер части, x, y, z, радиус. */
        public float[][] wounds = {};
    }

    private static final int PEARL = 1;
    private static final int STEEL = 2;
    private static final int GRAPHITE = 3;
    private static final int INDIGO = 4;
    private static final int SUIT = 5;
    /** Второй цвет брони: тёмный фиолетовый металл. */
    private static final int PLUM = 6;
    /** Чёрное стекло маски. */
    private static final int GLASS = 7;
    private static final int MINT = 8;
    private static final int VIOLET = 9;
    private static final int WHITE = 10;
    private static final int VISOR = 11;

    private static final VoxelGrid[] BODY = new VoxelGrid[6];
    private static final VoxelGrid[] BOOSTER = {booster(-1), booster(1)};
    private static final VoxelGrid FLAP = flap();
    private static final VoxelGrid CANNON = cannon();
    private static final VoxelGrid RING = ring();
    private static final VoxelGrid BLADE = blade();

    static {
        for (Part part : Part.values()) {
            BODY[part.ordinal()] = armour(part);
        }
    }

    // ---------- Чертежи ----------

    private static VoxelGrid armour(Part part) {
        int w = part.size[0];
        int h = part.size[1];
        int d = part.size[2];
        VoxelGrid g = new VoxelGrid(-4, -7, -4, w + 4, h + 3, d + 5);
        g.box(0, 0, 0, w, h, d, SUIT);
        g.box(1, 1, 1, w - 1, h - 1, d - 1, VoxelGrid.FILL);
        switch (part) {
            case HEAD -> head(g);
            case BODY -> torso(g);
            case RIGHT_ARM -> arm(g, -1);
            case LEFT_ARM -> arm(g, 1);
            case RIGHT_LEG -> leg(g, -1);
            case LEFT_LEG -> leg(g, 1);
        }
        return g.bake();
    }

    private static void head(VoxelGrid g) {
        // Гладкий купол: светлый хребет, тёмные бока.
        g.box(0, -1, 0, 8, 0, 8, PLUM);
        g.box(2, -1, -1, 6, 0, 9, PEARL);
        g.box(2, -2, 1, 6, -1, 9, PEARL);
        g.box(3, -3, 4, 5, -2, 11, INDIGO);
        g.box(3, -2, 9, 5, -1, 11, INDIGO);
        g.box(3, -3, 11, 5, -2, 12, MINT);
        // Лицо: чёрное стекло и светящийся клин взгляда.
        g.box(0, 0, -1, 8, 8, 0, GLASS);
        g.box(0, 3, -1, 8, 4, 0, VISOR);
        g.box(2, 4, -1, 6, 5, 0, VISOR);
        // Козырёк нависает над взглядом, посередине тёмный киль.
        g.box(0, 0, -2, 8, 2, -1, PEARL);
        g.box(1, 2, -2, 7, 3, -1, GRAPHITE);
        g.box(3, 0, -3, 5, 2, -2, PLUM);
        // Нижняя часть маски: цельный клин вперёд.
        g.box(0, 6, -2, 8, 8, -1, PEARL);
        g.box(1, 5, -2, 2, 6, -1, PEARL);
        g.box(6, 5, -2, 7, 6, -1, PEARL);
        g.box(0, 5, -2, 1, 7, -1, PEARL);
        g.box(7, 5, -2, 8, 7, -1, PEARL);
        g.box(3, 6, -3, 5, 8, -2, PLUM);
        for (int s = 0; s < 2; s++) {
            int o = s == 0 ? -1 : 8;
            int f = s == 0 ? -2 : 9;
            g.box(o, 0, -1, o + 1, 2, 8, PLUM);
            g.box(o, 2, 1, o + 1, 7, 8, PLUM);
            g.box(o, 2, -1, o + 1, 5, 2, GLASS);
            g.box(o, 3, -1, o + 1, 4, 2, VISOR);
            g.box(o, 5, -1, o + 1, 7, 3, PEARL);
            g.box(o, 7, 0, o + 1, 8, 6, GRAPHITE);
            // Ухо и длинный плавник, уходящий назад и вверх.
            g.box(f, 2, 2, f + 1, 5, 5, STEEL);
            g.box(f, 3, 3, f + 1, 4, 4, VIOLET);
            g.box(f, 1, 4, f + 1, 3, 8, PEARL);
            g.box(f, 0, 6, f + 1, 2, 10, PEARL);
            g.box(f, -1, 8, f + 1, 1, 12, PEARL);
            g.box(f, -2, 11, f + 1, 0, 13, MINT);
        }
        g.box(0, 0, 8, 8, 6, 9, PLUM);
        g.box(2, 0, 9, 6, 5, 10, INDIGO);
        g.box(3, 1, 9, 5, 4, 10, VIOLET);
    }

    private static void torso(VoxelGrid g) {
        g.box(0, 0, -2, 8, 1, 0, GRAPHITE);
        g.box(0, 0, 4, 8, 1, 6, GRAPHITE);
        // Грудь разрезана наискосок: светлая половина у ядра, тёмная за линией. Книзу корпус сужается.
        for (int y = 1; y < 11; y++) {
            int line = Math.max(1, 8 - y);
            int edge = y < 6 ? 0 : y < 8 ? 1 : 2;
            for (int x = 0; x < 8; x++) {
                if (x < edge || x >= 8 - edge) {
                    continue;
                }
                boolean pale = x > line;
                int deep = y < 6 ? 3 : 2;
                if (x == line) { // сама линия утоплена и светится
                    g.set(x, y, -1, MINT);
                    continue;
                }
                for (int z = 1; z <= deep; z++) {
                    // Кромки плит на ступень ниже середины.
                    boolean rim = y == 1 || y == 5 || x == 0 || x == 7;
                    if (z < 3 || !rim) {
                        g.set(x, y, -z, pale ? PEARL : PLUM);
                    }
                }
            }
        }
        g.paint(0, 6, -2, 8, 7, 0, GRAPHITE);
        g.set(2, 6, -1, MINT);
        g.paint(0, 9, -2, 8, 10, 0, GRAPHITE);
        g.set(1, 9, -1, GRAPHITE);
        g.set(1, 10, -1, GRAPHITE);
        // Пояс с пряжкой клином.
        g.box(0, 10, -1, 8, 12, 0, INDIGO);
        g.box(0, 10, -2, 3, 11, 0, PEARL);
        g.box(5, 10, -2, 8, 11, 0, PEARL);
        g.box(3, 10, -3, 5, 12, 0, STEEL);
        g.box(3, 10, -3, 5, 11, -2, VIOLET);
        g.box(0, 10, 4, 8, 12, 5, INDIGO);
        // Спина: тёмный ранец, светлый хребет с огнями.
        g.box(0, 1, 4, 8, 7, 5, PLUM);
        g.box(1, 7, 4, 7, 10, 5, GRAPHITE);
        g.box(1, 1, 5, 7, 6, 7, PLUM);
        g.box(2, 6, 5, 6, 8, 6, INDIGO);
        g.box(3, 1, 7, 5, 7, 8, PEARL);
        g.box(3, 7, 5, 5, 10, 6, PEARL);
        for (int y = 2; y < 10; y += 2) {
            g.paint(3, y, 5, 5, y + 1, 8, VIOLET);
        }
    }

    /** Коробка, где a считается от внешней стороны конечности внутрь: 0 - внешний край, минус - наружу. */
    private static void side(VoxelGrid g, int s, int a0, int y0, int z0, int a1, int y1, int z1, int material) {
        g.box(s < 0 ? a0 : 4 - a1, y0, z0, s < 0 ? a1 : 4 - a0, y1, z1, material);
    }

    private static void tint(VoxelGrid g, int s, int a0, int y0, int z0, int a1, int y1, int z1, int material) {
        g.paint(s < 0 ? a0 : 4 - a1, y0, z0, s < 0 ? a1 : 4 - a0, y1, z1, material);
    }

    private static void arm(VoxelGrid g, int s) {
        // Наплечник чешуёй: три пластины внахлёст, между ними тёмные щели.
        side(g, s, -2, -2, -1, 2, 0, 5, PEARL);
        side(g, s, -1, -3, 0, 1, -2, 4, PEARL);
        side(g, s, -2, 0, -1, 3, 1, 5, GRAPHITE);
        side(g, s, -3, 0, -1, -2, 2, 5, PLUM);
        side(g, s, -2, 1, -2, 3, 2, 6, PLUM);
        side(g, s, -4, 1, 0, -3, 2, 4, PLUM);
        side(g, s, -2, 2, -1, 2, 3, 5, GRAPHITE);
        side(g, s, -3, 3, 0, -1, 4, 4, PEARL);
        side(g, s, -2, 3, -1, 2, 4, 5, PEARL);
        side(g, s, -4, 1, 1, -3, 2, 3, VIOLET);
        // Плечо и локоть.
        side(g, s, -1, 4, 1, 0, 6, 3, INDIGO);
        side(g, s, 0, 5, -1, 3, 6, 5, STEEL);
        // Наруч расширяется к локтю, снаружи гребень.
        side(g, s, -1, 6, -1, 4, 11, 5, PLUM);
        side(g, s, -2, 6, 0, -1, 10, 4, PEARL);
        side(g, s, -3, 4, 1, -2, 8, 3, PEARL);
        side(g, s, -3, 3, 1, -2, 4, 3, MINT);
        side(g, s, 0, 6, -2, 3, 9, -1, PEARL);
        side(g, s, 1, 9, -2, 2, 10, -1, PEARL);
        side(g, s, 0, 6, 5, 3, 9, 6, PLUM);
        side(g, s, -1, 10, -1, 4, 11, 5, GRAPHITE);
        tint(g, s, 1, 7, -2, 2, 9, -1, MINT);
        // Кисть, в ладони сопло.
        g.paint(0, 11, 0, 4, 12, 4, GRAPHITE);
        g.box(1, 11, 1, 3, 12, 3, MINT);
        if (s > 0) { // кристаллы ядра растут пучком наружу
            side(g, s, -1, -5, 1, 0, -3, 2, MINT);
            side(g, s, 0, -7, 2, 1, -3, 3, MINT);
            side(g, s, -2, -4, 2, -1, -2, 3, WHITE);
            side(g, s, -1, -5, 3, 0, -3, 4, VIOLET);
            side(g, s, -3, -3, 1, -2, 0, 2, VIOLET);
        } else { // низкий обтекаемый датчик прицела
            side(g, s, -2, -3, 0, 1, -2, 5, INDIGO);
            side(g, s, -1, -4, 2, 0, -3, 6, PLUM);
            side(g, s, -2, -3, -1, 0, -2, 0, MINT);
        }
    }

    private static void leg(VoxelGrid g, int s) {
        // Набедренник клином, светлый снаружи.
        side(g, s, -1, 0, 0, 0, 5, 4, PLUM);
        side(g, s, -2, 0, 0, -1, 3, 4, PEARL);
        side(g, s, -2, 3, 1, -1, 4, 3, PEARL);
        side(g, s, 0, 0, -1, 3, 5, 0, PLUM);
        side(g, s, 0, 0, -2, 2, 2, -1, PEARL);
        side(g, s, 0, 2, -2, 1, 4, -1, PEARL);
        side(g, s, 0, 1, 4, 3, 4, 5, INDIGO);
        // Колено остриём вверх.
        side(g, s, 0, 5, -1, 3, 7, 0, GRAPHITE);
        side(g, s, 0, 5, -2, 3, 8, -1, PEARL);
        side(g, s, 1, 4, -2, 2, 5, -1, PEARL);
        side(g, s, 1, 5, -3, 2, 7, -2, VIOLET);
        side(g, s, -1, 5, 1, 0, 7, 3, STEEL);
        // Голень: светлый щиток, тёмная икра, щиколотка перехвачена.
        side(g, s, -1, 7, 0, 0, 10, 5, PLUM);
        side(g, s, -2, 7, 1, -1, 9, 4, PLUM);
        side(g, s, 0, 7, -1, 3, 10, 0, PLUM);
        side(g, s, 0, 8, -2, 3, 9, -1, PEARL);
        side(g, s, 1, 9, -2, 2, 10, -1, MINT);
        side(g, s, 0, 7, 4, 3, 10, 6, PLUM);
        // Ботинок: носок, пятка и толстая подошва.
        side(g, s, -1, 10, -1, 3, 12, 5, PEARL);
        side(g, s, -2, 10, 0, -1, 12, 4, PEARL);
        side(g, s, 0, 10, -2, 3, 12, -1, PEARL);
        side(g, s, 0, 11, -3, 3, 12, -2, PLUM);
        side(g, s, 0, 10, 5, 3, 12, 6, PLUM);
        tint(g, s, -2, 11, -2, 4, 12, 6, GRAPHITE);
        tint(g, s, -2, 10, 1, -1, 11, 3, VIOLET);
        g.box(1, 1, 1, 3, 11, 3, VoxelGrid.FILL);
        g.box(1, 11, 1, 3, 12, 3, MINT);
    }

    /** Ранцевый двигатель. Ноль сверху у спины. */
    private static VoxelGrid booster(int s) {
        VoxelGrid g = new VoxelGrid(-2, -1, -1, 3, 10, 4);
        g.box(-1, 0, 0, 2, 8, 3, PLUM);
        g.box(0, -1, 0, 1, 0, 3, INDIGO);
        g.box(s < 0 ? -2 : 2, 1, 0, s < 0 ? -1 : 3, 6, 3, PEARL);
        g.box(-1, 1, 3, 2, 6, 4, PEARL);
        g.paint(0, 3, 3, 1, 5, 4, VIOLET);
        g.box(-1, 7, 0, 2, 9, 3, GRAPHITE);
        g.box(0, 8, 1, 1, 9, 2, MINT);
        return g.bake();
    }

    private static VoxelGrid flap() {
        VoxelGrid g = new VoxelGrid(-1, 0, 0, 2, 4, 2);
        g.box(-1, 0, 0, 2, 4, 1, PEARL);
        g.box(-1, 3, 0, 2, 4, 1, VIOLET);
        g.box(0, 0, 1, 1, 3, 2, STEEL);
        return g.bake();
    }

    /** Пушка вокруг правой кисти: муфта, четыре направляющие и дульное кольцо. */
    private static VoxelGrid cannon() {
        VoxelGrid g = new VoxelGrid(-4, 4, -4, 8, 19, 8);
        g.box(-2, 6, -2, 6, 9, 6, GRAPHITE);
        g.box(-3, 7, 0, 7, 9, 4, STEEL);
        g.box(0, 7, -3, 4, 9, 7, STEEL);
        for (int i = 0; i < 4; i++) {
            int x = i % 2 == 0 ? -2 : 4;
            int z = i < 2 ? -2 : 4;
            g.box(x, 9, z, x + 2, 16, z + 2, PEARL);
            g.box(x, 11, z, x + 2, 12, z + 2, VIOLET);
        }
        g.box(-2, 14, -2, 6, 16, 6, PEARL);
        g.box(-1, 15, -1, 5, 17, 5, GRAPHITE);
        g.box(0, 9, 0, 4, 17, 4, VoxelGrid.EMPTY);
        g.box(1, 12, 1, 3, 14, 3, WHITE);
        g.box(0, 14, 0, 4, 15, 4, MINT);
        g.box(1, 14, 1, 3, 15, 3, WHITE);
        g.box(0, 0, 0, 4, 11, 4, VoxelGrid.EMPTY);
        return g.bake();
    }

    /** Клинок продолжает правую руку: тёмный обух, светлое тело и горящая кромка. */
    private static VoxelGrid blade() {
        VoxelGrid g = new VoxelGrid(-2, 7, -5, 7, 36, 8);
        g.box(-1, 8, -2, 5, 11, 6, PLUM);
        g.box(0, 9, -3, 4, 11, 7, PEARL);
        g.box(0, 0, 0, 4, 11, 4, VoxelGrid.EMPTY);
        g.box(0, 11, -2, 4, 13, 6, PLUM);
        g.box(1, 11, -4, 3, 13, -2, PEARL);
        g.box(1, 11, 6, 3, 14, 8, VIOLET);
        for (int y = 13; y < 35; y++) {
            int front = y < 28 ? -2 : -2 + (y - 27) / 2; // к острию кромка уходит к обуху
            int back = y < 16 ? 5 : y < 31 ? 4 : 3;
            if (front >= back) {
                break;
            }
            g.box(1, y, front, 3, y + 1, front + 1, MINT);
            g.box(1, y, front + 1, 3, y + 1, back, PEARL);
            g.box(1, y, back - 1, 3, y + 1, back, PLUM);
            if (y % 4 == 1 && y < 28) {
                g.box(1, y, 1, 3, y + 2, 2, VIOLET);
            }
        }
        return g.bake();
    }

    /** Кольцо, из которого раскрывается щит. */
    private static VoxelGrid ring() {
        VoxelGrid g = new VoxelGrid(0, -4, -4, 2, 4, 4);
        g.box(0, -3, -1, 1, 3, 1, STEEL);
        g.box(0, -1, -3, 1, 1, 3, STEEL);
        g.box(0, -2, -2, 1, 2, 2, PEARL);
        g.box(1, -1, -1, 2, 1, 1, MINT);
        g.box(0, -4, -1, 1, -3, 1, MINT);
        g.box(0, 3, -1, 1, 4, 1, MINT);
        g.box(0, -1, -4, 1, 1, -3, VIOLET);
        g.box(0, -1, 3, 1, 1, 4, VIOLET);
        return g.bake();
    }

    // ---------- Кадр ----------

    private final Part part;
    private final float grow;
    private final float squeeze;
    private final Look look;
    private final Sink sink;
    private final float[] xyz = new float[12];
    private final float[] uv = new float[8];
    private final float[] corner = new float[3];
    private final float[] normal = new float[3];
    // Подвижный узел: где стоит и как повёрнут. null = обычная броня.
    private float[] at;
    private float[] turn;
    private float scale = 1;

    private SuitGeometry(Part part, float grow, Look look, Sink sink) {
        this.part = part;
        this.grow = grow;
        this.look = look;
        this.sink = sink;
        squeeze = look.slim && (part == Part.RIGHT_ARM || part == Part.LEFT_ARM) ? 0.75F : 1;
    }

    /** grow - зазор между телом и бронёй. */
    public static void build(Part part, float grow, Look look, Sink sink) {
        if (look.progress > 0) {
            new SuitGeometry(part, grow, look, sink).build();
        }
    }

    private void build() {
        boolean whole = look.progress >= 1;
        for (float[] wound : look.wounds) {
            whole &= (int) wound[0] != part.ordinal() || wound[4] <= 0;
        }
        VoxelGrid grid = BODY[part.ordinal()];
        if (whole) {
            solid(grid);
        } else {
            loose(grid, look.progress, false);
        }
        float late = Math.max(0, Math.min(1, (look.progress - 0.84F) / 0.16F));
        if (late <= 0) {
            return;
        }
        scale = late * late * (3 - 2 * late);
        switch (part) {
            case BODY -> {
                for (int s = -1; s <= 1; s += 2) {
                    at = boosterAt(s);
                    turn = boosterTurn(s, look.open);
                    solid(BOOSTER[s < 0 ? 0 : 1]);
                }
            }
            case RIGHT_LEG, LEFT_LEG -> {
                at = new float[] {part == Part.RIGHT_LEG ? -0.4F : 0.4F, 5.6F, 3.6F + grow};
                turn = new float[] {0.75F * look.open, 0, 0};
                solid(FLAP);
            }
            case LEFT_ARM -> {
                at = new float[] {4.6F + grow - (squeeze < 1 ? 1 : 0), 6.5F, 0};
                turn = new float[] {look.spin, 0, 0};
                scale *= 0.8F + 0.45F * look.ring;
                solid(RING);
            }
            case RIGHT_ARM -> {
                if (look.blade > 0.01F) {
                    at = new float[] {part.from[0], part.from[1], part.from[2]};
                    turn = new float[3];
                    if (look.blade >= 0.99F) {
                        solid(BLADE);
                    } else {
                        loose(BLADE, look.blade, true);
                    }
                }
                if (look.cannon > 0.01F) {
                    at = new float[] {part.from[0], part.from[1] - 2.2F * look.recoil, part.from[2]};
                    turn = new float[3];
                    if (look.cannon >= 0.99F) {
                        solid(CANNON);
                    } else {
                        loose(CANNON, look.cannon, true);
                    }
                }
            }
            default -> { }
        }
    }

    static float[] boosterAt(int s) {
        return new float[] {s * 4.6F, 1, 5.2F};
    }

    static float[] boosterTurn(int s, float open) {
        return new float[] {0.10F + 0.24F * open, 0, -s * (0.06F + 0.40F * open)};
    }

    /** Переводит точку узла в координаты части тела. */
    static float[] place(float[] at, float[] turn, float x, float y, float z) {
        float cx = (float) Math.cos(turn[0]);
        float sx = (float) Math.sin(turn[0]);
        float cz = (float) Math.cos(turn[2]);
        float sz = (float) Math.sin(turn[2]);
        float y1 = y * cx - z * sx;
        float z1 = y * sx + z * cx;
        return new float[] {at[0] + x * cz - y1 * sz, at[1] + x * sz + y1 * cz, at[2] + z1};
    }

    private float axis(int k, float v) {
        if (at != null) {
            return v;
        }
        int n = part.size[k];
        float a = part.from[k] - grow;
        return v <= 0 ? a + v : v >= n ? a + n + 2 * grow + v - n : a + v * (n + 2 * grow) / n;
    }

    private void emit(int i, float x, float y, float z, float u, float v) {
        if (at != null) {
            // Масштаб от точки крепления.
            boolean own = turn[0] != 0 || turn[2] != 0;
            float[] p = own ? place(at, turn, x * scale, y * scale, z * scale) : new float[] {at[0] + x, at[1] + y, at[2] + z};
            x = p[0];
            y = p[1];
            z = p[2];
        }
        if (squeeze != 1) {
            float middle = part.from[0] + 2;
            x = middle + (part == Part.LEFT_ARM ? -0.5F : 0.5F) + (x - middle) * squeeze;
        }
        xyz[i * 3] = x;
        xyz[i * 3 + 1] = y;
        xyz[i * 3 + 2] = z;
        uv[i * 2] = u;
        uv[i * 2 + 1] = v;
    }

    private void finish(int side, int material, float shade, float glow) {
        int[] d = VoxelGrid.SIDES[side];
        normal[0] = d[0];
        normal[1] = d[1];
        normal[2] = d[2];
        if (at != null && (turn[0] != 0 || turn[2] != 0)) {
            float[] p = place(new float[3], turn, d[0], d[1], d[2]);
            System.arraycopy(p, 0, normal, 0, 3);
        }
        if (material >= MINT) { // по светящимся деталям бежит волна энергии от ядра
            glow = 1;
            float far = Math.abs(part.px + xyz[0] - 6) + Math.abs(part.py + xyz[1] + 1);
            shade = 0.86F + 0.14F * (float) Math.sin(look.time * 0.16F - far * 0.22F);
        }
        sink.quad(xyz, uv, normal[0], normal[1], normal[2], shade, glow);
    }

    private void solid(VoxelGrid grid) {
        for (Face f : grid.faces) {
            int[] axes = VoxelGrid.AXES[f.side()];
            int a = axes[1];
            int b = axes[2];
            int[] p = {f.x(), f.y(), f.z()};
            float u = (f.material() - 1) % 8 * 8 + Math.floorMod(p[a], 8);
            float v = (f.material() - 1) / 8 * 8 + Math.floorMod(p[b], 8);
            for (int i = 0; i < 4; i++) {
                int da = i == 1 || i == 2 ? f.w() : 0;
                int db = i >= 2 ? f.h() : 0;
                corner[axes[0]] = p[axes[0]] + (f.side() % 2);
                corner[a] = p[a] + da;
                corner[b] = p[b] + db;
                emit(i, axis(0, corner[0]), axis(1, corner[1]), axis(2, corner[2]),
                        (u + (da == 0 ? 0.02F : da - 0.02F)) / 64F, (v + (db == 0 ? 0.02F : db - 0.02F)) / 32F);
            }
            finish(f.side(), f.material(), f.shade(), 0);
        }
    }

    /** По кубику: пока костюм собирается, распадается или пробит. */
    private void loose(VoxelGrid grid, float progress, boolean module) {
        Voxel[] all = grid.voxels;
        float[] done = new float[all.length];
        float[] c = new float[3];
        for (int i = 0; i < all.length; i++) {
            Voxel v = all[i];
            float birth;
            if (module) {
                birth = (v.y - grid.y0) / (float) grid.ny * 0.72F + v.noise * 0.1F;
            } else {
                for (int k = 0; k < 3; k++) {
                    c[k] = axis(k, (k == 0 ? v.x : k == 1 ? v.y : v.z) + 0.5F);
                }
                float dx = part.px + c[0] - 6;
                float dy = part.py + c[1] + 1;
                float dz = part.pz + c[2];
                float out = Math.max(outside(v.x, part.size[0]), Math.max(outside(v.y, part.size[1]), outside(v.z, part.size[2])));
                // Сначала ткань, следом нарастают плиты.
                birth = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) / 31 * 0.66F + v.noise * 0.08F + 0.035F * out;
            }
            float f = Math.max(0, Math.min(1, (progress - birth) / 0.15F));
            for (float[] w : look.wounds) {
                if (!module && (int) w[0] == part.ordinal() && w[4] > 0) {
                    float d = (float) Math.sqrt(sq(c[0] - w[1]) + sq(c[1] - w[2]) + sq(c[2] - w[3])) + v.noise * 1.4F;
                    f = Math.min(f, Math.max(0, Math.min(1, (d - w[4]) / 1.3F)));
                }
            }
            done[i] = f;
        }
        for (int i = 0; i < all.length; i++) {
            float f = done[i];
            if (f <= 0) {
                continue;
            }
            Voxel v = all[i];
            if (f >= 1) {
                for (int s = 0; s < 6; s++) {
                    if (v.next[s] == -1 || v.next[s] >= 0 && done[v.next[s]] < 1) {
                        cube(v, s, grid.shade(v.x, v.y, v.z, s), 0, 0, 0, 1, v.material, 0);
                    }
                }
                continue;
            }
            // Кубик летит по дуге вокруг части тела, садится с лёгким перелётом.
            float left = 1 - f;
            float mx = axis(0, v.x + 0.5F);
            float mz = axis(2, v.z + 0.5F);
            float px = module ? 2 : part.from[0] + part.size[0] / 2F;
            float pz = module ? 2 : part.from[2] + part.size[2] / 2F;
            float away = left * left * (5 + 9 * v.noise);
            float a = (float) Math.atan2(mz - pz, mx - px) + left * left * 2.2F;
            float r = (float) Math.hypot(mx - px, mz - pz) + away - 0.5F * (float) Math.sin(f * Math.PI) * f;
            float ox = px + (float) Math.cos(a) * r - mx;
            float oz = pz + (float) Math.sin(a) * r - mz;
            float oy = left * left * (6 * v.noise - (module ? 5 : 2));
            float s = f * (1 + 0.45F * (float) Math.sin(f * Math.PI));
            int m = f < 0.45F ? v.noise > 0.8F ? VIOLET : MINT : f < 0.6F ? WHITE : v.material;
            for (int k = 0; k < 6; k++) {
                cube(v, k, 1, ox, oy, oz, s, m, left);
            }
        }
    }

    private static float sq(float v) {
        return v * v;
    }

    private static int outside(int v, int n) {
        return v < 0 ? -v : v >= n ? v - n + 1 : 0;
    }

    private void cube(Voxel v, int side, float shade, float ox, float oy, float oz, float s, int material, float glow) {
        int[] axes = VoxelGrid.AXES[side];
        int a = axes[1];
        int b = axes[2];
        int[] p = {v.x, v.y, v.z};
        float u = (material - 1) % 8 * 8 + Math.floorMod(p[a], 8);
        float w = (material - 1) / 8 * 8 + Math.floorMod(p[b], 8);
        for (int i = 0; i < 4; i++) {
            int da = i == 1 || i == 2 ? 1 : 0;
            int db = i >= 2 ? 1 : 0;
            corner[axes[0]] = p[axes[0]] + side % 2;
            corner[a] = p[a] + da;
            corner[b] = p[b] + db;
            float x = axis(0, corner[0]);
            float y = axis(1, corner[1]);
            float z = axis(2, corner[2]);
            if (s != 1) {
                float mx = axis(0, v.x + 0.5F);
                float my = axis(1, v.y + 0.5F);
                float mz = axis(2, v.z + 0.5F);
                x = mx + (x - mx) * s;
                y = my + (y - my) * s;
                z = mz + (z - mz) * s;
            }
            emit(i, x + ox, y + oy, z + oz, (u + (da == 0 ? 0.02F : 0.98F)) / 64F, (w + (db == 0 ? 0.02F : 0.98F)) / 32F);
        }
        finish(side, material, shade, glow);
    }
}
