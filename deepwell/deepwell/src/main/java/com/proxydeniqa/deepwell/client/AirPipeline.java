package com.proxydeniqa.deepwell.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import com.proxydeniqa.deepwell.DeepwellMod;
import com.proxydeniqa.deepwell.land.Posts;
import com.proxydeniqa.deepwell.land.Toll;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.slf4j.Logger;

/** Два прохода поверх кадра: туман в половинном размере, потом свод с расщелиной, живой свет и склейка. */
final class AirPipeline {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String[] NAMES = {"air", "air_mix", "pit"};
    private static final Map<String, ShaderInstance> SHADERS = new HashMap<>();
    @Nullable
    private static RenderTarget scene;
    @Nullable
    private static RenderTarget fog;

    /** Всё для одного кадра. Точки ламп и толкателей - от камеры. */
    static final class Frame {
        Matrix4f view, projection;
        float[] cam = new float[3];
        float haze, top, floor, bright;
        /** Дорога наверх (x, z) и водопад (x, z), номер слоя, размах изгиба расщелины. */
        float[] marks = new float[4];
        int layer;
        float bend = 1;
        /** Карта далёкой земли, 0 - её нет. */
        int land;
        Mood mood;
        float[] air = new float[3], mist = new float[3], sun = new float[3], sky = new float[3];
        /** Поворот расщелины (cos, sin), половины длины и ширины. */
        float[] rift = new float[4];
        float dim = 1, sunPower, night, rain, veil, time, driftX, driftZ;
        final float[] push = new float[16];
        final float[][] lamps = new float[3][16];
        final float[][] glows = new float[3][16];
        /** full - наш объёмный туман, pack - включён шейдерпак: его блоки не перекрашиваем. */
        boolean full, pack;
    }

    /** Висячие колокола слоя 2 для шейдера: по четыре в матрице. */
    private static final float[][] BELLS = new float[4][16];

    static {
        for (int i = 0; i < 16; i++) {
            for (int k = 0; k < 4; k++) {
                BELLS[i / 4][i % 4 * 4 + k] = (float) Toll.BELLS[i][k];
            }
        }
    }

    /** Зарядные столбы слоя для шейдера: x, z от середины слоя, высота земли, 1 = есть. */
    private static final float[][] POSTS = new float[3][32];

    static {
        for (int layer = 1; layer <= 2; layer++) {
            int k = 0;
            for (int[] one : Posts.of(layer)) {
                POSTS[layer][k++] = one[0] - (layer == 1 ? 0 : Toll.MID_X) + 0.5F;
                POSTS[layer][k++] = one[1] - (layer == 1 ? 0 : Toll.MID_Z) + 0.5F;
                POSTS[layer][k++] = Posts.top(layer, one);
                POSTS[layer][k++] = 1;
            }
        }
    }

    private static float[] posts(int layer, int from) {
        return java.util.Arrays.copyOfRange(POSTS[layer], from * 4, from * 4 + 16);
    }

    static void register(RegisterShadersEvent event) {
        SHADERS.clear();
        for (String name : NAMES) {
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), DeepwellMod.id(name), DefaultVertexFormat.POSITION), shader -> SHADERS.put(name, shader));
            } catch (IOException e) {
                LOGGER.error("deepwell: shader {} did not load, the abyss will use plain fog", name, e);
            }
        }
    }

    static boolean ready() {
        return SHADERS.size() == NAMES.length;
    }

    static void draw(Frame f) {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (scene == null || scene.width != main.width || scene.height != main.height) {
            scene = target(scene, main.width, main.height, false);
            fog = target(fog, Math.max(1, main.width / 2), Math.max(1, main.height / 2), true);
        }
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, scene.frameBufferId);
        GL30.glBlitFramebuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        scene.copyDepthFrom(main);
        Matrix4f back = new Matrix4f(f.projection).mul(f.view).invert();
        for (ShaderInstance s : SHADERS.values()) {
            s.safeGetUniform("InvViewProj").set(back);
            s.safeGetUniform("Screen").set((float) main.width, (float) main.height);
            s.safeGetUniform("Cam").set(f.cam[0], f.cam[1], f.cam[2]);
            s.safeGetUniform("Shaft").set(f.haze, f.top, f.floor, f.bright);
            s.safeGetUniform("Rift").set(f.rift[0], f.rift[1], f.rift[2], f.rift[3]);
            s.safeGetUniform("Marks").set(f.marks[0], f.marks[1], f.marks[2], f.marks[3]);
            s.safeGetUniform("Bend").set(f.bend);
            s.safeGetUniform("Layer").set((float) f.layer);
            s.safeGetUniform("Sea").set(FarLand.sea(f.layer, 0), FarLand.sea(f.layer, 1), FarLand.sea(f.layer, 2));
            s.safeGetUniform("Rock").set(f.mood.rock()[0], f.mood.rock()[1], f.mood.rock()[2]);
            s.safeGetUniform("AirColor").set(f.air[0], f.air[1], f.air[2]);
            s.safeGetUniform("MistColor").set(f.mist[0], f.mist[1], f.mist[2]);
            s.safeGetUniform("SkyColor").set(f.sky[0], f.sky[1], f.sky[2]);
            s.safeGetUniform("Fog").set(f.mood.density(), f.mood.mistDensity(), f.mood.mistHigh());
            s.safeGetUniform("Sun").set(f.sun[0], f.sun[1], f.sun[2], f.sunPower);
            s.safeGetUniform("Drift").set(f.driftX, f.driftZ, f.time, f.veil);
            s.safeGetUniform("Sky").set(f.night, f.rain, f.land == 0 ? 0F : 1F, f.full ? 1F : 0F);
            s.safeGetUniform("Dim").set(f.dim);
            s.safeGetUniform("Pack").set(f.pack ? 1F : 0F);
            s.safeGetUniform("Push").set(new Matrix4f().set(f.push));
            for (int i = 0; i < 4; i++) {
                s.safeGetUniform("Bells" + i).set(new Matrix4f().set(BELLS[i]));
            }
            s.safeGetUniform("Posts0").set(new Matrix4f().set(posts(f.layer, 0)));
            s.safeGetUniform("Posts1").set(new Matrix4f().set(posts(f.layer, 4)));
            for (int i = 0; i < 3; i++) {
                s.safeGetUniform("Lamps" + i).set(new Matrix4f().set(f.lamps[i]));
                s.safeGetUniform("Glow" + i).set(new Matrix4f().set(f.glows[i]));
            }
        }
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        if (f.full) {
            fog.bindWrite(true);
            ShaderInstance march = SHADERS.get("air");
            march.setSampler("SceneDepth", scene.getDepthTextureId());
            screen(march);
        }
        main.bindWrite(true);
        ShaderInstance mix = SHADERS.get("air_mix");
        mix.setSampler("Scene", scene.getColorTextureId());
        mix.setSampler("SceneDepth", scene.getDepthTextureId());
        mix.setSampler("FogMap", fog.getColorTextureId());
        mix.setSampler("Land", f.land == 0 ? fog.getColorTextureId() : f.land);
        mix.setSampler("Mouth", Gate.mouth());
        mix.setSampler("Above", Gate.above());
        screen(mix);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
    }

    /** Темнота во входе на острове: чем глубже, тем чернее. Один проход, только когда вход рядом. */
    static void pit(Matrix4f view, Matrix4f projection, net.minecraft.world.phys.Vec3 eye, float day, float time) {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (scene == null || scene.width != main.width || scene.height != main.height) {
            scene = target(scene, main.width, main.height, false);
            fog = target(fog, Math.max(1, main.width / 2), Math.max(1, main.height / 2), true);
        }
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, main.frameBufferId);
        GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, scene.frameBufferId);
        GL30.glBlitFramebuffer(0, 0, main.width, main.height, 0, 0, main.width, main.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        scene.copyDepthFrom(main);
        ShaderInstance s = SHADERS.get("pit");
        s.safeGetUniform("InvViewProj").set(new Matrix4f(projection).mul(view).invert());
        s.safeGetUniform("Cam").set((float) (eye.x - com.proxydeniqa.deepwell.land.Pit.X0), (float) eye.y, (float) (eye.z - com.proxydeniqa.deepwell.land.Pit.Z0));
        s.safeGetUniform("Look").set(day, time);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        main.bindWrite(true);
        s.setSampler("Scene", scene.getColorTextureId());
        s.setSampler("SceneDepth", scene.getDepthTextureId());
        s.setSampler("Shore", Gate.shore());
        screen(s);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
    }

    private static RenderTarget target(@Nullable RenderTarget old, int width, int height, boolean wide) {
        if (old != null) {
            old.destroyBuffers();
        }
        RenderTarget made = new TextureTarget(width, height, true, Minecraft.ON_OSX);
        if (wide) { // свет бывает ярче единицы, а тёмный туман без запаса идёт полосами
            RenderSystem.bindTexture(made.getColorTextureId());
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA16F, width, height, 0, GL11.GL_RGBA, GL11.GL_FLOAT, (java.nio.ByteBuffer) null);
            made.setFilterMode(GL11.GL_LINEAR);
        }
        return made;
    }

    private static void screen(ShaderInstance shader) {
        RenderSystem.setShader(() -> shader);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        buffer.addVertex(-1, -1, 0);
        buffer.addVertex(1, -1, 0);
        buffer.addVertex(1, 1, 0);
        buffer.addVertex(-1, 1, 0);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private AirPipeline() {}
}
