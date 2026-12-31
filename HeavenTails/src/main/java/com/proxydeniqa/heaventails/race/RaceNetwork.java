package com.proxydeniqa.heaventails.race;

import com.proxydeniqa.heaventails.HeavenTailsMod;
import com.proxydeniqa.heaventails.client.ClientRaces;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class RaceNetwork {
    /** Нажата кнопка расы, см. Races.KEY_*. */
    public record Cast(int key) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Cast> TYPE = new CustomPacketPayload.Type<>(HeavenTailsMod.id("race_cast"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Cast> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Cast::key, Cast::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public record Known(int playerId, int race, int power, boolean wings) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Known> TYPE = new CustomPacketPayload.Type<>(HeavenTailsMod.id("race_known"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Known> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Known::playerId, ByteBufCodecs.VAR_INT, Known::race,
                ByteBufCodecs.VAR_INT, Known::power, ByteBufCodecs.BOOL, Known::wings, Known::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Эффект, который надо показать в точке мира. */
    public record Shown(int playerId, int what, int extra, double x, double y, double z) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Shown> TYPE = new CustomPacketPayload.Type<>(HeavenTailsMod.id("race_shown"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shown> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Shown::playerId, ByteBufCodecs.VAR_INT, Shown::what, ByteBufCodecs.VAR_INT, Shown::extra,
                ByteBufCodecs.DOUBLE, Shown::x, ByteBufCodecs.DOUBLE, Shown::y, ByteBufCodecs.DOUBLE, Shown::z, Shown::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("4");
        registrar.playToServer(Cast.TYPE, Cast.CODEC, RaceNetwork::handleCast);
        registrar.playToClient(Known.TYPE, Known.CODEC, RaceNetwork::handleKnown);
        registrar.playToClient(Shown.TYPE, Shown.CODEC, RaceNetwork::handleShown);
    }

    private static void handleCast(Cast payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            Races.cast(player, payload.key());
        }
    }

    private static void handleKnown(Known payload, IPayloadContext context) {
        if (context.player().level().getEntity(payload.playerId()) instanceof Player player) {
            Races.showRace(player, payload.race(), payload.power(), payload.wings());
        }
    }

    private static void handleShown(Shown payload, IPayloadContext context) {
        if (context.player().level().getEntity(payload.playerId()) instanceof Player player) {
            ClientRaces.show(player, payload.what(), payload.extra(), new Vec3(payload.x(), payload.y(), payload.z()));
        }
    }

    private RaceNetwork() {}
}
