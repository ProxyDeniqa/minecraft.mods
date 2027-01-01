package com.proxydeniqa.mechforge;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Подводный набор для робота. Ставит его сам робот: см. Mech.mobInteract. */
public class MarineKitItem extends Item {
    public MarineKitItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.mechforge.marine_kit.what").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.mechforge.marine_kit.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
