package com.proxydeniqa.deepwell.client;

/** Каким воздух слоя выглядит и звучит. Новый слой = новая строка. Не зависит от Minecraft. */
record Mood(
        /** Цвет воздуха и цвет тумана, который лежит на дне. */
        float[] air, float[] mist,
        float density, float mistDensity, float mistHigh,
        /** Цвет и сила света из расщелины. */
        float[] sun, float sunPower,
        /** Цвет каменного свода. */
        float[] rock,
        float wind,
        /** Доли пылинок: листья, споры. Остальное - пыль. */
        float leaves, float spores,
        float hum, float breeze, float pitch,
        /** Обычный туман игры для лёгкой графики: где кончается видимость. */
        float far,
        /** Насколько темнее сам мир: 1 = как в игре. */
        float dim) {

    private static final Mood[] ALL = {
            new Mood(new float[] {1.16F, 1.22F, 1.1F}, new float[] {1.3F, 1.36F, 1.24F}, 0.0025F, 0.03F, 5, new float[] {1, 0.88F, 0.62F}, 1, new float[] {0.53F, 0.5F, 0.42F}, 0.9F, 0.35F, 0, 0.25F, 0.7F, 1, 400, 1),
            new Mood(new float[] {0.60F, 0.50F, 0.51F}, new float[] {0.86F, 0.66F, 0.65F}, 0.0026F, 0.016F, 4.5F, new float[] {1, 0.74F, 0.64F}, 0.85F, new float[] {0.30F, 0.262F, 0.278F}, 0.22F, 0, 0.55F, 0.6F, 0.18F, 0.8F, 260, 1)};

    /** Слои считаются с единицы. */
    static Mood of(int layer) {
        return ALL[Math.max(0, Math.min(ALL.length, layer) - 1)];
    }
}
