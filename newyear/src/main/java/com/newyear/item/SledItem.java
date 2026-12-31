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

import com.newyear.entity.Sled;

public class SledItem extends Item {
    public SledItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            Sled sled = ModEntities.SLED.get().create(level);
            if (sled == null) return InteractionResult.FAIL;
            Vec3 at = context.getClickLocation();
            sled.moveTo(at.x, at.y + 0.05D, at.z, context.getRotation(), 0.0F);
            if (!level.noCollision(sled, sled.getBoundingBox().deflate(0.05D))) return InteractionResult.FAIL;
            level.addFreshEntity(sled);
            level.playSound(null, at.x, at.y, at.z, NewYear.BELLS.get(), SoundSource.NEUTRAL, 0.7F, 1.0F);
            if (context.getPlayer() == null || !context.getPlayer().hasInfiniteMaterials()) context.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Tips.add(stack, lines);
    }
}
