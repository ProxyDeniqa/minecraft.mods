package com.gigacreeper;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Файл config/gigacreeper-common.toml */
public final class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue HEALTH = B
            .comment("Здоровье босса (максимум игры 1024)").defineInRange("health", 600.0D, 20.0D, 1024.0D);
    public static final ModConfigSpec.DoubleValue HEALTH_PER_PLAYER = B
            .comment("Прибавка здоровья за каждого игрока сверх первого, 0.5 = +50%").defineInRange("healthPerExtraPlayer", 0.5D, 0.0D, 5.0D);
    public static final ModConfigSpec.DoubleValue DAMAGE = B
            .comment("Множитель урона ударов босса").defineInRange("damageMultiplier", 1.0D, 0.1D, 10.0D);
    public static final ModConfigSpec.DoubleValue FINAL_DAMAGE = B
            .comment("Урон финального взрыва в центре, до брони").defineInRange("finalBlastDamage", 80.0D, 0.0D, 1000.0D);
    public static final ModConfigSpec.DoubleValue FINAL_RADIUS = B
            .comment("Радиус финального взрыва в блоках").defineInRange("finalBlastRadius", 22.0D, 4.0D, 48.0D);
    public static final ModConfigSpec.IntValue MAX_MINIS = B
            .comment("Сколько мелких криперов может быть одновременно").defineInRange("maxMiniCreepers", 10, 0, 40);
    public static final ModConfigSpec.BooleanValue BREAK_BLOCKS = B
            .comment("Ломают ли взрывы боя блоки").define("explosionsBreakBlocks", false);

    public static final ModConfigSpec SPEC = B.build();

    private Config() {}
}
