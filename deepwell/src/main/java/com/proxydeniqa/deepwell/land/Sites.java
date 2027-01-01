package com.proxydeniqa.deepwell.land;

import java.util.ArrayList;
import java.util.List;

/** Где стоят приметные места слоя 1: одно на клетку SIZE x SIZE. Чистая математика, карту рисует tools/test/map.java. */
public final class Sites {
    public enum Kind {
        GIANT(9), ARCH(20), GATE(20), WINCH(11), HALL(17), BURROW(20), STACK(9), GROVE(0);

        /** Ближе этого деревья не растут. */
        final int clear;

        Kind(int clear) {
            this.clear = clear;
        }
    }

    public record Site(Kind kind, int x, int y, int z, int seed) {}

    static final int SIZE = 80;
    /** Дальше этого от середины ни одно место не строится. */
    static final int REACH = 34;

    static Site of(int cx, int cz) {
        int x = (int) ((cx + 0.22 + 0.56 * Edge.roll(cx, cz, 201)) * SIZE), z = (int) ((cz + 0.22 + 0.56 * Edge.roll(cx, cz, 202)) * SIZE);
        int y = Edge.top(x, z);
        if (y < Edge.SEA + 2 || Math.hypot(x - Edge.POST_X, z - Edge.POST_Z) < 85 || Edge.gapDown(x, z) < 26 || Math.hypot(x - Edge.FALL_X, z - Edge.FALL_Z) < 55) {
            return null;
        }
        Kind[] all = Kind.values();
        return new Site(all[Math.min(all.length - 1, (int) (Edge.roll(cx, cz, 203) * all.length))], x, y, z, Edge.hash(cx, cz, 204));
    }

    /** Места, которые могут задеть квадрат. */
    public static List<Site> near(int x0, int z0, int x1, int z1, int reach) {
        List<Site> found = new ArrayList<>();
        for (int cx = Math.floorDiv(x0 - reach, SIZE); cx <= Math.floorDiv(x1 + reach, SIZE); cx++) {
            for (int cz = Math.floorDiv(z0 - reach, SIZE); cz <= Math.floorDiv(z1 + reach, SIZE); cz++) {
                Site site = of(cx, cz);
                if (site != null && site.x + reach >= x0 && site.x - reach <= x1 && site.z + reach >= z0 && site.z - reach <= z1) {
                    found.add(site);
                }
            }
        }
        return found;
    }

    private Sites() {}
}
