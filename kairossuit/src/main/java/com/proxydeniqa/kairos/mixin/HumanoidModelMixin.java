package com.proxydeniqa.kairos.mixin;

import com.proxydeniqa.kairos.client.SuitPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Позы костюма поверх обычных. require = 0: если другой мод мешает, игра не упадёт, просто не будет поз. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"), require = 0)
    private void kairos$pose(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, CallbackInfo info) {
        if (entity instanceof Player player) {
            SuitPose.limbs((HumanoidModel<?>) (Object) this, player, age, headYaw, headPitch);
        }
    }
}
