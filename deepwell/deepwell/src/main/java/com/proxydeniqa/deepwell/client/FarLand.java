package com.proxydeniqa.deepwell.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.proxydeniqa.deepwell.land.Edge;
import com.proxydeniqa.deepwell.land.Sites;
import com.proxydeniqa.deepwell.land.Toll;
import com.proxydeniqa.deepwell.land.TollSites;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import net.minecraft.Util;
import net.minecraft.client.renderer.texture.DynamicTexture;

/** Карта всей земли слоя: цвет и высота. По ней шейдер рисует землю там, где чанки ещё не загружены. Середина карты - середина земли слоя. Считается один раз, в стороне от игры, около секунды. */
@SuppressWarnings("unchecked")
final class FarLand {
    static final int SIZE = 1024;
    /** Блоков в одной точке карты. */
    static final int STEP = 2;
    private static final CompletableFuture<int[]>[] WORK = new CompletableFuture[2];
    private static final DynamicTexture[] READY = new DynamicTexture[2];
    /** Цвет воды издалека. */
    private static final int[] SEA = {0x86B3A6, 0x4A4450};

    static float sea(int layer, int channel) {
        return (SEA[Math.max(0, Math.min(1, layer - 1))] >> 16 - channel * 8 & 255) / 255F;
    }

    /** Номер текстуры или 0, пока карта не готова. */
    static int texture(int layer) {
        int k = layer - 1;
        DynamicTexture texture = READY[k];
        CompletableFuture<int[]> work = WORK[k];
        if (texture != null) {
            return texture.getId();
        }
        if (work == null) {
            work = WORK[k] = CompletableFuture.supplyAsync(layer == 1 ? FarLand::draw : FarLand::toll, Util.backgroundExecutor());
        }
        if (work.isDone() && !work.isCompletedExceptionally()) {
            NativeImage image = new NativeImage(SIZE, SIZE, false);
            int[] map = work.join();
            for (int i = 0; i < map.length; i++) {
                image.setPixelRGBA(i % SIZE, i / SIZE, map[i]);
            }
            texture = READY[k] = new DynamicTexture(image);
            texture.setFilter(true, false);
            texture.upload();
        }
        return texture == null ? 0 : texture.getId();
    }

    private static int[] draw() {
        double[] high = new double[SIZE * SIZE];
        IntStream.range(0, SIZE).parallel().forEach(j -> {
            for (int i = 0; i < SIZE; i++) {
                high[j * SIZE + i] = Edge.ground((i - SIZE / 2 + 0.5) * STEP, (j - SIZE / 2 + 0.5) * STEP);
            }
        });
        int[] map = new int[SIZE * SIZE];
        for (int j = 0; j < SIZE; j++) {
            for (int i = 0; i < SIZE; i++) {
                double x = (i - SIZE / 2 + 0.5) * STEP, z = (j - SIZE / 2 + 0.5) * STEP, h = high[j * SIZE + i];
                double dx = high[j * SIZE + Math.min(SIZE - 1, i + 1)] - high[j * SIZE + Math.max(0, i - 1)], dz = high[Math.min(SIZE - 1, j + 1) * SIZE + i] - high[Math.max(0, j - 1) * SIZE + i];
                double steep = Math.max(Math.abs(dx), Math.abs(dz)), shade = 1 - Math.max(-0.22, Math.min(0.3, dx * 0.03 + dz * 0.05)), luck = Edge.roll(i, j, 501);
                int color;
                if (h < 20) {
                    color = 0x2A2622;
                } else if (h < Edge.SEA) {
                    color = 0x86B3A6;
                    h = Edge.SEA;
                    shade = 1;
                } else if (h < Edge.SEA + 2) {
                    color = 0xD6C5A0;
                } else if (steep > 5.5) {
                    color = 0xB5AB95;
                } else {
                    color = 0x9BAC90;
                    double woods = Edge.woods(x, z);
                    if (luck < 0.02 + 0.16 * Math.max(0, Math.min(1, woods * 3))) { // верхушки парусов
                        color = 0xDCCDAA;
                        h += 9 + 14 * Edge.roll(i, j, 502);
                    } else if (luck > 0.985) {
                        color = 0x6F8160;
                        h += 4;
                    }
                }
                map[j * SIZE + i] = pack(color, shade, h);
            }
        }
        for (Sites.Site site : Sites.near(-1000, -1000, 1000, 1000, 0)) { // крупное видно издалека
            int tall = switch (site.kind()) {
                case GIANT -> 42;
                case ARCH, WINCH -> 20;
                case STACK -> 17;
                default -> 0;
            };
            if (tall > 0) {
                int i = site.x() / STEP + SIZE / 2, j = site.z() / STEP + SIZE / 2;
                for (int k = 0; k < 4; k++) {
                    map[(j + k / 2) * SIZE + i + k % 2] = pack(0xD2C5A6, 1, site.y() + tall);
                }
            }
        }
        return map;
    }

    /** Насколько земля слоя 2 темнее своих красок: то же число, что в свете слоя (DeepClient). */
    private static final double GLOOM = 0.72;

    private static int[] toll() {
        double[] high = new double[SIZE * SIZE];
        IntStream.range(0, SIZE).parallel().forEach(j -> {
            for (int i = 0; i < SIZE; i++) {
                high[j * SIZE + i] = Toll.ground((i - SIZE / 2 + 0.5) * STEP + Toll.MID_X, (j - SIZE / 2 + 0.5) * STEP + Toll.MID_Z);
            }
        });
        int[] map = new int[SIZE * SIZE];
        for (int j = 0; j < SIZE; j++) {
            for (int i = 0; i < SIZE; i++) {
                double x = (i - SIZE / 2 + 0.5) * STEP + Toll.MID_X, z = (j - SIZE / 2 + 0.5) * STEP + Toll.MID_Z, h = high[j * SIZE + i];
                double dx = high[j * SIZE + Math.min(SIZE - 1, i + 1)] - high[j * SIZE + Math.max(0, i - 1)], dz = high[Math.min(SIZE - 1, j + 1) * SIZE + i] - high[Math.max(0, j - 1) * SIZE + i];
                double steep = Math.max(Math.abs(dx), Math.abs(dz)), shade = GLOOM * (1 - Math.max(-0.25, Math.min(0.34, dx * 0.035 + dz * 0.055)));
                int color;
                if (h < Edge.SEA) {
                    color = SEA[1];
                    h = Edge.SEA;
                    shade = 1;
                } else if (h < Edge.SEA + 2) {
                    color = 0xCDBDB9;
                } else if (steep > 5.2) {
                    color = 0x4C4951;
                } else {
                    color = 0x524A4A;
                }
                map[j * SIZE + i] = pack(color, shade, h);
            }
        }
        // Колокольные деревья на своих настоящих местах. Крона - коралловые точки на CANOPY выше земли: шейдер рисует их висящими, а посередине ствол.
        for (int[] tree : Toll.forest()) {
            int i = Math.floorDiv(tree[0] - Toll.MID_X, STEP) + SIZE / 2, j = Math.floorDiv(tree[1] - Toll.MID_Z, STEP) + SIZE / 2;
            crown(map, i, j, Toll.ground(tree[0], tree[1]), tree[2], tree[2] > 28 ? 3 : 2);
        }
        for (TollSites.Site site : TollSites.near(Toll.MID_X - 1000, Toll.MID_Z - 1000, Toll.MID_X + 1000, Toll.MID_Z + 1000, 0)) {
            int tall = switch (site.kind()) {
                case ORGAN -> 18;
                case BELFRY -> 26;
                case FALLEN -> 14;
                default -> 0;
            };
            if (site.kind() == TollSites.Kind.GIANT) {
                crown(map, (site.x() - Toll.MID_X) / STEP + SIZE / 2, (site.z() - Toll.MID_Z) / STEP + SIZE / 2, site.y() + 14, 34, 5);
            }
            if (tall > 0) {
                int i = (site.x() - Toll.MID_X) / STEP + SIZE / 2, j = (site.z() - Toll.MID_Z) / STEP + SIZE / 2;
                for (int k = 0; k < 9; k++) {
                    map[(j + k / 3) * SIZE + i + k % 3] = pack(0x3A383F, 0.9, site.y() + tall - k % 2 * 5);
                }
            }
        }
        return map;
    }

    /** Столько же в air_mix.fsh. */
    private static final int CANOPY = 24;

    private static void crown(int[] map, int i, int j, double ground, int tall, int r) {
        int wide = 1 + r / 4, at = r > 2 ? r - 1 : 1;
        for (int k = 0; k < 4; k++) { // четыре чаши вокруг ствола, одна иногда пропадает
            if (Edge.roll(i, j, 512 + k) > 0.2) {
                patch(map, i + (k % 2 == 0 ? at + 1 : -at - wide), j + (k / 2 == 0 ? at : -at - wide), wide + 1, pack(0xD08F8C, 0.9, ground + CANOPY));
            }
        }
        patch(map, i, j, wide, pack(0x2A282E, 1, ground + tall));
    }

    private static void patch(int[] map, int i, int j, int size, int value) {
        for (int k = 0; k < size * size; k++) {
            int x = i + k / size, z = j + k % size;
            if (x >= 0 && z >= 0 && x < SIZE && z < SIZE) {
                map[z * SIZE + x] = value;
            }
        }
    }

    private static int pack(int color, double shade, double high) {
        int r = (int) Math.min(255, (color >> 16 & 255) * shade), g = (int) Math.min(255, (color >> 8 & 255) * shade), b = (int) Math.min(255, (color & 255) * shade);
        return Math.max(0, Math.min(255, (int) high)) << 24 | b << 16 | g << 8 | r;
    }

    private FarLand() {}
}
