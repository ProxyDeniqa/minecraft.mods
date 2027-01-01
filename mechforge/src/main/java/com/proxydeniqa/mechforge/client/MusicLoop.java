package com.proxydeniqa.mechforge.client;

import com.proxydeniqa.mechforge.Mech;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;

/** Пластинка в кабине: играет на ходу и по кругу, слышно её всем рядом. Громкость - ползунок «Музыкальные блоки». */
final class MusicLoop extends AbstractTickableSoundInstance {
    private static final Map<Mech, MusicLoop> PLAYING = new WeakHashMap<>();

    private final Mech mech;
    private final ItemStack disc;

    private MusicLoop(Mech mech, JukeboxSong song) {
        super(song.soundEvent().value(), SoundSource.RECORDS, SoundInstance.createUnseededRandom());
        this.mech = mech;
        this.disc = mech.disc();
        looping = true;
        delay = 0;
        volume = 4; // как у музыкального блока: слышно на 64 блока
        follow();
    }

    static void clear() {
        PLAYING.clear();
    }

    static void update(Minecraft minecraft, Mech mech) {
        if (!mech.plays()) {
            return;
        }
        MusicLoop now = PLAYING.get(mech);
        if (now != null && !now.isStopped() && ItemStack.isSameItemSameComponents(now.disc, mech.disc())) {
            return;
        }
        JukeboxSong song = mech.song();
        if (song == null) {
            return;
        }
        if (now != null) {
            now.stop();
        }
        now = new MusicLoop(mech, song);
        PLAYING.put(mech, now);
        minecraft.getSoundManager().play(now);
        if (mech == MechClient.mount()) {
            minecraft.gui.setNowPlaying(song.description());
        }
    }

    private void follow() {
        x = mech.getX();
        y = mech.getY() + 4;
        z = mech.getZ();
    }

    @Override
    public void tick() {
        if (mech.isRemoved() || !mech.plays() || !ItemStack.isSameItemSameComponents(disc, mech.disc())) {
            stop();
            return;
        }
        follow();
    }
}
