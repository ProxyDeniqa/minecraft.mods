package com.proxydeniqa.dragonphone.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.proxydeniqa.dragonphone.DragonNetwork;
import com.proxydeniqa.dragonphone.Melt;
import com.proxydeniqa.dragonphone.Nox;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Всё, что видно и трясётся: луч, раскалённые блоки, обломки, волны, камера. */
public final class BeamFx {
    /** Если блок перестали греть, он начинает остывать через столько тиков. */
    private static final int HOLD = 5;

    private static final class Hot {
        private final BlockPos pos;
        private float now;
        private float goal;
        private int idle;

        private Hot(BlockPos pos) {
            this.pos = pos;
        }
    }

    private static final Map<BlockPos, Hot> HOT = new HashMap<>();
    private static final FxScene SCENE = new FxScene();
    private static final FxMesh MOLTEN = new FxMesh();
    private static final FxMesh SHIFTED = new FxMesh();
    /** Начало координат сетки: рядом с раскалёнными блоками, чтобы хватало точности. */
    private static final double[] ANCHOR = new double[3];
    /** Кого держит током и сколько тиков об этом помнить. */
    private static final Map<Integer, Integer> SHOCKED = new HashMap<>();
    private static int meltWait;
    private static ClientLevel known;
    /** Тряска 0..1.3 и толчок поля зрения. */
    private static float shake;
    private static float shakeWas;
    private static float punch;
    private static float punchWas;

    // ---------- Сообщения сервера ----------

    public static void heated(List<Long> positions, List<Integer> values) {
        for (int i = 0; i < positions.size() && i < values.size(); i++) {
            BlockPos pos = BlockPos.of(positions.get(i));
            Hot hot = HOT.computeIfAbsent(pos, Hot::new);
            hot.goal = values.get(i) / 255F;
            hot.idle = 0;
        }
    }

    public static void broken(List<Long> positions, List<Integer> states, Vec3 push, float force) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        int each = positions.size() > 60 ? 1 : positions.size() > 14 ? 2 : 3;
        for (int i = 0; i < positions.size() && i < states.size(); i++) {
            BlockPos pos = BlockPos.of(positions.get(i));
            HOT.remove(pos);
            SCENE.chips.shatter(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, states.get(i), push.x, push.y, push.z, each, force);
            if (i < 5) { // обычные крошки блока, понемногу
                level.addDestroyBlockEffect(pos, Block.stateById(states.get(i)));
            }
        }
    }

    public static void shocked(int dragon, List<Integer> victims) {
        for (int id : victims) {
            SHOCKED.put(id, 6);
        }
    }

    public static void show(int what, int id, Vec3 a, Vec3 b, float size) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        // Вспышка у пасти и рёв должны выйти точно из пасти модели.
        if ((what == DragonNetwork.FX_FIRE || what == DragonNetwork.FX_ROAR || what == DragonNetwork.FX_SURGE || what == DragonNetwork.FX_SNORT) && level.getEntity(id) instanceof Nox dragon) {
            Vec3 mouth = dragon.position().add(dragon.mouth(1));
            b = what == DragonNetwork.FX_SNORT ? mouth.subtract(dragon.position().add(0, mouth.y - dragon.getY() + 0.4, 0)).normalize() : dragon.aim(1).subtract(mouth).normalize();
            a = mouth;
        }
        double[] p = {a.x, a.y, a.z};
        double[] q = {b.x, b.y, b.z};
        switch (what) {
            case DragonNetwork.FX_FIRE -> {
                SCENE.fire(p, q);
                punch = Math.max(punch, jolt(1, a, 90));
            }
            case DragonNetwork.FX_BURST -> {
                SCENE.burst(p, q, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, Mth.floor(a.x + b.x * 5), Mth.floor(a.z + b.z * 5)));
                punch = Math.max(punch, jolt(1.3F, a, 140));
            }
            case DragonNetwork.FX_ROAR -> {
                SCENE.roar(p, q);
                jolt(0.8F, a, 70);
            }
            case DragonNetwork.FX_GROUND -> {
                SCENE.ground(p, size, false);
                jolt(0.7F, a, 80);
                debris(a, size);
            }
            case DragonNetwork.FX_IMPACT -> {
                SCENE.impact(p, size);
                punch = Math.max(punch, jolt(1.3F, a, 150));
                debris(a, size * 1.5F);
            }
            case DragonNetwork.FX_EMP -> {
                SCENE.shock(p, size, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, Mth.floor(a.x), Mth.floor(a.z)));
                punch = Math.max(punch, jolt(1, a, 90));
            }
            case DragonNetwork.FX_SURGE -> {
                SCENE.surge(p, q, (int) size);
                punch = Math.max(punch, 0.6F * jolt(0.8F, a, 90));
            }
            case DragonNetwork.FX_SNORT -> {
                for (int i = 0; i < 7; i++) {
                    SCENE.vent(a.x, a.y, a.z, b.x * 0.3 * size, 0.02 + b.y * 0.3 * size, b.z * 0.3 * size, size);
                }
            }
            default -> { }
        }
    }

    /** Куски земли взлетают от удара. Настоящие блоки на месте. */
    private static void debris(Vec3 at, float size) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        int count = (int) (size * 3.5F);
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count;
            double r = size * (0.2 + 0.4 * level.random.nextDouble());
            BlockPos pos = BlockPos.containing(at.x + Math.cos(a) * r, at.y - 0.5, at.z + Math.sin(a) * r);
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && state.getFluidState().isEmpty()) {
                SCENE.chips.shatter(pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, Block.getId(state), Math.cos(a) * 0.6, 0.6, Math.sin(a) * 0.6, 2, 0.45);
            }
        }
    }

    // ---------- Камера ----------

    private static float jolt(float power, Vec3 at, double range) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return 0;
        }
        double near = 1 - Math.sqrt(minecraft.player.distanceToSqr(at)) / range;
        // Верхом чувствуется всегда.
        if (minecraft.player.getVehicle() instanceof Nox) {
            near = Math.max(near, 0.75);
        }
        float felt = power * (float) Math.max(0, near);
        shake = Math.max(shake, felt);
        return felt;
    }

    static void turnCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft minecraft = Minecraft.getInstance();
        float t = (float) event.getPartialTick();
        float s = Mth.lerp(t, shakeWas, shake);
        // Ползунок «Искажения экрана» в настройках Minecraft ослабляет и эту тряску.
        s *= s * minecraft.options.screenEffectScale().get().floatValue();
        if (s < 0.001F || minecraft.level == null) {
            return;
        }
        float time = minecraft.level.getGameTime() % 100000 + t;
        event.setYaw(event.getYaw() + s * 1.9F * (Mth.sin(time * 2.7F) + 0.5F * Mth.sin(time * 5.9F)));
        event.setPitch(event.getPitch() + s * 1.6F * (Mth.sin(time * 3.3F + 1) + 0.5F * Mth.sin(time * 6.7F)));
        event.setRoll(event.getRoll() + s * 1.7F * Mth.sin(time * 2.1F + 2));
    }

    /** На зарядке кадр сжимается, на выстреле распахивается, на полной мощности расширен. */
    static void turnFov(ViewportEvent.ComputeFov event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!event.usedConfiguredFov() || minecraft.player == null) {
            return;
        }
        float t = (float) event.getPartialTick();
        float add = 11 * Mth.lerp(t, punchWas, punch);
        if (minecraft.player.getVehicle() instanceof Nox dragon) {
            add += (7 * dragon.beamPower(t) + 6 * dragon.beamGiant(t)) * dragon.beamFade(t) - 9 * dragon.charging(t);
        }
        event.setFOV(event.getFOV() + add * minecraft.options.fovEffectScale().get());
    }

    // ---------- Каждый тик ----------

    static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level != known) {
            known = level;
            HOT.clear();
            MOLTEN.clear();
            SCENE.clear();
            NoxLoop.clear();
            SHOCKED.clear();
            shake = shakeWas = punch = punchWas = 0;
        }
        if (level == null || minecraft.isPaused()) {
            return;
        }
        shakeWas = shake;
        shake = Math.max(0, shake - 0.045F);
        punchWas = punch;
        punch *= 0.78F;
        HOT.values().removeIf(hot -> {
            if (++hot.idle > HOLD) {
                hot.goal -= Melt.COOL;
            }
            hot.now += (hot.goal - hot.now) * 0.6F;
            return hot.goal <= 0 && hot.now < 0.02F || hot.idle % 10 == 5 && level.getBlockState(hot.pos).isAir();
        });
        if (--meltWait <= 0) {
            melt(level);
            meltWait = HOT.size() > 2500 ? 3 : 1; // огромное пятно пересчитываем реже
        }
        SHOCKED.values().removeIf(left -> left <= 1);
        SHOCKED.replaceAll((id, left) -> left - 1);
        List<FxScene.Beam> beams = beams(level, 1);
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof Nox dragon) {
                burning(minecraft, dragon);
                feet(level, dragon);
                NoxLoop.update(minecraft, dragon);
            }
        }
        lasting(level, 1);
        SCENE.tick((x, y, z) -> {
            BlockPos pos = BlockPos.containing(x, y, z);
            return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
        }, beams);
    }

    private static void melt(ClientLevel level) {
        MOLTEN.clear();
        if (HOT.isEmpty()) {
            return;
        }
        BlockPos first = HOT.keySet().iterator().next();
        ANCHOR[0] = first.getX();
        ANCHOR[1] = first.getY();
        ANCHOR[2] = first.getZ();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        Map<BlockPos, Boolean> known = new HashMap<>();
        MeltGeometry.World world = new MeltGeometry.World() {
            @Override
            public float heat(int x, int y, int z) {
                Hot hot = HOT.get(at.set(x, y, z));
                return hot == null ? 0 : hot.now;
            }

            @Override
            public boolean solid(int x, int y, int z) {
                at.set(x, y, z);
                Boolean saved = known.get(at);
                if (saved == null) {
                    saved = level.getBlockState(at).isSolidRender(level, at);
                    known.put(at.immutable(), saved);
                }
                return saved;
            }
        };
        for (Hot hot : HOT.values()) {
            if (world.solid(hot.pos.getX(), hot.pos.getY(), hot.pos.getZ())) {
                MeltGeometry.block(hot.pos.getX(), hot.pos.getY(), hot.pos.getZ(), ANCHOR, world, MOLTEN);
            }
        }
    }

    private static void burning(Minecraft minecraft, Nox dragon) {
        float vent = dragon.venting();
        if (vent > 0.3F && dragon.tickCount % 2 == 0) { // пар из сопел после выстрела
            for (int side = -1; side <= 1; side += 2) {
                Vec3 at = dragon.position().add(dragon.point(side * 5.6F, -30, 20));
                Vec3 push = dragon.point(side * 0.7F, -0.9F, 1.9F);
                SCENE.vent(at.x, at.y, at.z, push.x, push.y, push.z, vent);
            }
        }
        if (dragon.slapped()) {
            Vec3 tail = dragon.position().add(dragon.point(0, 0, 62));
            SCENE.step(new double[] {tail.x, tail.y, tail.z}, 0.9F);
        }
        if (dragon.beamFade(1) <= 0) {
            return;
        }
        if (dragon.isBreathing()) {
            jolt(0.24F + 0.36F * dragon.beamPower(1) + 0.2F * dragon.beamGiant(1), dragon.position(), 70);
        }
    }

    /** Каждая лапа поднимает пыль и чуть трясёт землю. Роет - летят комья. */
    private static void feet(ClientLevel level, Nox dragon) {
        int landed = dragon.landedFeet();
        for (int i = 0; i < 4; i++) {
            if ((landed >> i & 1) == 0) {
                continue;
            }
            Vec3 at = dragon.foot(i);
            float power = dragon.isDigging() ? 0.3F : 0.8F;
            SCENE.step(new double[] {at.x, at.y, at.z}, power);
            if (dragon.isDigging()) {
                BlockPos pos = BlockPos.containing(at.x, at.y - 0.5, at.z);
                BlockState state = level.getBlockState(pos);
                if (!state.isAir() && state.getFluidState().isEmpty()) {
                    Vec3 back = dragon.point(0, 0, 0.8F);
                    SCENE.chips.shatter(at.x, at.y + 0.3, at.z, Block.getId(state), back.x * 5, 0.5, back.z * 5, 6, 0.28);
                }
            } else if (!(Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() == dragon)) {
                jolt(0.20F, at, 26); // верхом не трясём: укачает
            }
        }
    }

    /** Ауры, жертвы и метеоры в этот миг. */
    private static void lasting(ClientLevel level, float t) {
        SCENE.fields.clear();
        SCENE.victims.clear();
        SCENE.comets.clear();
        for (Entity entity : level.entitiesForRendering()) {
            if (SHOCKED.containsKey(entity.getId()) && entity instanceof LivingEntity living) {
                Vec3 feet = living.getPosition(t);
                FxScene.Victim victim = new FxScene.Victim();
                victim.feet = new double[] {feet.x, feet.y, feet.z};
                victim.wide = living.getBbWidth();
                victim.high = living.getBbHeight();
                if (SCENE.victims.size() < 40) {
                    SCENE.victims.add(victim);
                }
            }
            if (!(entity instanceof Nox dragon)) {
                continue;
            }
            float charge = dragon.shockCharge(t);
            float power = dragon.field(t);
            if (charge > 0 || power > 0) {
                FxScene.Field field = new FxScene.Field();
                Vec3 core = dragon.core(t);
                field.core = new double[] {core.x, core.y, core.z};
                field.radius = dragon.fieldRadius(t);
                field.charge = charge;
                field.power = power;
                field.body = body(dragon, t);
                SCENE.fields.add(field);
            }
            float falling = dragon.falling(t);
            if (falling > 0) {
                Vec3 way = new Vec3(dragon.getX() - dragon.xo, dragon.getY() - dragon.yo, dragon.getZ() - dragon.zo);
                way = way.lengthSqr() < 0.01 ? new Vec3(0, -1, 0) : way.normalize();
                Vec3 nose = dragon.core(t).add(way.scale(4));
                FxScene.Comet comet = new FxScene.Comet();
                comet.nose = new double[] {nose.x, nose.y, nose.z};
                comet.dir = new double[] {way.x, way.y, way.z};
                comet.power = falling;
                SCENE.comets.add(comet);
            }
        }
    }

    /** Рога, кисти крыльев, спина и хвост: отсюда срываются разряды. */
    private static double[][] body(Nox dragon, float t) {
        Vec3 at = dragon.getPosition(t);
        Vec3[] points = {dragon.mouth(t), dragon.point(44, -40, -4), dragon.point(-44, -40, -4), dragon.point(24, -35, -6), dragon.point(-24, -35, -6),
                dragon.point(0, -32, -10), dragon.point(0, -30, 12), dragon.point(0, -15, 48), dragon.point(0, -9, 80)};
        double[][] body = new double[points.length][];
        for (int i = 0; i < points.length; i++) {
            body[i] = new double[] {at.x + points[i].x, at.y + points[i].y, at.z + points[i].z};
        }
        return body;
    }

    /** Лучи и заряды всех кибердраконов рядом. */
    private static List<FxScene.Beam> beams(ClientLevel level, float t) {
        List<FxScene.Beam> all = new ArrayList<>();
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof Nox dragon)) {
                continue;
            }
            float charge = dragon.charging(t);
            float fade = dragon.beamFade(t);
            if (charge <= 0 && fade <= 0) {
                dragon.impact = null;
                continue;
            }
            Vec3 mouth = dragon.getPosition(t).add(dragon.mouth(t));
            BlockHitResult hit = dragon.beamHit(mouth, t);
            Vec3 end = hit.getLocation();
            Direction side = hit.getDirection();
            FxScene.Beam beam = new FxScene.Beam();
            beam.from = new double[] {mouth.x, mouth.y, mouth.z};
            beam.to = new double[] {end.x, end.y, end.z};
            beam.normal = new float[] {side.getStepX(), side.getStepY(), side.getStepZ()};
            beam.hit = hit.getType() != HitResult.Type.MISS;
            dragon.impact = beam.hit && charge <= 0 ? end : null;
            beam.charge = charge;
            beam.power = dragon.beamPower(t);
            beam.giant = dragon.beamGiant(t);
            beam.fade = charge > 0 ? 0 : fade;
            all.add(beam);
        }
        return all;
    }

    // ---------- Рисование ----------

    static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        float t = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            chunks(minecraft, level, event.getPoseStack(), event.getCamera().getPosition(), t);
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            plasma(level, event, t);
        }
    }

    /** Обломки - настоящие уменьшенные блоки со своими текстурами. */
    private static void chunks(Minecraft minecraft, ClientLevel level, PoseStack stack, Vec3 camera, float t) {
        if (SCENE.chips.chunks.isEmpty()) {
            return;
        }
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        for (Chips.Chip chip : SCENE.chips.chunks) {
            double x = chip.x(t);
            double y = chip.y(t);
            double z = chip.z(t);
            float size = chip.size(t);
            stack.pushPose();
            stack.translate(x - camera.x, y - camera.y, z - camera.z);
            stack.mulPose(com.mojang.math.Axis.YP.rotation(chip.turn + chip.spin * t));
            stack.mulPose(com.mojang.math.Axis.XP.rotation((chip.turn + chip.spin * t) * 0.8F));
            stack.scale(size, size, size);
            stack.translate(-0.5F, -0.5F, -0.5F);
            int light = LevelRenderer.getLightColor(level, BlockPos.containing(x, y, z));
            minecraft.getBlockRenderer().renderSingleBlock(Block.stateById(chip.what), stack, buffers, light, OverlayTexture.NO_OVERLAY);
            stack.popPose();
        }
        buffers.endBatch();
    }

    private static void plasma(ClientLevel level, RenderLevelStageEvent event, float t) {
        List<FxScene.Beam> beams = beams(level, t);
        lasting(level, t);
        if (beams.isEmpty() && HOT.isEmpty() && SCENE.quiet()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        double[] eye = {camera.x, camera.y, camera.z};
        float time = level.getGameTime() % 24000 + t;
        // Сетка раскалённых граней строится раз в тик, здесь только сдвигается к камере.
        SHIFTED.clear();
        float dx = (float) (ANCHOR[0] - camera.x);
        float dy = (float) (ANCHOR[1] - camera.y);
        float dz = (float) (ANCHOR[2] - camera.z);
        for (int i = 0; i < MOLTEN.size; i += FxMesh.STRIDE) {
            float[] d = MOLTEN.data;
            SHIFTED.vertex(d[i] + dx, d[i + 1] + dy, d[i + 2] + dz, d[i + 3], d[i + 4], d[i + 5], d[i + 6], d[i + 7], d[i + 8]);
        }
        FxScene.Beam main = SCENE.build(eye, time, t, beams);
        PlasmaPipeline.draw(new PlasmaPipeline.Frame(SCENE, SHIFTED, main, camera, event.getModelViewMatrix(), event.getProjectionMatrix(), time));
    }

    private BeamFx() {}
}
