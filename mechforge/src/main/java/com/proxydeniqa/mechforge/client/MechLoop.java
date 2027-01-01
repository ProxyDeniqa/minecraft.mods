package com.proxydeniqa.mechforge.client;

import com.proxydeniqa.mechforge.Build;
import com.proxydeniqa.mechforge.Mech;
import com.proxydeniqa.mechforge.MechSounds;
import com.proxydeniqa.mechforge.MechTuning;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Долгие звуки: гусеницы, бур, луч, купол тока и ветер на крыльях. Мотор и турбины молчат: гул пользователь отверг. */
final class MechLoop extends AbstractTickableSoundInstance {
    enum Kind {
        DRILL(MechSounds.DRILL::get), BEAM(MechSounds.BEAM::get), LASER(MechSounds.LASER::get), FIELD(MechSounds.FIELD::get), WIND(MechSounds.WIND::get);

        private final Supplier<SoundEvent> sound;

        Kind(Supplier<SoundEvent> sound) {
            this.sound = sound;
        }

        private float force(Mech mech) {
            boolean cyclops = mech.build().headPart() == Build.Head.CYCLOPS;
            return switch (this) {
                case DRILL -> Math.max(0, Math.min(1, mech.motion().whirl()));
                case BEAM -> cyclops ? 0 : mech.beamFade(0) * (0.45F + 0.55F * mech.beamPower(0) / MechTuning.beamTop(mech.build()));
                case LASER -> cyclops ? mech.beamFade(0) * 0.8F : 0;
                case FIELD -> mech.field(0);
                case WIND -> mech.motion().windy();
            };
        }
    }

    private static final Map<Mech, Map<Kind, MechLoop>> PLAYING = new WeakHashMap<>();

    private final Mech mech;
    private final Kind kind;

    private MechLoop(Mech mech, Kind kind) {
        super(kind.sound.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.mech = mech;
        this.kind = kind;
        looping = true;
        delay = 0;
        follow();
    }

    static void clear() {
        PLAYING.clear();
    }

    /** Включает то, что должно звучать. Выключаются звуки сами. */
    static void update(Minecraft minecraft, Mech mech) {
        Map<Kind, MechLoop> mine = PLAYING.computeIfAbsent(mech, m -> new EnumMap<>(Kind.class));
        for (Kind kind : Kind.values()) {
            MechLoop now = mine.get(kind);
            if (kind.force(mech) > 0.05F && (now == null || now.isStopped())) {
                now = new MechLoop(mech, kind);
                mine.put(kind, now);
                minecraft.getSoundManager().play(now);
            }
        }
    }

    private void follow() {
        x = mech.getX();
        y = mech.getY() + 3;
        z = mech.getZ();
        float force = kind.force(mech);
        volume = Math.min(1, 0.15F + 0.75F * force);
        pitch = switch (kind) {
            case DRILL -> 0.55F + 0.6F * force;
            case BEAM -> 1.12F - 0.3F * force; // чем мощнее, тем ниже
            case LASER, FIELD -> 1;
            default -> 0.7F + 0.45F * force;
        };
    }

    @Override
    public void tick() {
        if (mech.isRemoved() || kind.force(mech) <= 0.02F) {
            stop();
            return;
        }
        follow();
    }
}
