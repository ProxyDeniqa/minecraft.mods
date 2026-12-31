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

import net.minecraft.core.particles.ParticleTypes;

public class SparklerItem extends Item {
    public SparklerItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 300;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        level.playSound(player, player, SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.6F, 1.4F);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (level.isClientSide) {
            boolean right = (user.getUsedItemHand() == InteractionHand.MAIN_HAND) == (user.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT);
            Vec3 side = Vec3.directionFromRotation(0.0F, user.getYRot() + (right ? 90.0F : -90.0F));
            Vec3 at = user.getEyePosition().add(user.getLookAngle().scale(0.75D)).add(side.scale(0.4D)).add(0.0D, -0.15D, 0.0D);
            for (int i = 0; i < 4; i++) level.addParticle(i == 0 ? ParticleTypes.FIREWORK : ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z,
                    (level.random.nextDouble() - 0.5D) * (i == 0 ? 0.15D : 2.0D), (level.random.nextDouble() - 0.4D) * (i == 0 ? 0.15D : 2.0D), (level.random.nextDouble() - 0.5D) * (i == 0 ? 0.15D : 2.0D));
        } else if (left % 8 == 0) {
            level.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.25F, 1.6F);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        stack.consume(1, entity);
        return stack;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int left) {
        // погасший раньше времени огонёк тоже потрачен, но случайный клик прощаем
        if (!level.isClientSide && 300 - left > 40) stack.consume(1, entity);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Tips.add(stack, lines);
    }
}
