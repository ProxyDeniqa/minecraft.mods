package com.proxydeniqa.mechforge;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** Сердце титана: ядро хозяина логова. ПКМ по ангару - ядро становится трофеем игрока. */
public class HeartItem extends Item {
    /** Номер ядра в Build.Core. */
    private final int core;

    public HeartItem(Properties properties, int core) {
        super(properties);
        this.core = core;
    }

    /** Раньше самого блока: иначе ангар открыл бы меню. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !(context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof HangarBlock)) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level) {
            Garage.add(level, player.getUUID(), 7, core, true);
            level.playSound(null, context.getClickedPos(), MechSounds.UPGRADE.get(), net.minecraft.sounds.SoundSource.BLOCKS, 1, 0.8F);
            Feats.give(player, "heart");
            stack.consume(1, player);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.mechforge.heart.from").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.mechforge.heart.use").withStyle(ChatFormatting.DARK_GRAY));
    }
}
