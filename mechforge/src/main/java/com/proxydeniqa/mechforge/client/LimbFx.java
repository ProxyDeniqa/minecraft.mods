package com.proxydeniqa.mechforge.client;

import com.proxydeniqa.mechforge.Build;
import com.proxydeniqa.mechforge.Limbs;
import com.proxydeniqa.mechforge.LooseLimb;
import com.proxydeniqa.mechforge.Mech;
import com.proxydeniqa.mechforge.MechSounds;
import com.proxydeniqa.mechforge.MechTuning;
import com.proxydeniqa.mechforge.client.fx.Bodies;
import com.proxydeniqa.mechforge.client.fx.Chips;
import com.proxydeniqa.mechforge.client.fx.FxHost;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Как оторванные детали летят, кувыркаются, лежат и слетаются обратно. Где деталь на самом деле, знает LooseLimb. */
final class LimbFx {
    private static final Random RANDOM = new Random();

    /** Всё про грань, кроме места: место хранит тело. */
    record Face(float[] uv, float nx, float ny, float nz, float shade, float glow, int paint) {}

    static final class Loose {
        final Build build;
        final Bodies bodies = new Bodies();
        /** Грани каждого тела в том же порядке, что в Body.faces. */
        final List<List<Face>> looks = new ArrayList<>();
        /** Тела считаются от этого блока: так хватает точности вдали от нуля. */
        final BlockPos anchor;
        /** Место каждого тела на роботе, пиксели модели, и высота пояса в тот миг. */
        private final List<float[]> homes = new ArrayList<>();
        private float waist;
        private float yaw;
        private int age;
        private int homing;

        private Loose(Build build, BlockPos anchor) {
            this.build = build;
            this.anchor = anchor;
        }
    }

    private static final Map<Integer, Loose> ALL = new HashMap<>();

    static void clear() {
        ALL.clear();
    }

    @Nullable
    static Loose of(LooseLimb limb) {
        return ALL.get(limb.getId());
    }

    static void tick(ClientLevel level) {
        Set<Integer> seen = new HashSet<>();
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof LooseLimb limb && !limb.isRemoved()) {
                seen.add(limb.getId());
                step(level, limb, ALL.computeIfAbsent(limb.getId(), id -> create(limb)));
            }
        }
        ALL.keySet().retainAll(seen);
    }

    /** Берёт грани прямо с робота в его нынешней позе. Если отрыва не видели, деталь просто лежит. */
    private static Loose create(LooseLimb limb) {
        Build build = limb.build();
        Mech mech = limb.settled() ? null : limb.mech();
        Loose loose = new Loose(build, limb.blockPosition());
        loose.yaw = mech == null ? limb.getYRot() : mech.getYRot();
        loose.waist = mech == null ? build.torsoPart().waist : mech.waist();
        MechPose pose = mech == null ? new MechPose() : mech.pose(1);
        pose.power = Math.min(pose.power, 0.3F); // питание пропало, неон тлеет
        pose.sunk = mech == null ? 0 : pose.sunk;
        Vec3 right = Vec3.directionFromRotation(0, loose.yaw + 90);
        Vec3 ahead = Vec3.directionFromRotation(0, loose.yaw);
        Vec3 base = mech == null ? Vec3.ZERO : mech.position().add(0, mech.climb(1), 0).subtract(loose.anchor.getX(), loose.anchor.getY(), loose.anchor.getZ());
        double k = Build.PIXEL;
        for (int piece : Limbs.pieces(limb.limb())) {
            List<float[]> world = new ArrayList<>();
            List<Face> look = new ArrayList<>();
            MechGeometry.part(build, pose, piece, (xyz, uv, nx, ny, nz, shade, glow, paint) -> {
                float[] at = new float[12];
                for (int i = 0; i < 4; i++) {
                    double x = xyz[i * 3] * k;
                    double z = -xyz[i * 3 + 2] * k;
                    at[i * 3] = (float) (base.x + right.x * x + ahead.x * z);
                    at[i * 3 + 1] = (float) (base.y + xyz[i * 3 + 1] * k);
                    at[i * 3 + 2] = (float) (base.z + right.z * x + ahead.z * z);
                }
                world.add(at);
                look.add(new Face(uv.clone(), (float) (right.x * nx - ahead.x * nz), ny, (float) (right.z * nx - ahead.z * nz), shade, glow, paint));
            });
            if (world.isEmpty()) {
                continue;
            }
            Bodies.Body body = loose.bodies.add(piece, world, 1);
            loose.looks.add(look);
            Vec3 off = new Vec3(body.at[0], body.at[1], body.at[2]).subtract(base);
            loose.homes.add(new float[] {(float) (off.dot(right) / k), (float) (off.y / k), (float) (-off.dot(ahead) / k)});
        }
        if (mech == null) {
            drop(loose, limb);
        } else {
            Vec3 push = limb.pushed();
            for (Bodies.Body body : loose.bodies.all) {
                double side = loose.bodies.all.size() > 1 ? body.part % 2 == 0 ? 0.09 : -0.09 : 0; // ноги валятся порознь
                body.move[0] = push.x + right.x * side;
                body.move[1] = push.y;
                body.move[2] = push.z + right.z * side;
                // Крутит вперёд по ходу полёта и немного как попало.
                body.spin[0] = push.z * 0.5 + (RANDOM.nextDouble() - 0.5) * 0.16;
                body.spin[1] = (RANDOM.nextDouble() - 0.5) * 0.22;
                body.spin[2] = -push.x * 0.5 + (RANDOM.nextDouble() - 0.5) * 0.16;
            }
        }
        return loose;
    }

    /** Кладёт тела туда, где деталь лежит у сервера. */
    private static void drop(Loose loose, LooseLimb limb) {
        double x = 0;
        double z = 0;
        int n = Math.max(1, loose.bodies.all.size());
        for (Bodies.Body body : loose.bodies.all) {
            x += body.at[0] / n;
            z += body.at[2] / n;
        }
        for (Bodies.Body body : loose.bodies.all) {
            double low = Math.min(body.half[0], Math.min(body.half[1], body.half[2]));
            body.put(body.at[0] - x + limb.getX() - loose.anchor.getX(), limb.getY() - loose.anchor.getY() + Math.max(low, body.half[1]) + 0.05, body.at[2] - z + limb.getZ() - loose.anchor.getZ());
        }
    }

    private static void step(ClientLevel level, LooseLimb limb, Loose loose) {
        loose.age++;
        BlockPos anchor = loose.anchor;
        Chips.Solid solid = (x, y, z) -> {
            BlockPos pos = BlockPos.containing(x + anchor.getX(), y + anchor.getY(), z + anchor.getZ());
            return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
        };
        float[] tint = HeadFx.tint(loose.build);
        Mech mech = limb.homing() ? limb.mech() : null;
        if (mech != null) {
            loose.homing++;
            home(loose, mech);
            loose.bodies.assemble(Math.min(1, loose.homing / (float) MechTuning.WELD_TIME));
            loose.bodies.tick(solid);
            Bodies.Body first = loose.bodies.all.isEmpty() ? null : loose.bodies.all.get(0);
            if (first != null && loose.homing % 4 == 1) { // робот тянет её током
                FxHost.SCENE.crackle(HeadFx.point(mech.chest()), world(loose, first), tint);
            }
            return;
        }
        if (loose.homing > 0) { // притяжение сорвалось: падает
            loose.homing = 0;
            loose.bodies.assemble(-1);
        }
        for (Bodies.Body body : loose.bodies.all) {
            double dx = limb.getX() - anchor.getX() - body.at[0];
            double dz = limb.getZ() - anchor.getZ() - body.at[2];
            double far = Math.sqrt(dx * dx + dz * dz);
            // Клиент и сервер считают полёт порознь: слегка подтягиваем картинку к тому месту, где деталь можно взять.
            if (far > 1 && loose.age < 80) {
                body.move[0] += dx / far * Math.min(0.02, far * 0.008);
                body.move[2] += dz / far * Math.min(0.02, far * 0.008);
            }
            if (far > 3.5 && loose.age > 80 || limb.getY() - anchor.getY() - body.at[1] > 4 || loose.age > 80 && body.at[1] + anchor.getY() - limb.getY() > 4) {
                body.put(body.at[0] + dx, limb.getY() - anchor.getY() + Math.max(0.6, body.half[1]), body.at[2] + dz);
                body.rests = false;
            }
            if (body.rests && loose.age % 40 == 0 && !solid.at(body.at[0], limb.getY() - anchor.getY() - 0.3, body.at[2])) {
                body.rests = false; // из-под неё вынули блок
            }
        }
        loose.bodies.tick(solid);
        for (double[] hit : loose.bodies.hits) {
            if (hit[3] < 0.1) {
                continue;
            }
            double[] at = {hit[0] + anchor.getX(), hit[1] + anchor.getY(), hit[2] + anchor.getZ()};
            FxHost.SCENE.step(at, (float) hit[3] * 0.7F);
            MechClient.rattle(new Vec3(at[0], at[1], at[2]), 0.10F * (float) hit[3], 18);
            level.playLocalSound(at[0], at[1], at[2], MechSounds.CLANK.get(), SoundSource.PLAYERS, 0.3F + 0.6F * (float) hit[3], 0.85F + RANDOM.nextFloat() * 0.3F, false);
            break; // одного удара за тик хватает
        }
        // Первые секунды из обрыва сыплет искрами.
        if (loose.age < 50 && RANDOM.nextInt(5) == 0 && !loose.bodies.all.isEmpty()) {
            FxHost.SCENE.weld(world(loose, loose.bodies.all.get(0)), tint, 0.3F);
        }
    }

    private static double[] world(Loose loose, Bodies.Body body) {
        return new double[] {body.at[0] + loose.anchor.getX(), body.at[1] + loose.anchor.getY(), body.at[2] + loose.anchor.getZ()};
    }

    /** Куда деталь должна встать: робот за это время мог уйти и повернуться. */
    private static void home(Loose loose, Mech mech) {
        // Поворот вокруг Y: в игре угол растёт в другую сторону.
        double half = -Mth.wrapDegrees(mech.getYRot() - loose.yaw) * Mth.DEG_TO_RAD / 2;
        float shift = mech.waist() - loose.waist;
        for (int i = 0; i < loose.bodies.all.size(); i++) {
            Bodies.Body body = loose.bodies.all.get(i);
            float[] home = loose.homes.get(i);
            boolean leg = body.part == MechGeometry.PART_LEGS || body.part == MechGeometry.PART_LEG_LEFT;
            Vec3 to = mech.place(new float[] {home[0], home[1] + (leg ? 0 : shift), home[2]}, 1);
            body.home[0] = to.x - loose.anchor.getX();
            body.home[1] = to.y - loose.anchor.getY();
            body.home[2] = to.z - loose.anchor.getZ();
            body.homeTurn[1] = Math.sin(half);
            body.homeTurn[3] = Math.cos(half);
        }
    }

    private LimbFx() {}
}
