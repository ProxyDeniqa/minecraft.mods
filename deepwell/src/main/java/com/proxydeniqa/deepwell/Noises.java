package com.proxydeniqa.deepwell;

import com.proxydeniqa.deepwell.life.Mind;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Шум: одно число громкости у шагов, ударов, блоков и рёва робота. Слушает все звуки сервера, поэтому роботов
 * и чужие моды звери слышат сами, без правок в них.
 */
public final class Noises {
    private record Entry(long time, double x, double y, double z, float loud, int maker) {}

    /** Дольше стольких тиков звук не помним. */
    private static final int KEEP = 24;
    private static final int MOST = 160;
    private static final Map<Level, ArrayDeque<Entry>> HEARD = new WeakHashMap<>();
    /** Кто шумит прямо сейчас: зверь не должен пугаться самого себя. */
    static int maker = -1;

    static void listen() {
        NeoForge.EVENT_BUS.addListener((PlayLevelSoundEvent.AtPosition event) -> play(event, event.getPosition(), maker));
        NeoForge.EVENT_BUS.addListener((PlayLevelSoundEvent.AtEntity event) -> play(event, event.getEntity().position(), event.getEntity().getId()));
        NeoForge.EVENT_BUS.addListener((BlockEvent.BreakEvent event) -> {
            if (event.getLevel() instanceof ServerLevel level) {
                make(level, Vec3.atCenterOf(event.getPos()), 14, -1);
            }
        });
    }

    private static void play(PlayLevelSoundEvent event, Vec3 at, int from) {
        SoundSource source = event.getSource();
        if (!(event.getLevel() instanceof ServerLevel level) || event.getSound() == null || source == SoundSource.MUSIC || source == SoundSource.AMBIENT || source == SoundSource.WEATHER) {
            return;
        }
        SoundEvent sound = event.getSound().value();
        float volume = event.getOriginalVolume();
        make(level, at, sound.getRange(volume) * (float) Math.sqrt(Math.max(0, Math.min(1, volume))), from);
    }

    /** loud - на сколько блоков слышно. */
    public static void make(ServerLevel level, Vec3 at, float loud, int from) {
        if (loud < 2) {
            return;
        }
        ArrayDeque<Entry> list = HEARD.computeIfAbsent(level, one -> new ArrayDeque<>());
        long now = level.getGameTime();
        while (!list.isEmpty() && (list.size() > MOST || now - list.peekFirst().time > KEEP || now < list.peekFirst().time)) {
            list.pollFirst();
        }
        list.addLast(new Entry(now, at.x, at.y, at.z, loud, from));
    }

    /** Что прозвучало после тика since и долетает до точки. */
    static List<Mind.Noise> near(ServerLevel level, Vec3 at, float ears, long since, int self) {
        List<Mind.Noise> out = new ArrayList<>();
        ArrayDeque<Entry> list = HEARD.get(level);
        if (list != null) {
            for (Entry one : list) {
                if (one.time > since && one.maker != self && at.distanceToSqr(one.x, one.y, one.z) < one.loud * ears * one.loud * ears) {
                    out.add(new Mind.Noise(one.x, one.y, one.z, one.loud));
                }
            }
        }
        return out;
    }

    private Noises() {}
}
