package com.proxydeniqa.kairos;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Свои звуки костюма, файлы в assets/kairossuit/sounds. Дальность та же, что в sounds.json (attenuation_distance). */
public final class SuitSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, KairosMod.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> ASSEMBLE = add("assemble", 40);
    public static final DeferredHolder<SoundEvent, SoundEvent> LOCK = add("lock", 40);
    public static final DeferredHolder<SoundEvent, SoundEvent> DISSOLVE = add("dissolve", 40);
    public static final DeferredHolder<SoundEvent, SoundEvent> PULSE = add("pulse", 80);
    public static final DeferredHolder<SoundEvent, SoundEvent> CHARGE = add("charge", 48);
    public static final DeferredHolder<SoundEvent, SoundEvent> IGNITE = add("ignite", 96);
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAM = add("beam", 72);
    public static final DeferredHolder<SoundEvent, SoundEvent> SHIELD_ON = add("shield_on", 48);
    public static final DeferredHolder<SoundEvent, SoundEvent> SHIELD = add("shield", 32);
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOCK = add("block", 56);
    public static final DeferredHolder<SoundEvent, SoundEvent> RELEASE = add("release", 96);
    public static final DeferredHolder<SoundEvent, SoundEvent> SWARM_ON = add("swarm_on", 48);
    public static final DeferredHolder<SoundEvent, SoundEvent> SWARM = add("swarm", 40);
    public static final DeferredHolder<SoundEvent, SoundEvent> THRUST = add("thrust", 56);
    public static final DeferredHolder<SoundEvent, SoundEvent> LAUNCH = add("launch", 80);
    public static final DeferredHolder<SoundEvent, SoundEvent> BOOST = add("boost", 96);
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVE = add("dive", 64);
    public static final DeferredHolder<SoundEvent, SoundEvent> SLAM = add("slam", 128);
    public static final DeferredHolder<SoundEvent, SoundEvent> BLADE_ON = add("blade_on", 40);
    public static final DeferredHolder<SoundEvent, SoundEvent> SLASH = add("slash", 64);
    public static final DeferredHolder<SoundEvent, SoundEvent> SLASH_BIG = add("slash_big", 80);
    public static final DeferredHolder<SoundEvent, SoundEvent> DASH = add("dash", 48);
    public static final DeferredHolder<SoundEvent, SoundEvent> NOVA_CHARGE = add("nova_charge", 128);
    public static final DeferredHolder<SoundEvent, SoundEvent> NOVA = add("nova", 256);
    public static final DeferredHolder<SoundEvent, SoundEvent> EMPTY = add("empty", 32);

    private static DeferredHolder<SoundEvent, SoundEvent> add(String name, float reach) {
        return SOUNDS.register(name, () -> SoundEvent.createFixedRangeEvent(KairosMod.id(name), reach));
    }

    static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }

    private SuitSounds() {}
}
