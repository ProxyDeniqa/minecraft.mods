package com.proxydeniqa.deepwell.land;

import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Ставит деревья и приметные места. Пишет только внутри своих границ, поэтому большое место спокойно собирается по кускам из разных чанков. */
class Works {
    static final BlockState AIR = Blocks.AIR.defaultBlockState();
    final WorldGenLevel level;
    final int x0, z0, x1, z1;
    final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    Works(WorldGenLevel level, int x0, int z0, int x1, int z1) {
        this.level = level;
        this.x0 = x0;
        this.z0 = z0;
        this.x1 = x1;
        this.z1 = z1;
    }

    boolean in(int x, int y, int z) {
        return x >= x0 && x <= x1 && z >= z0 && z <= z1 && y > 1 && y < Edge.HEIGHT;
    }

    BlockState get(int x, int y, int z) {
        return in(x, y, z) ? level.getBlockState(pos.set(x, y, z)) : AIR;
    }

    void set(int x, int y, int z, BlockState state) {
        if (in(x, y, z)) {
            level.setBlock(pos.set(x, y, z), state, 2);
        }
    }

    void set(int x, int y, int z, java.util.function.Supplier<? extends Block> block) {
        set(x, y, z, block.get().defaultBlockState());
    }

    /** Только на пустое место. */
    void soft(int x, int y, int z, BlockState state) {
        if (in(x, y, z) && level.isEmptyBlock(pos.set(x, y, z))) {
            level.setBlock(pos, state, 2);
        }
    }

    void air(int x, int y, int z) {
        set(x, y, z, AIR);
    }

    /** Полосы в породе: ветер выдувает слой за слоем. */
    static BlockState strata(int x, int y, int z) {
        int k = Math.floorMod(y + (int) (2.4 * Math.sin(x * 0.031 + z * 0.017) + 1.5 * Math.sin(z * 0.043)), 23);
        return (k == 3 || k == 4 || k == 14 ? EdgeBlocks.CHIPPED : k == 9 ? EdgeBlocks.SMOOTH : EdgeBlocks.WINDSTONE).get().defaultBlockState();
    }

    // ---------- деревья ----------

    /** Парусное дерево. Ветер дует в +X: ствол клонится туда же, полотнища надуты. */
    void sail(int x, int y, int z, int h, int seed) {
        Random random = new Random(seed);
        double phase = random.nextDouble() * 6;
        int thick = h > 34 ? 3 : h > 18 ? 2 : 1;
        BlockState log = EdgeBlocks.SAIL_LOG.get().defaultBlockState(), yard = EdgeBlocks.YARD.get().defaultBlockState();
        double[][] p = new double[h * 2 + 1][];
        for (int i = 0; i <= h * 2; i++) {
            double t = i / (h * 2.0);
            p[i] = new double[] {x + h * 0.28 * Math.pow(t, 2.1) - h * 0.05 * Math.sin(t * Math.PI), y + h * t, z + Math.sin(t * 4 + phase) * 0.8};
            int wide = t < 0.3 ? thick : t < 0.6 ? Math.min(2, thick) : 1;
            for (int a = 0; a < wide; a++) {
                for (int b = 0; b < wide; b++) {
                    set((int) Math.round(p[i][0]) + a, (int) Math.round(p[i][1]), (int) Math.round(p[i][2]) + b, log);
                }
            }
        }
        if (thick > 1) { // корни
            int e = thick;
            int[][] roots = {{-1, 0}, {e, e - 1}, {0, -1}, {e - 1, e}, {-1, e - 1}, {e, 0}};
            for (int i = 0; i < roots.length; i++) {
                for (int d = -4; d <= (i % 3) * (e - 1); d++) {
                    set(x + roots[i][0], y + d, z + roots[i][1], log);
                }
            }
        }
        for (int a = 0; a < thick; a++) {
            for (int b = 0; b < thick; b++) {
                for (int d = -4; d < 0; d++) {
                    set(x + a, y + d, z + b, log);
                }
            }
        }
        double[][] sails = h > 34 ? new double[][] {{0.99, 0.16, 0.12, 0}, {0.88, 0.30, 0.17, 0}, {0.73, 0.44, 0.21, 0}, {0.54, 0.52, 0.22, 1}}
                : h > 18 ? new double[][] {{0.98, 0.26, 0.18, 0}, {0.80, 0.48, 0.25, 0}, {0.55, 0.66, 0.28, 1}} : new double[][] {{0.97, 0.42, 0.30, 0}, {0.67, 0.66, 0.34, 0}};
        for (int k = 0; k < sails.length; k++) {
            double[] at = p[(int) (sails[k][0] * h * 2)];
            int wide = Math.max(2, (int) (h * sails[k][1] / 2)), high = Math.max(4, (int) (h * sails[k][2]));
            int yy = (int) Math.round(at[1]), xx = (int) Math.round(at[0]) + (sails[k][3] > 0 && thick > 1 ? 2 : 1), zz = (int) Math.round(at[2]);
            for (int i = -wide; i <= wide; i++) {
                set(xx, yy, zz + i, yard);
            }
            for (int i = -wide; i <= wide; i++) {
                double u = i / (wide + 0.5);
                int n = (int) Math.round(high * (1 - 0.55 * Math.pow(Math.abs(u), 1.7))) + (Math.floorMod(i + k, 3) == 0 ? 1 : 0);
                for (int j = 0; j < n; j++) {
                    double a = belly(j / (double) high, high, u), b = belly((j + 1) / (double) high, high, u);
                    double lo = Math.round(Math.min(a, b) * 4) / 4.0, hi = Math.max(lo, Math.round(Math.max(a, b) * 4) / 4.0 - 0.25) + 0.25;
                    for (int c = (int) lo; c < (int) Math.ceil(hi); c++) {
                        int from = (int) (Math.max(0, lo - c) * 4), to = (int) (Math.min(1, hi - c) * 4);
                        if (to > from) {
                            soft(xx + c, yy - 1 - j, zz + i, EdgeBlocks.CLOTH.get().defaultBlockState().setValue(EdgeBlocks.Cloth.FROM, from).setValue(EdgeBlocks.Cloth.TO, to).setValue(EdgeBlocks.Cloth.HEM, j == n - 1));
                        }
                    }
                }
            }
        }
    }

    /** Насколько ткань вынесло ветром на доле высоты v. */
    private static double belly(double v, int high, double u) {
        return 0.3 + Math.min(high > 9 ? 3.6 : 2.6, high * 0.34) * Math.sin(Math.PI * Math.min(1, 0.04 + 0.8 * v)) * (1 - u * u * 0.75);
    }

    /** Узловник: низкий, стелется по ветру. */
    void knot(int x, int y, int z, int seed) {
        Random random = new Random(seed);
        double px = x, py = y, pz = z;
        int n = 5 + random.nextInt(3);
        int[][] nodes = new int[n + 1][];
        BlockState up = EdgeBlocks.KNOT_LOG.get().defaultBlockState(), along = up.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int i = 0; i <= n; i++) {
            nodes[i] = new int[] {(int) Math.round(px), (int) Math.round(py), (int) Math.round(pz)};
            if (i < n) {
                set(nodes[i][0], nodes[i][1], nodes[i][2], i < 2 ? up : along);
            }
            if (i < 2) {
                px += 0.35;
                py += 1;
            } else {
                px += 1;
                py += 0.35 * (i % 2);
                pz += 0.5 * (random.nextInt(3) - 1);
            }
        }
        set(x, y - 1, z, up);
        BlockState leaf = EdgeBlocks.KNOT_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true).setValue(LeavesBlock.DISTANCE, 1);
        for (int i = 2; i <= n; i++) {
            double r = 1.5 + 0.4 * random.nextInt(3);
            for (int a = -2; a <= 2; a++) {
                for (int b = -1; b <= 3; b++) {
                    for (int c = -2; c <= 2; c++) {
                        if (a * a * 0.6 + (b - 0.6) * (b - 0.6) * 2.2 + c * c * 0.8 < r * r * 0.75 * (0.7 + 0.4 * random.nextDouble())) {
                            soft(nodes[i][0] + a, nodes[i][1] + b, nodes[i][2] + c, leaf);
                        }
                    }
                }
            }
        }
    }

    // ---------- приметные места ----------

    void site(Sites.Site s) {
        Random random = new Random(s.seed());
        switch (s.kind()) {
            case GIANT -> sail(s.x(), s.y() + 1, s.z(), 40 + random.nextInt(11), s.seed());
            case ARCH -> arch(s, random);
            case GATE -> gate(s, random);
            case WINCH -> winch(s, random);
            case HALL -> hall(s, random);
            case BURROW -> burrow(s, random);
            case STACK -> stack(s, random);
            case GROVE -> {
                for (int i = 0; i < 11; i++) {
                    double a = i * 2.4, d = 3 + i * 1.15;
                    int x = s.x() + (int) (Math.cos(a) * d), z = s.z() + (int) (Math.sin(a) * d), y = Edge.top(x, z);
                    if (y > Edge.SEA) {
                        knot(x, y + 1, z, random.nextInt());
                    }
                }
            }
        }
    }

    /** Каменная арка, которую выточил ветер. */
    private void arch(Sites.Site s, Random random) {
        double a = random.nextDouble() * Math.PI, c = Math.cos(a), n = Math.sin(a), wide = 11 + random.nextInt(8), high = 13 + random.nextInt(11), thick = 2.6 + random.nextDouble() * 1.8;
        for (int x = Math.max(x0, s.x() - 26); x <= Math.min(x1, s.x() + 26); x++) {
            for (int z = Math.max(z0, s.z() - 26); z <= Math.min(z1, s.z() + 26); z++) {
                double u = (x - s.x()) * c + (z - s.z()) * n, v = (z - s.z()) * c - (x - s.x()) * n;
                if (Math.abs(v) > 9 || Math.abs(u) > wide + 8) {
                    continue;
                }
                for (int y = -12; y < high + 6; y++) {
                    double up = Math.max(0, y), t = thick * (1 + 0.9 * Math.exp(-up / 4)) + 1.1 * Math.sin(y * 0.55 + u * 0.12);
                    double off = (Math.hypot(u / wide, up / high) - 1) * Math.min(wide, high);
                    if (Math.hypot(off, v) < t) {
                        set(x, s.y() + y, z, strata(x, s.y() + y, z));
                    }
                }
            }
        }
    }

    void base(int x, int y, int z, java.util.function.Supplier<? extends Block> block) {
        for (int d = 0; d < 14 && (d == 0 || !get(x, y - d, z).isSolidRender(level, pos)); d++) {
            set(x, y - d, z, block);
        }
    }

    /** Две колоннады и мощёная дорога между ними. */
    private void gate(Sites.Site s, Random random) {
        boolean turned = random.nextBoolean();
        int count = 3 + random.nextInt(3), high = 8 + random.nextInt(5), y = s.y();
        boolean[][] whole = new boolean[2][count];
        int[][] tall = new int[2][count];
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < count; i++) {
                whole[side][i] = random.nextInt(3) > 0;
                tall[side][i] = whole[side][i] ? high : 1 + random.nextInt(high - 2);
            }
        }
        int length = (count - 1) * 5;
        for (int u = -3; u <= length + 3; u++) {
            for (int v = -7; v <= 7; v++) {
                int x = s.x() + (turned ? v : u - length / 2), z = s.z() + (turned ? u - length / 2 : v);
                if (!in(x, y, z)) {
                    continue;
                }
                double luck = Edge.roll(x, z, 301);
                boolean rim = u == -3 || u == length + 3 || Math.abs(v) == 7;
                if (luck < (rim ? 0.6 : 0.88)) {
                    base(x, y, z, rim || luck < 0.12 ? EdgeBlocks.BRICKS : EdgeBlocks.PLATE);
                }
                for (int d = 1; d < high + 6; d++) {
                    air(x, y + d, z);
                }
                if (Math.abs(v) == 5 && u >= 0 && u <= length) {
                    int side = v < 0 ? 0 : 1, i = u / 5;
                    if (u % 5 == 0) {
                        base(x, y, z, EdgeBlocks.BRICKS);
                        for (int d = 1; d <= tall[side][i]; d++) {
                            set(x, y + d, z, EdgeBlocks.COLUMN);
                        }
                        if (whole[side][i]) {
                            set(x, y + high + 1, z, EdgeBlocks.PLATE);
                        }
                    } else if (whole[side][i] && whole[side][i + 1]) {
                        set(x, y + high + 1, z, EdgeBlocks.PLATE);
                    } else if (luck > 0.8) {
                        set(x, y + 1, z, EdgeBlocks.CHIPPED);
                    }
                } else if (luck > 0.95 && !rim) {
                    set(x, y + 1, z, luck > 0.975 ? EdgeBlocks.BUDS : EdgeBlocks.PLUME);
                    base(x, y, z, EdgeBlocks.FELT);
                }
            }
        }
    }

    /** Башня лебёдки: стрела с барабаном и цепью. */
    private void winch(Sites.Site s, Random random) {
        int high = 15 + random.nextInt(9), y = s.y();
        Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(net.minecraft.util.RandomSource.create(s.seed()));
        for (int a = -4; a <= 4; a++) {
            for (int b = -4; b <= 4; b++) {
                int x = s.x() + a, z = s.z() + b, far = Math.max(Math.abs(a), Math.abs(b));
                if (!in(x, y, z) || far == 4 && Edge.roll(x, z, 302) < 0.35) {
                    continue;
                }
                base(x, y, z, far == 4 ? EdgeBlocks.CHIPPED : EdgeBlocks.BRICKS);
                if (far == 4) {
                    continue;
                }
                boolean corner = Math.abs(a) == 3 && Math.abs(b) == 3;
                int top = corner ? high + 2 : high - (int) (6 * Math.max(0, Edge.noise(x / 2.7, z / 2.7, s.seed())) + 2 * Edge.roll(x, z, 303));
                for (int d = 1; d < high + 8; d++) {
                    if (far == 3 && d <= top) {
                        boolean hole = d < 4 && (a * out.getStepX() + b * out.getStepZ() == -3) && Math.abs(a * out.getStepZ() + b * out.getStepX()) < 2;
                        boolean window = d % 6 == 4 && (a == 0 || b == 0);
                        if (hole) {
                            air(x, y + d, z);
                        } else if (corner) {
                            set(x, y + d, z, EdgeBlocks.COLUMN);
                        } else if (window) {
                            BlockState bars = EdgeBlocks.GRATE.get().defaultBlockState();
                            set(x, y + d, z, a == 0 ? bars.setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true) : bars.setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true));
                        } else {
                            set(x, y + d, z, d % 6 == 0 ? EdgeBlocks.PLATE : EdgeBlocks.BRICKS);
                        }
                    } else if (far < 3 && d % 6 == 0 && d < high - 1 && !(a == 0 && b * out.getStepX() + a == 2 || out.getStepX() == 0 && b == 0 && a == 2) && Edge.roll(x + d, z, 304) < 0.85) {
                        set(x, y + d, z, EdgeBlocks.SMOOTH);
                    } else {
                        air(x, y + d, z);
                    }
                }
            }
        }
        // лаз по вьюну вдоль стены
        Direction wall = out.getStepX() == 0 ? Direction.EAST : Direction.SOUTH;
        int vx = s.x() + wall.getStepX() * 2, vz = s.z() + wall.getStepZ() * 2;
        for (int d = 1; d < high - 4; d++) {
            if (d % 6 == 4) {
                set(vx + wall.getStepX(), y + d, vz + wall.getStepZ(), EdgeBlocks.BRICKS);
            }
            set(vx, y + d, vz, EdgeBlocks.VINE.get().defaultBlockState().setValue(LadderBlock.FACING, wall.getOpposite()));
        }
        // стрела
        int beam = y + high + 1;
        BlockState log = EdgeBlocks.KNOT_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, out.getAxis());
        for (int i = -3; i <= 11; i++) {
            set(s.x() + out.getStepX() * i, beam, s.z() + out.getStepZ() * i, log);
        }
        for (int i = -1; i <= 1; i++) {
            BlockState drum = EdgeBlocks.DRUM.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, out.getClockWise().getAxis());
            set(s.x() + out.getClockWise().getStepX() * i, beam + 1, s.z() + out.getClockWise().getStepZ() * i, drum);
        }
        int cx = s.x() + out.getStepX() * 10, cz = s.z() + out.getStepZ() * 10, low = Math.max(y + 3, Edge.top(cx, cz) + 3);
        for (int i = beam - 1; i > low; i--) {
            set(cx, i, cz, Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y));
        }
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                set(cx + a, low, cz + b, a == 0 && b == 0 ? EdgeBlocks.DRUM.get().defaultBlockState() : EdgeBlocks.YARD.get().defaultBlockState());
            }
        }
        for (int a = -3; a <= 3; a += 6) { // опоры колонн под стрелой
            set(s.x() + out.getStepX() * a, beam - 1, s.z() + out.getStepZ() * a, EdgeBlocks.PLATE);
        }
    }

    /** Подземный зал: лестница вниз и комната с колоннами. */
    private void hall(Sites.Site s, Random random) {
        Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(net.minecraft.util.RandomSource.create(s.seed())), r = d.getClockWise();
        int deep = 11, y = s.y();
        BlockState stair = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BLOCK).get(com.proxydeniqa.deepwell.DeepwellMod.id("windstone_bricks_stairs")).defaultBlockState().setValue(StairBlock.FACING, d.getOpposite());
        for (int i = -2; i <= deep; i++) {
            int fy = y - Math.max(0, i);
            for (int w = -3; w <= 3; w++) {
                int x = s.x() + d.getStepX() * i + r.getStepX() * w, z = s.z() + d.getStepZ() * i + r.getStepZ() * w;
                if (Math.abs(w) == 3) {
                    for (int h = -1; h <= (i < 4 ? 1 : 6); h++) {
                        base(x, fy + h, z, EdgeBlocks.BRICKS);
                    }
                    continue;
                }
                base(x, fy - 1, z, EdgeBlocks.BRICKS);
                set(x, fy, z, i < 0 ? EdgeBlocks.PLATE.get().defaultBlockState() : stair);
                for (int h = 1; h <= (i < 5 ? 14 : 5); h++) {
                    air(x, fy + h, z);
                }
                if (i >= 5) {
                    set(x, fy + 6, z, EdgeBlocks.BRICKS);
                }
            }
        }
        for (int w = -3; w <= 3; w++) { // портал над входом
            for (int h = 0; h <= 7; h++) {
                boolean post = Math.abs(w) == 3;
                if (post || h >= 6) {
                    set(s.x() + d.getStepX() * 4 + r.getStepX() * w, y - 1 + h, s.z() + d.getStepZ() * 4 + r.getStepZ() * w, post ? EdgeBlocks.COLUMN : EdgeBlocks.PLATE);
                }
            }
        }
        int fy = y - deep - 1;
        for (int i = 0; i <= 16; i++) {
            for (int w = -8; w <= 8; w++) {
                int x = s.x() + d.getStepX() * (deep + 1 + i) + r.getStepX() * w, z = s.z() + d.getStepZ() * (deep + 1 + i) + r.getStepZ() * w;
                if (!in(x, fy, z)) {
                    continue;
                }
                boolean wall = i == 0 || i == 16 || Math.abs(w) == 8, door = i == 0 && Math.abs(w) < 3;
                double luck = Edge.roll(x, z, 305);
                set(x, fy, z, luck < 0.75 ? EdgeBlocks.PLATE : EdgeBlocks.CHIPPED);
                set(x, fy - 1, z, EdgeBlocks.BRICKS);
                for (int h = 1; h <= 8; h++) {
                    if (h == 8) {
                        set(x, fy + h, z, EdgeBlocks.SMOOTH);
                    } else if (wall && !(door && h < 7)) {
                        set(x, fy + h, z, h == 4 ? EdgeBlocks.PLATE : EdgeBlocks.BRICKS);
                    } else if (!wall && Math.abs(w) == 4 && i % 4 == 0) {
                        set(x, fy + h, z, EdgeBlocks.COLUMN);
                    } else {
                        air(x, fy + h, z);
                    }
                }
                if (!wall && Math.abs(w) > 5 && luck > 0.72) {
                    set(x, fy, z, EdgeBlocks.CLAY);
                    set(x, fy + 1, z, luck > 0.86 ? EdgeBlocks.BUDS : EdgeBlocks.PLUME);
                }
                if (i >= 11 && i <= 13 && Math.abs(w) < 2) {
                    set(x, fy + 1, z, i == 12 && w == 0 ? EdgeBlocks.DRUM.get().defaultBlockState() : EdgeBlocks.PLATE.get().defaultBlockState());
                }
            }
        }
    }

    /** Нора: ход вниз и круглая камера, в стенах блестит слюда. */
    private void burrow(Sites.Site s, Random random) {
        double a = random.nextDouble() * Math.PI * 2, bend = (random.nextDouble() - 0.5) * 0.09;
        double x = s.x(), y = s.y() + 2, z = s.z();
        for (int i = 0; i < 11; i++) { // камни у входа
            double q = a + Math.PI + (i - 5) * 0.42, far = 4 + random.nextDouble() * 1.6;
            int px = (int) (x + Math.cos(q) * far * (i > 1 && i < 9 ? 1.25 : 1)), pz = (int) (z + Math.sin(q) * far);
            if (i < 3 || i > 7) {
                ball(px, Edge.top(px, pz), pz, 1.6 + random.nextDouble() * 1.4, false);
            }
        }
        for (int i = 0; i < 24; i++) {
            ball(x, y, z, i < 23 ? 2.7 + 0.4 * Math.sin(i * 0.9) : 6.5, true);
            a += bend;
            x += Math.cos(a);
            z += Math.sin(a);
            y -= i < 4 ? 0.75 : 0.62;
        }
    }

    private void ball(double cx, double cy, double cz, double r, boolean hollow) {
        double out = hollow ? r + 1.3 : r;
        for (int x = (int) Math.max(x0, cx - out - 1); x <= Math.min(x1, cx + out + 1); x++) {
            for (int z = (int) Math.max(z0, cz - out - 1); z <= Math.min(z1, cz + out + 1); z++) {
                for (int y = (int) (cy - out - 1); y <= cy + out + 1; y++) {
                    double d = Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy) * (hollow && r > 5 ? 1.9 : 1) + (z - cz) * (z - cz));
                    if (d > out) {
                        continue;
                    }
                    if (!hollow) {
                        set(x, y, z, Edge.roll(x + y, z, 306) < 0.4 ? EdgeBlocks.CHIPPED : EdgeBlocks.WINDSTONE);
                    } else if (d < r) {
                        air(x, y, z);
                        if (r > 5 && Edge.roll(x, z, 307) > 0.84 && get(x, y - 1, z).is(EdgeBlocks.CLAY.get())) {
                            set(x, y, z, EdgeBlocks.BUDS);
                        }
                    } else if (!get(x, y, z).isAir() && !get(x, y, z).is(EdgeBlocks.BUDS.get())) {
                        double luck = Edge.roll(x * 3 + y, z, 308);
                        if (y < cy - r * 0.4) {
                            set(x, y, z, EdgeBlocks.CLAY);
                        } else {
                            set(x, y, z, luck < 0.13 ? EdgeBlocks.MICA_ORE : luck < 0.5 ? EdgeBlocks.CHIPPED : EdgeBlocks.WINDSTONE);
                        }
                    }
                }
            }
        }
    }

    /** Странный камень: валуны стоят друг на друге и не падают. */
    private void stack(Sites.Site s, Random random) {
        double x = s.x(), z = s.z(), y = s.y() - 1;
        int count = 4 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            double wide = i % 2 == 0 ? 6.4 - i * 0.7 : 2.6, high = i % 2 == 0 ? wide * 0.62 : 2.4;
            y += high * 0.8;
            for (int px = (int) Math.max(x0, x - wide - 1); px <= Math.min(x1, x + wide + 1); px++) {
                for (int pz = (int) Math.max(z0, z - wide - 1); pz <= Math.min(z1, z + wide + 1); pz++) {
                    for (int py = (int) (y - high - 1); py <= y + high + 1; py++) {
                        double q = Math.pow((px - x) / wide, 2) + Math.pow((py - y) / high, 2) + Math.pow((pz - z) / wide, 2);
                        if (q < 1 + 0.12 * Math.sin(px * 1.1 + py * 0.7)) {
                            set(px, py, pz, strata(px, py, pz));
                        }
                    }
                }
            }
            y += high * 0.8;
            x += (random.nextDouble() - 0.5) * 2.4;
            z += (random.nextDouble() - 0.5) * 2.4;
        }
        for (int i = 0; i < 26; i++) {
            double a = i * 2.4, d = 5 + i * 0.22;
            int px = s.x() + (int) (Math.cos(a) * d), pz = s.z() + (int) (Math.sin(a) * d), py = Edge.top(px, pz) + 1;
            if (get(px, py - 1, pz).is(EdgeBlocks.FELT.get())) {
                soft(px, py, pz, EdgeBlocks.BUDS.get().defaultBlockState());
            }
        }
    }
}
