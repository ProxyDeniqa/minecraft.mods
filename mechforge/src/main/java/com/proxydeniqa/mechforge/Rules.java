package com.proxydeniqa.mechforge;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Настройки сервера: config/mechforge-common.toml. */
public final class Rules {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    static final ModConfigSpec.IntValue WORLD_RANGE = BUILDER
            .comment("How far from the world spawn lairs, wrecks and roaming titans may appear, in blocks. Keep it a little smaller than your world. The world border is respected as well.")
            .defineInRange("world_range", 1950, 200, 1000000);
    static final ModConfigSpec.BooleanValue ANIMALS = BUILDER
            .comment("Animals run away from walking robots. Tamed, leashed and named animals never do.")
            .define("animals_flee", true);
    static final ModConfigSpec SPEC = BUILDER.build();

    private Rules() {}
}
