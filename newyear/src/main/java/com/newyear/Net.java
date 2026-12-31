package com.newyear;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.ArrayList;
import java.util.List;

/** Три пакета: состояние зимы, наряд игрока для всех вокруг, нажатие клавиши. */
public final class Net {
    public record WinterPayload(boolean winter, boolean blizzard) implements CustomPacketPayload {
        public static final Type<WinterPayload> TYPE = new Type<>(NewYear.id("winter"));
        public static final StreamCodec<RegistryFriendlyByteBuf, WinterPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, WinterPayload::winter, ByteBufCodecs.BOOL, WinterPayload::blizzard, WinterPayload::new);
        @Override public Type<WinterPayload> type() { return TYPE; }
    }

    public record OutfitPayload(int entity, List<ItemStack> items) implements CustomPacketPayload {
        public static final Type<OutfitPayload> TYPE = new Type<>(NewYear.id("outfit"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OutfitPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, OutfitPayload::entity, ItemStack.OPTIONAL_LIST_STREAM_CODEC, OutfitPayload::items, OutfitPayload::new);
        @Override public Type<OutfitPayload> type() { return TYPE; }
    }

    public record KeyPayload(boolean sack) implements CustomPacketPayload {
        public static final Type<KeyPayload> TYPE = new Type<>(NewYear.id("key"));
        public static final StreamCodec<RegistryFriendlyByteBuf, KeyPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, KeyPayload::sack, KeyPayload::new);
        @Override public Type<KeyPayload> type() { return TYPE; }
    }

    static void register(RegisterPayloadHandlersEvent event) {
        var r = event.registrar("1");
        r.playToClient(WinterPayload.TYPE, WinterPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            SnowState.winter = p.winter();
            SnowState.blizzard = p.blizzard();
        }));
        r.playToClient(OutfitPayload.TYPE, OutfitPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player().level().getEntity(p.entity()) instanceof Player target) {
                Outfit.Inv inv = Outfit.of(target);
                for (int i = 0; i < Outfit.SIZE && i < p.items().size(); i++) inv.setStackInSlot(i, p.items().get(i));
            }
        }));
        r.playToServer(KeyPayload.TYPE, KeyPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
            if (ctx.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
                if (p.sack()) Outfit.openWornSack(player);
                else Outfit.openMenu(player);
            }
        }));
    }

    static OutfitPayload outfitOf(Player player) {
        Outfit.Inv inv = Outfit.of(player);
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < Outfit.SIZE; i++) {
            ItemStack copy = inv.getStackInSlot(i).copy();
            // чужим клиентам незачем знать, что лежит в мешке
            copy.remove(DataComponents.CONTAINER);
            items.add(copy);
        }
        return new OutfitPayload(player.getId(), items);
    }

    static void sendOutfit(Player player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, outfitOf(player));
    }

    private Net() {}
}
