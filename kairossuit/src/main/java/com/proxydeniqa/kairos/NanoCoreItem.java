package com.proxydeniqa.kairos;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Ядро с наночастицами. Костюм работает, пока оно лежит в инвентаре. */
public class NanoCoreItem extends Item {
    public NanoCoreItem(Item.Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            Suit.toggle(serverPlayer);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        for (String line : new String[] {"toggle", "fly", "boost", "jump", "pulse", "beam", "shield", "swarm", "blade", "dash", "guard", "nova"}) {
            tooltip.add(Component.translatable("tooltip.kairossuit." + line).withStyle(ChatFormatting.AQUA));
        }
    }
}
