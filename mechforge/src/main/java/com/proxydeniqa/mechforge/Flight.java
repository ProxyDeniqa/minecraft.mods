package com.proxydeniqa.mechforge;

/**
 * Полёт ракеты: сервер решает, куда попала, клиент рисует. Считают одинаково, поэтому след и взрыв совпадают.
 * Не зависит от Minecraft.
 */
public final class Flight {
    public static final int LIFE = 90;

    public final double[] at;
    public final double[] way;
    public int age;

    public Flight(double[] at, double[] way) {
        this.at = at.clone();
        this.way = way.clone();
    }

    /** Сначала выскакивает по инерции, потом разгоняется и всё круче доворачивает на цель. */
    public void step(double[] goal) {
        age++;
        double x = goal[0] - at[0];
        double y = goal[1] - at[1];
        double z = goal[2] - at[2];
        double far = Math.max(1.0E-6, Math.sqrt(x * x + y * y + z * z));
        double fast = Math.min(1.7, 0.45 + 0.055 * age);
        double turn = age < 6 ? 0.02 : Math.min(0.85, 0.05 + 0.022 * (age - 6) + (far < 7 ? 0.35 : 0));
        way[0] += (x / far * fast - way[0]) * turn;
        way[1] += (y / far * fast - way[1]) * turn;
        way[2] += (z / far * fast - way[2]) * turn;
        double now = Math.sqrt(way[0] * way[0] + way[1] * way[1] + way[2] * way[2]);
        double k = Math.min(1, far / Math.max(1.0E-6, now)); // цель не перелетает
        for (int i = 0; i < 3; i++) {
            at[i] += way[i] * k;
        }
    }

    public double far(double[] goal) {
        double x = goal[0] - at[0];
        double y = goal[1] - at[1];
        double z = goal[2] - at[2];
        return Math.sqrt(x * x + y * y + z * z);
    }
}
