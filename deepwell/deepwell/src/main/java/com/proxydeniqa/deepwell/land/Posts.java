package com.proxydeniqa.deepwell.land;

/** Зарядные столбы древних: места подобраны заранее, ровные и далеко от других построек. Первый на каждом слое стоит у дороги наверх. */
public final class Posts {
    /** {x, z} в координатах мира. */
    private static final int[][] FIRST = {{80, 28}, {356, 164}, {-196, 320}, {-528, -336}, {152, -584}}, SECOND = {{-524, 266}, {-312, 798}, {-852, 634}, {-708, -130}, {-220, -102}};
    /** Радиус площадки: здесь удобно поставить стоянку. HEART - на сколько выше площадки стоит сердце столба. */
    public static final int YARD = 8, HEART = 7;

    public static int[][] of(int layer) {
        return layer == 1 ? FIRST : SECOND;
    }

    public static int top(int layer, int[] post) {
        return layer == 1 ? Edge.top(post[0], post[1]) : Toll.top(post[0], post[1]);
    }

    /** Ближе far к столбу деревья не растут. */
    static boolean near(int layer, int x, int z, int far) {
        for (int[] post : of(layer)) {
            if (Math.hypot(x - post[0], z - post[1]) < far) {
                return true;
            }
        }
        return false;
    }

    private Posts() {}
}
