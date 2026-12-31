package com.newyear;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue ALWAYS_SNOW = B.comment("Во время зимы снег идёт постоянно (иначе по обычной погоде)").define("alwaysSnow", true);
    public static final ModConfigSpec.BooleanValue ACCUMULATE = B.comment("Снег ложится на землю и растёт в сугробы").define("snowAccumulates", true);
    public static final ModConfigSpec.IntValue LAYERS = B.comment("Обычная высота снега в слоях, у стен наметает больше").defineInRange("maxLayers", 3, 1, 7);
    public static final ModConfigSpec.IntValue BLIZZARD_LAYERS = B.comment("Высота снега в метель").defineInRange("maxLayersBlizzard", 5, 1, 7);
    public static final ModConfigSpec.IntValue SPEED = B.comment("Сколько клеток вокруг каждого игрока проверять за тик. Меньше: легче серверу, снег растёт медленнее").defineInRange("columnsPerTick", 5, 0, 64);
    public static final ModConfigSpec.IntValue RADIUS = B.comment("Радиус вокруг игрока, где копится снег").defineInRange("radius", 64, 8, 128);
    public static final ModConfigSpec.BooleanValue FREEZE_WATER = B.comment("Замерзает ли вода в тёплых биомах").define("freezeWater", false);
    public static final ModConfigSpec.BooleanValue BLIZZARDS = B.comment("Бывают ли метели").define("blizzards", true);
    public static final ModConfigSpec.IntValue BLIZZARD_PAUSE = B.comment("Среднее время между метелями, минут").defineInRange("blizzardPauseMinutes", 25, 2, 600);
    public static final ModConfigSpec.IntValue BLIZZARD_LENGTH = B.comment("Длина метели, секунд").defineInRange("blizzardSeconds", 150, 20, 1800);
    public static final ModConfigSpec.BooleanValue MOROZ = B.comment("Приходит ли Дед Мороз по ночам").define("dedMoroz", true);
    public static final ModConfigSpec.ConfigValue<String> ZONE = B.comment("Часовой пояс для полуночи, например Europe/Warsaw, Europe/Kyiv, Europe/Moscow").define("timezone", "Europe/Warsaw");
    public static final ModConfigSpec.BooleanValue MIDNIGHT = B.comment("Обратный отсчёт и салют в полночь 31 декабря по настоящему времени").define("midnightShow", true);
    public static final ModConfigSpec.BooleanValue NIGHT = B.comment("Включить ночь в игре на время салюта").define("nightForMidnight", true);
    public static final ModConfigSpec SPEC = B.build();

    private Config() {}
}
