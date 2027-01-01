package com.proxydeniqa.kairos;

import com.proxydeniqa.kairos.client.SuitFx;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class SuitNetwork {
    /** Игрок нажал или отпустил кнопку. */
    public record Key(int key, boolean down) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Key> TYPE = new CustomPacketPayload.Type<>(KairosMod.id("key"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Key> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Key::key, ByteBufCodecs.BOOL, Key::down, Key::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Что сейчас включено у игрока. */
    public record Seen(int playerId, int flags) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Seen> TYPE = new CustomPacketPayload.Type<>(KairosMod.id("seen"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Seen> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Seen::playerId, ByteBufCodecs.VAR_INT, Seen::flags, Seen::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Energy(float amount, float stored) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Energy> TYPE = new CustomPacketPayload.Type<>(KairosMod.id("energy"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Energy> CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, Energy::amount, ByteBufCodecs.FLOAT, Energy::stored, Energy::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * Состояние роя. targets - за кем или за чем летит каждая стая, -1: кружит вокруг хозяина.
     * carry - биты стай, которые несут добычу. left = 0: рой возвращается.
     */
    public record Swarm(int playerId, int left, int carry, List<Integer> targets) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Swarm> TYPE = new CustomPacketPayload.Type<>(KairosMod.id("swarm"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Swarm> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Swarm::playerId, ByteBufCodecs.VAR_INT, Swarm::left, ByteBufCodecs.VAR_INT, Swarm::carry,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Swarm::targets, Swarm::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // Разовые эффекты. Смысл a, b и size описан у каждого.
    /** a - точка попадания, b - нормаль, size 1 = попал, 0 = ушёл в небо. */
    public static final int FX_PULSE = 0;
    /** a - откуда прилетело (направление), size - сила 0..1. */
    public static final int FX_BLOCK = 1;
    /** b - направление, size - сила 0..1. */
    public static final int FX_RELEASE = 2;
    public static final int FX_LAUNCH = 3;
    /** b - направление. */
    public static final int FX_BOOST = 4;
    /** size - радиус. */
    public static final int FX_SLAM = 5;
    /** a - где погибла цель роя. */
    public static final int FX_SCATTER = 6;

    /** a - откуда, b - направление, size - номер взмаха 0..2. */
    public static final int FX_SLASH = 7;
    /** a - кого рассекло, b - направление. */
    public static final int FX_CUT = 8;
    public static final int FX_DASH = 9;
    /** Начало «Сверхновой». */
    public static final int FX_NOVA_START = 10;
    /** a - центр взрыва, size - радиус. */
    public static final int FX_NOVA = 11;
    /** Костюм перетекает: a - откуда. size 1: к самому игроку, 2: в точку b. */
    public static final int FX_FLOW = 12;

    public record Fx(int what, int playerId, Vec3 a, Vec3 b, float size) implements CustomPacketPayload {
        private static final StreamCodec<RegistryFriendlyByteBuf, Vec3> VEC = StreamCodec.composite(
                ByteBufCodecs.DOUBLE, v -> v.x, ByteBufCodecs.DOUBLE, v -> v.y, ByteBufCodecs.DOUBLE, v -> v.z, Vec3::new);
        public static final CustomPacketPayload.Type<Fx> TYPE = new CustomPacketPayload.Type<>(KairosMod.id("fx"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Fx> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Fx::what, ByteBufCodecs.VAR_INT, Fx::playerId, VEC, Fx::a, VEC, Fx::b, ByteBufCodecs.FLOAT, Fx::size, Fx::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("4");
        registrar.playToServer(Key.TYPE, Key.CODEC, SuitNetwork::handleKey);
        registrar.playToClient(Seen.TYPE, Seen.CODEC, SuitNetwork::handleSeen);
        registrar.playToClient(Energy.TYPE, Energy.CODEC, SuitNetwork::handleEnergy);
        registrar.playToClient(Swarm.TYPE, Swarm.CODEC, SuitNetwork::handleSwarm);
        registrar.playToClient(Fx.TYPE, Fx.CODEC, SuitNetwork::handleFx);
    }

    private static void handleKey(Key payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Suit.key(player, payload.key(), payload.down());
        }
    }

    private static void handleSeen(Seen payload, IPayloadContext context) {
        if (context.player().level().getEntity(payload.playerId()) instanceof Player player) {
            Suit.of(player).show(payload.flags());
        }
    }

    private static void handleEnergy(Energy payload, IPayloadContext context) {
        Suit.of(context.player()).showEnergy(payload.amount(), payload.stored());
    }

    private static void handleSwarm(Swarm payload, IPayloadContext context) {
        if (context.player().level().getEntity(payload.playerId()) instanceof Player player) {
            SuitFx.swarm(player, payload.left(), payload.carry(), payload.targets());
        }
    }

    private static void handleFx(Fx payload, IPayloadContext context) {
        if (context.player().level().getEntity(payload.playerId()) instanceof LivingEntity wearer) {
            SuitFx.show(wearer, payload.what(), payload.a(), payload.b(), payload.size());
        }
    }

    private SuitNetwork() {}
}
