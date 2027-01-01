package com.proxydeniqa.deepwell;

import com.proxydeniqa.deepwell.client.AirHost;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class DeepNetwork {
    /** Воздух слоя для пробы в обычном мире. layer 0 = как всегда. Середина шахты x, z, радиус и высота верхнего края. */
    record Air(int layer, float x, float z, float radius, float top, float floor) implements CustomPacketPayload {
        static final Type<Air> TYPE = new Type<>(DeepwellMod.id("air"));
        static final StreamCodec<RegistryFriendlyByteBuf, Air> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Air::layer, ByteBufCodecs.FLOAT, Air::x, ByteBufCodecs.FLOAT, Air::z,
                ByteBufCodecs.FLOAT, Air::radius, ByteBufCodecs.FLOAT, Air::top, ByteBufCodecs.FLOAT, Air::floor, Air::new);

        @Override
        public Type<Air> type() {
            return TYPE;
        }
    }

    /** Открыт ли вход в бездну на острове: клиент рисует в нём темноту. */
    record Hole(boolean open) implements CustomPacketPayload {
        static final Type<Hole> TYPE = new Type<>(DeepwellMod.id("hole"));
        static final StreamCodec<RegistryFriendlyByteBuf, Hole> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Hole::open, Hole::new);

        @Override
        public Type<Hole> type() {
            return TYPE;
        }
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(Hole.TYPE, Hole.CODEC, (hole, context) -> com.proxydeniqa.deepwell.client.Gate.open = hole.open())
                .playToClient(Air.TYPE, Air.CODEC, (air, context) -> AirHost.force(air.layer(), air.x(), air.z(), air.radius(), air.top(), air.floor()));
    }

    private DeepNetwork() {}
}
