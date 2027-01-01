package com.proxydeniqa.kairos.client;

import com.proxydeniqa.kairos.SuitSounds;
import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/** Долгие звуки костюма: тяга, луч, щит, рой. Идут за игроком и меняют высоту от мощности. */
final class SuitLoop extends AbstractTickableSoundInstance {
    enum Kind {
        THRUST(SuitSounds.THRUST::get), BEAM(SuitSounds.BEAM::get), SHIELD(SuitSounds.SHIELD::get), SWARM(SuitSounds.SWARM::get);

        private final Supplier<SoundEvent> sound;

        Kind(Supplier<SoundEvent> sound) {
            this.sound = sound;
        }
    }

    private static final Map<LivingEntity, Map<Kind, SuitLoop>> PLAYING = new WeakHashMap<>();
    /** Громкость роя: гудит, пока он снаружи. */
    private static final Map<LivingEntity, Boolean> SWARMS = new WeakHashMap<>();

    private final LivingEntity player;
    private final SuitMotion motion;
    private final Kind kind;

    private SuitLoop(LivingEntity player, SuitMotion motion, Kind kind) {
        super(kind.sound.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.player = player;
        this.motion = motion;
        this.kind = kind;
        looping = true;
        delay = 0;
        follow();
    }

    private static float loud(LivingEntity player, SuitMotion m, Kind kind) {
        return switch (kind) {
            case THRUST -> m.progress(1) < 1 ? 0 : Math.min(1, 0.55F * m.thrust(1));
            case BEAM -> (0.6F + 0.4F * m.beamPower(1)) * m.beamFade(1);
            case SHIELD -> 0.45F * m.shield(1);
            case SWARM -> SWARMS.getOrDefault(player, false) ? 0.6F : 0;
        };
    }

    private float tone() {
        return switch (kind) {
            case THRUST -> 0.72F + 0.45F * motion.thrust(1);
            case BEAM -> 0.8F + 0.45F * motion.beamPower(1);
            case SHIELD -> 0.9F + 0.45F * motion.stored;
            case SWARM -> 1 + 0.06F * (float) Math.sin(player.tickCount * 0.35);
        };
    }

    static void clear() {
        PLAYING.clear();
        SWARMS.clear();
    }

    /** Включает то, что должно звучать. Выключаются звуки сами. */
    static void update(Minecraft minecraft, LivingEntity player, SuitMotion m, boolean swarm) {
        SWARMS.put(player, swarm);
        Map<Kind, SuitLoop> mine = PLAYING.computeIfAbsent(player, p -> new EnumMap<>(Kind.class));
        for (Kind kind : Kind.values()) {
            SuitLoop now = mine.get(kind);
            if (loud(player, m, kind) > 0.02F && (now == null || now.isStopped())) {
                now = new SuitLoop(player, m, kind);
                mine.put(kind, now);
                minecraft.getSoundManager().play(now);
            }
        }
    }

    private void follow() {
        x = player.getX();
        y = player.getY() + 1;
        z = player.getZ();
        volume = loud(player, motion, kind);
        pitch = tone();
    }

    @Override
    public void tick() {
        if (player.isRemoved() || loud(player, motion, kind) <= 0.005F) {
            stop();
            return;
        }
        follow();
    }
}
