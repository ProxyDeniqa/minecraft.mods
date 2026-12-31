package com.proxydeniqa.heaventails;

import com.proxydeniqa.heaventails.client.ClientAbilities;
import com.proxydeniqa.heaventails.client.ClientFlight;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Рассказывает остальным игрокам, что кто-то взмахнул крыльями. */
public final class FlapNetwork {
    public record FlapStart() implements CustomPacketPayload {
        public static final FlapStart INSTANCE = new FlapStart();
        public static final CustomPacketPayload.Type<FlapStart> TYPE =
                new CustomPacketPayload.Type<>(HeavenTailsMod.id("flap_start"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FlapStart> CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record FlapSeen(int playerId) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<FlapSeen> TYPE =
                new CustomPacketPayload.Type<>(HeavenTailsMod.id("flap_seen"));
        public static final StreamCodec<RegistryFriendlyByteBuf, FlapSeen> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, FlapSeen::playerId, FlapSeen::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record HoverRequest(boolean hovering) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<HoverRequest> TYPE =
                new CustomPacketPayload.Type<>(HeavenTailsMod.id("hover_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, HoverRequest> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, HoverRequest::hovering, HoverRequest::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record HoverSeen(int playerId, boolean hovering) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<HoverSeen> TYPE =
                new CustomPacketPayload.Type<>(HeavenTailsMod.id("hover_seen"));
        public static final StreamCodec<RegistryFriendlyByteBuf, HoverSeen> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, HoverSeen::playerId,
                ByteBufCodecs.BOOL, HoverSeen::hovering,
                HoverSeen::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record AbilityRequest(int action) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<AbilityRequest> TYPE =
                new CustomPacketPayload.Type<>(HeavenTailsMod.id("ability_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf, AbilityRequest> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, AbilityRequest::action, AbilityRequest::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record AbilitySeen(int playerId, int action) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<AbilitySeen> TYPE =
                new CustomPacketPayload.Type<>(HeavenTailsMod.id("ability_seen"));
        public static final StreamCodec<RegistryFriendlyByteBuf, AbilitySeen> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, AbilitySeen::playerId,
                ByteBufCodecs.VAR_INT, AbilitySeen::action,
                AbilitySeen::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private static final Map<Player, Integer> LAST_FLAP = new WeakHashMap<>();

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("2");
        registrar.playToServer(FlapStart.TYPE, FlapStart.CODEC, FlapNetwork::handleStart);
        registrar.playToClient(FlapSeen.TYPE, FlapSeen.CODEC, FlapNetwork::handleSeen);
        registrar.playToServer(HoverRequest.TYPE, HoverRequest.CODEC, FlapNetwork::handleHoverRequest);
        registrar.playToClient(HoverSeen.TYPE, HoverSeen.CODEC, FlapNetwork::handleHoverSeen);
        registrar.playToServer(AbilityRequest.TYPE, AbilityRequest.CODEC, FlapNetwork::handleAbilityRequest);
        registrar.playToClient(AbilitySeen.TYPE, AbilitySeen.CODEC, FlapNetwork::handleAbilitySeen);
    }

    private static void handleStart(FlapStart payload, IPayloadContext context) {
        Player player = context.player();
        Integer last = LAST_FLAP.get(player);
        boolean tooSoon = last != null && Math.abs(player.tickCount - last) < FlightTuning.FLAP_TICKS / 2;
        if (tooSoon || !player.isFallFlying() || !HeavenTailsMod.hasWingsOut(player)) {
            return;
        }
        LAST_FLAP.put(player, player.tickCount);
        PacketDistributor.sendToPlayersTrackingEntity(player, new FlapSeen(player.getId()));
    }

    private static void handleSeen(FlapSeen payload, IPayloadContext context) {
        if (context.player().level().getEntity(payload.playerId()) instanceof Player other) {
            ClientFlight.showFlap(other);
        }
    }

    private static void handleHoverRequest(HoverRequest payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Hovering.request(player, payload.hovering());
        }
    }

    private static void handleHoverSeen(HoverSeen payload, IPayloadContext context) {
        if (context.player().level().getEntity(payload.playerId()) instanceof Player player) {
            Hovering.set(player, payload.hovering());
        }
    }

    private static void handleAbilityRequest(AbilityRequest payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            WingAbilities.request(player, WingAbilities.Action.byId(payload.action()));
        }
    }

    private static void handleAbilitySeen(AbilitySeen payload, IPayloadContext context) {
        if (context.player().level().getEntity(payload.playerId()) instanceof Player player) {
            ClientAbilities.show(player, WingAbilities.Action.byId(payload.action()));
        }
    }

    private FlapNetwork() {}
}
