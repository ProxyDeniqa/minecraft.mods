package com.proxydeniqa.kairos.client.fx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import com.proxydeniqa.kairos.KairosMod;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.slf4j.Logger;

/**
 * Свой видеоконвейер поверх кадра Minecraft: кубики роя, ожоги, дым, струи, щит, луч, сияние,
 * свет на блоках и преломление. Когда эффектов нет, не делает ничего.
 */
public final class PlasmaPipeline {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String[] NAMES = {"fx", "beam", "jet", "brick", "scorch_dark", "scorch_glow", "smoke", "bloom_down", "bloom_up", "final"};
    private static final int SIZES = 6;

    private static final Map<String, ShaderInstance> SHADERS = new HashMap<>();
    /** Копия кадра с глубиной, свечение, и уменьшенные копии свечения. */
    @Nullable
    private static RenderTarget scene;
    @Nullable
    private static RenderTarget glow;
    private static final RenderTarget[] BLOOM = new RenderTarget[SIZES];
    private static boolean broken;

    public static void register(RegisterShadersEvent event) {
        SHADERS.clear();
        broken = false;
        for (String name : NAMES) {
            VertexFormat format = name.startsWith("bloom") || name.equals("final") ? DefaultVertexFormat.POSITION : DefaultVertexFormat.POSITION_TEX_COLOR;
            try {
                event.registerShader(new ShaderInstance(event.getResourceProvider(), KairosMod.id(name), format), shader -> SHADERS.put(name, shader));
            } catch (IOException e) {
                LOGGER.error("Kairos: shader {} did not load, plasma effects are off", name, e);
                broken = true;
            }
        }
    }

    private static boolean ready() {
        return !broken && SHADERS.size() == NAMES.length;
    }

    /** Всё, что нужно шейдерам в этом кадре. */
    public record Frame(SuitScene scene, @Nullable SuitScene.Beam beam, Vec3 camera, Matrix4f view, Matrix4f projection, float time) {}

    public static void draw(Frame frame) {
        if (!ready()) {
            return;
        }
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        prepare(main);
        SuitScene fx = frame.scene();
        Matrix4f all = new Matrix4f(frame.projection()).mul(frame.view());
        Matrix4f back = new Matrix4f(all).invert();
        Vec3 camera = frame.camera();
        SuitScene.Beam beam = frame.beam();
        boolean live = beam != null && beam.charge <= 0 && beam.fade > 0;
        float[] a = beam == null ? new float[3] : near(beam.from, camera);
        float[] b = beam == null ? new float[3] : near(beam.to, camera);
        float radius = live ? beam.width() * (0.5F + 0.5F * beam.fade) : 0.01F;
        for (ShaderInstance shader : SHADERS.values()) {
            shader.safeGetUniform("ViewProj").set(all);
            shader.safeGetUniform("InvViewProj").set(back);
            shader.safeGetUniform("Screen").set((float) main.width, (float) main.height);
            shader.safeGetUniform("Time").set(frame.time());
            shader.safeGetUniform("Origin").set(wrap(camera.x), wrap(camera.y), wrap(camera.z));
            shader.safeGetUniform("BeamA").set(a[0], a[1], a[2]);
            shader.safeGetUniform("BeamB").set(b[0], b[1], b[2]);
            shader.safeGetUniform("Radius").set(radius);
            shader.safeGetUniform("Power").set(beam == null ? 0 : beam.power);
            shader.safeGetUniform("Fade").set(live ? beam.fade : 0);
        }

        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.enableBlend();

        // 1. Непрозрачные кубики, потом копоть и дым прямо на кадр.
        main.bindWrite(true);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        mesh(SHADERS.get("brick"), fx.bricks);
        RenderSystem.depthMask(false);
        copy(main, scene);
        main.bindWrite(true);
        alpha();
        ShaderInstance soot = SHADERS.get("scorch_dark");
        soot.setSampler("SceneDepth", scene.getDepthTextureId());
        soot.safeGetUniform("Pass").set(0F);
        mesh(soot, fx.marks);
        ShaderInstance smoke = SHADERS.get("smoke");
        smoke.setSampler("SceneDepth", scene.getDepthTextureId());
        smoke.safeGetUniform("LightPos").set(fx.smokeLight[0], fx.smokeLight[1], fx.smokeLight[2]);
        smoke.safeGetUniform("LightColor").set(fx.smokeColor[0], fx.smokeColor[1], fx.smokeColor[2]);
        mesh(smoke, fx.puffs);
        copy(main, scene);

        // 2. Всё светящееся - в отдельный кадр с запасом яркости.
        glow.setClearColor(0, 0, 0, 0);
        glow.clear(Minecraft.ON_OSX);
        glow.copyDepthFrom(main);
        glow.bindWrite(true);
        additive();
        ShaderInstance ember = SHADERS.get("scorch_glow");
        ember.setSampler("SceneDepth", scene.getDepthTextureId());
        ember.safeGetUniform("Pass").set(1F);
        mesh(ember, fx.marks);
        RenderSystem.disableDepthTest();
        ShaderInstance flame = SHADERS.get("jet");
        flame.setSampler("SceneDepth", scene.getDepthTextureId());
        for (SuitScene.Jet jet : fx.jets) {
            if (jet.power > 0.03F && jet.length > 0.05F) {
                jet(flame, jet, camera);
            }
        }
        RenderSystem.enableDepthTest();
        if (live) {
            RenderSystem.disableDepthTest();
            ShaderInstance volume = SHADERS.get("beam");
            volume.setSampler("SceneDepth", scene.getDepthTextureId());
            box(volume, a, b, radius * 3);
            RenderSystem.enableDepthTest();
        }
        ShaderInstance simple = SHADERS.get("fx");
        simple.setSampler("SceneDepth", scene.getDepthTextureId());
        simple.safeGetUniform("Kind").set(0F);
        mesh(simple, fx.ribbons);
        simple.safeGetUniform("Kind").set(1F);
        mesh(simple, fx.balls);
        simple.safeGetUniform("Kind").set(3F);
        mesh(simple, fx.cells);
        simple.safeGetUniform("Kind").set(4F);
        mesh(simple, fx.shades);
        simple.safeGetUniform("Kind").set(5F);
        mesh(simple, fx.arcsOfLight);
        simple.safeGetUniform("Kind").set(6F);
        mesh(simple, fx.shells);
        RenderSystem.disableDepthTest();
        simple.safeGetUniform("Kind").set(2F);
        mesh(simple, fx.streaks);

        // 3. Сияние: сжимаем шесть раз и складываем обратно.
        RenderSystem.disableBlend();
        ShaderInstance down = SHADERS.get("bloom_down");
        RenderTarget from = glow;
        for (RenderTarget to : BLOOM) {
            down.setSampler("Source", from.getColorTextureId());
            down.safeGetUniform("Texel").set(1F / from.width, 1F / from.height);
            down.safeGetUniform("Mode").set(0F);
            to.bindWrite(true);
            screen(down);
            from = to;
        }
        additive();
        ShaderInstance up = SHADERS.get("bloom_up");
        for (int i = SIZES - 1; i > 0; i--) {
            up.setSampler("Source", BLOOM[i].getColorTextureId());
            up.safeGetUniform("Texel").set(0.5F / BLOOM[i].width, 0.5F / BLOOM[i].height);
            up.safeGetUniform("Mode").set(1F);
            BLOOM[i - 1].bindWrite(true);
            screen(up);
        }

        // 4. Итоговый кадр: свет на мире, волны, сияние.
        RenderSystem.disableBlend();
        main.bindWrite(true);
        ShaderInstance last = SHADERS.get("final");
        last.setSampler("Scene", scene.getColorTextureId());
        last.setSampler("SceneDepth", scene.getDepthTextureId());
        last.setSampler("Glow", glow.getColorTextureId());
        last.setSampler("Bloom", BLOOM[0].getColorTextureId());
        last.safeGetUniform("BeamLight").set(fx.beamLight);
        last.safeGetUniform("Dark").set(fx.dark);
        last.safeGetUniform("Warp").set(fx.warp);
        last.safeGetUniform("Lights").set(new Matrix4f().set(fx.lights));
        last.safeGetUniform("LightColors").set(new Matrix4f().set(fx.lightColors));
        last.safeGetUniform("Shocks").set(new Matrix4f().set(fx.shocks));
        last.safeGetUniform("ShockInfo").set(new Matrix4f().set(fx.shockInfo));
        screen(last);

        // Возвращаем Minecraft всё как было.
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        main.bindWrite(true);
    }

    private static float wrap(double v) {
        return (float) (v - Math.floor(v / 128) * 128);
    }

    private static float[] near(double[] p, Vec3 camera) {
        return new float[] {(float) (p[0] - camera.x), (float) (p[1] - camera.y), (float) (p[2] - camera.z)};
    }

    private static void alpha() {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
    }

    private static void additive() {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
    }

    // ---------- Кадры ----------

    private static void prepare(RenderTarget main) {
        if (scene != null && scene.width == main.width && scene.height == main.height && scene.isStencilEnabled() == main.isStencilEnabled()) {
            return;
        }
        free();
        scene = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
        glow = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
        if (main.isStencilEnabled()) { // глубина копируется только между одинаковыми форматами
            scene.enableStencil();
            glow.enableStencil();
        }
        smooth(scene, false);
        smooth(glow, true);
        int w = main.width;
        int h = main.height;
        for (int i = 0; i < SIZES; i++) {
            w = Math.max(2, w / 2);
            h = Math.max(2, h / 2);
            BLOOM[i] = new TextureTarget(w, h, false, Minecraft.ON_OSX);
            smooth(BLOOM[i], true);
        }
        main.bindWrite(true);
    }

    /** Сглаженное чтение, а для свечения ещё и числа с плавающей точкой: яркость выше единицы. */
    private static void smooth(RenderTarget target, boolean bright) {
        target.setFilterMode(GL11.GL_LINEAR);
        if (bright) {
            RenderSystem.bindTexture(target.getColorTextureId());
            GlStateManager._texImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA16F, target.width, target.height, 0, GL11.GL_RGBA, GL11.GL_FLOAT, null);
            RenderSystem.bindTexture(0);
        }
    }

    private static void free() {
        if (scene != null) {
            scene.destroyBuffers();
            glow.destroyBuffers();
            for (RenderTarget target : BLOOM) {
                target.destroyBuffers();
            }
        }
        scene = null;
        glow = null;
    }

    private static void copy(RenderTarget from, RenderTarget to) {
        to.copyDepthFrom(from);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, from.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, to.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, from.width, from.height, 0, 0, to.width, to.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }

    // ---------- Фигуры ----------

    private static void mesh(ShaderInstance shader, FxMesh mesh) {
        if (mesh.size == 0) {
            return;
        }
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float[] d = mesh.data;
        for (int i = 0; i < mesh.size; i += FxMesh.STRIDE) {
            buffer.addVertex(d[i], d[i + 1], d[i + 2]).setUv(d[i + 3], d[i + 4]).setColor(d[i + 5], d[i + 6], d[i + 7], d[i + 8]);
        }
        RenderSystem.setShader(() -> shader);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private static void screen(ShaderInstance shader) {
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        buffer.addVertex(-1, -1, 0);
        buffer.addVertex(1, -1, 0);
        buffer.addVertex(1, 1, 0);
        buffer.addVertex(-1, 1, 0);
        RenderSystem.setShader(() -> shader);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    private static void jet(ShaderInstance shader, SuitScene.Jet jet, Vec3 camera) {
        float[] a = near(jet.at, camera);
        float[] d = {(float) jet.dir[0], (float) jet.dir[1], (float) jet.dir[2]};
        shader.safeGetUniform("JetA").set(a[0], a[1], a[2]);
        shader.safeGetUniform("JetD").set(d[0], d[1], d[2]);
        shader.safeGetUniform("Drag").set((float) jet.drag[0], (float) jet.drag[1], (float) jet.drag[2]);
        shader.safeGetUniform("Length").set(jet.length);
        shader.safeGetUniform("Radius").set(jet.radius);
        shader.safeGetUniform("Power").set(jet.power);
        shader.safeGetUniform("Seed").set(jet.seed);
        float wide = jet.radius * 3 + (float) Math.sqrt(jet.drag[0] * jet.drag[0] + jet.drag[1] * jet.drag[1] + jet.drag[2] * jet.drag[2]);
        box(shader, a, new float[] {a[0] + d[0] * jet.length, a[1] + d[1] * jet.length, a[2] + d[2] * jet.length}, wide);
    }

    /** Коробка вокруг луча. Грани обходятся одинаково, чтобы шейдер отличал дальние от ближних. */
    private static void box(ShaderInstance shader, float[] from, float[] to, float r) {
        Vec3 a = new Vec3(from[0], from[1], from[2]);
        Vec3 b = new Vec3(to[0], to[1], to[2]);
        if (a.distanceToSqr(b) < 0.01) {
            return;
        }
        Vec3 d = b.subtract(a).normalize();
        Vec3 side = Math.abs(d.y) > 0.95 ? new Vec3(1, 0, 0).subtract(d.scale(d.x)).normalize() : d.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 up = side.cross(d);
        a = a.subtract(d.scale(r));
        b = b.add(d.scale(r));
        Vec3[] corner = new Vec3[8];
        for (int i = 0; i < 8; i++) {
            corner[i] = (i < 4 ? a : b).add(side.scale((i & 1) == 0 ? -r : r)).add(up.scale((i & 2) == 0 ? -r : r));
        }
        int[][] faces = {{0, 2, 3, 1}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 6, 7, 3}, {0, 4, 6, 2}, {1, 3, 7, 5}};
        Vec3 middle = a.add(b).scale(0.5);
        FxMesh mesh = new FxMesh();
        for (int[] face : faces) {
            Vec3 normal = corner[face[1]].subtract(corner[face[0]]).cross(corner[face[2]].subtract(corner[face[0]]));
            boolean outward = normal.dot(corner[face[0]].subtract(middle)) > 0;
            for (int i = 0; i < 4; i++) {
                Vec3 v = corner[face[outward ? i : 3 - i]];
                mesh.vertex((float) v.x, (float) v.y, (float) v.z, 0, 0, 1, 1, 1, 1);
            }
        }
        mesh(shader, mesh);
    }

    private PlasmaPipeline() {}
}
