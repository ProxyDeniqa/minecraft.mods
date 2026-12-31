package com.proxydeniqa.heaventails.client;

import com.proxydeniqa.heaventails.FlapNetwork;
import com.proxydeniqa.heaventails.FlightTuning;
import com.proxydeniqa.heaventails.Hovering;
import com.proxydeniqa.heaventails.HeavenTailsMod;
import com.proxydeniqa.heaventails.WingAbilities;
import com.proxydeniqa.heaventails.WingAbilities.Action;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Кнопки способностей и всё, что при них видно и слышно. */
public final class ClientAbilities {
    private static boolean shieldAsked;
    private static boolean revealAsked;

    static void readKeys(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer player) || player != Minecraft.getInstance().player) {
            return;
        }
        boolean wearing = HeavenTailsMod.hasWingsOut(player);
        boolean shield = wearing && HeavenTailsClient.SHIELD_KEY.isDown()
                && !player.isFallFlying() && !Hovering.isHovering(player);
        if (HeavenTailsClient.SHIELD_KEY.isDown() && !wearing && !revealAsked) {
            revealAsked = true;
            ClientRaces.revealIfHidden(player);
        } else if (!HeavenTailsClient.SHIELD_KEY.isDown()) {
            revealAsked = false;
        }
        if (shield != shieldAsked) {
            shieldAsked = shield;
            ask(shield ? Action.SHIELD_ON : Action.SHIELD_OFF);
        }
        while (HeavenTailsClient.WAVE_KEY.consumeClick()) {
            if (!ClientRaces.revealIfHidden(player) && wearing) {
                ask(Action.WAVE);
            }
        }
        while (HeavenTailsClient.LEAP_KEY.consumeClick()) {
            if (!ClientRaces.revealIfHidden(player) && wearing && player.onGround()) {
                ask(Action.LEAP);
            }
        }
    }

    private static void ask(Action action) {
        PacketDistributor.sendToServer(new FlapNetwork.AbilityRequest(action.ordinal()));
    }

    /** За крыльями можно идти, но медленно. */
    static void slowDown(MovementInputUpdateEvent event) {
        if (WingAbilities.isShielding(event.getEntity())) {
            event.getInput().forwardImpulse *= FlightTuning.SHIELD_WALK;
            event.getInput().leftImpulse *= FlightTuning.SHIELD_WALK;
        }
    }

    /** Сервер сообщил, что игрок применил способность. */
    public static void show(Player player, Action action) {
        WingState wings = ClientFlight.state(player);
        switch (action) {
            case SHIELD_ON -> WingAbilities.showShield(player, true);
            case SHIELD_OFF -> WingAbilities.showShield(player, false);
            case SHIELD_HIT -> {
                wings.flash();
                sparks(player);
            }
            case WAVE -> wings.startAction(true);
            case LEAP -> wings.startAction(false);
            case FLOURISH -> wings.startFlourish();
        }
    }

    /** Вызывается каждый тик действия: удар волны и сам прыжок приходятся на нужный кадр. */
    static void onActionTick(Player player, boolean wave, boolean flourish, int tick) {
        boolean devil = HeavenTailsMod.isDevil(player);
        if (wave && tick == WingPose.WAVE_HIT) {
            ring(player, devil ? ParticleTypes.FLAME : ParticleTypes.END_ROD, 40, 0.45);
            ring(player, devil ? ParticleTypes.SMOKE : ParticleTypes.CLOUD, 24, 0.3);
            sound(player, SoundEvents.ENDER_DRAGON_FLAP, 1.0F, 0.6F);
            sound(player, devil ? SoundEvents.BLAZE_SHOOT : SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, devil ? 0.7F : 0.8F);
        }
        if (!wave && tick == WingPose.LEAP_AT) {
            ring(player, ParticleTypes.CLOUD, 28, 0.35);
            sound(player, SoundEvents.ENDER_DRAGON_FLAP, 0.9F, devil ? 0.6F : 0.9F);
            if (!flourish && player == Minecraft.getInstance().player && !Hovering.isHovering(player)) {
                Vec3 motion = player.getDeltaMovement();
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(motion.x + look.x * 0.35, FlightTuning.LEAP_SPEED, motion.z + look.z * 0.35);
            }
        }
    }

    private static void ring(Player player, ParticleOptions particle, int count, double speed) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            double x = Math.cos(angle);
            double z = Math.sin(angle);
            player.level().addParticle(particle, player.getX() + x * 0.9, player.getY() + 0.3, player.getZ() + z * 0.9,
                    x * speed, 0.03, z * speed);
        }
    }

    private static void sparks(Player player) {
        Vec3 look = player.getLookAngle();
        for (int i = 0; i < 8; i++) {
            player.level().addParticle(HeavenTailsMod.isDevil(player) ? ParticleTypes.FLAME : ParticleTypes.END_ROD,
                    player.getX() + look.x * 0.8 + (player.getRandom().nextDouble() - 0.5) * 0.9,
                    player.getY() + 0.7 + player.getRandom().nextDouble() * 1.0,
                    player.getZ() + look.z * 0.8 + (player.getRandom().nextDouble() - 0.5) * 0.9,
                    look.x * 0.08, 0.04, look.z * 0.08);
        }
    }

    private static void sound(Player player, SoundEvent sound, float volume, float pitch) {
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch, false);
    }

    /** От первого лица видно собственные крылья, когда они сомкнуты впереди. */
    static void renderFirstPerson(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.getHand() != InteractionHand.MAIN_HAND || player == null || player.isInvisible()
                || !HeavenTailsMod.hasWingsOut(player)) {
            return;
        }
        WingState wings = ClientFlight.state(player);
        float partialTick = event.getPartialTick();
        float shown = Math.max(wings.wrap(partialTick), -wings.gust(partialTick));
        if (shown < 0.05F) {
            return;
        }
        boolean devil = HeavenTailsMod.isDevil(player);
        PoseStack stack = event.getPoseStack();
        stack.pushPose();
        // Камера смотрит в -Z, Y вверх. Крылья опущены, чтобы поверх них было видно врагов.
        float lower = 10.0F + (1 - shown) * 14;
        stack.translate(0.0F, -(1.9F + lower) / 16.0F, 0.0F);
        stack.scale(-1.0F, -1.0F, 1.0F);
        WingsLayer.draw(stack, event.getMultiBufferSource(), event.getPackedLight(), player, partialTick,
                player.tickCount + partialTick);
        stack.popPose();
    }

    private ClientAbilities() {}
}
