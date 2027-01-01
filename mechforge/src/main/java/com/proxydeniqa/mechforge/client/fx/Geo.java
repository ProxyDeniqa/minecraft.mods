package com.proxydeniqa.mechforge.client.fx;

/** Общие векторы и оси моделей. Не зависит от Minecraft. */
final class Geo {
    static final float[] X = {1, 0, 0};
    static final float[] Y = {0, 1, 0};
    static final float[] Z = {0, 0, 1};
    static final float PI = (float) Math.PI;
    static final float RAD = PI / 180;

    /** Направление в плоскости крыла: angle 0 = в сторону, 90 = назад; theta поднимает крыло. */
    static float[] span(int s, float angle, float theta) {
        float c = cos(angle * RAD);
        return new float[] {s * c * cos(theta * RAD), -c * sin(theta * RAD), sin(angle * RAD)};
    }

    static float[] chord(int s, float angle, float theta) {
        float c = -sin(angle * RAD);
        return new float[] {s * c * cos(theta * RAD), -c * sin(theta * RAD), cos(angle * RAD)};
    }

    static float[] top(int s, float theta) {
        return new float[] {-s * sin(theta * RAD), -cos(theta * RAD), 0};
    }

    static float[] forward(float yaw, float up) {
        return new float[] {sin(yaw * RAD) * cos(up * RAD), -sin(up * RAD), -cos(yaw * RAD) * cos(up * RAD)};
    }

    static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    static float[] blend(float[] a, float[] b, float ka, float kb) {
        return new float[] {a[0] * ka + b[0] * kb, a[1] * ka + b[1] * kb, a[2] * ka + b[2] * kb};
    }

    static float[] blendPoint(float[] a, float[] b, float t) {
        return blend(a, b, 1 - t, t);
    }

    /** Поперечный вектор. Для пары (вправо, вперёд) смотрит вниз. */
    static float[] cross(float[] a, float[] b) {
        return new float[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    static float[] unit(float[] a) {
        float k = 1 / (float) Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
        return new float[] {a[0] * k, a[1] * k, a[2] * k};
    }

    static float sin(float v) {
        return (float) Math.sin(v);
    }

    static float cos(float v) {
        return (float) Math.cos(v);
    }

    static float[] add(float[] p, float[] d, float k) {
        return new float[] {p[0] + d[0] * k, p[1] + d[1] * k, p[2] + d[2] * k};
    }

    /** Неровная дрожь от мощности. */
    static float shiver(float time, int seed) {
        return sin(time * 7.3F + seed) + 0.6F * sin(time * 12.7F + seed * 2.1F) + 0.4F * sin(time * 19.1F + seed * 3.7F);
    }

    private Geo() {}
}
