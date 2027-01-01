package com.proxydeniqa.mechforge.client;

import com.proxydeniqa.mechforge.MechForgeMod;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * Звуки робота зависят от места: в пещере отдаются эхом, под водой глухие, издалека доносится один низкий гул.
 * Меняет только звуки этого мода. Долгие звуки (бур, луч, гусеницы) не трогает.
 */
final class SoundSpace {
    private static final Vec3[] WAYS = {new Vec3(1, 0.15, 0), new Vec3(-1, 0.15, 0), new Vec3(0, 0.15, 1), new Vec3(0, 0.15, -1), new Vec3(0, 1, 0), new Vec3(0.5, 0.8, 0.4), new Vec3(-0.5, 0.8, -0.4)};
    private static final double FAR = 26;
    /** С такого расстояния звук начинает глохнуть, к такому становится совсем низким. */
    private static final double DULL_FROM = 30;
    private static final double DULL_TILL = 110;

    /** 0 = открытое место, 1 = пещера со всех сторон. И через сколько тиков возвращается эхо. */
    private static float closed;
    private static int delay = 4;
    private static int clock;

    /** Дважды в секунду смотрит, что вокруг слушателя. */
    static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player == null || level == null || ++clock % 10 != 0) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        int walls = 0;
        double sum = 0;
        if (!level.canSeeSky(BlockPos.containing(eye))) {
            for (Vec3 way : WAYS) {
                HitResult hit = level.clip(new ClipContext(eye, eye.add(way.normalize().scale(FAR)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                if (hit.getType() == HitResult.Type.BLOCK) {
                    walls++;
                    sum += hit.getLocation().distanceTo(eye);
                }
            }
        }
        double wide = walls == 0 ? 0 : sum / walls;
        // В тесном тоннеле и в домике эха нет: стены ближе 4 блоков.
        closed = walls < 5 || wide < 4 ? 0 : (float) Math.min(1, (wide - 2.5) / 6) * walls / WAYS.length;
        delay = 3 + (int) Math.round(wide / 5);
    }

    static void play(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        Minecraft minecraft = Minecraft.getInstance();
        if (sound == null || sound instanceof Placed || sound instanceof TickableSoundInstance || minecraft.player == null || !sound.getLocation().getNamespace().equals(MechForgeMod.MODID)
                || sound.isRelative()) {
            return;
        }
        boolean wet = minecraft.player.isUnderWater();
        double far = minecraft.player.position().distanceTo(new Vec3(sound.getX(), sound.getY(), sound.getZ()));
        float dull = (float) Math.max(0, Math.min(1, (far - DULL_FROM) / (DULL_TILL - DULL_FROM)));
        float pitch = (wet ? 0.72F : 1) * (1 - 0.24F * dull);
        float volume = wet ? 0.6F : 1;
        if (pitch < 0.99F || volume < 1) {
            event.setSound(new Placed(sound, volume, pitch));
        }
        if (closed > 0.15F && !wet) {
            minecraft.getSoundManager().playDelayed(new Placed(sound, 0.42F * closed, 0.93F * pitch), delay);
            if (closed > 0.6F) {
                minecraft.getSoundManager().playDelayed(new Placed(sound, 0.18F * closed, 0.86F * pitch), delay * 2 + 1);
            }
        }
    }

    /** Тот же звук, но тише и ниже. */
    private record Placed(SoundInstance from, float loud, float tone) implements SoundInstance {
        @Override
        public ResourceLocation getLocation() {
            return from.getLocation();
        }

        @Nullable
        @Override
        public WeighedSoundEvents resolve(SoundManager manager) {
            return from.resolve(manager);
        }

        @Override
        public Sound getSound() {
            return from.getSound();
        }

        @Override
        public SoundSource getSource() {
            return from.getSource();
        }

        @Override
        public boolean isLooping() {
            return false;
        }

        @Override
        public boolean isRelative() {
            return false;
        }

        @Override
        public int getDelay() {
            return 0;
        }

        @Override
        public float getVolume() {
            return from.getVolume() * loud;
        }

        @Override
        public float getPitch() {
            return from.getPitch() * tone;
        }

        @Override
        public double getX() {
            return from.getX();
        }

        @Override
        public double getY() {
            return from.getY();
        }

        @Override
        public double getZ() {
            return from.getZ();
        }

        @Override
        public Attenuation getAttenuation() {
            return from.getAttenuation();
        }
    }

    private SoundSpace() {}
}
