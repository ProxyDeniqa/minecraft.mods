package com.proxydeniqa.mechforge.client.fx;

/** Грани раскалённых блоков для шейдера molten. Жар плавно переходит между соседями. Не зависит от Minecraft. */
public final class MeltGeometry {
    public interface World {
        /** Жар блока 0..1. */
        float heat(int x, int y, int z);

        /** Закрывает ли блок соседнюю грань целиком. */
        boolean solid(int x, int y, int z);
    }

    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    /** Чуть больше блока, чтобы поверхности не мерцали. */
    private static final float OUT = 0.004F;

    public static void block(int x, int y, int z, double[] camera, World world, FxMesh out) {
        for (int[] n : SIDES) {
            if (world.solid(x + n[0], y + n[1], z + n[2])) {
                continue;
            }
            int start = out.size;
            float peak = 0;
            for (int i = 0; i < 4; i++) {
                int a = i == 1 || i == 2 ? 1 : 0;
                int b = i >= 2 ? 1 : 0;
                int cx = n[0] != 0 ? (n[0] + 1) / 2 : a;
                int cy = n[1] != 0 ? (n[1] + 1) / 2 : b;
                int cz = n[2] != 0 ? (n[2] + 1) / 2 : n[0] != 0 ? a : b;
                float heat = corner(world, x + cx, y + cy, z + cz);
                peak = Math.max(peak, heat);
                out.vertex((float) (x + cx - camera[0]) + n[0] * OUT, (float) (y + cy - camera[1]) + n[1] * OUT, (float) (z + cz - camera[2]) + n[2] * OUT,
                        a, b, n[0] * 0.5F + 0.5F, n[1] * 0.5F + 0.5F, n[2] * 0.5F + 0.5F, heat);
            }
            if (peak < 0.012F) {
                out.size = start; // холодную грань не рисуем
            }
        }
    }

    /** Средний жар твёрдых блоков вокруг угла. */
    private static float corner(World world, int x, int y, int z) {
        float sum = 0;
        int count = 0;
        for (int i = 0; i < 8; i++) {
            int bx = x - (i & 1);
            int by = y - (i >> 1 & 1);
            int bz = z - (i >> 2 & 1);
            if (world.solid(bx, by, bz)) {
                sum += world.heat(bx, by, bz);
                count++;
            }
        }
        return count == 0 ? 0 : sum / count;
    }

    private MeltGeometry() {}
}
