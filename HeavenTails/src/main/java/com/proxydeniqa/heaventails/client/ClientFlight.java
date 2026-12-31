package com.proxydeniqa.heaventails.client;

import com.proxydeniqa.heaventails.FlapNetwork;
import com.proxydeniqa.heaventails.FlightTuning;
import com.proxydeniqa.heaventails.HoverController;
import com.proxydeniqa.heaventails.Hovering;
import com.proxydeniqa.heaventails.HeavenTailsMod;
import com.proxydeniqa.heaventails.race.Races;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Рывок, планирование и парение. Движением игрока управляет его клиент, поэтому рывок считается здесь. */
public final class ClientFlight {
    private static final Map<Player, WingState> STATES = new WeakHashMap<>();
    private static int boostTick = -1;
    private static boolean ready;
    private static final HoverController HOVER = new HoverController();
    private static boolean shiftWasDown;
    private static boolean sprintWasDown;
    private static float bank;
    private static float bankOld;
    private static float lastYaw;

    public static WingState state(Player player) {
        return STATES.computeIfAbsent(player, p -> new WingState());
    }

    static void beforeTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || player != Minecraft.getInstance().player) {
            return;
        }
        Options options = Minecraft.getInstance().options;
        boolean shift = player.input.shiftKeyDown;
        boolean shiftPressed = shift && !shiftWasDown;
        boolean sprint = options.keySprint.isDown();
        boolean sprintPressed = sprint && !sprintWasDown;
        shiftWasDown = shift;
        sprintWasDown = sprint;
        boolean toggled = false;
        while (HeavenTailsClient.HOVER_KEY.consumeClick()) {
            toggled = !toggled;
        }
        if (toggled && ClientRaces.revealIfHidden(player)) {
            toggled = false; // первое нажатие только достаёт крылья
        }

        if (Hovering.isHovering(player)) {
            boostTick = -1;
            if (toggled || !Hovering.canHover(player) || player.onGround() && shift) {
                changeHover(player, false);
            } else if (sprintPressed) {
                launch(player);
            } else {
                hover(player, options);
            }
            return;
        }
        if (Hovering.canHover(player) && (toggled || shiftPressed && player.isFallFlying())) {
            startHover(player);
            return;
        }
        if (!player.isFallFlying() || !HeavenTailsMod.hasWingsOut(player)) {
            boostTick = -1;
            ready = false;
            return;
        }
        glide(player);
        boolean jump = player.input.jumping;
        // То нажатие, которым раскрыли крылья, не должно сразу давать рывок.
        if (!jump || player.getFallFlyingTicks() > 6) {
            ready = true;
        }
        if (boostTick < 0 && jump && ready) {
            startBoost(player);
        }
        if (boostTick >= 0) {
            thrust(player, (boostTick + 0.5F) / FlightTuning.FLAP_TICKS / WingPose.DOWNSTROKE);
            if (++boostTick >= FlightTuning.FLAP_TICKS) {
                boostTick = -1;
            }
        }
    }

    private static void startBoost(LocalPlayer player) {
        boostTick = 0;
        showFlap(player);
        PacketDistributor.sendToServer(FlapNetwork.FlapStart.INSTANCE);
    }

    private static void changeHover(LocalPlayer player, boolean hovering) {
        Hovering.set(player, hovering);
        PacketDistributor.sendToServer(new FlapNetwork.HoverRequest(hovering));
    }

    /** Из полёта крылья тормозят, с земли подбрасывают на блок вверх. */
    private static void startHover(LocalPlayer player) {
        Vec3 motion = player.getDeltaMovement();
        boolean ground = player.onGround();
        HOVER.start(player.getY(), motion.x, ground ? 0 : motion.y, motion.z, ground ? 0.6 : 0);
        boostTick = -1;
        changeHover(player, true);
        player.displayClientMessage(Component.translatable("message.heaventails.hover",
                Minecraft.getInstance().options.keyJump.getTranslatedKeyMessage(),
                Minecraft.getInstance().options.keyShift.getTranslatedKeyMessage(),
                Minecraft.getInstance().options.keySprint.getTranslatedKeyMessage()), true);
    }

    private static void hover(LocalPlayer player, Options options) {
        player.getAbilities().flying = false; // двойной пробел не должен включать обычный полёт
        if (player.horizontalCollision) {
            Vec3 motion = player.getDeltaMovement();
            HOVER.hitWall(motion.x, motion.z);
        }
        boolean building = options.keyUse.isDown() || options.keyAttack.isDown();
        HOVER.step(player.getY(), player.input.forwardImpulse, player.input.leftImpulse, player.getYRot(),
                player.input.jumping, player.input.shiftKeyDown, building,
                WingPose.bodyWave(state(player).beat(1)));
        player.setDeltaMovement(HOVER.vx(), HOVER.vy(), HOVER.vz());
    }

    /** Из парения сразу в полёт, с первым сильным взмахом. */
    private static void launch(LocalPlayer player) {
        changeHover(player, false);
        if (player.tryToStartFallFlying()) {
            player.connection.send(new ServerboundPlayerCommandPacket(player,
                    ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
            ready = true;
            startBoost(player);
        }
    }

    /** Крылья держат в воздухе лучше элитр, если не нырять. */
    private static void glide(LocalPlayer player) {
        Vec3 motion = player.getDeltaMovement();
        if (motion.y < 0 && player.getXRot() < 25) {
            player.setDeltaMovement(motion.x, motion.y + FlightTuning.GLIDE_LIFT, motion.z);
        }
    }

    /** Толкает вперёд по взгляду, пока крылья идут вниз. */
    private static void thrust(LocalPlayer player, float stroke) {
        if (stroke >= 1) {
            return;
        }
        double push = Math.sin(stroke * Math.PI);
        // Немного вверх: крылья не только толкают, но и поднимают.
        Vec3 look = player.getXRot() < 30 ? player.getLookAngle().add(0, 0.06, 0) : player.getLookAngle();
        Vec3 motion = player.getDeltaMovement();
        double top = FlightTuning.TOP_SPEED * Races.flightBonus(player); // свои крылья слушаются лучше
        if (motion.dot(look) >= top) {
            player.setDeltaMovement(motion.add(look.scale(0.04 * push))); // в пике не тормозим
        } else {
            Vec3 wanted = look.scale(top).subtract(motion);
            player.setDeltaMovement(motion.add(wanted.scale(FlightTuning.THRUST * push)).add(look.scale(0.08 * push)));
        }
    }

    static void afterTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide) {
            return;
        }
        if (player == Minecraft.getInstance().player) {
            float turn = Mth.wrapDegrees(player.getYRot() - lastYaw);
            lastYaw = player.getYRot();
            float target = player.isFallFlying() && HeavenTailsMod.hasWingsOut(player)
                    ? Mth.clamp(turn, -FlightTuning.BANK, FlightTuning.BANK) : 0;
            bankOld = bank;
            bank += (target - bank) * 0.15F;
        }
        // Крылья анимируются и тогда, когда прорастают или прячутся.
        if (state(player).tick(player)) {
            player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.14F, HeavenTailsMod.isDevil(player) ? 1.0F : 1.5F, false);
        }
        if (Hovering.isHovering(player)) {
            player.walkAnimation.setSpeed(0); // ноги свободно висят, а не бегут по воздуху
        }
    }

    /** Камера кренится в поворотах и чуть покачивается в парении. */
    static void tiltCamera(ViewportEvent.ComputeCameraAngles event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || event.getCamera().getEntity() != player || !HeavenTailsMod.hasWingsOut(player)) {
            return;
        }
        float partialTick = (float) event.getPartialTick();
        WingState wings = state(player);
        float sway = wings.hover(partialTick) * 0.3F * WingPose.sin(wings.beat(partialTick) * (float) (Math.PI * 2));
        event.setRoll(event.getRoll() + Mth.lerp(partialTick, bankOld, bank) + sway);
    }

    /** Анимация, звук и искры взмаха. */
    public static void showFlap(Player player) {
        state(player).startFlap();
        boolean devil = HeavenTailsMod.isDevil(player);
        float pitch = (devil ? 0.75F : 1.15F) + player.getRandom().nextFloat() * 0.2F;
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDER_DRAGON_FLAP, SoundSource.PLAYERS, 0.6F, pitch, false);
        Minecraft minecraft = Minecraft.getInstance();
        if (player == minecraft.player && minecraft.options.getCameraType().isFirstPerson()) {
            return;
        }
        for (int i = 0; i < 6; i++) {
            player.level().addParticle(devil ? ParticleTypes.FLAME : ParticleTypes.END_ROD,
                    player.getX() + (player.getRandom().nextDouble() - 0.5) * 3,
                    player.getY() + 0.3 + player.getRandom().nextDouble() * 0.5,
                    player.getZ() + (player.getRandom().nextDouble() - 0.5) * 3,
                    0.0, devil ? 0.02 : -0.05, 0.0);
        }
    }

    private ClientFlight() {}
}
