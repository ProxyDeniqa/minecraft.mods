package com.gigacreeper.entity;

/** Состояния босса. Число синхронизируется клиенту и выбирает анимацию. */
public final class BossState {
    public static final int IDLE = 0;
    public static final int THROW = 1;
    public static final int FAN = 2;
    public static final int PUNCH = 3;
    public static final int LEAP = 4;
    public static final int SLAM = 5;
    public static final int REGROW = 6;
    public static final int TRANSITION = 7;
    public static final int COMBO = 8;
    public static final int CLEAVE = 9;
    public static final int BACKSTAB = 10;
    public static final int SUMMON = 11;
    public static final int SWORD_THROW = 12;
    public static final int FINALE = 13;

    private BossState() {}
}
