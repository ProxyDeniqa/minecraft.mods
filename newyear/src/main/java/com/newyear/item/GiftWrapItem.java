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
import net.minecraft.world.item.component.ItemLore;

/** Заворачивает предмет из левой руки в подарок. */
public class GiftWrapItem extends Item {
    public GiftWrapItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack paper = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(paper);
        ItemStack inside = player.getOffhandItem();
        if (inside.isEmpty() || inside.is(ModItems.WRAPPED.get()) || !inside.getItem().canFitInsideContainerItems()) {
            player.displayClientMessage(Component.translatable("msg.newyear.wrap_empty"), true);
            return InteractionResultHolder.fail(paper);
        }
        if (player instanceof ServerPlayer sp) {
            ItemStack gift = new ItemStack(ModItems.WRAPPED.get());
            gift.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(inside.copy())));
            gift.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("msg.newyear.from", player.getName()).withStyle(ChatFormatting.GOLD))));
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            paper.consume(1, player);
            Midnight.give(sp, gift);
            level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Tips.add(stack, lines);
    }
}
