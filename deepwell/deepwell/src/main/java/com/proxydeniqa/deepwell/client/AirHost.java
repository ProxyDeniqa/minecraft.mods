package com.proxydeniqa.deepwell.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.proxydeniqa.deepwell.Beast;
import com.proxydeniqa.deepwell.DeepwellMod;
import com.proxydeniqa.deepwell.land.Edge;
import com.proxydeniqa.deepwell.land.Toll;
import com.proxydeniqa.deepwell.life.Wind;
import com.proxydeniqa.mechforge.Mech;
import com.proxydeniqa.mechforge.client.fx.Chips;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** Воздух бездны: решает, какой слой вокруг, и собирает кадр для AirPipeline. Вне бездны не делает ничего. */
public final class AirHost {
    /** Слой, середина расщелины, половины её длины и ширины, поворот, высота свода и уровень воды. ridge - видны ли далёкие холмы, bend - размах изгиба расщелины, marks - дорога наверх и водопад от середины. */
    public record Place(int layer, float x, float z, float length, float width, float cos, float sin, float top, float floor, float ridge, float bend, float[] marks) {}

    private static final Place EDGE = new Place(1, 0, 0, (float) Edge.LONG, (float) Edge.WIDE, (float) Edge.COS, (float) Edge.SIN, Edge.VAULT, Edge.SEA, 1, 1, new float[] {(float) Edge.POST_X, (float) Edge.POST_Z, Edge.FALL_X, Edge.FALL_Z});
    private static final Place TOLL = new Place(2, Toll.MID_X, Toll.MID_Z, (float) Toll.LONG, (float) Toll.WIDE, (float) Toll.COS, (float) Toll.SIN, Edge.VAULT, Edge.SEA, 1, (float) Toll.BEND, new float[] {(float) Toll.POST_X, (float) Toll.POST_Z, Toll.FALL_X, Toll.FALL_Z});

    @Nullable
    private static Place forced;
    @Nullable
    private static ClientLevel known;
    private static double driftX, driftZ;
    private static double driftXo, driftZo;
    /** Густая завеса на границе слоёв, 0..1. Ею займётся переход, этап 2. */
    public static float veil;
    private static List<Lamps.Lamp> lamps = List.of();
    private static Loop hum, breeze;
    private static int call = 400;
    private static final RandomSource RANDOM = RandomSource.create();

    static void start() {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, AirHost::render); // раньше эффектов робота: сияние ложится поверх тумана
        NeoForge.EVENT_BUS.addListener(AirHost::fog);
        NeoForge.EVENT_BUS.addListener(AirHost::color);
        NeoForge.EVENT_BUS.addListener((PlaySoundEvent event) -> {
            SoundInstance sound = event.getSound();
            Minecraft minecraft = Minecraft.getInstance();
            if (sound != null && place() != null && minecraft.player != null && sound.getSource() != SoundSource.AMBIENT && !sound.isRelative()
                    && !(sound instanceof AbstractTickableSoundInstance) && minecraft.player.distanceToSqr(sound.getX(), sound.getY(), sound.getZ()) < 24 * 24) {
                try {
                    if (sound.getVolume() > 0.75F) {
                        Lamps.scare(Math.min(1, sound.getVolume()));
                    }
                } catch (NullPointerException ignored) { // громкость звука ещё не выбрана: такой пропускаем
                }
            }
        });
    }

    /** Примерить воздух в обычном мире: команда /deepwell air. */
    public static void force(int layer, float x, float z, float radius, float top, float floor) {
        forced = layer == 0 ? null : new Place(layer, x, z, radius * 4, radius, 1, 0, top, floor, 0, 1, new float[4]);
        veil = 0;
    }

    @Nullable
    static Place place() {
        if (forced != null) {
            return forced;
        }
        ClientLevel level = Minecraft.getInstance().level;
        return level == null ? null : level.dimension() == DeepwellMod.LAYER_1 ? EDGE : level.dimension() == DeepwellMod.LAYER_2 ? TOLL : null;
    }

    static void tick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        if (level != known) {
            known = level;
            forced = null;
            Lamps.clear();
            Motes.clear();
            hum = breeze = null;
        }
        Place place = place();
        if (level == null || place == null || minecraft.isPaused()) {
            return;
        }
        Mood mood = Mood.of(place.layer);
        Vec3 eye = minecraft.gameRenderer.getMainCamera().getPosition();
        double time = level.getGameTime();
        double[] wind = Wind.at(eye.x, eye.z, time, mood.wind());
        driftXo = driftX;
        driftZo = driftZ;
        driftX += wind[0] * 0.5 + 0.004;
        driftZ += wind[1] * 0.5 + 0.002;
        Lamps.tick(level, eye);
        lamps = Lamps.all(level, eye, 1);
        Motes.tick(level, eye, mood, time, lamps);
        sounds(minecraft, level, eye, mood, time);
    }

    // ---------- Звук ----------

    private static final class Loop extends AbstractTickableSoundInstance {
        float to;

        Loop(SoundEvent sound) {
            super(sound, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            looping = true;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0.01F;
        }

        @Override
        public void tick() {
            if (place() == null) {
                to = 0;
                if (volume < 0.01F) {
                    stop();
                }
            }
            volume += (to - volume) * 0.04F;
        }

        void tone(float pitch) {
            this.pitch = pitch;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }

    private static Loop keep(Minecraft minecraft, @Nullable Loop loop, SoundEvent sound) {
        if (loop == null || loop.isStopped() || !minecraft.getSoundManager().isActive(loop)) {
            loop = new Loop(sound);
            minecraft.getSoundManager().play(loop);
        }
        return loop;
    }

    private static void sounds(Minecraft minecraft, ClientLevel level, Vec3 eye, Mood mood, double time) {
        if (level.getGameTime() % 20 == 0 || hum == null) {
            hum = keep(minecraft, hum, DeepwellMod.HUM.get());
            breeze = keep(minecraft, breeze, DeepwellMod.BREEZE.get());
        }
        hum.to = mood.hum();
        hum.tone(mood.pitch());
        breeze.to = mood.breeze() * (0.25F + 0.75F * (float) Wind.gust(eye.x, eye.z, time));
        breeze.tone(mood.pitch() * (0.9F + 0.2F * (float) Wind.gust(eye.x, eye.z, time)));
        if (RANDOM.nextInt(70) == 0) {
            level.playLocalSound(eye.x + RANDOM.nextInt(17) - 8, eye.y - 2, eye.z + RANDOM.nextInt(17) - 8, DeepwellMod.DRIP.get(), SoundSource.AMBIENT, 0.35F, mood.pitch() * (0.8F + RANDOM.nextFloat() * 0.5F), false);
        }
        if (--call <= 0) { // очень далеко кто-то живёт
            call = 900 + RANDOM.nextInt(1800);
            double a = RANDOM.nextFloat() * Math.PI * 2;
            level.playLocalSound(eye.x + Math.cos(a) * 14, eye.y - 9, eye.z + Math.sin(a) * 14, DeepwellMod.FAR_CALL.get(), SoundSource.AMBIENT, 0.9F, mood.pitch() * (0.75F + RANDOM.nextFloat() * 0.3F), false);
        }
    }

    // ---------- Картинка ----------

    private static boolean iris;
    private static int irisClock;
    private static java.lang.reflect.Method irisAsk, irisView, irisProjection;
    private static Object irisApi, irisState;

    static {
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            irisApi = api.getMethod("getInstance").invoke(null);
            irisAsk = api.getMethod("isShaderPackInUse");
        } catch (ReflectiveOperationException | LinkageError ignored) { // Iris не стоит
        }
        try { // точные матрицы кадра: Iris переносит в них покачивание камеры при ходьбе
            Class<?> state = Class.forName("net.irisshaders.iris.uniforms.CapturedRenderingState");
            irisState = state.getField("INSTANCE").get(null);
            irisView = state.getMethod("getGbufferModelView");
            irisProjection = state.getMethod("getGbufferProjection");
        } catch (ReflectiveOperationException | LinkageError ignored) { // другая версия Iris: возьмём матрицы игры
        }
    }

    /** Включён ли шейдерпак. Блоки и туман тогда красит он сам, а мы после него рисуем только то, чего в мире нет: свод, горло, острова, даль. */
    private static boolean pack() {
        if (irisAsk != null && irisClock-- <= 0) {
            irisClock = 200;
            try {
                iris = (boolean) irisAsk.invoke(irisApi);
            } catch (ReflectiveOperationException e) {
                iris = false;
            }
        }
        return iris;
    }

    /** Весь воздух наш: шейдерпака нет. */
    private static boolean own() {
        return !pack() && AirPipeline.ready();
    }

    private static Matrix4f matrix(@Nullable java.lang.reflect.Method ask, Matrix4f plain) {
        if (ask != null && pack()) {
            try {
                if (ask.invoke(irisState) instanceof Matrix4fc exact) {
                    return new Matrix4f(exact);
                }
            } catch (ReflectiveOperationException ignored) { // останутся матрицы игры
            }
        }
        return plain;
    }

    private static boolean dry(net.minecraft.client.Camera camera) {
        return camera.getFluidInCamera() == FogType.NONE;
    }

    /** Полдень 1, ночь 0. Время то же, что наверху. */
    private static float day(ClientLevel level, float t) {
        return Mth.clamp(Mth.cos(level.getTimeOfDay(t) * Mth.TWO_PI) * 2 + 0.5F, 0, 1);
    }

    private static float[] mix(float[] a, float[] b, float t) {
        return new float[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
    }

    private static final float[] MOON = {0.42F, 0.55F, 0.9F};

    private static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        Place place = place();
        if (level != null && place == null && Gate.open && level.dimension() == net.minecraft.world.level.Level.OVERWORLD && event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL && AirPipeline.ready() && dry(event.getCamera())) {
            Vec3 at = event.getCamera().getPosition();
            if (Math.hypot(at.x - com.proxydeniqa.deepwell.land.Pit.MID_X, at.z - com.proxydeniqa.deepwell.land.Pit.MID_Z) < 480) {
                float part = event.getPartialTick().getGameTimeDeltaPartialTick(false);
                AirPipeline.pit(matrix(irisView, event.getModelViewMatrix()), matrix(irisProjection, event.getProjectionMatrix()), at, 0.1F + 0.9F * day(level, part), level.getGameTime() % 72000 + part);
            }
            return;
        }
        if (level == null || place == null) {
            return;
        }
        float t = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 eye = event.getCamera().getPosition();
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            Motes.draw(eye, event.getCamera().rotation(), t);
            return;
        }
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || !AirPipeline.ready() || !dry(event.getCamera())) {
            return;
        }
        Mood mood = Mood.of(place.layer);
        float day = day(level, t), rain = level.getRainLevel(t);
        AirPipeline.Frame f = new AirPipeline.Frame();
        f.view = matrix(irisView, event.getModelViewMatrix());
        f.projection = matrix(irisProjection, event.getProjectionMatrix());
        f.pack = pack();
        f.mood = mood;
        f.cam = new float[] {(float) (eye.x - place.x), (float) eye.y, (float) (eye.z - place.z)};
        f.haze = place.ridge > 0 ? Math.max(48, minecraft.gameRenderer.getRenderDistance()) : 4000;
        f.land = place.ridge > 0 ? FarLand.texture(place.layer) : 0;
        f.layer = place.layer;
        f.bend = place.bend;
        f.marks = place.marks;
        f.rift = new float[] {place.cos, place.sin, place.length, place.width};
        f.top = place.top;
        f.floor = place.floor;
        f.bright = 0.22F + 0.78F * day * (1 - 0.35F * rain);
        f.air = mix(mix(mood.air(), MOON, place.layer > 1 ? 0.04F : 0.12F), mood.air(), day);
        f.mist = mix(mix(mood.mist(), MOON, place.layer > 1 ? 0.08F : 0.3F), mood.mist(), day);
        f.sun = mix(MOON, mood.sun(), day);
        f.sunPower = mood.sunPower() * (0.16F + 0.84F * day) * (1 - 0.75F * rain);
        float[] sky = mix(new float[] {0.02F, 0.03F, 0.08F}, mix(new float[] {0.62F, 0.82F, 1}, mood.sun(), 0.35F), day);
        f.sky = mix(sky, new float[] {sky[0] * 0.98F, sky[1] * 0.86F, sky[2] * 0.84F}, place.layer > 1 ? 1 : 0);
        f.night = 1 - day;
        f.rain = rain;
        f.veil = veil;
        f.time = level.getGameTime() % 72000 + t;
        f.driftX = (float) Mth.lerp(t, driftXo, driftX);
        f.driftZ = (float) Mth.lerp(t, driftZo, driftZ);
        f.dim = mood.dim() * (0.7F + 0.3F * day);
        f.full = !Chips.light && !f.pack; // туман при шейдерпаке его собственный
        int n = 0;
        for (Entity one : level.entitiesForRendering()) { // робот и крупные звери раздвигают туман
            if (n < 4 && (one instanceof Mech || one instanceof Beast) && one.distanceToSqr(eye) < 60 * 60) {
                Vec3 at = one.getPosition(t).subtract(eye);
                put(f.push, n++, at.add(0, one.getBbHeight() * 0.3, 0), one instanceof Mech ? 4.6F : 2.1F);
            }
        }
        n = 0;
        for (Lamps.Lamp lamp : Lamps.all(level, eye, t)) {
            put(f.lamps[n / 4], n % 4, lamp.at().subtract(eye), lamp.reach());
            float[] glow = f.glows[n / 4];
            System.arraycopy(lamp.color(), 0, glow, n % 4 * 4, 3);
            glow[n % 4 * 4 + 3] = lamp.power();
            n++;
        }
        AirPipeline.draw(f);
    }

    private static void put(float[] matrix, int row, Vec3 at, float w) {
        matrix[row * 4] = (float) at.x;
        matrix[row * 4 + 1] = (float) at.y;
        matrix[row * 4 + 2] = (float) at.z;
        matrix[row * 4 + 3] = w;
    }

    /** Полная графика рисует туман сама, обычный убирает. Лёгкая и шейдерпаки живут на обычном. */
    private static void fog(ViewportEvent.RenderFog event) {
        Place place = place();
        if (place == null || !dry(event.getCamera())) {
            return;
        }
        if (own() && (!Chips.light || place.ridge > 0)) { // дымку слоя кладёт air_mix, даже в лёгкой графике
            event.setNearPlaneDistance(4000);
            event.setFarPlaneDistance(5000);
        } else {
            float far = Math.min(event.getFarPlaneDistance(), Mood.of(place.layer).far()) * (1 - 0.94F * veil);
            event.setNearPlaneDistance(far * 0.06F);
            event.setFarPlaneDistance(far);
        }
        event.setCanceled(true);
    }

    private static void color(ViewportEvent.ComputeFogColor event) {
        Place place = place();
        ClientLevel level = Minecraft.getInstance().level;
        if (place == null || level == null || !dry(event.getCamera())) {
            return;
        }
        float light = 0.25F + 0.75F * day(level, 1);
        float[] air = Mood.of(place.layer).air();
        event.setRed(air[0] * light);
        event.setGreen(air[1] * light);
        event.setBlue(air[2] * light);
    }

    private AirHost() {}
}
