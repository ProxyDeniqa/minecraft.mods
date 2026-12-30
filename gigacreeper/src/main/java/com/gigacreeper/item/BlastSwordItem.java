package com.gigacreeper.item;

import com.gigacreeper.Blasts;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Трофей. Правая кнопка: дорожка взрывов вперёд, как у самого босса. */
public class BlastSwordItem extends SwordItem {
    public BlastSwordItem(Tier tier, Item.Properties properties) {
        super(tier, properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            Vec3 dir = Vec3.directionFromRotation(0, player.getYRot());
            for (int i = 0; i < 4; i++) {
                Vec3 p = player.position().add(dir.scale(4.0D + i * 2.2D));
                Blasts.small(level, player, p.x, Blasts.groundY(level, p.x, player.getY(), p.z) + 0.3D, p.z, 1.6F);
            }
            stack.hurtAndBreak(4, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        player.swing(hand);
        player.getCooldowns().addCooldown(this, 120);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.gigacreeper.blast_sword.tip").withStyle(ChatFormatting.GRAY));
    }
}
