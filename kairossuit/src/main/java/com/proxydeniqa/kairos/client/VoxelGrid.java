package com.proxydeniqa.kairos.client;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Деталь брони из кубиков размером в пиксель. Соседние кубики прячут общие грани, одинаковые грани склеены в большие,
 * поэтому толстая броня стоит недорого. Не зависит от Minecraft.
 */
final class VoxelGrid {
    static final int EMPTY = 0;
    /** Внутри тела: не рисуется, но закрывает соседей. */
    static final int FILL = -1;

    static final int[][] SIDES = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
    /** Для каждой стороны: ось нормали и две оси грани. */
    static final int[][] AXES = {{0, 2, 1}, {0, 2, 1}, {1, 0, 2}, {1, 0, 2}, {2, 0, 1}, {2, 0, 1}};

    static final class Voxel {
        int x;
        int y;
        int z;
        int material;
        /** Номер кубика за каждой гранью: -1 пусто, -2 тело, иначе индекс. */
        final int[] next = new int[6];
        float noise;
    }

    /** Склеенная грань: side, координаты угла, размеры по двум осям. */
    record Face(int side, int x, int y, int z, int w, int h, int material, float shade) {}

    final int x0;
    final int y0;
    final int z0;
    final int nx;
    final int ny;
    final int nz;
    private final int[] cells;
    Voxel[] voxels;
    Face[] faces;

    VoxelGrid(int x0, int y0, int z0, int x1, int y1, int z1) {
        this.x0 = x0;
        this.y0 = y0;
        this.z0 = z0;
        nx = x1 - x0;
        ny = y1 - y0;
        nz = z1 - z0;
        cells = new int[nx * ny * nz];
    }

    private boolean inside(int x, int y, int z) {
        return x >= x0 && y >= y0 && z >= z0 && x < x0 + nx && y < y0 + ny && z < z0 + nz;
    }

    private int index(int x, int y, int z) {
        return ((y - y0) * nz + z - z0) * nx + x - x0;
    }

    int get(int x, int y, int z) {
        return inside(x, y, z) ? cells[index(x, y, z)] : EMPTY;
    }

    void set(int x, int y, int z, int material) {
        if (inside(x, y, z)) {
            cells[index(x, y, z)] = material;
        }
    }

    /** Заполняет коробку, правые границы не входят. */
    void box(int xa, int ya, int za, int xb, int yb, int zb, int material) {
        for (int x = Math.min(xa, xb); x < Math.max(xa, xb); x++) {
            for (int y = ya; y < yb; y++) {
                for (int z = za; z < zb; z++) {
                    set(x, y, z, material);
                }
            }
        }
    }

    /** Перекрашивает только то, что уже есть. */
    void paint(int xa, int ya, int za, int xb, int yb, int zb, int material) {
        for (int x = Math.min(xa, xb); x < Math.max(xa, xb); x++) {
            for (int y = ya; y < yb; y++) {
                for (int z = za; z < zb; z++) {
                    if (get(x, y, z) > 0) {
                        set(x, y, z, material);
                    }
                }
            }
        }
    }

    VoxelGrid bake() {
        int[] number = new int[cells.length];
        Arrays.fill(number, -1);
        List<Voxel> list = new ArrayList<>();
        for (int y = y0; y < y0 + ny; y++) {
            for (int z = z0; z < z0 + nz; z++) {
                for (int x = x0; x < x0 + nx; x++) {
                    int m = get(x, y, z);
                    if (m <= 0) {
                        continue;
                    }
                    Voxel v = new Voxel();
                    v.x = x;
                    v.y = y;
                    v.z = z;
                    v.material = m;
                    v.noise = noise(x, y, z);
                    number[index(x, y, z)] = list.size();
                    list.add(v);
                }
            }
        }
        for (Voxel v : list) {
            for (int s = 0; s < 6; s++) {
                int x = v.x + SIDES[s][0];
                int y = v.y + SIDES[s][1];
                int z = v.z + SIDES[s][2];
                int m = get(x, y, z);
                v.next[s] = m == FILL ? -2 : m == EMPTY ? -1 : number[index(x, y, z)];
            }
        }
        voxels = list.toArray(new Voxel[0]);
        faces = glue();
        return this;
    }

    private Face[] glue() {
        List<Face> out = new ArrayList<>();
        int[] low = {x0, y0, z0};
        int[] size = {nx, ny, nz};
        int[] p = new int[3];
        for (int s = 0; s < 6; s++) {
            int n = AXES[s][0];
            int a = AXES[s][1];
            int b = AXES[s][2];
            for (int k = 0; k < size[n]; k++) {
                long[] kind = new long[size[a] * size[b]];
                for (int j = 0; j < size[b]; j++) {
                    for (int i = 0; i < size[a]; i++) {
                        p[n] = low[n] + k;
                        p[a] = low[a] + i;
                        p[b] = low[b] + j;
                        int m = get(p[0], p[1], p[2]);
                        if (m > 0 && get(p[0] + SIDES[s][0], p[1] + SIDES[s][1], p[2] + SIDES[s][2]) == EMPTY) {
                            kind[j * size[a] + i] = m * 1000L + Math.round(shade(p[0], p[1], p[2], s) * 100);
                        }
                    }
                }
                for (int j = 0; j < size[b]; j++) {
                    for (int i = 0; i < size[a]; i++) {
                        long m = kind[j * size[a] + i];
                        if (m == 0) {
                            continue;
                        }
                        // Участок текстуры 8 на 8, дальше него грань не тянем.
                        int maxW = 8 - Math.floorMod(low[a] + i, 8);
                        int maxH = 8 - Math.floorMod(low[b] + j, 8);
                        int w = 1;
                        while (w < maxW && i + w < size[a] && kind[j * size[a] + i + w] == m) {
                            w++;
                        }
                        int h = 1;
                        grow:
                        while (h < maxH && j + h < size[b]) {
                            for (int q = 0; q < w; q++) {
                                if (kind[(j + h) * size[a] + i + q] != m) {
                                    break grow;
                                }
                            }
                            h++;
                        }
                        for (int g = 0; g < h; g++) {
                            Arrays.fill(kind, (j + g) * size[a] + i, (j + g) * size[a] + i + w, 0);
                        }
                        p[n] = low[n] + k;
                        p[a] = low[a] + i;
                        p[b] = low[b] + j;
                        out.add(new Face(s, p[0], p[1], p[2], w, h, (int) (m / 1000), (m % 1000) / 100F));
                    }
                }
            }
        }
        return out.toArray(new Face[0]);
    }

    /** Тень в углах и светлая кромка на рёбрах: из-за них плиты читаются объёмными. */
    float shade(int x, int y, int z, int s) {
        int[] d = SIDES[s];
        int a = AXES[s][1];
        int b = AXES[s][2];
        int walls = 0;
        int edges = 0;
        for (int i = 0; i < 4; i++) {
            int[] o = new int[3];
            o[i < 2 ? a : b] = i % 2 == 0 ? -1 : 1;
            if (get(x + d[0] + o[0], y + d[1] + o[1], z + d[2] + o[2]) != EMPTY) {
                walls++;
            } else if (get(x + o[0], y + o[1], z + o[2]) == EMPTY) {
                edges++;
            }
        }
        return walls > 0 ? 0.80F - 0.08F * Math.min(2, walls) : edges > 0 ? 1 : 0.90F;
    }

    static float noise(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1440662683;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 1023) / 1023F;
    }
}
