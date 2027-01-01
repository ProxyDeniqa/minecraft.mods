package com.proxydeniqa.dragonphone.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.proxydeniqa.dragonphone.DragonNetwork;
import com.proxydeniqa.dragonphone.DragonPhoneMod;
import com.proxydeniqa.dragonphone.DragonTuning;
import com.proxydeniqa.dragonphone.Melt;
import com.proxydeniqa.dragonphone.Nox;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Управление верхом, полоски способностей и камера. */
@Mod(value = DragonPhoneMod.MODID, dist = Dist.CLIENT)
public class DragonClient {
    private static final String CATEGORY = "key.categories.dragonphone";
    private static final KeyMapping ROAR = new KeyMapping("key.dragonphone.roar", InputConstants.KEY_R, CATEGORY);
    private static final KeyMapping SLAM = new KeyMapping("key.dragonphone.slam", InputConstants.KEY_V, CATEGORY);
    private static final KeyMapping REST = new KeyMapping("key.dragonphone.rest", InputConstants.KEY_N, CATEGORY);
    private static final String[] STAGES = {"leaf", "dirt", "stone", "metal", "max"};

    private static boolean firing;
    private static int riseWait;

    public DragonClient(IEventBus modBus) {
        modBus.addListener(DragonClient::registerKeys);
        modBus.addListener(DragonClient::registerRenderer);
        modBus.addListener(PlasmaPipeline::register);
        NeoForge.EVENT_BUS.addListener(DragonClient::readKeys);
        NeoForge.EVENT_BUS.addListener(DragonClient::takeMouse);
        NeoForge.EVENT_BUS.addListener(DragonClient::moveCamera);
        NeoForge.EVENT_BUS.addListener(DragonClient::drawHud);
        NeoForge.EVENT_BUS.addListener(DragonClient::hideRider);
        NeoForge.EVENT_BUS.addListener(BeamFx::tick);
        NeoForge.EVENT_BUS.addListener(BeamFx::render);
        NeoForge.EVENT_BUS.addListener(BeamFx::turnCamera);
        NeoForge.EVENT_BUS.addListener(BeamFx::turnFov);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(ROAR);
        event.register(SLAM);
        event.register(REST);
    }

    private static void registerRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DragonPhoneMod.NOX.get(), NoxRenderer::new);
    }

    /** Дракон, которым сейчас управляет игрок. */
    @Nullable
    private static Nox mount() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.player.getVehicle() instanceof Nox dragon
                && dragon.getControllingPassenger() == minecraft.player ? dragon : null;
    }

    private static void order(int order) {
        PacketDistributor.sendToServer(new DragonNetwork.Order(order));
    }

    private static void readKeys(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        Nox dragon = mount();
        press(ROAR, DragonNetwork.ROAR, dragon);
        press(SLAM, DragonNetwork.SLAM, dragon);
        while (REST.consumeClick()) { // слушается и без посадки верхом
            if (minecraft.player != null) {
                order(DragonNetwork.REST);
            }
        }
        if (dragon == null) {
            firing = false;
            return;
        }
        dragon.wantsUp = minecraft.options.keyJump.isDown();
        dragon.wantsBoost = minecraft.options.keySprint.isDown();
        riseWait--;
        if (dragon.isResting() && riseWait <= 0 && minecraft.player != null && (dragon.wantsUp || minecraft.player.input.forwardImpulse != 0)) {
            riseWait = 10;
            order(DragonNetwork.RISE);
        }
        boolean fire = minecraft.options.keyAttack.isDown() && minecraft.screen == null;
        if (fire != firing) {
            firing = fire;
            order(fire ? DragonNetwork.FIRE_ON : DragonNetwork.FIRE_OFF);
        }
    }

    private static void press(KeyMapping key, int number, @Nullable Nox dragon) {
        while (key.consumeClick()) {
            if (dragon != null) {
                order(number);
            }
        }
    }

    /** Верхом мышь командует драконом, а не рукой игрока. */
    private static void takeMouse(InputEvent.InteractionKeyMappingTriggered event) {
        Nox dragon = mount();
        if (dragon == null || event.isPickBlock()) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.isUseItem() && dragon.waitFor(DragonNetwork.EMP) == 0) {
            order(DragonNetwork.EMP);
        }
    }

    /** Кто сидит внутри, того снаружи не видно. */
    private static void hideRider(RenderPlayerEvent.Pre event) {
        if (event.getEntity().getVehicle() instanceof Nox dragon && dragon.isInside(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** Вид со стороны отъезжает, чтобы дракон помещался в кадр. */
    private static void moveCamera(CalculateDetachedCameraDistanceEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.getVehicle() instanceof Nox dragon) {
            event.setDistance(Math.max(event.getDistance(), 7.7F * dragon.bulk()));
        }
    }

    private static void drawHud(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Nox dragon = mount();
        if (dragon == null || minecraft.options.hideGui) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        int x = graphics.guiWidth() / 2 + 100;
        int y = graphics.guiHeight() - 62;
        bar(graphics, x, y, "hud.dragonphone." + (dragon.beamFade(1) <= 0 ? "fire" : dragon.beamGiant(1) > 0 ? "giant" : dragon.beamPower(1) >= Melt.OVERLOAD ? "max" : STAGES[Math.min(3, Melt.stage(dragon.beamPower(1)))]), minecraft.options.keyAttack, dragon.fuel(), 0xFFFF4FD8);
        bar(graphics, x, y + 12, "hud.dragonphone.emp", minecraft.options.keyUse, ready(dragon, DragonNetwork.EMP, DragonTuning.EMP_COOLDOWN), 0xFF5CF2FF);
        bar(graphics, x, y + 24, "hud.dragonphone.roar", ROAR, ready(dragon, DragonNetwork.ROAR, DragonTuning.ROAR_COOLDOWN), 0xFF9A5CF0);
        bar(graphics, x, y + 36, "hud.dragonphone.slam", SLAM, ready(dragon, DragonNetwork.SLAM, DragonTuning.SLAM_COOLDOWN), 0xFFE09CFF);
        bar(graphics, x, y + 48, "hud.dragonphone." + (dragon.isAsleep() ? "wake" : "sleep"), REST, 1, 0xFF6A5AC8);
    }

    private static float ready(Nox dragon, int order, int cooldown) {
        return 1 - dragon.waitFor(order) / (float) cooldown;
    }

    /** Буквы всегда латинские: на русской раскладке N подписана как «Т», и её путали с чатом. */
    private static Component label(KeyMapping key) {
        int code = key.getKey().getType() == InputConstants.Type.KEYSYM ? key.getKey().getValue() : 0;
        return code >= 65 && code <= 90 ? Component.literal(String.valueOf((char) code)) : key.getTranslatedKeyMessage();
    }

    private static void bar(GuiGraphics graphics, int x, int y, String name, KeyMapping key, float part, int color) {
        graphics.fill(x - 1, y - 1, x + 25, y + 9, 0xB0101820);
        graphics.fill(x, y, x + Math.round(24 * Math.max(0, Math.min(1, part))), y + 8, part >= 1 ? color : color & 0x90FFFFFF);
        graphics.drawString(Minecraft.getInstance().font, Component.translatable(name, label(key)), x + 29, y, part >= 1 ? 0xFFFFFF : 0x9AA4AD);
    }
}
