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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class BlizzardStaffItem extends Item {
    public BlizzardStaffItem(Properties properties) {
        super(properties);
    }

    /** Замедлить и подморозить. Игрока в шарфе не морозит. */
    public static void chill(ServerLevel level, LivingEntity target, int frozen, int slow, int power) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slow, power));
        if (target.canFreeze()) target.setTicksFrozen(Math.max(target.getTicksFrozen(), target.getTicksRequiredToFreeze() + frozen));
        level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY(0.6D), target.getZ(), 14, 0.3D, 0.5D, 0.3D, 0.05D);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean around = player.isSecondaryUseActive();
        if (level instanceof ServerLevel server) {
            Vec3 look = player.getLookAngle(), eye = player.getEyePosition();
            double range = around ? 6.0D : 11.0D;
            for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range))) {
                if (e == player || e.isAlliedTo(player) || e.isPassengerOfSameVehicle(player)) continue;
                Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
                if (to.length() > range || !around && to.normalize().dot(look) < 0.82D || !player.hasLineOfSight(e)) continue;
                if (!e.hurt(level.damageSources().indirectMagic(player, player), around ? 5.0F : 7.0F)) continue;
                chill(server, e, 160, 100, around ? 3 : 2);
                Vec3 push = to.multiply(1.0D, 0.0D, 1.0D).normalize();
                e.knockback(around ? 1.3D : 0.6D, -push.x, -push.z);
            }
            if (around) {
                for (int i = 0; i < 90; i++) {
                    double a = i * Math.PI * 2.0D / 90.0D;
                    server.sendParticles(ParticleTypes.SNOWFLAKE, player.getX() + Math.cos(a), player.getY() + 0.4D, player.getZ() + Math.sin(a), 0, Math.cos(a), 0.08D, Math.sin(a), 0.7D);
                }
            } else {
                for (int i = 0; i < 110; i++) {
                    Vec3 d = look.add((level.random.nextDouble() - 0.5D) * 0.6D, (level.random.nextDouble() - 0.5D) * 0.6D, (level.random.nextDouble() - 0.5D) * 0.6D);
                    Vec3 from = eye.add(look.scale(0.8D));
                    server.sendParticles(ParticleTypes.SNOWFLAKE, from.x, from.y - 0.2D, from.z, 0, d.x, d.y, d.z, 0.5D + level.random.nextDouble() * 0.6D);
                }
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_HURT_FREEZE, SoundSource.PLAYERS, 1.0F, 0.7F);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.7F, 1.5F);
            stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        player.getCooldowns().addCooldown(this, around ? 160 : 30);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public int getEnchantmentValue() {
        return 10;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Tips.add(stack, lines);
    }
}
