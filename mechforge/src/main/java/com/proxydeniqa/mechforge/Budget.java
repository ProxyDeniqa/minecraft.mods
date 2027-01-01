package com.proxydeniqa.mechforge;

/** Сколько один робот может снять боссу: запас копится понемногу, поэтому бой длится не меньше 30 секунд. Не зависит от Minecraft. */
public final class Budget {
    private int foe = Integer.MIN_VALUE;
    private int seen;
    private float left;

    /** Самый большой удар, который сейчас пройдёт. dragon - удар по телу дракона Края: игра режет его до четверти плюс единица. */
    public float most(int target, float health, int tick, boolean dragon) {
        float top = health * MechTuning.BOSS_BURST;
        if (target != foe) {
            foe = target;
            left = top;
        } else {
            left = Math.min(top, left + (tick - seen) * health * MechTuning.BOSS_PACE / 20);
        }
        seen = tick;
        return !dragon ? left : left > 1.25F ? (left - 1) * 4 : left / 1.25F;
    }

    public void took(float dealt) {
        left = Math.max(0, left - dealt);
    }
}
