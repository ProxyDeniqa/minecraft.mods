package com.proxydeniqa.deepwell.client;

import com.proxydeniqa.deepwell.Beast;
import com.proxydeniqa.deepwell.DeepwellMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = DeepwellMod.MODID, dist = Dist.CLIENT)
public final class DeepClient {
    /** Что клиент помнит о звере между тиками. */
    private static final class Body {
        final Gait gait;
        final Gait.In in = new Gait.In();
        int strikes;
        int strike = -1;
        Body(Gait gait, int strikes) {
            this.gait = gait;
            this.strikes = strikes;
        }
    }

    private final java.util.Map<Integer, Body> bodies = new java.util.HashMap<>();

    public DeepClient(IEventBus modBus) {
        modBus.addListener(AirPipeline::register);
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(DeepwellMod.GNAWER.get(), BeastRenderer::new);
            event.registerEntityRenderer(DeepwellMod.LISTENER.get(), BeastRenderer::new);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft minecraft = Minecraft.getInstance();
            AirHost.tick(minecraft);
            Gate.tick(minecraft);
            if (minecraft.level != null && !minecraft.isPaused()) {
                for (Entity one : minecraft.level.entitiesForRendering()) {
                    if (one instanceof Beast beast) {
                        move(minecraft.level, beast);
                    }
                }
                bodies.keySet().removeIf(id -> minecraft.level.getEntity(id) == null);
            } else if (minecraft.level == null) {
                bodies.clear();
            }
        });
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent event) -> {
            event.register(DeepwellMod.id("abyss"), new Abyss(false));
            event.register(DeepwellMod.id("toll"), new Abyss(true));
        });
        AirHost.start();
        Gate.start(modBus);
    }

    /** Небо бездны: без солнца, облаков и дождя. Свод с расщелиной рисует AirPipeline. */
    private static final class Abyss extends net.minecraft.client.renderer.DimensionSpecialEffects {
        private final boolean deep;

        Abyss(boolean deep) {
            super(Float.NaN, true, SkyType.NONE, false, false);
            this.deep = deep;
        }

        /** На слое 2 небо светит слабее и теплее, а чаши, грибы и факелы - в полную силу. */
        @Override
        public void adjustLightmapColors(ClientLevel level, float t, float skyDarken, float flicker, float skyLight, int blockLight, int skyLevel, org.joml.Vector3f colors) {
            if (deep) {
                float lamp = blockLight / 15F, less = skyLight * (1 - 0.6F * lamp);
                colors.sub(less * 0.27F, less * 0.34F, less * 0.33F);
                colors.set(Math.max(0.03F, colors.x), Math.max(0.026F, colors.y), Math.max(0.03F, colors.z));
            }
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
            return color.multiply(brightness * 0.94F + 0.06F, brightness * 0.94F + 0.06F, brightness * 0.91F + 0.09F);
        }

        @Override
        public boolean isFoggyAt(int x, int y) {
            return false;
        }
    }

    /** Верх опоры под лапой: ступеньки и плиты считаются честно. */
    private static double top(ClientLevel level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int by = Mth.floor(y + 1.2); by >= Mth.floor(y - 1.6); by--) {
            VoxelShape shape = level.getBlockState(pos.set(Mth.floor(x), by, Mth.floor(z))).getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                double top = by + shape.max(Direction.Axis.Y, z - Math.floor(z), x - Math.floor(x));
                if (top <= y + 1.25 && top >= y - 1.6) {
                    return top;
                }
            }
        }
        return Double.NaN;
    }

    private void move(ClientLevel level, Beast beast) {
        Body body = bodies.get(beast.getId());
        if (body == null || beast.motion != body.gait) {
            body = new Body(new Gait(BeastRenderer.body(beast.nature.name()), beast.getId() * 31L), beast.strikes());
            bodies.put(beast.getId(), body);
            beast.motion = body.gait;
        }
        Gait.In in = body.in;
        in.x = beast.getX();
        in.y = beast.getY();
        in.z = beast.getZ();
        in.yaw = beast.yBodyRot;
        in.act = beast.act();
        in.alarm = beast.alarm();
        Vec3 gaze = beast.gaze();
        in.gaze = gaze == null ? null : new double[] {gaze.x, gaze.y, gaze.z};
        in.climbs = beast.climbs();
        in.wounds = beast.wounds();
        in.air = !beast.onGround() && !beast.climbs() && Math.abs(beast.getY() - beast.yo) > 0.12;
        in.halfWidth = beast.getBbWidth() / 2;
        in.ground = (x, y, z) -> {
            return top(level, x, y, z);
        };
        if (beast.strikes() != body.strikes) {
            body.strikes = beast.strikes();
            body.strike = 0;
        } else if (body.strike >= 0 && ++body.strike >= Gait.STRIKE) {
            body.strike = -1;
        }
        in.strike = body.strike;
        if (beast.shoved > 0) {
            body.gait.flinch(beast.shove.x, beast.shove.z, beast.shoved);
            beast.shoved = 0;
        }
        if (!beast.isAlive() && !body.gait.fell()) {
            body.gait.die(in, beast.shove.x, beast.shove.z);
        }
        body.gait.tick(in);
        if (body.gait.steps > 0 && !body.gait.fell()) {
            level.playLocalSound(beast.getX(), beast.getY(), beast.getZ(), DeepwellMod.PAW.get(), beast.getSoundSource(), 0.22F * beast.nature.weight(), 0.9F + level.random.nextFloat() * 0.25F, false);
        }
    }
}
