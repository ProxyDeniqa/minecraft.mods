package com.proxydeniqa.dragonphone;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Голос НОКС-9: скрежет, сервоприводы и плазма. Файлы лежат в assets/dragonphone/sounds/nox. */
public final class NoxSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, DragonPhoneMod.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> ROAR = add("roar", 280);
    public static final DeferredHolder<SoundEvent, SoundEvent> SCREECH = add("screech", 220);
    public static final DeferredHolder<SoundEvent, SoundEvent> CHATTER = add("chatter", 72);
    public static final DeferredHolder<SoundEvent, SoundEvent> FLAP = add("flap", 110);
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAM = add("beam", 240);
    public static final DeferredHolder<SoundEvent, SoundEvent> STEP = add("step", 80);
    public static final DeferredHolder<SoundEvent, SoundEvent> DIAL = add("dial", 24);
    public static final DeferredHolder<SoundEvent, SoundEvent> BOOT = add("boot", 128);
    public static final DeferredHolder<SoundEvent, SoundEvent> BLAST = add("blast", 320);
    public static final DeferredHolder<SoundEvent, SoundEvent> CHARGE = add("charge", 200);
    public static final DeferredHolder<SoundEvent, SoundEvent> FIRE = add("fire", 320);
    public static final DeferredHolder<SoundEvent, SoundEvent> OVERLOAD = add("overload", 400);
    public static final DeferredHolder<SoundEvent, SoundEvent> FADE = add("fade", 200);
    public static final DeferredHolder<SoundEvent, SoundEvent> SHATTER = add("shatter", 160);
    public static final DeferredHolder<SoundEvent, SoundEvent> BURN = add("burn", 200);
    public static final DeferredHolder<SoundEvent, SoundEvent> SURGE = add("surge", 240);
    public static final DeferredHolder<SoundEvent, SoundEvent> LIE = add("lie", 72);
    public static final DeferredHolder<SoundEvent, SoundEvent> WAKE = add("wake", 128);
    public static final DeferredHolder<SoundEvent, SoundEvent> BREATH = add("breath", 40);
    public static final DeferredHolder<SoundEvent, SoundEvent> GROWL = add("growl", 80);
    public static final DeferredHolder<SoundEvent, SoundEvent> SNORT = add("snort", 64);
    public static final DeferredHolder<SoundEvent, SoundEvent> SHAKE = add("shake", 72);
    public static final DeferredHolder<SoundEvent, SoundEvent> STRETCH = add("stretch", 80);
    public static final DeferredHolder<SoundEvent, SoundEvent> CLANG = add("clang", 96);
    public static final DeferredHolder<SoundEvent, SoundEvent> SCRAPE = add("scrape", 64);
    public static final DeferredHolder<SoundEvent, SoundEvent> EMP_CHARGE = add("emp_charge", 200);
    public static final DeferredHolder<SoundEvent, SoundEvent> EMP = add("emp", 320);
    public static final DeferredHolder<SoundEvent, SoundEvent> FIELD = add("field", 160);
    public static final DeferredHolder<SoundEvent, SoundEvent> ZAP = add("zap", 112);
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVE = add("dive", 280);
    public static final DeferredHolder<SoundEvent, SoundEvent> CRUMBLE = add("crumble", 240);
    public static final DeferredHolder<SoundEvent, SoundEvent> WIND = add("wind", 64);

    public static final DeferredHolder<SoundEvent, SoundEvent> HATCH = add("hatch", 72);
    public static final DeferredHolder<SoundEvent, SoundEvent> LIFT = add("lift", 72);
    public static final DeferredHolder<SoundEvent, SoundEvent> SEAL = add("seal", 72);

    public static final DeferredHolder<SoundEvent, SoundEvent> TALK = add("talk", 96);

    /**
     * reach - на сколько блоков слышно. То же число стоит в sounds.json (attenuation_distance): его читает клиент,
     * а это число решает, кому сервер вообще отправит звук. Громкость в вызовах 0..1.
     */
    private static DeferredHolder<SoundEvent, SoundEvent> add(String name, float reach) {
        return SOUNDS.register("nox_" + name, () -> SoundEvent.createFixedRangeEvent(DragonPhoneMod.id("nox_" + name), reach));
    }

    static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }

    private NoxSounds() {}
}
