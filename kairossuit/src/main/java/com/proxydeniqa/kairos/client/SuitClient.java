package com.proxydeniqa.kairos.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.proxydeniqa.kairos.KairosMod;
import com.proxydeniqa.kairos.Suit;
import com.proxydeniqa.kairos.SuitNetwork;
import com.proxydeniqa.kairos.SuitTuning;
import com.proxydeniqa.kairos.client.fx.PlasmaPipeline;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@Mod(value = KairosMod.MODID, dist = Dist.CLIENT)
public class SuitClient {
    private static final String CATEGORY = "key.categories.kairossuit";
    private static final KeyMapping TOGGLE = new KeyMapping("key.kairossuit.toggle", InputConstants.KEY_B, CATEGORY);
    private static final KeyMapping WEAPON = new KeyMapping("key.kairossuit.laser", InputConstants.KEY_C, CATEGORY);
    private static final KeyMapping SHIELD = new KeyMapping("key.kairossuit.shield", InputConstants.KEY_H, CATEGORY);
    private static final KeyMapping SWARM = new KeyMapping("key.kairossuit.swarm", InputConstants.KEY_X, CATEGORY);
    private static final KeyMapping JUMP = new KeyMapping("key.kairossuit.jump", InputConstants.KEY_LALT, CATEGORY);

    private static final KeyMapping BLADE = new KeyMapping("key.kairossuit.blade", InputConstants.KEY_R, CATEGORY);
    private static final KeyMapping DASH = new KeyMapping("key.kairossuit.dash", InputConstants.KEY_V, CATEGORY);
    private static final KeyMapping GUARD = new KeyMapping("key.kairossuit.guard", InputConstants.KEY_N, CATEGORY);
    private static final KeyMapping NOVA = new KeyMapping("key.kairossuit.nova", InputConstants.KEY_M, CATEGORY);

    private static boolean attackDown;
    private static int dash;
    private static Vec3 dashWay = Vec3.ZERO;
    private static int nova;
    private static boolean weaponDown;
    private static boolean shieldDown;
    private static boolean boostDown;
    /** Рывок вверх с земли: сколько тиков осталось. */
    private static int launch;
    private static int slam;
    private static Vec3 cruise = Vec3.ZERO;

    public SuitClient(IEventBus modBus) {
        modBus.addListener(SuitClient::addLayers);
        modBus.addListener(SuitClient::registerRenderer);
        modBus.addListener(SuitClient::registerKeys);
        modBus.addListener(PlasmaPipeline::register);
        NeoForge.EVENT_BUS.addListener(SuitClient::readKeys);
        NeoForge.EVENT_BUS.addListener(SuitClient::tickPlayer);
        NeoForge.EVENT_BUS.addListener(SuitClient::drawHud);
        NeoForge.EVENT_BUS.addListener(SuitFx::tick);
        NeoForge.EVENT_BUS.addListener(SuitFx::render);
        NeoForge.EVENT_BUS.addListener(SuitFx::turnCamera);
        NeoForge.EVENT_BUS.addListener(SuitFx::turnFov);
        NeoForge.EVENT_BUS.addListener(SuitLayer::renderFirstPersonArm);
    }

    private static void registerRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(KairosMod.GUARD.get(), GuardRenderer::new);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE);
        event.register(WEAPON);
        event.register(SHIELD);
        event.register(SWARM);
        event.register(JUMP);
        event.register(BLADE);
        event.register(DASH);
        event.register(GUARD);
        event.register(NOVA);
    }

    private static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new SuitLayer(renderer));
            }
        }
    }

    private static void readKeys(ClientTickEvent.Post event) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            weaponDown = shieldDown = boostDown = false;
            return;
        }
        while (TOGGLE.consumeClick()) {
            send(Suit.KEY_TOGGLE, true);
        }
        boolean on = Suit.of(player).on();
        while (SWARM.consumeClick()) {
            if (on) {
                send(Suit.KEY_SWARM, true);
            }
        }
        while (JUMP.consumeClick()) {
            if (on) {
                send(Suit.KEY_JUMP, true);
            }
        }
        press(BLADE, Suit.KEY_BLADE, on);
        press(DASH, Suit.KEY_DASH, on);
        press(NOVA, Suit.KEY_NOVA, on);
        press(GUARD, Suit.KEY_GUARD, true); // вернуть стража можно и без костюма
        boolean attack = on && Suit.of(player).blade() && Minecraft.getInstance().screen == null
                && Minecraft.getInstance().options.keyAttack.isDown();
        if (attack && !attackDown) {
            send(Suit.KEY_SLASH, true);
        }
        attackDown = attack;
        // Форсаж: клавиша бега, пока летишь вперёд.
        boolean boost = on && player.getAbilities().flying && player.zza > 0 && !player.isPassenger()
                && Minecraft.getInstance().options.keySprint.isDown();
        if (boostDown != boost) {
            boostDown = boost;
            send(Suit.KEY_BOOST, boost);
        }
        if (weaponDown != (on && WEAPON.isDown())) {
            weaponDown = !weaponDown;
            send(Suit.KEY_WEAPON, weaponDown);
        }
        if (shieldDown != (on && SHIELD.isDown())) {
            shieldDown = !shieldDown;
            send(Suit.KEY_SHIELD, shieldDown);
        }
    }

    private static void press(KeyMapping key, int id, boolean use) {
        while (key.consumeClick()) {
            if (use) {
                send(id, true);
            }
        }
    }

    /** Куда рывок: по нажатым клавишам движения, без них назад. */
    static Vec3 dash() {
        Player player = Minecraft.getInstance().player;
        double yaw = Math.toRadians(player.getYRot());
        double ahead = Math.signum(player.zza);
        double left = Math.signum(player.xxa);
        if (ahead == 0 && left == 0) {
            ahead = -1;
        }
        dashWay = new Vec3(-Math.sin(yaw) * ahead + Math.cos(yaw) * left, 0, Math.cos(yaw) * ahead + Math.sin(yaw) * left).normalize();
        dash = SuitTuning.DASH_TICKS;
        return dashWay;
    }

    static void nova() {
        nova = 1;
    }

    private static void send(int key, boolean down) {
        PacketDistributor.sendToServer(new SuitNetwork.Key(key, down));
    }

    static void launch() {
        launch = 9;
    }

    /** Движение своего игрока: форсаж, старт с земли и падение метеором. */
    private static void tickPlayer(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player != Minecraft.getInstance().player) {
            return;
        }
        Suit.State state = Suit.of(player);
        Vec3 now = player.getDeltaMovement();
        if (!state.on() || player.isPassenger()) {
            launch = slam = dash = nova = 0;
            cruise = now;
            return;
        }
        if (nova > 0) { // взлёт, потом висит на месте, пока сжимается звезда
            nova++;
            dash = launch = 0;
            if (nova > SuitTuning.NOVA_RISE + SuitTuning.NOVA_CHARGE + 4 || nova > 8 && !state.nova()) {
                nova = 0;
            }
            if (!player.getAbilities().flying) {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            }
            double up = nova > 0 && nova < SuitTuning.NOVA_RISE ? 0.42 * Math.sin(Math.PI * (nova + 1) / (SuitTuning.NOVA_RISE + 2)) : 0;
            player.setDeltaMovement(now.x * 0.4, up, now.z * 0.4);
            return;
        }
        if (dash > 0) {
            dash--;
            double keep = dash == 0 ? 0.25 : SuitTuning.DASH_SPEED;
            player.setDeltaMovement(dashWay.x * keep, player.onGround() ? now.y : 0, dashWay.z * keep);
            return;
        }
        if (state.slam()) {
            slam++;
            launch = 0;
            if (player.getAbilities().flying) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
            // Короткий замах вверх, потом всё быстрее вниз.
            double y = slam <= SuitTuning.SLAM_WINDUP ? 0.62 - 0.08 * slam
                    : -Math.min(SuitTuning.SLAM_SPEED, 0.6 + 0.35 * (slam - SuitTuning.SLAM_WINDUP));
            player.setDeltaMovement(now.x * 0.8, y, now.z * 0.8);
            return;
        }
        slam = 0;
        if (launch > 0) {
            launch--;
            player.setDeltaMovement(now.x, SuitTuning.LAUNCH_SPEED * Math.min(1, launch / 5.0), now.z);
            if (launch == 0) {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
            }
            return;
        }
        if (state.boost() && player.getAbilities().flying) {
            // Скорость поворачивает за взглядом не сразу, поэтому в вираже заносит.
            cruise = cruise.lerp(player.getViewVector(1).scale(SuitTuning.BOOST_SPEED), 0.17);
            player.setDeltaMovement(cruise);
        } else {
            cruise = now;
        }
    }

    /** Полоса энергии слева внизу. */
    private static void drawHud(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui) {
            return;
        }
        float shown = Suit.of(player).on() ? SuitFx.progress(player, 1) : 0;
        if (shown <= 0) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        float energy = Suit.of(player).energy() / SuitTuning.ENERGY;
        int width = 82;
        int x = 8;
        int y = graphics.guiHeight() - 22;
        graphics.fill(x - 2, y - 2, x - 2 + (int) ((width + 4) * shown), y + 8, 0xC010131F);
        // Десять ячеек, как заряд батареи.
        for (int i = 0; i < 10; i++) {
            boolean full = energy * 10 > i + 0.05F && shown > i / 10F;
            int color = !full ? 0xFF2A3154 : energy < SuitTuning.RESTART_AT / SuitTuning.ENERGY ? 0xFF8566FF : 0xFF62F2CB;
            graphics.fill(x + i * 8, y, x + i * 8 + 7, y + 6, color);
        }
        float stored = Suit.of(player).stored();
        if (stored > 0.01F) { // накопленный щитом удар
            graphics.fill(x - 2, y + 9, x + width, y + 14, 0xC010131F);
            graphics.fill(x, y + 10, x + Math.round((width - 2) * Math.min(1, stored)), y + 13, stored > 0.65F ? 0xFFA78FFF : 0xFF8566FF);
        }
        if (SuitFx.swarming(player)) {
            // Сколько рою ещё летать: полоска тает справа.
            graphics.drawString(minecraft.font, Component.translatable("hud.kairossuit.swarm"), x + width + 6, y - 12, 0x62F2CB);
            graphics.fill(x + width + 4, y - 2, x + width + 50, y + 8, 0xC010131F);
            graphics.fill(x + width + 6, y, x + width + 6 + Math.round(42 * SuitFx.swarmLeft(player)), y + 6, 0xFF3FD9B0);
        }
        if (shown >= 1) {
            graphics.drawString(minecraft.font, Component.translatable("hud.kairossuit.energy", Math.round(energy * 100)),
                    x, y - 12, 0xD5FFF2);
        }
    }
}
