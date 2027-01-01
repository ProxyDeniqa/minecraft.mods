package com.proxydeniqa.mechforge;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Чип прошлых версий: новых не выпадает, но старым можно заплатить в ангаре вместо материалов. */
public class ChipItem extends Item {
    private final int grade;

    public ChipItem(Properties properties, int grade) {
        super(properties);
        this.grade = grade;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.mechforge." + Upgrade.NAMES[grade] + ".from").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.mechforge.chip.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
