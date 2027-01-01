package com.proxydeniqa.mechforge;

/** Чипы прошлых версий и граница боссов. Не зависит от Minecraft. Цены лежат в Price. */
public final class Upgrade {
    /** Сорта чипов: обычный, редкий, ядро. */
    public static final int GRADES = 3;
    public static final String[] NAMES = {"chip", "rare_chip", "core_chip"};
    /** С такого здоровья враг считается боссом: его не поднять, не прижать и не убить за секунды. */
    public static final float GREAT = 200;

    private Upgrade() {}
}
