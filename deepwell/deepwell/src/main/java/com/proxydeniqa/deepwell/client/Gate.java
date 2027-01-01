package com.proxydeniqa.deepwell.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.proxydeniqa.deepwell.DeepwellMod;
import com.proxydeniqa.deepwell.land.Edge;
import com.proxydeniqa.deepwell.land.Pit;
import com.proxydeniqa.deepwell.land.Toll;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RegisterDimensionTransitionScreenEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Граница слоёв на экране: темнота во входе на острове и густой туман, сквозь который проходишь. */
public final class Gate {
    /** Вход на острове уже есть. Говорит сервер. */
    public static boolean open;
    /** Туман после перехода: тает за секунду. */
    private static float after;
    @Nullable
    private static ClientLevel known;
    @Nullable
    private static DynamicTexture shore;

    static void start(net.neoforged.bus.api.IEventBus modBus) {
        modBus.addListener((RegisterDimensionTransitionScreenEvent event) -> {
            for (var world : new net.minecraft.resources.ResourceKey[] {DeepwellMod.LAYER_1, DeepwellMod.LAYER_2}) {
                event.registerIncomingEffect(world, Through::new);
                event.registerOutgoingEffect(world, Through::new);
            }
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Pre event) -> {
            float a = thick();
            if (a > 0.004F) {
                event.getGuiGraphics().fill(0, 0, event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(), color(a));
            }
        });
    }

    static void tick(Minecraft minecraft) {
        if (minecraft.level != known) {
            boolean between = known != null && minecraft.level != null && (abyss(known) || abyss(minecraft.level));
            known = minecraft.level;
            after = between ? 1 : 0;
        } else if (minecraft.screen == null) {
            after = Math.max(0, after - 1 / 22F);
        }
    }

    private static boolean abyss(Level level) {
        return level.dimension() == DeepwellMod.LAYER_1 || level.dimension() == DeepwellMod.LAYER_2;
    }

    /** Цвет тумана слоя, в который ведёт граница. */
    private static int color(float a) {
        Minecraft minecraft = Minecraft.getInstance();
        int rgb = 0x20262A;
        if (minecraft.level != null && minecraft.level.dimension() == DeepwellMod.LAYER_2) {
            rgb = 0x74605F;
        } else if (minecraft.level != null && minecraft.level.dimension() == DeepwellMod.LAYER_1) {
            rgb = 0xA3AEA0;
        }
        return (int) (255 * Mth.clamp(a, 0, 1)) << 24 | rgb;
    }

    private static float thick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null || minecraft.player.isSpectator()) {
            return after * after * (3 - 2 * after);
        }
        Vec3 eye = minecraft.gameRenderer.getMainCamera().getPosition();
        double near = 0;
        if (level.dimension() == Level.OVERWORLD && open && Pit.inside(eye.x, eye.y, eye.z)) {
            near = (-41 - eye.y) / 9;
        } else if (level.dimension() == DeepwellMod.LAYER_1) {
            near = eye.y > 400 ? Edge.gap(eye.x, eye.z) < 60 ? (eye.y - 495) / 8 : 0 : Edge.gapDown(eye.x, eye.z) < 3 ? (58 - eye.y) / 20 : 0;
        } else if (level.dimension() == DeepwellMod.LAYER_2 && eye.y > 400) {
            near = Toll.gap(eye.x, eye.z) < 60 ? (eye.y - 470) / 12 : 0;
        }
        float t = (float) Mth.clamp(near, 0, 1), s = after;
        return Math.max(t * t * (3 - 2 * t), s * s * (3 - 2 * s));
    }

    /** Карта берега для шейдера темноты, строится один раз. */
    static int shore() {
        if (shore == null) {
            NativeImage image = new NativeImage(Pit.W, Pit.L, false);
            for (int x = 0; x < Pit.W; x++) {
                for (int z = 0; z < Pit.L; z++) {
                    int v = Mth.clamp((int) (Pit.shore(x + Pit.X0, z + Pit.Z0) * 8 + 80), 0, 255);
                    image.setPixelRGBA(x, z, 0xFF000000 | v << 16 | v << 8 | v);
                }
            }
            shore = new DynamicTexture(image);
            shore.setFilter(true, false);
        }
        return shore.getId();
    }

    @Nullable
    private static DynamicTexture deep;

    /** Берег целиком, с расстояниями вглубь: по нему air_mix рисует дыру острова над горлом слоя 1. */
    static int mouth() {
        if (deep == null) {
            NativeImage image = new NativeImage(Pit.W, Pit.L, false);
            for (int x = 0; x < Pit.W; x++) {
                for (int z = 0; z < Pit.L; z++) {
                    int v = Mth.clamp((int) (Pit.shore(x + Pit.X0, z + Pit.Z0) * 2 + 20), 0, 255);
                    image.setPixelRGBA(x, z, 0xFF000000 | v << 16 | v << 8 | v);
                }
            }
            deep = new DynamicTexture(image);
            deep.setFilter(true, false);
        }
        return deep.getId();
    }

    @Nullable
    private static DynamicTexture sky;

    /** Холмы и острова над дырой, сняты с настоящего мира: tools/deep/pit/sky. Без файла в небе просто пусто. */
    static int above() {
        if (sky == null) {
            NativeImage image;
            try (var in = Minecraft.getInstance().getResourceManager().open(DeepwellMod.id("textures/pit_sky.png"))) {
                image = NativeImage.read(in);
            } catch (java.io.IOException e) {
                image = new NativeImage(1, 1, true);
            }
            sky = new DynamicTexture(image);
            sky.setFilter(false, false);
        }
        return sky.getId();
    }

    /** Вместо «Загрузка местности» - тот же туман. */
    private static final class Through extends ReceivingLevelScreen {
        Through(BooleanSupplier ready, Reason reason) {
            super(ready, reason);
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float t) {
            graphics.fill(0, 0, width, height, color(1));
        }

        @Override
        public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float t) {}
    }

    private Gate() {}
}
