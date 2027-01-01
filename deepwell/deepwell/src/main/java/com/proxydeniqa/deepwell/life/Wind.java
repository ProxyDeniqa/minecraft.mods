package com.proxydeniqa.deepwell.life;

/** Ветер: ровный поток и порывы, которые бегут по нему волной. Одинаков у сервера и клиента. Не зависит от Minecraft. */
public final class Wind {
    /** Блоков в тик: {по X, по Z}. force - сила слоя 0..1. */
    public static double[] at(double x, double z, double time, float force) {
        double angle = 0.6 * Math.sin(time * 0.0007) + 0.3 * Math.sin(time * 0.0019 + 2);
        double cx = Math.cos(angle), cz = Math.sin(angle);
        double speed = force * (0.03 + 0.2 * gust(x, z, time));
        return new double[] {cx * speed, cz * speed};
    }

    /** Порыв 0..1: приходит, держится секунду-две, уходит. */
    public static double gust(double x, double z, double time) {
        double wave = Math.sin(time * 0.021 - (x + z * 0.4) * 0.045) + 0.6 * Math.sin(time * 0.0083 - x * 0.02 + 1.7);
        return Math.max(0, Math.min(1, (wave - 0.55) / 0.9));
    }

    private Wind() {}
}
