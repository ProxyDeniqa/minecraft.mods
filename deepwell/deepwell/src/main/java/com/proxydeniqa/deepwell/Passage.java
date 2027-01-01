package com.proxydeniqa.deepwell;

import com.proxydeniqa.deepwell.land.Edge;
import com.proxydeniqa.deepwell.land.Pit;
import com.proxydeniqa.deepwell.land.Toll;
import com.proxydeniqa.mechforge.Mech;
import com.proxydeniqa.mechforge.Titan;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Дорога между слоями: упал в дыру - вылетел из расщелины ниже, поднялся до расщелины - вышел выше. Пешком, на роботе, на крыльях. */
final class Passage {
    /** Выше этого забирает наверх: в горле слоя 1 и в расщелине слоя 2. Те же числа в Gate. */
    private static final int UP_1 = 503, UP_2 = 477;
    /** Здесь вылетают сверху: в слое 1 внутри горла, между стен. */
    private static final int ARRIVE_1 = 490, ARRIVE_2 = Edge.VAULT + 10;
    /** Кого переносили и когда: сразу обратно не бросает. */
    private static final Map<UUID, Long> MOVED = new HashMap<>();
    /** Пешие, которые ещё летят вниз: у самой земли падение мягкое. */
    private static final Set<UUID> FALLING = new HashSet<>();

    private record Goal(ServerLevel level, Vec3 at, float turn, boolean down) {}

    static void listen() {
        // Часы сервера у каждого запуска свои: старые записи закрыли бы дорогу тому, кто перезашёл в мир, не закрывая игру.
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            MOVED.clear();
            FALLING.clear();
        });
        // У самого дна дыры острова не разбиваются, даже если сервер отстал и перенёс на миг позже.
        NeoForge.EVENT_BUS.addListener((LivingFallEvent event) -> {
            Entity one = event.getEntity();
            if (one.level() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD && one.getY() < Pit.GO + 1 && Pit.inside(one.getX(), one.getY(), one.getZ()) && PitDigger.state(level.getServer()).open()) {
                event.setCanceled(true);
            }
        });
        // Чёрное дно огромное и тёмное: без этого там сами заводятся десятки мобов и занимают место тех, что должны быть на острове.
        NeoForge.EVENT_BUS.addListener((MobSpawnEvent.PositionCheck event) -> {
            if (event.getSpawnType() == MobSpawnType.NATURAL && Pit.inside(event.getX(), event.getY(), event.getZ()) && event.getLevel().getLevel().dimension() == Level.OVERWORLD && PitDigger.state(event.getLevel().getLevel().getServer()).open()) {
                event.setResult(MobSpawnEvent.PositionCheck.Result.FAIL);
            }
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD && level.getGameTime() % 20 == 0 && PitDigger.state(level.getServer()).open()) {
                sweep(level);
            }
        });
        // Туман горла держит: сквозь него летят медленно и успевают увидеть стены. Скорость меняет та сторона, что ведёт игрока или робота.
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Pre event) -> {
            Entity one = event.getEntity();
            if (one.level().dimension() != DeepwellMod.LAYER_1 || one.getY() < Edge.VAULT - 2 || one.getY() > UP_1 + 6 || !(one instanceof Player || one instanceof Mech) || !one.isControlledByLocalInstance()) {
                return;
            }
            Vec3 speed = one.getDeltaMovement();
            if (speed.y < -0.6 && !one.onGround() && !(one instanceof Player player && (player.isFallFlying() || player.isSpectator() || player.getAbilities().flying))) {
                one.setDeltaMovement(speed.x * 0.9, Math.max(speed.y * 0.7, -0.75), speed.z * 0.9);
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Post event) -> {
            Entity one = event.getEntity();
            if (!(one.level() instanceof ServerLevel level) || one.isPassenger() || !(one instanceof ServerPlayer || one instanceof ItemEntity || one instanceof Mech && !(one instanceof Titan))) {
                return;
            }
            if (one instanceof ServerPlayer player && (player.isSpectator() || !player.isAlive())) {
                return;
            }
            soft(level, one);
            boolean near = level.dimension() == Level.OVERWORLD ? one.getY() < 20 : level.dimension() == DeepwellMod.LAYER_1 ? one.getY() < 80 || one.getY() > 440 : level.dimension() == DeepwellMod.LAYER_2 && one.getY() > 440;
            if (!near) {
                return;
            }
            Goal goal = goal(level, one);
            if (goal == null || one instanceof ItemEntity && !goal.down) {
                return;
            }
            boolean now = goal.down ? one.getY() < (level.dimension() == Level.OVERWORLD ? Pit.GO : 34) : one.getY() > (level.dimension() == DeepwellMod.LAYER_1 ? UP_1 : UP_2);
            if (!now) { // земля по ту сторону готовится заранее, чтобы не было рывка
                if (!(one instanceof ItemEntity) && one.tickCount % 20 == 0) {
                    ChunkPos chunk = new ChunkPos(BlockPos.containing(goal.at));
                    goal.level.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, 3, BlockPos.containing(goal.at));
                }
                return;
            }
            long time = level.getServer().getTickCount();
            Long last = MOVED.get(one.getUUID());
            if (last != null && time >= last && time - last < 60) { // запись из будущего - от прошлого мира, где часы ушли дальше
                return;
            }
            MOVED.put(one.getUUID(), time);
            Vec3 speed = goal.down ? one.getDeltaMovement() : Vec3.ZERO;
            one.resetFallDistance();
            Entity there = one.changeDimension(new DimensionTransition(goal.level, goal.at, speed, goal.down ? one.getYRot() : goal.turn, one.getXRot(), DimensionTransition.DO_NOTHING));
            if (there != null) {
                there.resetFallDistance();
                if (goal.down && there instanceof ServerPlayer) {
                    FALLING.add(there.getUUID());
                }
            }
        });
    }

    /** Кто упал или завёлся на самом дне, тот пропадает в бездне. Не трогает зверей с острова, названных, приручённых, с подобранными вещами, в лодках и вагонетках. */
    private static void sweep(ServerLevel level) {
        AABB floor = new AABB(Pit.X0, Pit.DARK - 2, Pit.Z0, Pit.X0 + Pit.W, Pit.GO, Pit.Z0 + Pit.L);
        for (Mob one : level.getEntitiesOfClass(Mob.class, floor, Passage::stray)) {
            one.discard();
        }
    }

    private static boolean stray(Mob one) {
        MobCategory kind = one.getType().getCategory();
        return (kind == MobCategory.MONSTER || kind == MobCategory.AMBIENT) && !(one instanceof Beast) && !one.hasCustomName() && !one.isPersistenceRequired() && !one.requiresCustomPersistence()
                && !one.isPassenger() && !one.isVehicle() && !one.isLeashed() && Pit.inside(one.getX(), one.getY(), one.getZ());
    }

    private static void soft(ServerLevel level, Entity one) {
        if (!(one instanceof ServerPlayer player) || !FALLING.contains(one.getUUID())) {
            return;
        }
        if (level.dimension() != DeepwellMod.LAYER_1 && level.dimension() != DeepwellMod.LAYER_2 || player.onGround() || player.isInWater()) {
            if (time(level) - MOVED.getOrDefault(one.getUUID(), 0L) > 20) {
                FALLING.remove(one.getUUID());
            }
            return;
        }
        double high = player.getY() - level.getHeight(Heightmap.Types.MOTION_BLOCKING, player.getBlockX(), player.getBlockZ());
        if (high < 48 && high > -4 && player.getDeltaMovement().y < -0.3) {
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, true, false));
        }
        player.resetFallDistance();
    }

    private static long time(ServerLevel level) {
        return level.getServer().getTickCount();
    }

    private static Goal goal(ServerLevel level, Entity one) {
        double x = one.getX(), z = one.getZ();
        var server = level.getServer();
        ServerLevel first = server.getLevel(DeepwellMod.LAYER_1), second = server.getLevel(DeepwellMod.LAYER_2);
        if (first == null || second == null) {
            return null;
        }
        if (level.dimension() == Level.OVERWORLD) {
            if (!Pit.inside(x, one.getY(), z) || !PitDigger.state(server).open()) {
                return null;
            }
            double[] to = Edge.mouth(x - Pit.MID_X, z - Pit.MID_Z, ARRIVE_1);
            return new Goal(first, new Vec3(to[0], ARRIVE_1, to[1]), 0, true);
        }
        if (level == first && one.getY() < 200) {
            return Edge.gapDown(x, z) < 3 ? new Goal(second, new Vec3(x, ARRIVE_2, z), 0, true) : null;
        }
        if (level == first) {
            if (Edge.gap(x, z) > 60 || !PitDigger.state(server).open()) {
                return null;
            }
            double[] foot = Pit.foot();
            return new Goal(server.overworld(), new Vec3(foot[0], foot[1], foot[2]), (float) foot[3], false);
        }
        if (Toll.gap(x, z) > 60) {
            return null;
        }
        double[] rim = Edge.brink();
        return new Goal(first, new Vec3(rim[0], Edge.top((int) Math.floor(rim[0]), (int) Math.floor(rim[1])) + 1, rim[1]), (float) rim[2], false);
    }

    private Passage() {}
}
