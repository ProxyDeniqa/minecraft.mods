package com.proxydeniqa.dragonphone;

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

/** Киберфон. ПКМ - позвонить или сесть верхом, Shift + ПКМ - отпустить дракона. */
public class DragonPhoneItem extends Item {
    public DragonPhoneItem(Item.Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC).fireResistant());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer serverPlayer) {
            if (player.isShiftKeyDown()) {
                Calls.dismiss(serverPlayer);
            } else {
                Calls.dial(serverPlayer);
            }
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.dragonphone.call").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.dragonphone.dismiss").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.dragonphone.rest").withStyle(ChatFormatting.GRAY));
    }
}
