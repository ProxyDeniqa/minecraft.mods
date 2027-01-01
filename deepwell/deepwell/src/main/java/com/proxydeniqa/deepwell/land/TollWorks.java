package com.proxydeniqa.deepwell.land;

import java.util.Random;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Деревья и приметные места слоя 2. Как и Works, пишет только внутри своих границ. */
final class TollWorks extends Works {
    TollWorks(WorldGenLevel level, int x0, int z0, int x1, int z1) {
        super(level, x0, z0, x1, z1);
    }

    /** Порода: тёмные пласты, изредка гладкая полоса. */
    static BlockState strata(int x, int y, int z) {
        int k = Math.floorMod(y + (int) (3 * Math.sin(x * 0.021 - z * 0.027)), 29);
        return (k == 5 || k == 6 || k == 19 ? TollBlocks.CHIPPED : k == 12 ? TollBlocks.SMOOTH : TollBlocks.HUMSTONE).get().defaultBlockState();
    }

    private static BlockState of(Supplier<? extends Block> block) {
        return block.get().defaultBlockState();
    }

    // ---------- деревья ----------

    private static BlockState log(double dx, double dy, double dz) {
        double a = Math.abs(dx), b = Math.abs(dy), c = Math.abs(dz);
        return of(TollBlocks.BELL_LOG).setValue(RotatedPillarBlock.AXIS, b >= a && b >= c ? Direction.Axis.Y : a > c ? Direction.Axis.X : Direction.Axis.Z);
    }

    /** Колокольное дерево: чёрный ствол, ветви дугой, чаши висят вниз и светятся. */
    void bell(int x, int y, int z, int h, int seed) {
        Random random = new Random(seed);
        double phase = random.nextDouble() * 6, more = h > 40 ? 1.5 : h > 30 ? 0.35 : 0;
        for (int j = -5; j < h; j++) {
            double t = Math.max(0, j) / (double) h, r = 0.75 + 1.7 * Math.pow(Math.max(0, 1 - t * 5), 1.5) + (t > 0.6 ? 0 : 0.35) + more * (1 - t);
            double cx = x + (1.3 + more) * Math.sin(t * 3 + phase) - (1.3 + more) * Math.sin(phase), cz = z + more * Math.sin(t * 4 + phase * 2) - more * Math.sin(phase * 2);
            int q = (int) Math.ceil(r);
            for (int a = -q; a <= q; a++) {
                for (int b = -q; b <= q; b++) {
                    // корни-рёбра: у земли ствол не круглый
                    double rib = t < 0.16 ? 1 + 0.35 * Math.cos(5 * Math.atan2(b, a) + phase) : 1;
                    if (Math.hypot(a, b) <= r * rib) {
                        set((int) Math.round(cx) + a, y + j, (int) Math.round(cz) + b, of(TollBlocks.BELL_LOG));
                    }
                }
            }
        }
        int tx = (int) Math.round(x + (1.3 + more) * (Math.sin(3 + phase) - Math.sin(phase))), tz = (int) Math.round(z + more * (Math.sin(4 + phase * 2) - Math.sin(phase * 2)));
        int count = h > 40 ? 7 : 3 + random.nextInt(h > 26 ? 3 : 2);
        double turn = random.nextDouble() * 6;
        for (int i = 0; i < count; i++) {
            double a = turn + i * 2 * Math.PI / count + (random.nextDouble() - 0.5) * 0.7, at = 0.99 - 0.26 * ((i * 3) % count) / (double) count;
            double reach = h > 40 ? 10 + random.nextInt(5) : Math.min(8, 4 + h * 0.1 + random.nextInt(2));
            int size = h > 40 ? 3 + random.nextInt(3) : h > 25 ? 2 + random.nextInt(2) : 2, high = size + 2 + random.nextInt(2);
            double px = tx, py = y + (int) (h * at), pz = tz, fy = py;
            for (int k = 1; k <= 8; k++) {
                double t = k / 8.0, qx = tx + Math.cos(a) * reach * t, qy = fy + h * 0.12 * Math.sin(Math.PI * t * 0.85), qz = tz + Math.sin(a) * reach * t;
                BlockState log = log(qx - px, (qy - py) * 1.2, qz - pz);
                int steps = (int) Math.max(Math.abs(qx - px), Math.max(Math.abs(qy - py), Math.abs(qz - pz))) + 1;
                for (int s = 0; s <= steps; s++) {
                    double v = s / (double) steps;
                    int bx = (int) Math.round(px + (qx - px) * v), by = (int) Math.round(py + (qy - py) * v), bz = (int) Math.round(pz + (qz - pz) * v);
                    set(bx, by, bz, log);
                    if (h > 40 && k < 6) {
                        set(bx, by - 1, bz, log);
                    }
                }
                px = qx;
                py = qy;
                pz = qz;
            }
            int ex = (int) Math.round(px), ey = (int) Math.round(py), ez = (int) Math.round(pz), drop = 1 + random.nextInt(h > 25 ? 6 : 3);
            for (int k = 1; k <= drop; k++) {
                set(ex, ey - k, ez, of(TollBlocks.TWIG));
            }
            cup(ex, ey - drop - 1, ez, size, high);
        }
    }

    /** Чаша вниз: y - её верх. */
    private void cup(int x, int y, int z, int r, int high) {
        for (int j = 0; j <= high; j++) {
            double wide = j == high ? r : r * (0.45 + 0.55 * Math.sin(Math.PI / 2 * (j + 0.6) / high));
            for (int a = -r - 1; a <= r + 1; a++) {
                for (int b = -r - 1; b <= r + 1; b++) {
                    double d = Math.hypot(a, b);
                    if (d < wide + 0.3 && (d > wide - 0.8 || j == 0)) {
                        soft(x + a, y - j, z + b, of(j == high ? TollBlocks.RIM : TollBlocks.CUP));
                    }
                }
            }
        }
        for (int j = 1; j < high; j++) {
            soft(x, y - j, z, of(TollBlocks.TWIG));
        }
        set(x, y - high, z, of(TollBlocks.HEART));
    }

    /** Трубчатник: пучок полых стволов. */
    void tube(int x, int y, int z, int seed) {
        Random random = new Random(seed);
        int[][] all = {{0, 0, 9}, {1, 0, 6}, {0, 1, 7}, {-1, 0, 4}, {0, -1, 5}, {1, 1, 3}, {-1, 1, 2}};
        int more = random.nextInt(4), flip = random.nextBoolean() ? 1 : -1;
        for (int[] one : all) {
            int high = Math.max(1, one[2] + (one[2] > 4 ? more : 0) + random.nextInt(3) - 1);
            for (int j = -3; j < high; j++) {
                set(x + one[0] * flip, y + j, z + one[1], of(TollBlocks.TUBE_LOG));
            }
        }
    }

    // ---------- приметные места ----------

    void site(TollSites.Site s) {
        Random random = new Random(s.seed());
        switch (s.kind()) {
            case GIANT -> bell(s.x(), s.y() + 1, s.z(), 46 + random.nextInt(9), s.seed());
            case ORGAN -> organ(s, random);
            case BELFRY -> belfry(s, random);
            case COURT -> court(s, random);
            case CONDUIT -> conduit(s, random);
            case ROTUNDA -> rotunda(s, random);
            case WARREN -> warren(s, random);
            case FALLEN -> fallen(s, random);
            case GROVE -> {
                for (int i = 0; i < 12; i++) {
                    double a = i * 2.4, d = 2 + i * 1.5;
                    int x = s.x() + (int) (Math.cos(a) * d), z = s.z() + (int) (Math.sin(a) * d), y = Toll.top(x, z);
                    if (y > Edge.SEA) {
                        tube(x, y + 1, z, random.nextInt());
                    }
                }
            }
        }
    }

    private interface Spot {
        void at(int x, int z, double dx, double dz, double far);
    }

    /** Обойти круг, но только свой чанк. */
    private void round(int cx, int cz, int r, Spot spot) {
        for (int x = Math.max(x0, cx - r); x <= Math.min(x1, cx + r); x++) {
            for (int z = Math.max(z0, cz - r); z <= Math.min(z1, cz + r); z++) {
                double far = Math.hypot(x - cx, z - cz);
                if (far <= r + 0.4) {
                    spot.at(x, z, x - cx, z - cz, far);
                }
            }
        }
    }

    /** Каменные столбы разной высоты: порода застыла трубами. */
    private void organ(TollSites.Site s, Random random) {
        double high = 13 + random.nextInt(12), lean = random.nextDouble() * 6;
        round(s.x(), s.z(), 13, (x, z, dx, dz, far) -> {
            int row = Math.floorDiv(z, 3), col = Math.floorDiv(x + (row & 1) * 2, 4);
            double mx = col * 4 + 1.5 - (row & 1) * 2 - s.x(), mz = row * 3 + 1 - s.z(), d = Math.hypot(mx, mz);
            if (d > 12) {
                return;
            }
            double tall = high * Math.pow(Math.max(0, 1 - d / 13), 0.75) * (1 + 0.35 * Math.cos(Math.atan2(mz, mx) - lean)) + 6 * Edge.roll(col, row, 811) - 2;
            int from = Toll.top(x, z), to = s.y() + (int) tall;
            for (int y = Math.min(from, to) - 6; y <= to; y++) {
                set(x, y, z, y == to ? of(TollBlocks.SMOOTH) : Edge.roll(col * 7 + y / 5, row, 812) < 0.2 ? of(TollBlocks.CHIPPED) : of(TollBlocks.HUMSTONE));
            }
            if (to > from && Edge.roll(col, row, 813) > 0.86 && Math.abs(mx - dx) < 1 && Math.abs(mz - dz) < 1) {
                set(x, to + 1, z, TollBlocks.SHROOM);
            }
        });
    }

    /** Звонница: четыре столба, ступенчатая крыша, под ней колокола. */
    private void belfry(TollSites.Site s, Random random) {
        int high = 17 + random.nextInt(9), y = s.y(), gone = random.nextInt(5);
        for (int a = -7; a <= 7; a++) {
            for (int b = -7; b <= 7; b++) {
                int x = s.x() + a, z = s.z() + b, far = Math.max(Math.abs(a), Math.abs(b));
                if (!in(x, y, z)) {
                    continue;
                }
                double luck = Edge.roll(x, z, 821);
                if (far == 7 && luck < 0.3) {
                    continue;
                }
                base(x, y, z, far > 5 ? luck < 0.3 ? TollBlocks.CHIPPED : TollBlocks.BRICKS : (Math.abs(a) + Math.abs(b)) % 4 == 0 ? TollBlocks.SMOOTH : TollBlocks.TILE);
                for (int d = 1; d < high + 9; d++) {
                    air(x, y + d, z);
                }
                boolean post = Math.abs(a) >= 4 && Math.abs(a) <= 5 && Math.abs(b) >= 4 && Math.abs(b) <= 5;
                boolean broken = gone < 4 && (a > 0) == (gone % 2 == 0) && (b > 0) == (gone / 2 == 0);
                int tall = broken ? 5 + (int) (4 * luck) : high;
                for (int d = 1; post && d <= tall; d++) {
                    set(x, y + d, z, d % 7 == 0 ? TollBlocks.TILE : d < 3 ? TollBlocks.SMOOTH : TollBlocks.BRICKS);
                }
                for (int k = 0; k < 6; k++) { // крыша ступенями, над сломанным столбом обвалилась
                    int wide = 6 - k;
                    boolean hole = broken && Edge.noise(x / 3.0, z / 3.0, 822) + (Math.abs(a) + Math.abs(b)) / 12.0 > 0.42 + k * 0.1;
                    if (far <= wide && (far > wide - 2 || k == 0 && (a == 0 || b == 0)) && !hole) {
                        set(x, y + high + 1 + k, z, far == wide ? k % 2 == 0 ? TollBlocks.BRICKS : TollBlocks.SMOOTH : TollBlocks.BRICKS);
                    }
                }
            }
        }
        hang(s.x(), y + high, s.z(), 3 + random.nextInt(4), TollBlocks.LARGE_BELL);
        for (int i = 0; i < 4; i++) {
            Direction d = Direction.from2DDataValue(i);
            hang(s.x() + d.getStepX() * 3, y + high, s.z() + d.getStepZ() * 3, 1 + random.nextInt(5), i % 2 == 0 ? TollBlocks.BELL : TollBlocks.SMALL_BELL);
        }
        set(s.x(), y + high + 7, s.z(), TollBlocks.PIPE);
        set(s.x(), y + high + 8, s.z(), TollBlocks.PIPE);
    }

    private void hang(int x, int y, int z, int chain, Supplier<? extends Block> bell) {
        for (int i = 0; i < chain; i++) {
            set(x, y - i, z, Blocks.CHAIN.defaultBlockState());
        }
        set(x, y - chain, z, bell);
    }

    /** Круглый двор: кольца плитки и поющие трубы по краю. */
    private void court(TollSites.Site s, Random random) {
        int y = s.y(), pipes = 9 + random.nextInt(5);
        double turn = random.nextDouble() * 6;
        round(s.x(), s.z(), 16, (x, z, dx, dz, far) -> {
            int ring = (int) Math.round(far);
            double luck = Edge.roll(x, z, 831);
            for (int d = 1; d < 13; d++) {
                air(x, y + d, z);
            }
            if (ring < 16 && luck < 0.93 || luck < 0.55) {
                base(x, y, z, ring > 14 ? TollBlocks.BRICKS : ring % 4 == 0 ? TollBlocks.SMOOTH : luck < 0.1 ? TollBlocks.CHIPPED : TollBlocks.TILE);
            } else {
                base(x, y, z, TollBlocks.MOSS);
                if (luck > 0.95) {
                    set(x, y + 1, z, luck > 0.97 ? TollBlocks.SPORER : TollBlocks.GRASS);
                }
            }
            if (ring <= 4) {
                set(x, y + 1, z, ring == 4 ? TollBlocks.SMOOTH : TollBlocks.TILE);
            }
        });
        for (int i = 0; i < pipes; i++) {
            double a = turn + i * 2 * Math.PI / pipes;
            int x = s.x() + (int) Math.round(Math.cos(a) * 12), z = s.z() + (int) Math.round(Math.sin(a) * 12), tall = random.nextInt(4) == 0 ? 2 : 4 + (i * 5) % 9;
            set(x, y + 1, z, TollBlocks.SMOOTH);
            for (int d = 2; d < 2 + tall; d++) {
                set(x, y + d, z, TollBlocks.PIPE);
            }
        }
        for (int side = -1; side <= 1; side += 2) { // рама с колоколом посередине
            for (int d = 2; d < 8; d++) {
                set(s.x() + side * 3, y + d, s.z(), TollBlocks.PIPE);
            }
        }
        for (int a = -4; a <= 4; a++) {
            set(s.x() + a, y + 8, s.z(), of(TollBlocks.BELL_LOG).setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        }
        hang(s.x(), y + 7, s.z(), 1, TollBlocks.LARGE_BELL);
    }

    /** Трубопровод древних: в трубе можно пройти, часть её рухнула. */
    private void conduit(TollSites.Site s, Random random) {
        boolean turned = random.nextBoolean();
        int half = 21 + random.nextInt(5), gap = random.nextInt(half) - half / 2, y = s.y() + 9 + random.nextInt(4);
        for (int u = -half; u <= half; u++) {
            boolean pier = Math.floorMod(u, 11) == 5, hoop = Math.floorMod(u, 11) == 0 || pier;
            for (int v = -5; v <= 5; v++) {
                int x = s.x() + (turned ? v : u), z = s.z() + (turned ? u : v);
                if (!in(x, y, z)) {
                    continue;
                }
                double worn = Edge.noise(x / 4.0, z / 4.0, 841);
                boolean away = Math.abs(u - gap) < 4 + 2 * worn;
                for (int d = -5; d <= 5; d++) {
                    double far = Math.hypot(v, d);
                    if (away || far > (hoop ? 4.6 : 3.7)) {
                        continue;
                    }
                    if (far < 2.7) {
                        air(x, y + d, z);
                    } else if (hoop || d < 2 || worn < 0.35) {
                        set(x, y + d, z, hoop ? TollBlocks.TILE : Edge.roll(x + d, z, 842) < 0.2 ? TollBlocks.CHIPPED : TollBlocks.BRICKS);
                    }
                }
                if (pier && Math.abs(v) <= 2 && !away) {
                    int floor = Toll.top(x, z);
                    for (int py = Math.min(floor, y - 4) - 3; py < y - 3; py++) {
                        set(x, py, z, Math.abs(v) == 2 ? TollBlocks.SMOOTH : TollBlocks.BRICKS);
                    }
                }
                if (away && Edge.roll(x, z, 843) > 0.6) { // обломки под проломом
                    int floor = Toll.top(x, z);
                    set(x, floor + 1, z, Edge.roll(x, z, 844) < 0.3 ? TollBlocks.TILE : TollBlocks.CHIPPED);
                }
            }
            if (Math.floorMod(u, 4) == 0 && Math.abs(u - gap) > 6) {
                int x = s.x() + (turned ? 1 : u), z = s.z() + (turned ? u : 1);
                if (Edge.roll(x, z, 845) > 0.45 && get(x, y - 3, z).isSolidRender(level, pos)) {
                    soft(x, y - 2, z, of(TollBlocks.SHROOM));
                }
            }
        }
    }

    /** Подземный круглый зал: круговая лестница, ход и купол с колоколами. */
    private void rotunda(TollSites.Site s, Random random) {
        Direction out = Direction.from2DDataValue(random.nextInt(4));
        int y = s.y(), deep = 14, floor = y - deep;
        double open = Math.atan2(out.getStepZ(), out.getStepX());
        round(s.x(), s.z(), 7, (x, z, dx, dz, far) -> { // колодец с лестницей
            double a = Math.atan2(dz, dx) - open, t = a / (2 * Math.PI) - Math.floor(a / (2 * Math.PI));
            int step = y - (int) Math.round((1 - t) * deep); // к выходу лестница приходит на самое дно
            for (int py = floor - 1; py <= y + 6; py++) {
                if (py == floor - 1 || far > 5.6 && py <= y) {
                    set(x, py, z, py == floor - 1 ? TollBlocks.TILE : py % 5 == 0 ? TollBlocks.TILE : TollBlocks.BRICKS);
                } else if (far > 5.6) {
                    if (py == y + 1 && Edge.roll(x, z, 851) < 0.6 && t > 0.12) {
                        set(x, py, z, TollBlocks.SMOOTH);
                    } else {
                        air(x, py, z);
                    }
                } else if (far > 2.6 && py <= step && py > step - 3) {
                    set(x, py, z, py == step ? TollBlocks.SMOOTH : TollBlocks.BRICKS);
                } else {
                    air(x, py, z);
                }
            }
        });
        int cx = s.x() + out.getStepX() * 20, cz = s.z() + out.getStepZ() * 20;
        round(cx, cz, 11, (x, z, dx, dz, far) -> {
            double arc = Math.sqrt(Math.max(0, 1 - far * far / 121)) * 10;
            for (int py = floor - 2; py <= floor + 11; py++) {
                double up = py - floor, dome = 3 + arc * 0.8;
                if (up < 0) {
                    int ring = (int) Math.round(far);
                    set(x, py, z, up == -2 ? TollBlocks.BRICKS : far < 2.6 ? TollBlocks.CRUMB : ring % 3 == 0 ? TollBlocks.SMOOTH : TollBlocks.TILE);
                } else if (far > 10 || up > dome) {
                    if (up <= dome + 1.6) {
                        set(x, py, z, py % 4 == 0 && far > 10 ? TollBlocks.TILE : TollBlocks.BRICKS);
                    }
                } else {
                    air(x, py, z);
                }
            }
            if (far < 2.6 && Edge.roll(x, z, 852) > 0.4) {
                set(x, floor, z, Edge.roll(x, z, 853) > 0.5 ? TollBlocks.SHROOM : TollBlocks.SPORER);
            }
        });
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) * Math.PI / 4;
            int x = cx + (int) Math.round(Math.cos(a) * 7.6), z = cz + (int) Math.round(Math.sin(a) * 7.6);
            for (int py = floor; py < floor + 9 && in(x, py, z) && get(x, py, z).isAir(); py++) {
                set(x, py, z, TollBlocks.PIPE);
            }
        }
        hang(cx, floor + 10, cz, 4, TollBlocks.LARGE_BELL);
        for (int i = 0; i < 4; i++) {
            Direction d = Direction.from2DDataValue(i);
            hang(cx + d.getStepX() * 4, floor + 10, cz + d.getStepZ() * 4, 3, TollBlocks.SMALL_BELL);
        }
        for (int i = 3; i < 11; i++) { // ход между колодцем и залом
            for (int w = -3; w <= 3; w++) {
                int x = s.x() + out.getStepX() * i + out.getStepZ() * w, z = s.z() + out.getStepZ() * i + out.getStepX() * w;
                for (int py = floor - 1; py <= floor + 5; py++) {
                    boolean wall = Math.abs(w) == 3 || py == floor + 5 || py == floor + 4 && Math.abs(w) == 2;
                    if (py == floor - 1) {
                        set(x, py, z, TollBlocks.TILE);
                    } else if (!wall) {
                        air(x, py, z);
                    } else if (i > 6) {
                        set(x, py, z, TollBlocks.BRICKS);
                    }
                }
            }
        }
    }

    /** Логово: два входа, ходы петляют и сходятся в камере с фарфоровыми осколками. */
    private void warren(TollSites.Site s, Random random) {
        double turn = random.nextDouble() * 6;
        double dx = s.x(), dy = s.y() - 13, dz = s.z();
        for (int side = 0; side < 2; side++) {
            double a = turn + side * Math.PI, sx = 0, sz = 0;
            int ground = 0;
            for (int k = 0; k < 12; k++) { // вход на суше и не сильно выше логова
                sx = s.x() + Math.cos(a) * 19;
                sz = s.z() + Math.sin(a) * 19;
                ground = Toll.top((int) sx, (int) sz);
                if (ground > Edge.SEA + 1 && ground < s.y() + 9) {
                    break;
                }
                a += 0.26;
            }
            for (int i = 0; i < 9; i++) {
                double q = a + (i - 4) * 0.4, far = 4.2 + random.nextDouble(), size = 1.2 + random.nextDouble() * 1.3;
                int px = (int) (sx + Math.cos(q) * far), pz = (int) (sz + Math.sin(q) * far);
                if (Math.abs(i - 4) > 1) {
                    lump(px, Toll.top(px, pz), pz, size);
                }
            }
            // ход закручен к логову: чем глубже, тем длиннее, уклон не круче шага
            double from = ground + 1.8, to = dy - 1.6, way = Math.max(24, (from - to) / 0.55), sweep = way / 12.5;
            int steps = (int) (way * 1.4);
            for (int i = 0; i <= steps; i++) {
                double t = i / (double) steps, q = a + sweep * t, far = 19 - 13.5 * t;
                burrow(dx + Math.cos(q) * far, from + (to - from) * t, dz + Math.sin(q) * far, 2.4 + 0.25 * Math.sin(i * 0.5), false);
            }
        }
        burrow(dx, dy, dz, 7.5, true);
    }

    private void lump(double cx, double cy, double cz, double r) {
        round((int) cx, (int) cz, 3, (x, z, dx, dz, far) -> {
            for (int y = (int) (cy - 3); y <= cy + 3; y++) {
                if (Math.hypot(far, y - cy) <= r) {
                    set(x, y, z, Edge.roll(x + y, z, 861) < 0.4 ? TollBlocks.CHIPPED : TollBlocks.HUMSTONE);
                }
            }
        });
    }

    private void burrow(double cx, double cy, double cz, double r, boolean den) {
        double skin = r + 1.3, flat = den ? 1.7 : 1;
        round((int) Math.round(cx), (int) Math.round(cz), (int) Math.ceil(skin) + 1, (x, z, a, b, unused) -> {
            for (int y = (int) (cy - skin - 1); y <= cy + skin + 1; y++) {
                double d = Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy) * flat * flat + (z - cz) * (z - cz));
                BlockState old = get(x, y, z);
                if (d > skin) {
                    continue;
                }
                if (d < r) {
                    air(x, y, z);
                    double luck = Edge.roll(x, z, 862);
                    if (den && luck > 0.8 && get(x, y - 1, z).is(TollBlocks.CRUMB.get())) {
                        set(x, y, z, luck > 0.93 ? TollBlocks.SHROOM : luck > 0.87 ? TollBlocks.SPORER : TollBlocks.GRASS);
                    }
                } else if (!old.isAir() && old.isSolidRender(level, pos)) {
                    double luck = Edge.roll(x * 3 + y, z, 863);
                    set(x, y, z, y < cy - r / flat * 0.45 ? den ? TollBlocks.CRUMB : TollBlocks.SILT : luck < 0.07 ? TollBlocks.COPPER_ORE : luck < 0.15 ? TollBlocks.PORCELAIN_ORE : luck < 0.45 ? TollBlocks.CHIPPED : TollBlocks.HUMSTONE);
                }
            }
        });
    }

    /** Упавший со свода каменный колокол: лежит на боку, внутри пусто. */
    private void fallen(TollSites.Site s, Random random) {
        double a = random.nextDouble() * 6.28, tilt = 0.12 + random.nextDouble() * 0.45, r = 9 + random.nextDouble() * 3.5, length = r * 2.1;
        double ax = Math.cos(a) * Math.cos(tilt), ay = -Math.sin(tilt), az = Math.sin(a) * Math.cos(tilt);
        double ox = s.x() - ax * length * 0.5, oy = s.y() + r * 0.55 - ay * length * 0.5, oz = s.z() - az * length * 0.5;
        round(s.x(), s.z(), 19, (x, z, dx, dz, unused) -> {
            for (int y = s.y() - 12; y < s.y() + 26; y++) {
                double px = x - ox, py = y - oy, pz = z - oz, along = px * ax + py * ay + pz * az, t = along / length;
                if (t < 0 || t > 1) {
                    continue;
                }
                double far = Math.sqrt(Math.max(0, px * px + py * py + pz * pz - along * along)), wide = r * Toll.bell(0.3 + 0.7 * t);
                boolean ring = t > 0.93 || Math.abs(t - 0.6) < 0.035;
                if (far > wide + (ring ? 0.9 : 0)) {
                    continue;
                }
                if (far < wide - 2 && t > 0.12) {
                    if (y > Toll.top(x, z)) {
                        air(x, y, z);
                    }
                } else if (Edge.noise(x / 3.5 + y * 0.3, z / 3.5, 871) < 0.62) {
                    set(x, y, z, ring ? TollBlocks.SMOOTH : Edge.roll(x + y * 5, z, 872) < 0.05 ? TollBlocks.COPPER_ORE : Edge.roll(x + y, z, 873) < 0.25 ? TollBlocks.CHIPPED : TollBlocks.HUMSTONE);
                }
            }
            int top = Toll.top(x, z);
            if (Edge.roll(x, z, 874) > 0.93 && get(x, top, z).is(TollBlocks.MOSS.get())) {
                soft(x, top + 1, z, of(Edge.roll(x, z, 875) > 0.5 ? TollBlocks.SHROOM : TollBlocks.SPORER));
            }
        });
    }
}
