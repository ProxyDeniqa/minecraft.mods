package com.proxydeniqa.mechforge.client.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Обломки блоков и искры: летят, кувыркаются, отскакивают. Не зависит от Minecraft. */
public final class Chips {
    private static final int MAX_CHUNKS = 380;
    private static final int MAX_SPARKS = 500;

    /** Лёгкая графика: вдвое меньше дыма и искр, молнии без веток. Ставит Quality. */
    public static boolean light;

    public interface Solid {
        boolean at(double x, double y, double z);
    }

    public static final class Chip {
        public double x;
        public double y;
        public double z;
        public double xo;
        public double yo;
        public double zo;
        public double vx;
        public double vy;
        public double vz;
        public float size;
        public float spin;
        public float turn;
        /** Для обломка - номер блока, для искры - цвет. */
        public int what;
        /** Цвет искры. */
        public float[] tint;
        public int age;
        public int life;

        public double x(float t) {
            return xo + (x - xo) * t;
        }

        public double y(float t) {
            return yo + (y - yo) * t;
        }

        public double z(float t) {
            return zo + (z - zo) * t;
        }

        /** Обломок в конце жизни сжимается. */
        public float size(float t) {
            return size * Math.min(1, (life - age - t) / 8F);
        }
    }

    public final List<Chip> chunks = new ArrayList<>();
    public final List<Chip> sparks = new ArrayList<>();
    /** Цвет новых искр: задаёт FxScene.ink. */
    public float[] tint = {1, 0.16F, 0.72F};
    private final Random random = new Random(5);

    private double spread() {
        return random.nextDouble() * 2 - 1;
    }

    /** Выбивает куски блока навстречу лучу. push - направление наружу. */
    public void shatter(double x, double y, double z, int block, double px, double py, double pz, int count, double force) {
        for (int i = 0; i < count && chunks.size() < (light ? MAX_CHUNKS / 3 : MAX_CHUNKS); i++) {
            Chip c = make(chunks, x + spread() * 0.35, y + spread() * 0.35, z + spread() * 0.35, block);
            double k = force * (0.35 + random.nextDouble() * 0.9);
            c.vx = px * k + spread() * force * 0.7;
            c.vy = py * k + spread() * force * 0.5 + force * 0.75;
            c.vz = pz * k + spread() * force * 0.7;
            c.size = 0.16F + random.nextFloat() * 0.34F;
            c.spin = (random.nextFloat() - 0.5F) * 1.1F;
            c.life = 32 + random.nextInt(26);
        }
    }

    public void spray(double x, double y, double z, double px, double py, double pz, int count, double force, int kind) {
        count = light ? (count + 1) / 2 : count;
        for (int i = 0; i < count && sparks.size() < (light ? MAX_SPARKS / 3 : MAX_SPARKS); i++) {
            Chip c = make(sparks, x + spread() * 0.2, y + spread() * 0.2, z + spread() * 0.2, kind < 0 ? random.nextInt(2) : kind);
            double k = force * (0.3 + random.nextDouble());
            c.vx = (px + spread() * 0.9) * k;
            c.vy = (py + spread() * 0.9) * k + force * 0.2;
            c.vz = (pz + spread() * 0.9) * k;
            c.size = 0.05F + random.nextFloat() * 0.07F;
            c.life = 9 + random.nextInt(18);
            c.tint = tint;
        }
    }

    private static Chip make(List<Chip> list, double x, double y, double z, int what) {
        Chip c = new Chip();
        c.x = c.xo = x;
        c.y = c.yo = y;
        c.z = c.zo = z;
        c.what = what;
        list.add(c);
        return c;
    }

    public void tick(Solid solid) {
        move(chunks, solid, 0.055, 0.985);
        move(sparks, null, 0.03, 0.94);
    }

    private static void move(List<Chip> list, Solid solid, double weight, double drag) {
        list.removeIf(c -> {
            c.xo = c.x;
            c.yo = c.y;
            c.zo = c.z;
            c.vy -= weight;
            c.vx *= drag;
            c.vy *= drag;
            c.vz *= drag;
            c.turn += c.spin;
            if (solid != null && c.vy < 0 && solid.at(c.x, c.y + c.vy - c.size / 2, c.z) && !solid.at(c.x, c.y, c.z)) {
                c.vy *= -0.38;
                c.vx *= 0.6;
                c.vz *= 0.6;
                c.spin *= 0.5F;
            }
            c.x += c.vx;
            c.y += c.vy;
            c.z += c.vz;
            return ++c.age >= c.life;
        });
    }

    public void clear() {
        chunks.clear();
        sparks.clear();
    }
}
