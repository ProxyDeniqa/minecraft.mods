package com.newyear.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import com.newyear.*;
import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemContainerContents;

public class WrappedGiftItem extends Item {
    public WrappedGiftItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack gift = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            ItemContainerContents contents = gift.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
            // сначала убрать подарок из руки, потом выдать содержимое
            player.setItemInHand(hand, ItemStack.EMPTY);
            contents.nonEmptyItemsCopy().forEach(s -> Midnight.give(sp, s));
            Gifts.fanfare(sp.serverLevel(), player.getEyePosition().add(player.getLookAngle()));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Tips.add(stack, lines);
    }
}
