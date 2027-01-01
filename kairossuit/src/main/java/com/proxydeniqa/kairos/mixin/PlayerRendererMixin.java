package com.proxydeniqa.kairos.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.proxydeniqa.kairos.client.SuitPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Наклон тела в полёте, крен в вираже и присед при ударе о землю. */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("TAIL"), require = 0)
    private void kairos$lean(AbstractClientPlayer player, PoseStack stack, float age, float bodyYaw, float partialTick, float scale, CallbackInfo info) {
        SuitPose.body(player, stack, partialTick);
    }
}
