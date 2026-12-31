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

public class AccessoryItem extends Item {
    private final int slot;

    public AccessoryItem(Properties properties, int slot) {
        super(properties);
        this.slot = slot;
    }

    public int slot() {
        return this.slot;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return wear(level, player, hand);
    }

    /** Надеть из руки, старая вещь возвращается в руку. */
    protected InteractionResultHolder<ItemStack> wear(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(held);
        Outfit.Inv inv = Outfit.of(player);
        ItemStack old = inv.getStackInSlot(this.slot).copy();
        inv.setStackInSlot(this.slot, held.copyWithCount(1));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1.0F, 1.1F);
        return InteractionResultHolder.consume(old);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tip.newyear.slot", Component.translatable("slot.newyear." + Outfit.SLOT_NAMES[this.slot])).withStyle(ChatFormatting.AQUA));
        Tips.add(stack, lines);
    }
}
