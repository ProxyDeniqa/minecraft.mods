package com.proxydeniqa.deepwell.life;

/**
 * Характер вида. Новый зверь = новая строка здесь и файл тела в assets/deepwell/bodies. Не зависит от Minecraft.
 * Дальности в блоках, всё остальное 0..1.
 */
public record Nature(
        String name,
        boolean hunter,
        /** Дальность зрения (0 = слепой) и половина угла обзора в градусах. */
        float sight, float angle,
        /** Во сколько раз слух острее обычного и дальность нюха. */
        float ears, float nose,
        float courage, float curiosity,
        /** Насколько не любит яркий свет. */
        float shy,
        /** Живёт стаей: предупреждает своих криком. */
        boolean pack,
        /** Насколько далеко уходит от дома и насколько быстро хочет есть (в час игры). */
        float range, float appetite,
        /** Во сколько раз быстрее ходит, когда бежит. */
        float run,
        float weight) {

    /** Камнеед: броненосец, грызёт стены. Мирный, стадный, видит плохо, зато чует. */
    public static final Nature GNAWER = new Nature("gnawer", false, 16, 75, 0.8F, 7, 0.45F, 0.5F, 0.3F, true, 28, 0.5F, 1.7F, 2.2F);
    /** Слепень: хищник без глаз, идёт на звук. */
    public static final Nature LISTENER = new Nature("listener", true, 0, 0, 1.6F, 5, 0.85F, 0.8F, 0, false, 48, 0.35F, 2.1F, 1.6F);
}
