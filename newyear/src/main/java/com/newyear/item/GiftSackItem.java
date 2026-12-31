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

/** ПКМ открывает мешок в руке, Shift+ПКМ надевает на спину. */
public class GiftSackItem extends AccessoryItem {
    public GiftSackItem(Properties properties) {
        super(properties, Outfit.BACK);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) return wear(level, player, hand);
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) open(sp, stack, () -> sp.getItemInHand(hand) == stack);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static void open(ServerPlayer player, ItemStack sack, java.util.function.BooleanSupplier inPlace) {
        player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inv, p) -> new SackMenu(id, inv, sack, inPlace), sack.getHoverName()));
        player.level().playSound(null, player.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8F, 0.8F);
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }
}
