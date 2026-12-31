package com.newyear.client;

import com.newyear.NewYear;
import com.newyear.SnowState;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Как видно и слышно метель: туман, летящий снег, вой ветра. В доме и под землёй стихает. */
public final class BlizzardFx {
    private static float power, old;
    private static int nextWind;

    static void init() {
        NeoForge.EVENT_BUS.addListener(BlizzardFx::tick);
        NeoForge.EVENT_BUS.addListener(BlizzardFx::fog);
        NeoForge.EVENT_BUS.addListener(BlizzardFx::color);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            SnowState.winter = SnowState.blizzard = false;
            power = old = 0.0F;
        });
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        old = power;
        if (level == null || mc.player == null || mc.isPaused()) return;
        boolean here = SnowState.winter && level.dimension() == Level.OVERWORLD;
        BlockPos eye = BlockPos.containing(mc.gameRenderer.getMainCamera().getPosition());
        float open = level.getBrightness(LightLayer.SKY, eye) / 15.0F;
        power = Mth.approach(power, here && SnowState.blizzard ? open * open : 0.0F, 0.02F);
        if (!here || level.getRainLevel(1.0F) < 0.2F) return;
        RandomSource r = level.random;
        int count = (int) (2 + power * 46.0F);
        double angle = level.getGameTime() / 900.0D, wind = 0.02D + power * 0.75D;
        double wx = Math.cos(angle) * wind, wz = Math.sin(angle) * wind;
        for (int i = 0; i < count; i++) {
            double x = eye.getX() + (r.nextDouble() - 0.5D) * 28.0D - wx * 8.0D, z = eye.getZ() + (r.nextDouble() - 0.5D) * 28.0D - wz * 8.0D;
            double y = eye.getY() - 3.0D + r.nextDouble() * 11.0D;
            if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z)) > y) continue;
            level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, wx, -0.05D - power * 0.08D, wz);
        }
        if (power > 0.05F && --nextWind <= 0) {
            nextWind = 150;
            level.playLocalSound(mc.player.getX(), mc.player.getY() + 4.0D, mc.player.getZ(), NewYear.WIND.get(), SoundSource.WEATHER, 0.25F + power * 0.6F, 0.95F + r.nextFloat() * 0.1F, false);
        }
    }

    private static float at(double partial) {
        return Mth.lerp((float) partial, old, power);
    }

    private static void fog(ViewportEvent.RenderFog event) {
        float p = at(event.getPartialTick());
        Camera camera = event.getCamera();
        if (p < 0.01F || camera.getFluidInCamera() != FogType.NONE) return;
        event.setNearPlaneDistance(Mth.lerp(p, event.getNearPlaneDistance(), 1.0F));
        event.setFarPlaneDistance(Mth.lerp((float) Math.sqrt(p), event.getFarPlaneDistance(), Math.min(30.0F, event.getFarPlaneDistance())));
        event.setCanceled(true);
    }

    private static void color(ViewportEvent.ComputeFogColor event) {
        float p = at(event.getPartialTick());
        if (p < 0.01F || event.getCamera().getFluidInCamera() != FogType.NONE) return;
        float bright = 0.14F + 0.66F * (Minecraft.getInstance().level == null ? 1.0F : Minecraft.getInstance().level.getSkyDarken(1.0F));
        event.setRed(Mth.lerp(p, event.getRed(), bright * 0.93F));
        event.setGreen(Mth.lerp(p, event.getGreen(), bright * 0.97F));
        event.setBlue(Mth.lerp(p, event.getBlue(), bright));
    }

    private BlizzardFx() {}
}
