package com.proxydeniqa.mechforge.client.fx;

/** Список вершин для своих шейдеров: x y z, u v, r g b a. Четыре вершины на грань. */
public final class FxMesh {
    public static final int STRIDE = 9;
    public float[] data = new float[STRIDE * 4 * 256];
    public int size;

    public void clear() {
        size = 0;
    }

    public int vertices() {
        return size / STRIDE;
    }

    public void vertex(float x, float y, float z, float u, float v, float r, float g, float b, float a) {
        if (size + STRIDE > data.length) {
            data = java.util.Arrays.copyOf(data, data.length * 2);
        }
        data[size++] = x;
        data[size++] = y;
        data[size++] = z;
        data[size++] = u;
        data[size++] = v;
        data[size++] = r;
        data[size++] = g;
        data[size++] = b;
        data[size++] = a;
    }
}
