package com.proxydeniqa.heaventails.mixin;

import com.proxydeniqa.heaventails.Hovering;
import com.proxydeniqa.heaventails.HeavenTailsMod;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Крылья растут из спины, а не надеваются. Игра же спрашивает о полёте предмет в слоте нагрудника.
 * Здесь любой предмет (и пустой слот тоже) отвечает «можно», если у владельца раскрыты свои крылья.
 * Элитры отвечают сами, их поведение не меняется.
 */
@Mixin(Item.class)
public abstract class ItemMixin {
    public boolean canElytraFly(ItemStack stack, LivingEntity entity) {
        // В парении пробел поднимает вверх, а не начинает полёт заново.
        return HeavenTailsMod.hasWingsOut(entity) && !(entity instanceof Player player && Hovering.isHovering(player));
    }

    public boolean elytraFlightTick(ItemStack stack, LivingEntity entity, int flightTicks) {
        return HeavenTailsMod.hasWingsOut(entity);
    }
}
