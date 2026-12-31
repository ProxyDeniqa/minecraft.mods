package com.proxydeniqa.heaventails;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Режим парения: кто парит и по каким правилам. Само движение считает клиент игрока. */
public final class Hovering {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, HeavenTailsMod.MODID);
    /** Не сохраняется: после входа в мир парение всегда выключено. */
    private static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> HOVERING =
            ATTACHMENTS.register("hovering", () -> AttachmentType.builder(() -> Boolean.FALSE).build());

    static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    public static boolean isHovering(Player player) {
        return player.getData(HOVERING);
    }

    public static boolean canHover(Player player) {
        return HeavenTailsMod.hasWingsOut(player) && player.isAlive() && !player.isSpectator()
                && !player.isInWater() && !player.isPassenger()
                && !(player.getAbilities().flying && player.getAbilities().instabuild);
    }

    /** Меняет состояние на этой стороне (клиент или сервер). */
    public static void set(Player player, boolean hovering) {
        player.setData(HOVERING, hovering);
        // Shift в парении опускает вниз, приседать при этом не нужно.
        player.setForcedPose(hovering ? Pose.STANDING : null);
        if (hovering && player.isFallFlying()) {
            player.stopFallFlying();
        }
        if (player instanceof ServerPlayer) {
            // Без этого права сервер через 4 секунды выкинет за «запрещённый полёт».
            AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
            if (flight != null) {
                if (hovering) {
                    flight.addOrUpdateTransientModifier(new AttributeModifier(HeavenTailsMod.id("hover"), 1.0,
                            AttributeModifier.Operation.ADD_VALUE));
                } else {
                    flight.removeModifier(HeavenTailsMod.id("hover"));
                }
            }
        }
    }

    /** Клиент попросил начать или закончить парение. */
    static void request(ServerPlayer player, boolean hovering) {
        if (hovering && !canHover(player)) {
            PacketDistributor.sendToPlayer(player, new FlapNetwork.HoverSeen(player.getId(), false));
            return;
        }
        set(player, hovering);
        PacketDistributor.sendToPlayersTrackingEntity(player, new FlapNetwork.HoverSeen(player.getId(), hovering));
    }

    private static void stopByServer(ServerPlayer player) {
        set(player, false);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new FlapNetwork.HoverSeen(player.getId(), false));
    }

    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && isHovering(player)) {
            player.resetFallDistance();
            if (!canHover(player)) {
                stopByServer(player);
            } else if (player.getAbilities().flying) {
                player.getAbilities().flying = false; // обычный полёт в выживании не выдаём
                player.onUpdateAbilities();
            }
        }
    }

    static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player target && event.getEntity() instanceof ServerPlayer watcher
                && isHovering(target)) {
            PacketDistributor.sendToPlayer(watcher, new FlapNetwork.HoverSeen(target.getId(), true));
        }
    }

    static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isHovering(player)) {
            stopByServer(player);
        }
    }

    /** В воздухе блоки ломаются в 5 раз медленнее. В парении этого штрафа нет. */
    static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (isHovering(player) && !player.onGround()) {
            event.setNewSpeed(event.getNewSpeed() * 5);
        }
    }

    private Hovering() {}
}
