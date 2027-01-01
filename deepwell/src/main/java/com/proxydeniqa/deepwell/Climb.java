package com.proxydeniqa.deepwell;

import com.proxydeniqa.mechforge.Mech;
import com.proxydeniqa.mechforge.MechApi;
import com.proxydeniqa.mechforge.Titan;
import java.util.Map;
import java.util.WeakHashMap;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Вниз легко, наверх тяжело: в бездне каждый блок высоты жжёт топливо робота. Пешком или на крыльях - одинаково. */
final class Climb {
    /** Топлива за блок вверх. Подъём от земли слоя до расщелины - около 370 блоков, это примерно полтора бака обычного мотора. */
    static final float COST = 8;
    private static final int STEP = 10;
    private static final Map<Mech, Double> LAST = new WeakHashMap<>();

    static void listen() {
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post event) -> {
            if (!(event.getEntity() instanceof Mech mech) || mech instanceof Titan || mech.level().isClientSide || mech.tickCount % STEP != 0) {
                return;
            }
            if (mech.level().dimension() != DeepwellMod.LAYER_1 && mech.level().dimension() != DeepwellMod.LAYER_2) {
                LAST.remove(mech);
                return;
            }
            // Платим только за новую высоту: качели на крюке не берут топливо снова на каждом взмахе. Встал на землю - счёт с неё.
            Double was = LAST.get(mech);
            double now = mech.getY();
            LAST.put(mech, was == null || mech.onGround() && !MechApi.hangs(mech) || now > was || was - now > 40 ? now : was);
            double up = was == null ? 0 : now - was;
            if (up > 0.05 && up < 40) { // больше - это телепорт
                MechApi.burn(mech, (float) up * COST);
            }
        });
    }

    private Climb() {}
}
