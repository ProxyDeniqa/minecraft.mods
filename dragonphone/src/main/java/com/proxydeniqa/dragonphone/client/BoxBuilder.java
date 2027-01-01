package com.proxydeniqa.dragonphone.client;

/** Рисует бруски и листы с текстурой. Не зависит от Minecraft. */
abstract class BoxBuilder {
    /** Принимает четырёхугольник: 4 вершины xyz, 4 пары uv (0..1), нормаль, яркость и свечение 0..1. */
    public interface Sink {
        void quad(float[] xyz, float[] uv, float nx, float ny, float nz, float shade, float glow);
    }

    static final float TEX = 64F;
    static final float RAD = (float) (Math.PI / 180);

    private final Sink sink;
    private final float[] xyz = new float[12];
    private final float[] uv = new float[8];

    BoxBuilder(Sink sink) {

        this.sink = sink;
    }

    static float sin(float v) {
        return (float) Math.sin(v);
    }

    static float cos(float v) {
        return (float) Math.cos(v);
    }

    static float[] direction(float angle, float theta) {
        float c = cos(angle * RAD);
        return new float[] {c * cos(theta * RAD), sin(angle * RAD), c * sin(theta * RAD)};
    }

    static float[] across(float angle, float theta) {
        float s = -sin(angle * RAD);
        return new float[] {s * cos(theta * RAD), cos(angle * RAD), s * sin(theta * RAD)};
    }

    static float[] normal(float theta) {
        return new float[] {-sin(theta * RAD), 0, cos(theta * RAD)};
    }

    /** Поворачивает единичный вектор a в сторону перпендикулярного ему b. */
    static float[] tilt(float[] a, float[] b, float degrees) {
        float c = cos(degrees * RAD);
        float s = sin(degrees * RAD);
        return new float[] {a[0] * c + b[0] * s, a[1] * c + b[1] * s, a[2] * c + b[2] * s};
    }

    static float[] add(float[] p, float[] d, float k) {
        return new float[] {p[0] + d[0] * k, p[1] + d[1] * k, p[2] + d[2] * k};
    }

    /** Брусок от точки p вдоль d. Участок текстуры (u, v, uw, vh) в пикселях. */
    final void box(float[] p, float[] d, float[] w, float[] n, float length, float width, float thick,
            float u, float v, float uw, float vh, float shade, float glow, boolean closed) {
        // Один пиксель текстуры на пиксель модели: чешуя везде одного размера.
        uw = Math.min(uw, Math.max(1, (float) Math.ceil(width)));
        float vt = Math.min(vh, Math.max(1, (float) Math.ceil(thick)));
        float ut = Math.min(uw, Math.max(1, (float) Math.ceil(thick)));
        vh = Math.min(vh, Math.max(1, (float) Math.ceil(length)));
        float h = width / 2;
        float k = thick / 2;
        float[][] c = new float[8][];
        for (int i = 0; i < 8; i++) {
            float[] q = add(p, d, (i & 1) == 0 ? 0 : length);
            q = add(q, w, (i & 2) == 0 ? -h : h);
            c[i] = add(q, n, (i & 4) == 0 ? -k : k);
        }
        face(c[0], c[2], c[3], c[1], n, -1, u, v, u + uw, v + vh, shade, glow);
        face(c[4], c[6], c[7], c[5], n, 1, u, v, u + uw, v + vh, shade, glow);
        face(c[0], c[4], c[5], c[1], w, -1, u, v, u + ut, v + vh, shade * 0.95F, glow);
        face(c[2], c[6], c[7], c[3], w, 1, u, v, u + ut, v + vh, shade * 0.95F, glow);
        if (closed) { // у перьев корень спрятан, лишнюю грань не рисуем
            face(c[0], c[2], c[6], c[4], d, -1, u, v, u + uw, v + vt, shade, glow);
        }
        face(c[1], c[3], c[7], c[5], d, 1, u, v, u + uw, v + vt, shade * 0.92F, glow);
    }

    final void face(float[] a, float[] b, float[] c, float[] d, float[] n, int sign,
            float u0, float v0, float u1, float v1, float shade, float glow) {
        put(0, a, u0 + 0.02F, v0 + 0.02F);
        put(1, b, u1 - 0.02F, v0 + 0.02F);
        put(2, c, u1 - 0.02F, v1 - 0.02F);
        put(3, d, u0 + 0.02F, v1 - 0.02F);
        sink.quad(xyz, uv, n[0] * sign , n[1] * sign, n[2] * sign, shade, glow);
    }

    final void put(int i, float[] p, float u, float v) {
        xyz[i * 3] = p[0] ;
        xyz[i * 3 + 1] = p[1];
        xyz[i * 3 + 2] = p[2];
        uv[i * 2] = u / TEX;
        uv[i * 2 + 1] = v / TEX;
    }

    /** Свободный четырёхугольник с нормалью по его форме, повёрнутой в сторону facing. */
    final void sheet(float[] a, float[] b, float[] c, float[] d, float[] facing,
            float u0, float v0, float u1, float v1, float shade, float glow) {
        float ex = c[0] - a[0];
        float ey = c[1] - a[1];
        float ez = c[2] - a[2];
        float fx = d[0] - b[0];
        float fy = d[1] - b[1];
        float fz = d[2] - b[2];
        float[] n = {ey * fz - ez * fy, ez * fx - ex * fz, ex * fy - ey * fx};
        float length = (float) Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
        if (length < 1.0E-4F) {
            return;
        }
        float sign = n[0] * facing[0] + n[1] * facing[1] + n[2] * facing[2] < 0 ? -1 / length : 1 / length;
        n[0] *= sign;
        n[1] *= sign;
        n[2] *= sign;
        face(a, b, c, d, n, 1, u0, v0, u1, v1, shade, glow);
    }
}
