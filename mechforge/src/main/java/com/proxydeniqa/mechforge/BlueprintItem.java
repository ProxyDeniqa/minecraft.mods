package com.proxydeniqa.mechforge;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Старый чертёж. ПКМ по ангару - случайная деталь, которой ещё нет, становится своей даром. */
public class BlueprintItem extends Item {
    public BlueprintItem(Properties properties) {
        super(properties);
    }

    /** Раньше самого блока: иначе ангар открыл бы меню. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !(context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof HangarBlock)) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level && Garage.learn(level, player)) {
            level.playSound(null, context.getClickedPos(), MechSounds.UPGRADE.get(), SoundSource.BLOCKS, 0.9F, 1.1F);
            Feats.give(player, "blueprint");
            stack.consume(1, player);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.mechforge.blueprint.use").withStyle(ChatFormatting.GRAY));
    }
}
