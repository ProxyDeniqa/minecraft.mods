package com.proxydeniqa.mechforge;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Звуки робота. Файлы делает tools/sounds_mech.py, лежат в assets/mechforge/sounds/mech. */
public final class MechSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MechForgeMod.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> STEP = add("step", 88);
    public static final DeferredHolder<SoundEvent, SoundEvent> SERVO = add("servo", 48);
    public static final DeferredHolder<SoundEvent, SoundEvent> JUMP = add("jump", 96);
    public static final DeferredHolder<SoundEvent, SoundEvent> LAND = add("land", 144);
    public static final DeferredHolder<SoundEvent, SoundEvent> SWING = add("swing", 64);
    public static final DeferredHolder<SoundEvent, SoundEvent> SLASH = add("slash", 72);
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT = add("hit", 120);
    public static final DeferredHolder<SoundEvent, SoundEvent> CUT = add("cut", 96);
    public static final DeferredHolder<SoundEvent, SoundEvent> DRILL = add("drill", 96);
    public static final DeferredHolder<SoundEvent, SoundEvent> GRIND = add("grind", 88);
    public static final DeferredHolder<SoundEvent, SoundEvent> DOCK = add("dock", 96);
    public static final DeferredHolder<SoundEvent, SoundEvent> WELD = add("weld", 64);
    public static final DeferredHolder<SoundEvent, SoundEvent> BOOT = add("boot", 96);
    public static final DeferredHolder<SoundEvent, SoundEvent> SLEEP = add("sleep", 72);
    public static final DeferredHolder<SoundEvent, SoundEvent> BREAK = add("break", 144);
    public static final DeferredHolder<SoundEvent, SoundEvent> REPAIR = add("repair", 48);
    public static final DeferredHolder<SoundEvent, SoundEvent> HATCH = add("hatch", 72);
    public static final DeferredHolder<SoundEvent, SoundEvent> LIFT = add("lift", 72);
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAL = add("seal", 72);
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICE_DRAGON = add("voice_dragon", 176);
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICE_KNIGHT = add("voice_knight", 176);
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICE_CYCLOPS = add("voice_cyclops", 176);

    // Этап 2: небо и бой
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAM_CHARGE = add("beam_charge", 160);
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAM_FIRE = add("beam_fire", 240);
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAM = add("beam", 200);
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAM_FADE = add("beam_fade", 144);
    public static final DeferredHolder<SoundEvent, SoundEvent> LASER_FIRE = add("laser_fire", 200);
    public static final DeferredHolder<SoundEvent, SoundEvent> LASER = add("laser", 160);
    public static final DeferredHolder<SoundEvent, SoundEvent> SURGE = add("surge", 200);
    public static final DeferredHolder<SoundEvent, SoundEvent> SHATTER = add("shatter", 128);
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOCK_CHARGE = add("shock_charge", 144);
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOCK = add("shock", 224);
    public static final DeferredHolder<SoundEvent, SoundEvent> FIELD = add("field", 128);
    public static final DeferredHolder<SoundEvent, SoundEvent> STING = add("sting", 112);
    public static final DeferredHolder<SoundEvent, SoundEvent> TAIL = add("tail", 80);
    public static final DeferredHolder<SoundEvent, SoundEvent> WINGS_OPEN = add("wings_open", 96);
    public static final DeferredHolder<SoundEvent, SoundEvent> WINGS_CLOSE = add("wings_close", 80);
    public static final DeferredHolder<SoundEvent, SoundEvent> FLAP = add("flap", 96);
    public static final DeferredHolder<SoundEvent, SoundEvent> WIND = add("wind", 72);
    public static final DeferredHolder<SoundEvent, SoundEvent> BOOST = add("boost", 144);

    // Этап 3: прокачка
    public static final DeferredHolder<SoundEvent, SoundEvent> UPGRADE = add("upgrade", 64);


    // 2.0, этап 1: ядра и приёмы
    public static final DeferredHolder<SoundEvent, SoundEvent> READY = add("ready", 64);
    public static final DeferredHolder<SoundEvent, SoundEvent> HOOK = add("hook", 112);
    public static final DeferredHolder<SoundEvent, SoundEvent> QUAKE = add("quake", 176);
    public static final DeferredHolder<SoundEvent, SoundEvent> SIEGE = add("siege", 112);
    public static final DeferredHolder<SoundEvent, SoundEvent> PHANTOM = add("phantom", 80);
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARD = add("guard", 128);
    public static final DeferredHolder<SoundEvent, SoundEvent> ROCKET = add("rocket", 128);
    public static final DeferredHolder<SoundEvent, SoundEvent> BOOM = add("boom", 176);
    public static final DeferredHolder<SoundEvent, SoundEvent> ORBIT = add("orbit", 240);
    public static final DeferredHolder<SoundEvent, SoundEvent> METEOR = add("meteor", 208);
    public static final DeferredHolder<SoundEvent, SoundEvent> ICE = add("ice", 176);
    public static final DeferredHolder<SoundEvent, SoundEvent> THUNDER = add("thunder", 240);
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLE = add("hole", 208);

    // 2.0, этап 2: тело по частям
    public static final DeferredHolder<SoundEvent, SoundEvent> TEAR = add("tear", 160);
    public static final DeferredHolder<SoundEvent, SoundEvent> CLANK = add("clank", 72);

    // 2.0, этап 3: ворон, пушки, клешни, паук
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICE_RAVEN = add("voice_raven", 176);
    public static final DeferredHolder<SoundEvent, SoundEvent> INHALE = add("inhale", 96);
    public static final DeferredHolder<SoundEvent, SoundEvent> SCREAM = add("scream", 200);
    public static final DeferredHolder<SoundEvent, SoundEvent> CANNON = add("cannon", 144);
    public static final DeferredHolder<SoundEvent, SoundEvent> SPLASH = add("splash", 112);
    public static final DeferredHolder<SoundEvent, SoundEvent> SNAP = add("snap", 96);

    /**
     * reach - на сколько блоков слышно. То же число стоит в sounds.json (attenuation_distance): его читает клиент,
     * а это число решает, кому сервер вообще отправит звук. Меньше 40 не ставить: на F5 камера далеко.
     */
    private static DeferredHolder<SoundEvent, SoundEvent> add(String name, float reach) {
        return SOUNDS.register(name, () -> SoundEvent.createFixedRangeEvent(MechForgeMod.id(name), reach));
    }

    static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }

    private MechSounds() {}
}
