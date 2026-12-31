package com.newyear.mixin;

import com.newyear.SnowState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Зимой в любом биоме вместо дождя (и вместо ясной пустыни) идёт снег. */
@Mixin(Biome.class)
public abstract class BiomeMixin {
    @Inject(method = "getPrecipitationAt", at = @At("HEAD"), cancellable = true)
    private void newyear$alwaysSnow(BlockPos pos, CallbackInfoReturnable<Biome.Precipitation> cir) {
        if (SnowState.winter) cir.setReturnValue(Biome.Precipitation.SNOW);
    }
}
