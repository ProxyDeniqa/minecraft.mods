package com.proxydeniqa.dragonphone;

import com.proxydeniqa.dragonphone.client.BeamFx;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.joml.Vector3f;

/** Команды всадника. Всё проверяет сервер. */
public final class DragonNetwork {
    public static final int FIRE_ON = 0;
    public static final int FIRE_OFF = 1;
    public static final int EMP = 2;
    public static final int ROAR = 3;
    public static final int SLAM = 4;
    /** Лечь спать или подняться. Работает и без посадки верхом. */
    public static final int REST = 5;
    /** Всадник нажал ход, а дракон лежит. */
    public static final int RISE = 6;

    public record Order(int order) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Order> TYPE = new CustomPacketPayload.Type<>(DragonPhoneMod.id("order"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Order> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Order::order, Order::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static final int FX_FIRE = 0;
    public static final int FX_BURST = 1;
    public static final int FX_ROAR = 2;
    public static final int FX_GROUND = 3;
    public static final int FX_EMP = 4;
    public static final int FX_IMPACT = 5;
    public static final int FX_SURGE = 6;
    public static final int FX_SNORT = 7;

    /** Раскалённые блоки: позиции и жар 0..255. */
    public record Heated(List<Long> positions, List<Integer> values) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Heated> TYPE = new CustomPacketPayload.Type<>(DragonPhoneMod.id("heated"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Heated> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()), Heated::positions,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Heated::values, Heated::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Разбитые блоки: позиции, какие это были блоки и куда летят обломки. */
    public record Broken(List<Long> positions, List<Integer> states, Vector3f push, float force) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Broken> TYPE = new CustomPacketPayload.Type<>(DragonPhoneMod.id("broken"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Broken> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_LONG.apply(ByteBufCodecs.list()), Broken::positions,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Broken::states,
                ByteBufCodecs.VECTOR3F, Broken::push, ByteBufCodecs.FLOAT, Broken::force, Broken::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Разовая вспышка, волна или молния. */
    public record Shown(int what, int dragon, Vector3f a, Vector3f b, float size) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Shown> TYPE = new CustomPacketPayload.Type<>(DragonPhoneMod.id("shown"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shown> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Shown::what, ByteBufCodecs.VAR_INT, Shown::dragon,
                ByteBufCodecs.VECTOR3F, Shown::a, ByteBufCodecs.VECTOR3F, Shown::b, ByteBufCodecs.FLOAT, Shown::size, Shown::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Кого сейчас держит током. */
    public record Shocked(int dragon, List<Integer> victims) implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<Shocked> TYPE = new CustomPacketPayload.Type<>(DragonPhoneMod.id("shocked"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Shocked> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Shocked::dragon, ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), Shocked::victims, Shocked::new);

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("3");
        registrar.playToServer(Order.TYPE, Order.CODEC, DragonNetwork::handle);
        registrar.playToClient(Heated.TYPE, Heated.CODEC, DragonNetwork::handleHeated);
        registrar.playToClient(Broken.TYPE, Broken.CODEC, DragonNetwork::handleBroken);
        registrar.playToClient(Shocked.TYPE, Shocked.CODEC, DragonNetwork::handleShocked);
        registrar.playToClient(Shown.TYPE, Shown.CODEC, DragonNetwork::handleShown);
    }

    private static void handleHeated(Heated payload, IPayloadContext context) {
        BeamFx.heated(payload.positions(), payload.values());
    }

    private static void handleBroken(Broken payload, IPayloadContext context) {
        BeamFx.broken(payload.positions(), payload.states(), new Vec3(payload.push()), payload.force());
    }

    private static void handleShown(Shown payload, IPayloadContext context) {
        BeamFx.show(payload.what(), payload.dragon(), new Vec3(payload.a()), new Vec3(payload.b()), payload.size());
    }

    private static void handleShocked(Shocked payload, IPayloadContext context) {
        BeamFx.shocked(payload.dragon(), payload.victims());
    }

    private static void handle(Order payload, IPayloadContext context) {
        if (payload.order() == REST && context.player() instanceof ServerPlayer owner) {
            Calls.rest(owner);
            return;
        }
        if (context.player() instanceof ServerPlayer player && player.getVehicle() instanceof Nox dragon
                && dragon.getControllingPassenger() == player) {
            dragon.order(player, payload.order());
        }
    }

    private DragonNetwork() {}
}
