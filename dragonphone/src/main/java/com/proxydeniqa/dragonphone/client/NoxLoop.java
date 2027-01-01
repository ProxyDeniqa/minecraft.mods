package com.proxydeniqa.dragonphone.client;

import com.proxydeniqa.dragonphone.Nox;
import com.proxydeniqa.dragonphone.NoxSounds;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** Долгие звуки дракона: гул луча, плавление, треск ауры, падение, ветер. Летят за источником. */
final class NoxLoop extends AbstractTickableSoundInstance {
    enum Kind {
        BEAM(NoxSounds.BEAM::get), BURN(NoxSounds.BURN::get), FIELD(NoxSounds.FIELD::get), DIVE(NoxSounds.DIVE::get), WIND(NoxSounds.WIND::get);

        private final Supplier<SoundEvent> sound;

        Kind(Supplier<SoundEvent> sound) {
            this.sound = sound;
        }

        private float volume(Nox dragon) {
            return switch (this) {
                case BEAM -> (0.55F + 0.45F * dragon.beamPower(1)) * dragon.beamFade(1);
                case BURN -> dragon.impact == null ? 0 : (0.3F + 0.5F * dragon.beamPower(1)) * dragon.beamFade(1);
                case FIELD -> 0.65F * dragon.field(1);
                case DIVE -> 0.8F * dragon.falling(1);
                case WIND -> 0.55F * dragon.windy();
            };
        }

        private float pitch(Nox dragon) {
            return switch (this) {
                case BEAM -> 0.66F + 0.62F * dragon.beamPower(1) - 0.45F * dragon.beamGiant(1);
                case BURN -> 1.12F - 0.34F * dragon.beamPower(1);
                case FIELD -> 0.96F + 0.08F * (float) Math.sin(dragon.tickCount * 0.3);
                case DIVE -> 0.8F + 0.5F * dragon.falling(1);
                case WIND -> 0.7F + 0.6F * dragon.windy();
            };
        }
    }

    private static final Map<Nox, Map<Kind, NoxLoop>> PLAYING = new WeakHashMap<>();

    private final Nox dragon;
    private final Kind kind;

    private NoxLoop(Nox dragon, Kind kind) {
        super(kind.sound.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.dragon = dragon;
        this.kind = kind;
        looping = true;
        delay = 0;
        follow();
    }

    static void clear() {
        PLAYING.clear();
    }

    /** Включает то, что должно звучать. Выключаются звуки сами. */
    static void update(Minecraft minecraft, Nox dragon) {
        Map<Kind, NoxLoop> mine = PLAYING.computeIfAbsent(dragon, d -> new EnumMap<>(Kind.class));
        for (Kind kind : Kind.values()) {
            NoxLoop now = mine.get(kind);
            if (kind.volume(dragon) > 0.02F && (now == null || now.isStopped())) {
                now = new NoxLoop(dragon, kind);
                mine.put(kind, now);
                minecraft.getSoundManager().play(now);
            }
        }
    }

    private void follow() {
        Vec3 at = kind == Kind.BURN && dragon.impact != null ? dragon.impact : dragon.position().add(0, 3.5, 0);
        x = at.x;
        y = at.y;
        z = at.z;
        volume = Math.min(1, kind.volume(dragon));
        pitch = kind.pitch(dragon);
    }

    @Override
    public void tick() {
        if (dragon.isRemoved() || kind.volume(dragon) <= 0.005F) {
            stop();
            return;
        }
        follow();
    }
}
