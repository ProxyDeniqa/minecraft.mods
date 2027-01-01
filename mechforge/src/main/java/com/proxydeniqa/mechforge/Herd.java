package com.proxydeniqa.mechforge;

import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;

/** Животные пугаются робота: от шага отходят, от прыжка и рёва бегут. Приручённых, с именем и на поводке не трогает. */
final class Herd {
    /** Больше стольких за раз не считаем: на ферме может стоять сотня. */
    private static final int MOST = 12;

    static void scare(Mech mech, double radius, double pace) {
        if (!Rules.ANIMALS.get()) {
            return;
        }
        int left = MOST;
        for (Animal animal : mech.level().getEntitiesOfClass(Animal.class, mech.getBoundingBox().inflate(radius, 6, radius), Herd::wary)) {
            if (left-- <= 0) {
                return;
            }
            Vec3 to = DefaultRandomPos.getPosAway(animal, 14, 6, mech.position());
            if (to != null) {
                animal.getNavigation().moveTo(to.x, to.y, to.z, pace);
            }
        }
    }

    private static boolean wary(Animal animal) {
        return animal.isAlive() && !animal.isLeashed() && !animal.isPassenger() && !animal.hasCustomName() && !(animal instanceof TamableAnimal pet && pet.isTame()) && animal.getNavigation().isDone();
    }

    private Herd() {}
}
