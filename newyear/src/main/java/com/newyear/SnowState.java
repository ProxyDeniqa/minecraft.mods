package com.newyear;

/** Идёт ли зима. Читает и сервер, и клиент: клиент получает значение пакетом. */
public final class SnowState {
    public static volatile boolean winter, blizzard;

    private SnowState() {}
}
