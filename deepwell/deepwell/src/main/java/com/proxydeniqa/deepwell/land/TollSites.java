package com.proxydeniqa.deepwell.land;

import java.util.ArrayList;
import java.util.List;

/** Где стоят приметные места слоя 2. Чистая математика, карту рисует tools/test/map2.java. */
public final class TollSites {
    public enum Kind {
        GIANT(12), ORGAN(15), BELFRY(12), COURT(19), CONDUIT(25), ROTUNDA(22), WARREN(22), FALLEN(16), GROVE(3);

        final int clear;

        Kind(int clear) {
            this.clear = clear;
        }
    }

    public record Site(Kind kind, int x, int y, int z, int seed) {}

    static final int SIZE = 72, REACH = 36;

    private static Site of(int cx, int cz) {
        Site site = raw(cx, cz);
        for (int k = 0; site != null && k < 9; k++) { // двум местам тесно - остаётся одно
            Site other = k == 4 ? null : raw(cx + k / 3 - 1, cz + k % 3 - 1);
            if (other != null && other.seed > site.seed && Math.hypot(other.x - site.x, other.z - site.z) < (site.kind == Kind.ROTUNDA && other.kind == Kind.ROTUNDA ? 66 : site.kind.clear + other.kind.clear - 2)) {
                return null;
            }
        }
        return site;
    }

    private static Site raw(int cx, int cz) {
        int x = (int) ((cx + 0.22 + 0.56 * Edge.roll(cx, cz, 801)) * SIZE), z = (int) ((cz + 0.22 + 0.56 * Edge.roll(cx, cz, 802)) * SIZE), y = Toll.top(x, z), lx = x - Toll.MID_X, lz = z - Toll.MID_Z;
        if (y < Edge.SEA + 2 || Math.hypot(lx - Toll.POST_X, lz - Toll.POST_Z) < 85 || Math.hypot(lx - Toll.FALL_X, lz - Toll.FALL_Z) < 55) {
            return null;
        }
        Kind[] all = Kind.values();
        return new Site(all[Math.min(all.length - 1, (int) (Edge.roll(cx, cz, 803) * all.length))], x, y, z, Edge.hash(cx, cz, 804));
    }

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

    private TollSites() {}
}
