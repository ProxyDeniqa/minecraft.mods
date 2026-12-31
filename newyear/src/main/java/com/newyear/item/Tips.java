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

/** Подсказки берутся из файла перевода: item.newyear.имя.tip */
final class Tips {
    static void add(ItemStack stack, List<Component> lines) {
        lines.add(Component.translatable(stack.getDescriptionId() + ".tip").withStyle(ChatFormatting.GRAY));
    }

    private Tips() {}
}
