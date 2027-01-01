package com.proxydeniqa.kairos.client;

import com.proxydeniqa.kairos.Suit;
import com.proxydeniqa.kairos.SuitGuard;
import com.proxydeniqa.kairos.SuitNetwork;
import com.proxydeniqa.kairos.SuitTuning;
import com.proxydeniqa.kairos.client.SuitGeometry.Part;
import com.proxydeniqa.kairos.client.fx.PlasmaPipeline;
import com.proxydeniqa.kairos.client.fx.SuitScene;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Связывает костюмы игроков с шейдерными эффектами: струи, луч, щит, рой, удары, камера. */
public final class SuitFx {
    private static final class Cloud {
        private SuitScene.Swarm swarm;
        private final int[] targets = new int[SuitTuning.SWARM_SQUADS];
        private int carry;
        private int left;
        /** Сколько тиков каждая стая летит к нынешней цели. */
        private final int[] travel = new int[SuitTuning.SWARM_SQUADS];
    }

    private static final SuitScene SCENE = new SuitScene();
    private static final Map<LivingEntity, SuitMotion> MOTIONS = new WeakHashMap<>();
    private static final Map<Player, Cloud> CLOUDS = new WeakHashMap<>();
    /** Частицы костюма, перетекающие между хозяином и стражем, и к кому они летят. */
    private static final Map<SuitScene.Swarm, LivingEntity> FLOWS = new HashMap<>();
    /** Дальше этого струи не рисуем. */
    private static final double FAR = 96;
    private static ClientLevel known;
    private static float shake;
    private static float shakeWas;
    private static float punch;
    private static float punchWas;

    static SuitMotion motion(LivingEntity player) {
        return MOTIONS.computeIfAbsent(player, p -> new SuitMotion());
    }

    static float progress(LivingEntity player, float t) {
        SuitMotion m = MOTIONS.get(player);
        return m == null ? 0 : m.progress(t);
    }

    /** Сколько роя осталось, 0..1. */
    static float swarmLeft(Player player) {
        Cloud cloud = CLOUDS.get(player);
        return cloud == null ? 0 : cloud.left / (float) SuitTuning.SWARM_TICKS;
    }

    /** Состояние костюма на игроке или у стража. */
    private static Suit.State state(LivingEntity wearer) {
        return wearer instanceof SuitGuard guard ? guard.look() : Suit.of((Player) wearer);
    }

    /** Все, на ком сейчас есть костюм: игроки и стражи. */
    private static List<LivingEntity> wearers(ClientLevel level) {
        List<LivingEntity> all = new ArrayList<>(level.players());
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof SuitGuard guard) {
                all.add(guard);
            }
        }
        return all;
    }

    /** Снимок костюма для остаточного образа. */
    private static float[] shell(LivingEntity wearer) {
        SuitMotion m = motion(wearer);
        SuitGeometry.Look look = SuitLayer.look(m, 1, wearer.tickCount);
        look.wounds = new float[0][];
        return SuitRig.shell(stance(wearer, 1), look);
    }

    static boolean swarming(Player player) {
        Cloud cloud = CLOUDS.get(player);
        return cloud != null && cloud.left > 0;
    }

    // ---------- Сообщения сервера ----------

    public static void swarm(Player player, int left, int carry, List<Integer> targets) {
        Cloud cloud = CLOUDS.computeIfAbsent(player, p -> new Cloud());
        if (left > 0 && (cloud.swarm == null || cloud.swarm.empty() || cloud.swarm.returning)) {
            SuitRig.Stance s = stance(player, 1);
            Vec3 back = player.getViewVector(1).scale(-1);
            cloud.swarm = SCENE.swarm(s.pack(), new double[] {back.x, 0.3, back.z}, SuitTuning.SWARM_SQUADS);
            java.util.Arrays.fill(cloud.targets, -1);
            cloud.carry = 0;
            motion(player).swarm();
        }
        for (int i = 0; i < cloud.targets.length && i < targets.size(); i++) {
            if (cloud.targets[i] != targets.get(i)) {
                cloud.targets[i] = targets.get(i);
                cloud.travel[i] = 0;
            }
            boolean was = (cloud.carry >> i & 1) != 0;
            boolean now = (carry >> i & 1) != 0;
            if (was != now && cloud.swarm != null && left > 0) { // подхватили или донесли
                SCENE.grabbed(cloud.swarm.squads[i].focus);
            }
        }
        cloud.carry = carry;
        cloud.left = left;
    }

    public static void show(LivingEntity player, int what, Vec3 a, Vec3 b, float size) {
        SuitMotion m = motion(player);
        Vec3 feet = player.position();
        switch (what) {
            case SuitNetwork.FX_PULSE -> {
                m.shot();
                float[] normal = {(float) b.x, (float) b.y, (float) b.z};
                SCENE.pulse(muzzle(player, m, 1), point(a), normal, size > 0);
                jolt(0.45F, feet, 24);
                if (own(player)) {
                    punch = Math.max(punch, 0.35F);
                    if (!player.onGround()) { // в воздухе отдача толкает назад
                        player.setDeltaMovement(player.getDeltaMovement().add(player.getViewVector(1).scale(-0.16)));
                    }
                }
            }
            case SuitNetwork.FX_BLOCK -> {
                double[] d = point(a);
                m.hits.add(new SuitScene.Hit(d, size));
                m.hit(size);
                state(player).showStored((float) b.x);
                SCENE.blocked(new double[] {feet.x + d[0] * 1.75, feet.y + 1.3 + d[1] * 1.75, feet.z + d[2] * 1.75}, d, size);
                jolt(0.2F + 0.35F * size, feet, 16);
            }
            case SuitNetwork.FX_RELEASE -> {
                SCENE.release(new double[] {feet.x + b.x * 1.7, feet.y + 1.3 + b.y * 1.7, feet.z + b.z * 1.7}, point(b), size);
                m.shot();
                punch = Math.max(punch, jolt(0.6F + 0.5F * size, feet, 40));
            }
            case SuitNetwork.FX_LAUNCH -> {
                m.launch();
                SCENE.ground(point(feet), 2.6F, 0.25F);
                clods(feet, 2, 14);
                punch = Math.max(punch, jolt(0.6F, feet, 24));
                if (own(player)) {
                    SuitClient.launch();
                }
            }
            case SuitNetwork.FX_BOOST -> {
                SCENE.boom(point(a), point(b));
                punch = Math.max(punch, jolt(0.6F, feet, 32));
            }
            case SuitNetwork.FX_SLAM -> {
                m.land();
                float heavy = Mth.clamp(0.55F + (size - 4) / 9, 0, 1);
                SCENE.ground(point(feet), size, heavy);
                clods(feet, size, (int) (30 + 9 * size));
                punch = Math.max(punch, jolt(0.7F + 0.6F * heavy, feet, 60));
            }
            case SuitNetwork.FX_SCATTER -> SCENE.scatter(point(a));
            case SuitNetwork.FX_SLASH -> {
                int kind = Mth.clamp((int) size, 0, 2);
                m.slash(kind);
                SCENE.slash(point(a), point(b), kind, SuitTuning.BLADE_SPEED, Suit.slashRange(player.level(), player, a, b),
                        (float) (kind == 2 ? SuitTuning.BLADE_WIDE_THIRD : SuitTuning.BLADE_WIDE));
                if (own(player)) {
                    jolt(kind == 2 ? 0.45F : 0.22F, feet, 12);
                }
            }
            case SuitNetwork.FX_CUT -> SCENE.cut(point(a), point(b));
            case SuitNetwork.FX_DASH -> {
                Vec3 way = own(player) ? SuitClient.dash() : new Vec3(player.getX() - player.xo, 0, player.getZ() - player.zo);
                double yaw = Math.toRadians(player.yBodyRot);
                double l = Math.max(1.0E-3, Math.sqrt(way.x * way.x + way.z * way.z));
                float side = (float) ((-Math.cos(yaw) * way.x - Math.sin(yaw) * way.z) / l);
                float ahead = (float) ((-Math.sin(yaw) * way.x + Math.cos(yaw) * way.z) / l);
                m.dash(side, ahead);
                SCENE.dash(new double[] {feet.x, feet.y + 1, feet.z}, new double[] {way.x / l, 0, way.z / l});
                punch = Math.max(punch, jolt(0.3F, feet, 14));
            }
            case SuitNetwork.FX_NOVA_START -> {
                m.nova = 1;
                SCENE.ground(point(feet), 3, 0.28F);
                if (own(player)) {
                    SuitClient.nova();
                }
            }
            case SuitNetwork.FX_NOVA -> {
                m.nova = 0;
                double floor = Double.NaN;
                for (int i = 0; i < 4 && Double.isNaN(floor); i++) {
                    floor = floor(Minecraft.getInstance().level, a.add(0, -4.9 * i, 0));
                }
                SCENE.supernova(point(a), size, floor);
                if (!Double.isNaN(floor)) {
                    clods(new Vec3(a.x, floor, a.z), 11, 110);
                }
                punch = Math.max(punch, jolt(1.35F, feet, 90));
            }
            case SuitNetwork.FX_FLOW -> {
                Vec3 to = (size > 1.5F ? b : player.position()).subtract(a);
                SuitScene.Swarm flow = SCENE.swarm(point(a), new double[] {to.x * 0.2, 0.4, to.z * 0.2}, 1);
                flow.returning = true;
                flow.bright = bright(a);
                if (size > 1.5F) {
                    flow.home = point(b);
                } else {
                    FLOWS.put(flow, player);
                }
            }
            default -> { }
        }
    }

    /** Комья цвета настоящей земли под ногами. Сами блоки на месте. */
    private static void clods(Vec3 at, float size, int count) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        for (int i = 0; i < count; i++) {
            double a = level.random.nextDouble() * Math.PI * 2;
            double r = size * (0.08 + 0.45 * level.random.nextDouble());
            double x = at.x + Math.cos(a) * r;
            double z = at.z + Math.sin(a) * r;
            BlockPos pos = BlockPos.containing(x, at.y - 0.3, z);
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) {
                continue;
            }
            int c = state.getMapColor(level, pos).col;
            float light = bright(at.add(0, 0.5, 0));
            SCENE.clod(x, at.y + 0.1, z, Math.cos(a) * 0.15, 0.18 + (0.18 + 0.03 * size) * level.random.nextDouble(), Math.sin(a) * 0.15, 0.08F + 0.09F * level.random.nextFloat(),
                    new float[] {(c >> 16 & 255) / 255F * light, (c >> 8 & 255) / 255F * light, (c & 255) / 255F * light});
        }
    }

    // ---------- Где что находится ----------

    static double[] point(Vec3 v) {
        return new double[] {v.x, v.y, v.z};
    }

    private static boolean own(LivingEntity player) {
        return player == Minecraft.getInstance().player;
    }

    private static boolean ownEyes(LivingEntity player) {
        return own(player) && Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    static float bright(Vec3 at) {
        ClientLevel level = Minecraft.getInstance().level;
        return level == null ? 1 : 0.22F + 0.78F * level.getMaxLocalRawBrightness(BlockPos.containing(at.x, at.y, at.z)) / 15F;
    }

    /** Поза игрока. Если модель в этом кадре рисовалась, углы берём прямо из неё. */
    static SuitRig.Stance stance(LivingEntity player, float t) {
        SuitMotion m = motion(player);
        float age = player.tickCount + t;
        float yaw = Mth.rotLerp(t, player.yBodyRotO, player.yBodyRot);
        float[][] angles = m.live;
        if (Math.abs(m.liveAge - age) > 1.05F) {
            angles = SuitMotion.still();
            float headYaw = Mth.wrapDegrees(player.getViewYRot(t) - yaw) * Mth.DEG_TO_RAD;
            float headPitch = player.getXRot() * Mth.DEG_TO_RAD;
            angles[0][0] = headPitch;
            angles[0][1] = headYaw;
            m.pose(angles, t, age, headYaw, headPitch, false);
        }
        return new SuitRig.Stance(angles, m.root(t), yaw, point(player.getPosition(t)));
    }

    /** Точка перед глазами: вправо, вверх, вперёд. */
    private static double[] eye(LivingEntity player, float t, double right, double up, double ahead) {
        Vec3 look = player.getViewVector(t);
        double yaw = Math.toRadians(player.getViewYRot(t));
        Vec3 side = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
        Vec3 top = side.cross(look);
        return point(player.getEyePosition(t).add(look.scale(ahead)).add(side.scale(right)).add(top.scale(up)));
    }

    private static double[] muzzle(LivingEntity player, SuitMotion m, float t) {
        return ownEyes(player) ? eye(player, t, 0.36, -0.27, 0.85 - 0.12 * m.recoil(t)) : stance(player, t).muzzle(m.recoil(t));
    }

    // ---------- Каждый тик ----------

    static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level != known) {
            known = level;
            SCENE.clear();
            MOTIONS.clear();
            CLOUDS.clear();
            FLOWS.clear();
            SuitLoop.clear();
            shake = shakeWas = punch = punchWas = 0;
        }
        if (level == null || minecraft.player == null || minecraft.isPaused()) {
            return;
        }
        shakeWas = shake;
        shake = Math.max(0, shake - 0.055F);
        punchWas = punch;
        punch *= 0.76F;
        FLOWS.keySet().removeIf(SuitScene.Swarm::empty);
        FLOWS.forEach((flow, to) -> flow.home = point(to.position().add(0, 1.1, 0)));
        for (LivingEntity player : wearers(level)) {
            follow(minecraft, player);
        }
        gather(level, 1);
        int seed = 0;
        for (LivingEntity player : wearers(level)) {
            seed += 10;
            life(level, player, seed);
        }
        SCENE.tick((x, y, z) -> {
            BlockPos pos = BlockPos.containing(x, y, z);
            return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
        });
    }

    /** Передаёт движение игрока пружинам костюма. */
    private static void follow(Minecraft minecraft, LivingEntity player) {
        Suit.State state = state(player);
        SuitMotion m = motion(player);
        boolean was = m.progress(1) >= 1;
        double yaw = Math.toRadians(player.yBodyRot);
        double x = player.getX() - player.xo;
        double y = player.getY() - player.yo;
        double z = player.getZ() - player.zo;
        m.on = state.on();
        // Чужой полёт клиент не знает, поэтому для других игроков смотрим, на земле ли они.
        m.flying = state.on() && !player.isPassenger() && !player.isInWater() && (own(player) ? ((Player) player).getAbilities().flying : player instanceof SuitGuard || !player.onGround());
        m.boost = state.boost() && m.flying;
        m.aim = state.aim();
        m.fire = state.fire();
        m.shield = state.shield();
        m.slam = state.slam();
        m.blade = state.blade();
        m.nova = state.nova() ? Math.max(1, m.nova) + 1 : 0;
        if (m.dash > 0 && m.progress(1) >= 1) {
            SCENE.ghost(point(player.position()), shell(player), m.dash % 2 == 0);
        }
        m.forward = (float) (-Math.sin(yaw) * x + Math.cos(yaw) * z);
        m.right = (float) (-Math.cos(yaw) * x - Math.sin(yaw) * z);
        m.up = (float) y;
        m.turning = Mth.wrapDegrees(player.yBodyRot - m.yawWas);
        m.yawWas = player.yBodyRot;
        boolean ignite = m.fire && m.beamTicks == 0;
        m.chargeTicks = state.charge() ? m.chargeTicks + 1 : 0;
        m.storedWas = m.stored;
        m.stored += (state.stored() - m.stored) * 0.4F;
        m.hits.forEach(hit -> hit.age++);
        m.hits.removeIf(hit -> hit.age > 26);
        m.wounds.forEach(w -> w[4] -= 0.10F);
        m.wounds.removeIf(w -> w[4] <= 0);
        m.tick();
        if (!was && m.on && m.progress(1) >= 1) {
            SCENE.locked(point(player.position()));
            jolt(0.3F, player.position(), 12);
        }
        if (ignite) {
            SCENE.ignite(muzzle(player, m, 1), point(player.getViewVector(1)));
            punch = Math.max(punch, jolt(0.6F, player.position(), 32));
        }
        // Пропущенный удар вырывает кусок брони, он зарастает сам.
        boolean hurt = player.hurtTime > 0;
        if (hurt && !m.wasHurt && m.progress(1) >= 1) {
            wound(player, m);
        }
        m.wasHurt = hurt;
        if (m.fire) {
            jolt(0.14F + 0.20F * m.power(1), player.position(), 20);
        }
        SuitLoop.update(minecraft, player, m, player instanceof Player p && swarming(p));
    }

    private static void wound(LivingEntity player, SuitMotion m) {
        Part[] parts = {Part.BODY, Part.BODY, Part.RIGHT_ARM, Part.LEFT_ARM, Part.RIGHT_LEG, Part.LEFT_LEG};
        Part part = parts[player.level().random.nextInt(parts.length)];
        float x = part.from[0] + part.size[0] * player.level().random.nextFloat();
        float y = part.from[1] + part.size[1] * (0.2F + 0.6F * player.level().random.nextFloat());
        float z = part.from[2] - 1.5F;
        if (m.wounds.size() < 4) {
            m.wounds.add(new float[] {part.ordinal(), x, y, z, 4.6F});
        }
        SuitRig.Stance s = stance(player, 1);
        SCENE.chipped(s.at(part, x, y, z), s.way(part, 0, 0, -1), bright(player.position().add(0, 1, 0)));
        jolt(own(player) ? 0.35F : 0, player.position(), 8);
    }

    /** Собирает всё непрерывное: и для тика, и для каждого кадра. */
    private static void gather(ClientLevel level, float t) {
        SCENE.jets.clear();
        SCENE.beams.clear();
        SCENE.shields.clear();
        SCENE.weaves.clear();
        Player me = Minecraft.getInstance().player;
        SCENE.novas.clear();
        for (LivingEntity player : wearers(level)) {
            SuitMotion m = MOTIONS.get(player);
            if (m == null || me == null || player.isInvisible() || player.distanceToSqr(me) > FAR * FAR) {
                continue;
            }
            float progress = m.progress(t);
            if (progress > 0 && progress < 1) {
                SuitScene.Weave weave = new SuitScene.Weave();
                weave.feet = point(player.getPosition(t));
                weave.progress = progress;
                SCENE.weaves.add(weave);
            }
            if (progress < 1) {
                continue;
            }
            if (m.thrust(t) > 0.03F) {
                double[] speed = {player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo};
                SuitRig.jets(m, stance(player, t), speed, t, SCENE.jets);
            }
            int star = m.nova - SuitTuning.NOVA_RISE;
            if (star > 0) {
                SuitScene.Nova nova = new SuitScene.Nova();
                nova.core = point(Suit.star(player.getPosition(t)));
                nova.charge = Mth.clamp((star - 1 + t) / SuitTuning.NOVA_CHARGE, 0.01F, 1);
                SCENE.novas.add(nova);
            }
            float fade = player instanceof Player ? m.beamFade(t) : 0;
            if (player instanceof Player shooter && (m.chargeTicks > 0 || fade > 0)) {
                SuitScene.Beam beam = new SuitScene.Beam();
                Suit.Aim aim = Suit.aim(shooter, SuitTuning.BEAM_RANGE, t);
                beam.from = muzzle(player, m, t);
                beam.to = point(aim.point());
                beam.normal = new float[] {(float) aim.normal().x, (float) aim.normal().y, (float) aim.normal().z};
                beam.hit = aim.hit();
                beam.own = ownEyes(player);
                if (m.chargeTicks > 0) {
                    beam.charge = Mth.clamp((m.chargeTicks - 1 + t) / SuitTuning.BEAM_CHARGE, 0.01F, 1);
                } else {
                    beam.power = m.beamPower(t);
                    beam.fade = fade;
                }
                SCENE.beams.add(beam);
            }
            if (m.shield(t) > 0) {
                SuitScene.Shield shield = new SuitScene.Shield();
                shield.own = ownEyes(player);
                shield.center = point(player.getPosition(t).add(0, shield.own ? 1.45 : 1.3, 0));
                shield.look = point(player.getViewVector(t));
                shield.ring = shield.own ? eye(player, t, -0.42, -0.34, 0.6) : stance(player, t).ring();
                shield.open = m.shield(t);
                shield.stored = Mth.lerp(t, m.storedWas, m.stored);
                shield.hits = m.hits;
                SCENE.shields.add(shield);
            }
        }
    }

    /** То, что рождается по тикам: дым струй, следы, ожоги, полёт роя. */
    private static void life(ClientLevel level, LivingEntity player, int seed) {
        SuitMotion m = MOTIONS.get(player);
        if (m == null) {
            return;
        }
        if (m.thrust(1) > 0.03F && m.progress(1) >= 1 && player.distanceToSqr(Minecraft.getInstance().player) < 48 * 48) {
            List<SuitScene.Jet> jets = new ArrayList<>();
            SuitRig.jets(m, stance(player, 1), new double[3], 1, jets);
            double floor = floor(level, player.position());
            for (int i = 0; i < jets.size(); i++) {
                SuitScene.Jet jet = jets.get(i);
                if (jet.power > 0.05F) {
                    SCENE.exhaust(jet, floor);
                    if (m.boost && (i == 2 || i == 3)) {
                        SCENE.trail(seed + i, jet.at);
                    }
                }
            }
        }
        if (m.fire && player instanceof Player shooter) {
            Suit.Aim aim = Suit.aim(shooter, SuitTuning.BEAM_RANGE, 1);
            if (aim.hit() && aim.entity() == null) {
                SCENE.scorch(point(aim.point()), new float[] {(float) aim.normal().x, (float) aim.normal().y, (float) aim.normal().z}, 0.34F + 0.30F * m.power(1), 0.9F);
            }
        }
        if (m.nova > SuitTuning.NOVA_RISE) {
            jolt(0.55F * (m.nova - SuitTuning.NOVA_RISE) / SuitTuning.NOVA_CHARGE, player.position(), 40);
        }
        Cloud cloud = player instanceof Player ? CLOUDS.get(player) : null;
        if (cloud == null || cloud.swarm == null) {
            return;
        }
        cloud.left = Math.max(0, cloud.left - 1);
        SuitScene.Swarm swarm = cloud.swarm;
        if (swarm.empty()) {
            cloud.swarm = null;
            return;
        }
        swarm.home = stance(player, 1).pack();
        swarm.bright = bright(player.position().add(0, 1, 0));
        swarm.returning = cloud.left == 0 || !player.isAlive();
        for (int i = 0; i < swarm.squads.length; i++) {
            SuitScene.Squad squad = swarm.squads[i];
            Entity target = cloud.targets[i] < 0 ? null : level.getEntity(cloud.targets[i]);
            cloud.travel[i]++;
            squad.idle = target == null || !target.isAlive();
            squad.carrying = !squad.idle && (cloud.carry >> i & 1) != 0;
            squad.biting = false;
            if (squad.idle) {
                squad.focus = point(player.position().add(0, 1.1, 0));
                squad.wide = 1.7F;
                squad.high = 0.95F;
            } else if (target instanceof LivingEntity) {
                squad.focus = point(target.position().add(0, target.getBbHeight() * 0.5, 0));
                squad.wide = 0.45F + target.getBbWidth() * 0.8F;
                squad.high = target.getBbHeight() * 0.55F;
                squad.biting = cloud.travel[i] > SuitTuning.SWARM_TRAVEL - 2;
            } else {
                squad.focus = point(target.position().add(0, 0.25, 0));
                squad.wide = 0.5F;
                squad.high = 0.35F;
            }
        }
    }

    private static double floor(ClientLevel level, Vec3 at) {
        for (int i = 0; i < 5; i++) {
            BlockPos pos = BlockPos.containing(at.x, at.y - 0.05 - i, at.z);
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return Math.floor(at.y - 0.05 - i) + 1;
            }
        }
        return Double.NaN;
    }

    // ---------- Кадр ----------

    static void render(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        float t = event.getPartialTick().getGameTimeDeltaPartialTick(true);
        gather(level, t);
        if (SCENE.quiet()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        float time = level.getGameTime() % 24000 + t;
        SuitScene.Beam main = SCENE.build(point(camera), time, t);
        PlasmaPipeline.draw(new PlasmaPipeline.Frame(SCENE, main, camera, event.getModelViewMatrix(), event.getProjectionMatrix(), time));
    }

    // ---------- Камера ----------

    private static float jolt(float power, Vec3 at, double range) {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return 0;
        }
        float felt = power * (float) Math.max(0, 1 - Math.sqrt(player.distanceToSqr(at)) / range);
        shake = Math.max(shake, felt);
        return felt;
    }

    static void turnCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        float t = (float) event.getPartialTick();
        float s = Mth.lerp(t, shakeWas, shake);
        // Ползунок «Искажения экрана» в настройках Minecraft ослабляет и эту тряску.
        s *= s * minecraft.options.screenEffectScale().get().floatValue();
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }
        if (s > 0.001F) {
            float time = minecraft.level.getGameTime() % 100000 + t;
            event.setYaw(event.getYaw() + s * 1.5F * (Mth.sin(time * 2.7F) + 0.5F * Mth.sin(time * 5.9F)));
            event.setPitch(event.getPitch() + s * 1.3F * (Mth.sin(time * 3.3F + 1) + 0.5F * Mth.sin(time * 6.7F)));
            event.setRoll(event.getRoll() + s * 1.4F * Mth.sin(time * 2.1F + 2));
        }
        SuitMotion m = MOTIONS.get(minecraft.player);
        if (m != null) { // в вираже горизонт слегка заваливается
            event.setRoll(event.getRoll() + m.root(t)[1] * 0.10F * minecraft.options.screenEffectScale().get().floatValue());
        }
    }

    static void turnFov(ViewportEvent.ComputeFov event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!event.usedConfiguredFov() || minecraft.player == null) {
            return;
        }
        float t = (float) event.getPartialTick();
        float add = 9 * Mth.lerp(t, punchWas, punch);
        SuitMotion m = MOTIONS.get(minecraft.player);
        if (m != null) {
            add += 13 * Math.max(0, m.thrust(t) - 0.95F) / 0.3F * (m.boost ? 1 : 0);
            add -= 5 * Mth.clamp(m.chargeTicks / (float) SuitTuning.BEAM_CHARGE, 0, 1);
        }
        event.setFOV(event.getFOV() + add * minecraft.options.fovEffectScale().get());
    }

    private SuitFx() {}
}
