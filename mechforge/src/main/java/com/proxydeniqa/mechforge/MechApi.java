package com.proxydeniqa.mechforge;

import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Для других модов, например порталов. Имена и параметры не менять: на них опирается чужой код. */
public final class MechApi {
    /**
     * Зовёт титана в любом измерении. lord - босс в три фазы с сердцем и трофеями, иначе бродячий.
     * clan - имя файла из robots/titans ("abyss", "ice"...), null = по биому. null в ответ - не хватило места.
     */
    @Nullable
    public static Mob spawnTitan(ServerLevel level, Vec3 at, boolean lord, @Nullable String clan) {
        return Wilds.summon(level, at, lord, clan);
    }

    /** Сидит ли игрок в кабине робота. */
    public static boolean pilots(Player player) {
        return player.getVehicle() instanceof Mech mech && mech.getControllingPassenger() == player;
    }

    /**
     * Заправляет робота, хозяин не важен. Возвращает, сколько запаса влезло: 0 - бак полный или это не робот.
     * spark - показать искры на груди.
     */
    public static float charge(net.minecraft.world.entity.Entity robot, float amount, boolean spark) {
        if (!(robot instanceof Mech mech) || mech instanceof Titan || mech.level().isClientSide) {
            return 0;
        }
        float took = mech.fillUp(amount);
        if (took > 0 && spark) {
            mech.show(MechNetwork.FX_WELD, mech.chest(), new Vec3(0, 0.6, 0), 1);
        }
        return took;
    }

    /** Сжечь запас: экономный мотор тратит меньше, в творческом режиме бак не пустеет. */
    public static void burn(net.minecraft.world.entity.Entity robot, float amount) {
        if (robot instanceof Mech mech && !mech.level().isClientSide && amount > 0) {
            mech.spend(amount);
        }
    }

    /** Насколько полон бак, 0..1. */
    public static float fuel(net.minecraft.world.entity.Entity robot) {
        return robot instanceof Mech mech ? mech.energy() / mech.build().energy() : 0;
    }

    /** Висит ли робот на своём крюке: в это время его скорость лучше не трогать. */
    public static boolean hangs(net.minecraft.world.entity.Entity robot) {
        return robot instanceof Mech mech && mech.hook().carries();
    }

    private MechApi() {}
}
