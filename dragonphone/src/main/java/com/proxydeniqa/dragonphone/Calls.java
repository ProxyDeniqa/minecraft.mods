package com.proxydeniqa.dragonphone;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Телефонная станция: гудки, разговоры и прилёт. Работает только на сервере. */
public final class Calls {
    private static final int BUSY_WAIT = 80;

    private static final class Call {
        private int age;
        private final boolean busy;

        private Call(boolean busy) {
            this.busy = busy;
        }
    }

    private static final Map<UUID, Call> RINGING = new HashMap<>();
    private static final Map<UUID, Nox> DRAGONS = new HashMap<>();

    public static void dial(ServerPlayer player) {
        if (RINGING.containsKey(player.getUUID())) {
            return;
        }
        Nox dragon = dragonOf(player);
        if (dragon != null && dragon.level() == player.level() && dragon.distanceToSqr(player) < DragonTuning.PICKUP_RANGE * DragonTuning.PICKUP_RANGE) {
            // Телефон только зовёт. Внутрь попадают ногами: подойти и сесть через люк.
            if (dragon.isArriving()) {
                say(player, "coming", 2);
            } else if (player.getVehicle() != dragon) {
                say(player, dragon.come(player) ? "pickup" : "here", dragon.isVehicle() ? 2 : 3);
            }
            return;
        }
        RINGING.put(player.getUUID(), new Call(player.getRandom().nextFloat() < DragonTuning.BUSY_CHANCE));
    }

    public static void dismiss(ServerPlayer player) {
        Nox dragon = dragonOf(player);
        if (dragon == null) {
            player.displayClientMessage(Component.translatable("phone.dragonphone.nobody"), true);
        } else {
            say(player, "bye", 3);
            dragon.leave();
        }
    }

    /** Команда «спать / подъём». Слышит за 64 блока. */
    public static void rest(ServerPlayer player) {
        Nox dragon = dragonOf(player);
        if (dragon == null || dragon.level() != player.level() || dragon.distanceToSqr(player) > 64 * 64) {
            player.displayClientMessage(Component.translatable("phone.dragonphone.far"), true);
        } else {
            dragon.rest(player);
        }
    }

    static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Call call = RINGING.get(player.getUUID());
        if (call == null) {
            return;
        }
        int age = call.age++;
        if (age < DragonTuning.RING_TICKS) {
            if (age % 20 == 0) {
                player.displayClientMessage(Component.translatable("phone.dragonphone.ringing"), true);
            }
            if (age % 30 == 0) {
                sound(player, NoxSounds.DIAL.get(), 0.7F, 1);
            }
        } else if (age == DragonTuning.RING_TICKS && call.busy) {
            say(player, "busy", 3);
            sound(player, SoundEvents.NOTE_BLOCK_BASS.value(), 0.8F, 0.6F);
        } else if (!call.busy || age >= DragonTuning.RING_TICKS + BUSY_WAIT) {
            RINGING.remove(player.getUUID());
            answer(player, call.busy);
        }
    }

    private static void answer(ServerPlayer player, boolean calledBack) {
        if (!player.isAlive()) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        // Над головой должно быть небо: дракон размером с дом.
        if (surface(level, player.getX(), player.getZ()) > player.getY() + 2) {
            say(player, "roof", 3);
            return;
        }
        Nox dragon = dragonOf(player);
        if (dragon != null) {
            if (dragon.isVehicle()) {
                say(player, "coming", 2);
                return;
            }
            dragon.discard();
        }
        dragon = DragonPhoneMod.NOX.get().create(level);
        if (dragon == null) {
            return;
        }
        say(player, calledBack ? "callback" : "answer", calledBack ? 2 : 5);
        // Прилетает из-за спины и проносится над головой.
        Vec3 look = flat(player.getLookAngle());
        Vec3 from = player.position().add(look.scale(-44)).add(0, 30, 0);
        double top = surface(level, from.x, from.z) + 12;
        dragon.moveTo(from.x, Math.max(from.y, top), from.z, player.getYRot(), 0);
        dragon.setOwner(player);
        level.addFreshEntity(dragon);
        DRAGONS.put(player.getUUID(), dragon);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), NoxSounds.SCREECH.get(),
                SoundSource.PLAYERS, 1, 0.9F);
    }

    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        RINGING.remove(id);
        Nox dragon = DRAGONS.remove(id);
        if (dragon != null && !dragon.isRemoved()) {
            dragon.discard();
        }
    }

    /** Дракона побили: он улетает лечиться и какое-то время не берёт трубку. */
    static void tired(ServerPlayer player) {
        say(player, "tired", 2);
        player.getCooldowns().addCooldown(DragonPhoneMod.PHONE.get(), DragonTuning.HURT_COOLDOWN);
    }

    /** После портала дракон становится новым существом: запоминаем его заново. */
    static void keep(ServerPlayer player, Nox dragon) {
        Nox known = DRAGONS.get(player.getUUID());
        if (known == null || known.isRemoved()) {
            if (!dragon.isLeaving()) {
                DRAGONS.put(player.getUUID(), dragon);
            }
        } else if (known != dragon && !dragon.isLeaving()) {
            dragon.discard();
        }
    }

    @Nullable
    private static Nox dragonOf(ServerPlayer player) {
        Nox dragon = DRAGONS.get(player.getUUID());
        if (dragon != null && (dragon.isRemoved() || dragon.isLeaving())) {
            DRAGONS.remove(player.getUUID());
            return null;
        }
        return dragon;
    }

    /** Случайная реплика дракона в чат. */
    static void say(ServerPlayer player, String topic, int lines) {
        int line = 1 + player.getRandom().nextInt(lines);
        player.displayClientMessage(Component.translatable("phone.dragonphone." + "says",
                Component.translatable("phone.dragonphone." + topic + line))
                .withStyle(ChatFormatting.LIGHT_PURPLE), false);
    }

    static double surface(ServerLevel level, double x, double z) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
    }

    static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1.0E-4 ? new Vec3(0, 0, 1) : f.normalize();
    }

    private static void sound(ServerPlayer player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private Calls() {}
}
