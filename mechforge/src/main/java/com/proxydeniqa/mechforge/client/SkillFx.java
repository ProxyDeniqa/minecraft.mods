package com.proxydeniqa.mechforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.proxydeniqa.mechforge.Build;
import com.proxydeniqa.mechforge.Flight;
import com.proxydeniqa.mechforge.Hook;
import com.proxydeniqa.mechforge.HurledBlock;
import com.proxydeniqa.mechforge.Mech;
import com.proxydeniqa.mechforge.MechNetwork;
import com.proxydeniqa.mechforge.MechTuning;
import com.proxydeniqa.mechforge.Skill;
import com.proxydeniqa.mechforge.client.fx.Cable;
import com.proxydeniqa.mechforge.client.fx.Chips;
import com.proxydeniqa.mechforge.client.fx.FxHost;
import com.proxydeniqa.mechforge.client.fx.FxScene;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.DoubleBinaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Картинка приёмов и ультимейтов. Решает всё сервер (Skills), здесь то, что он выпустил в мир: цепь, ракеты, метеоры, луч с неба, дыра, шипы. */
public final class SkillFx {
    private static final class Shot {
        private final int mech;
        private final Skill skill;
        private final double[] at;
        private final double[] dir;
        private final double[] to;
        private final int prey;
        private int age;
        private boolean done;
        private Flight flight;
        /** Где была в прошлом тике. */
        private double[] was;
        private Cable cable;
        /** Кулак на цепи: где он, сколько летит до цели и с какого тика возвращается. */
        private double[] tip;
        private int reach;
        private int back = -1;
        /** Гарпун с плеча, а не кулак. */
        private boolean spear;
        /** Плазма вылетает из настоящего ствола модели, а не из расчётной точки сервера: разница тает на лету. */
        private double[] shift;
        private int ring;

        private Shot(int mech, Skill skill, double[] at, double[] dir, double[] to, int prey) {
            this.mech = mech;
            this.skill = skill;
            this.at = at;
            this.dir = dir;
            this.to = to;
            this.prey = prey;
        }
    }

    private static final List<Shot> SHOTS = new ArrayList<>();
    private static final Random RANDOM = new Random();

    static void clear() {
        SHOTS.clear();
    }

    private static double[] point(Vec3 v) {
        return HeadFx.point(v);
    }

    /** Цвет ядра: им красятся ультимейты и всё, что делает само ядро. */
    static float[] core(Build build) {
        return HeadFx.tint(build.coreColor());
    }

    private static DoubleBinaryOperator floors(ClientLevel level, double y) {
        return (x, z) -> Mech.floor(level, x, y, z);
    }

    /** Из чего здесь земля: шипы вырастают из неё же. */
    private static int ground(ClientLevel level, Vec3 at) {
        double y = Mech.floor(level, at.x, at.y, at.z);
        BlockState state = level.getBlockState(BlockPos.containing(at.x, y - 0.5, at.z));
        return Block.getId(state.isAir() || !state.isSolidRender(level, BlockPos.containing(at.x, y - 0.5, at.z)) ? Blocks.STONE.defaultBlockState() : state);
    }

    private static int ice() {
        return Block.getId(Blocks.PACKED_ICE.defaultBlockState());
    }

    // ---------- Сообщения сервера ----------

    public static void cast(int id, Skill skill, Vec3 at, Vec3 dir, Vec3 to, int prey) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || !(level.getEntity(id) instanceof Mech mech)) {
            return;
        }
        FxScene scene = FxHost.SCENE;
        switch (skill) {
            case POUNCE -> mech.prey = prey < 0 ? null : level.getEntity(prey);
            case QUAKE -> {
                scene.ink(HeadFx.tint(mech.build())).quake(point(at), point(dir), MechTuning.QUAKE_LENGTH, ground(level, at), floors(level, at.y));
                scene.land(point(at), HeadFx.tint(mech.build()), 0.6F);
                MechClient.rattle(at, 0.9F, 46);
            }
            case ICE_AGE -> {
                scene.ink(core(mech.build())).crown(point(at), (float) MechTuning.ICE_RADIUS, ice(), floors(level, at.y));
                MechClient.rattle(at, 0.9F, 60);
            }
            case VOLLEY -> {
                Shot shot = new Shot(id, skill, point(at), point(dir), point(to), -1);
                double[] barrel = point(mech.place(MechGeometry.tips(mech.build(), mech.pose(1))[prey & 1], 1));
                shot.shift = new double[3];
                double far = 0;
                for (int i = 0; i < 3; i++) {
                    shot.shift[i] = barrel[i] - shot.at[i];
                    far += shot.shift[i] * shot.shift[i];
                }
                if (far > 9) { // рука ещё не поднята: не тянем заряд через весь корпус
                    shot.shift = new double[3];
                    barrel = shot.at.clone();
                }
                shot.tip = barrel;
                shot.was = barrel.clone();
                scene.muzzle(barrel, unit(shot.dir), HeadFx.tint(mech.build()), to.x > 0 ? 1.1F : 0.6F);
                MechClient.rattle(at, to.x > 0 ? 0.35F : 0.12F, 26);
                SHOTS.add(shot);
            }
            case HARPOON, ROCKETS, METEORS, ORBIT, BLACK_HOLE -> {
                Shot shot = new Shot(id, skill, point(at), point(dir), point(to), prey);
                if (skill == Skill.ROCKETS) {
                    shot.flight = new Flight(shot.at, shot.dir);
                    shot.was = shot.at.clone();
                    scene.exhaust(shot.at, new double[] {0, 1, 0});
                }
                shot.reach = 1 + (int) Math.ceil(to.distanceTo(at) / 4);
                shot.spear = skill == Skill.HARPOON && dir.lengthSqr() > 2;
                if (shot.spear) {
                    scene.exhaust(point(mech.place(MechGeometry.muzzle(mech.build(), mech.pose(1)), 1)), new double[] {0, 1, 0});
                    MechClient.rattle(at, 0.15F, 22);
                }
                SHOTS.add(shot);
            }
            default -> { }
        }
    }

    /** Разовые эффекты приёмов. false = это не наш номер. */
    static boolean show(int what, Mech mech, ClientLevel level, Vec3 at, Vec3 dir, float power) {
        FxScene scene = FxHost.SCENE;
        float[] neon = HeadFx.tint(mech.build());
        float[] core = core(mech.build());
        double[] p = point(at);
        switch (what) {
            case MechNetwork.FX_CLAW -> {
                mech.motion().heat = Math.min(1, power / 0.6F);
                mech.motion().stop(1, 0.3F);
                scene.pinch(p, point(dir), neon, power);
                MechClient.rattle(at, 0.08F + 0.2F * power, 22);
            }
            case MechNetwork.FX_SPLASH -> {
                scene.splash(p, point(dir), neon, power);
                MechClient.rattle(at, 0.1F * power, 22);
                Shot best = null;
                double near = 60;
                for (Shot shot : SHOTS) { // гаснет тот заряд, что ближе к вспышке
                    if (shot.skill == Skill.VOLLEY && shot.mech == mech.getId()) {
                        double far = Math.pow(shot.at[0] - p[0], 2) + Math.pow(shot.at[1] - p[1], 2) + Math.pow(shot.at[2] - p[2], 2);
                        if (far < near) {
                            near = far;
                            best = shot;
                        }
                    }
                }
                SHOTS.remove(best);
            }
            case MechNetwork.FX_SCREAM -> {
                scene.scream(point(HeadFx.muzzle(mech, 1)), point(dir), neon, power, mech.getY());
                MechClient.rattle(at, 0.55F, 34);
            }
            case MechNetwork.FX_JOLT -> scene.sting(p, point(at.add(dir)), core);
            case MechNetwork.FX_FREEZE -> scene.ink(core).frost(p, power, ice(), floors(level, at.y));
            case MechNetwork.FX_SLAM -> {
                scene.ink(neon).ground(p, 10, true);
                scene.ink(neon).crown(p, 9, ground(level, at), floors(level, at.y));
                MechClient.rattle(at, 1, 60);
            }
            case MechNetwork.FX_BOOM -> {
                scene.boom(p, neon, power);
                MechClient.rattle(at, 0.35F, 30);
                Shot best = null;
                double near = 400;
                for (Shot shot : SHOTS) { // гаснет та ракета, что ближе к взрыву
                    if (shot.flight != null && shot.mech == mech.getId() && shot.flight.age > 2 && shot.flight.far(p) < near) {
                        near = shot.flight.far(p);
                        best = shot;
                    }
                }
                SHOTS.remove(best);
            }
            case MechNetwork.FX_METEOR -> {
                scene.ink(core).ground(p, 6, true);
                scene.boom(new double[] {p[0], p[1] + 1, p[2]}, core, 1.5F);
                int block = ground(level, at);
                for (int i = 0; i < 9; i++) { // куски земли летят, но сами блоки целы
                    scene.chips.shatter(p[0] + RANDOM.nextDouble() * 3 - 1.5, p[1] + 0.4, p[2] + RANDOM.nextDouble() * 3 - 1.5, block, 0, 0.8, 0, 1, 0.55);
                }
                MechClient.rattle(at, 0.6F, 44);
            }
            case MechNetwork.FX_BOLT -> {
                scene.ink(core).thunder(p);
                MechClient.rattle(at, 0.5F, 44);
            }
            case MechNetwork.FX_COLLAPSE -> {
                scene.collapse(p, core);
                MechClient.rattle(at, 1, 70);
            }
            case MechNetwork.FX_GUARD -> {
                scene.guard(p, point(at.subtract(dir.scale(MechTuning.SHIELD_RADIUS))), core, power);
                MechClient.rattle(mech.position(), 0.2F + 0.4F * power, 26);
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // ---------- Каждый тик ----------

    /** Всё, что робот показывает сам, без сообщений сервера. */
    static void update(Mech mech) {
        FxScene scene = FxHost.SCENE;
        Build build = mech.build();
        double[] chest = point(mech.position().add(0, build.tall() * 0.6 * Build.PIXEL, 0));
        Skill skill = mech.skill();
        int age = mech.skillAge();
        if (mech.hook().mode() != Hook.NONE && SHOTS.stream().noneMatch(shot -> shot.mech == mech.getId() && shot.skill == Skill.GRAPPLE && shot.back < 0)) {
            SHOTS.add(new Shot(mech.getId(), Skill.GRAPPLE, chest, new double[] {0, 1, 0}, chest.clone(), -1));
            MechClient.rattle(mech.position(), 0.12F, 22);
        }
        if (skill == Skill.DASH && age == MechTuning.DASH_FROM + 1) {
            Vec3 way = Vec3.directionFromRotation(0, mech.getYRot());
            scene.dash(chest, point(way), HeadFx.tint(build));
            MechClient.rattle(mech.position(), 0.4F, 30);
        } else if (skill == Skill.LEAP && age == MechTuning.LEAP_AT || skill == Skill.POUNCE && age == MechTuning.POUNCE_AT) {
            scene.land(point(mech.position()), HeadFx.tint(build), skill == Skill.LEAP ? 0.5F : 0.2F);
            MechClient.rattle(mech.position(), 0.35F, 30);
        } else if (skill == Skill.HURL && age == MechTuning.HURL_LIFT) {
            for (int i = 0; i < 5; i++) {
                scene.step(point(mech.position().add(mech.point(24 * Math.cos(i * 1.26), 0, 24 * Math.sin(i * 1.26)))), 0.7F);
            }
            MechClient.rattle(mech.position(), 0.35F, 28);
        } else if (skill == Skill.HURL && age > MechTuning.HURL_LIFT && age % 3 == 0) { // разряды от магнитов к блокам, которые они держат
            float[][] tips = MechGeometry.tips(build, mech.pose(1));
            List<HurledBlock> blocks = mech.level().getEntitiesOfClass(HurledBlock.class, mech.getBoundingBox().inflate(6), block -> !block.thrown() && block.mech() == mech);
            if (!blocks.isEmpty()) {
                HurledBlock block = blocks.get(RANDOM.nextInt(blocks.size()));
                scene.crackle(point(mech.place(tips[RANDOM.nextInt(2)], 1)), point(block.position().add(0, 0.5, 0)), HeadFx.tint(build));
            }
        } else if (skill == Skill.PHANTOM && age == 1) {
            scene.phase(chest, HeadFx.tint(build));
        } else if (skill == Skill.SIEGE && age == 5) {
            for (int i = 0; i < 2; i++) {
                scene.step(point(mech.foot(i)), 0.8F);
            }
            MechClient.rattle(mech.position(), 0.4F, 26);
        }
        if (mech.isBroken() || mech.isAssembling() || mech.has(Mech.PHANTOM)) {
            return;
        }
        // Ядро живёт и в покое, а с полным зарядом заметно чаще.
        int often = mech.charged() >= 1 ? 4 : 1;
        if (build.corePart() == Build.Core.STORM && RANDOM.nextInt(26) < often) {
            float[][] tops = MechGeometry.coils(build, mech.pose(1));
            scene.crackle(point(mech.place(tops[0], 1)), point(mech.place(tops[1], 1)), core(build));
        } else if (build.corePart() == Build.Core.FLAME && RANDOM.nextInt(14) < often) {
            scene.ink(core(build));
            Vec3 pipe = mech.position().add(mech.point((RANDOM.nextBoolean() ? 1 : -1) * build.torsoPart().wide * 0.27, mech.waist() + build.torsoPart().high + 8, -build.torsoPart().deep / 2.0 - 4));
            scene.chips.spray(pipe.x, pipe.y, pipe.z, 0, 0.8, 0, 2, 0.25, 3);
        }
    }

    static void tick(ClientLevel level) {
        Chips.Solid solid = (x, y, z) -> {
            BlockPos pos = BlockPos.containing(x, y, z);
            return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
        };
        for (Shot shot : SHOTS) {
            shot.age++;
            if (!(level.getEntity(shot.mech) instanceof Mech mech)) {
                shot.done = true;
                continue;
            }
            switch (shot.skill) {
                case HARPOON -> chain(shot, mech, level, solid);
                case GRAPPLE -> rope(shot, mech, solid);
                case VOLLEY -> {
                    shot.was = shot.tip.clone();
                    double left = Math.max(0, 1 - shot.age / 5.0);
                    for (int i = 0; i < 3; i++) {
                        shot.at[i] += shot.dir[i];
                        shot.tip[i] = shot.at[i] + shot.shift[i] * left;
                    }
                    shot.done = shot.age * MechTuning.BOLT_SPEED >= MechTuning.BOLT_REACH;
                }
                case ROCKETS -> {
                    shot.was = shot.flight.at.clone();
                    shot.flight.step(goal(shot, level));
                    shot.done = shot.flight.age > Flight.LIFE + 6;
                    FxHost.SCENE.exhaust(shot.flight.at, unit(shot.flight.way));
                }
                case METEORS -> shot.done = shot.age >= MechTuning.METEOR_FALL;
                case ORBIT -> {
                    shot.done = shot.age > MechTuning.ORBIT_TIME + 8;
                    if (shot.age == MechTuning.ORBIT_AIM) {
                        FxHost.SCENE.ink(core(mech.build())).ground(shot.at, 11, true);
                        MechClient.rattle(new Vec3(shot.at[0], shot.at[1], shot.at[2]), 1, 70);
                    } else if (shot.age > MechTuning.ORBIT_AIM && shot.age < MechTuning.ORBIT_TIME) {
                        MechClient.rattle(new Vec3(shot.at[0], shot.at[1], shot.at[2]), 0.4F, 60);
                    }
                }
                case BLACK_HOLE -> {
                    shot.done = shot.age >= MechTuning.HOLE_TIME;
                    if (shot.age > 8 && shot.age % 2 == 0) { // с земли срывает обломки
                        double yaw = RANDOM.nextDouble() * Math.PI * 2;
                        double r = 4 + 8 * RANDOM.nextDouble();
                        Vec3 at = new Vec3(shot.at[0] + Math.cos(yaw) * r, shot.at[1] - 4, shot.at[2] + Math.sin(yaw) * r);
                        FxHost.SCENE.chips.shatter(at.x, Mech.floor(level, at.x, at.y, at.z) + 0.4, at.z, ground(level, at), 0, 0.6, 0, 2, 0.3);
                    }
                    MechClient.rattle(new Vec3(shot.at[0], shot.at[1], shot.at[2]), 0.12F, 40);
                }
                default -> shot.done = true;
            }
        }
        SHOTS.removeIf(shot -> shot.done);
    }

    private static double[] unit(double[] v) {
        double l = Math.max(1.0E-6, Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]));
        return new double[] {v[0] / l, v[1] / l, v[2] / l};
    }

    /** Куда летит: в живую цель, а если её нет, туда, где она была. */
    private static double[] goal(Shot shot, ClientLevel level) {
        Entity prey = shot.prey < 0 ? null : level.getEntity(shot.prey);
        if (prey != null && prey.isAlive()) {
            Vec3 at = prey.getBoundingBox().getCenter();
            shot.to[0] = at.x;
            shot.to[1] = at.y;
            shot.to[2] = at.z;
        }
        return shot.to;
    }

    /** Кулак летит на цепи, хватает и возвращается вместе с добычей. */
    private static void chain(Shot shot, Mech mech, ClientLevel level, Chips.Solid solid) {
        double[] hand = point(mech.place(shot.spear ? MechGeometry.muzzle(mech.build(), mech.pose(1)) : MechGeometry.tips(mech.build(), mech.pose(1))[0], 1));
        double[] goal = goal(shot, level);
        Entity prey = shot.prey < 0 ? null : level.getEntity(shot.prey);
        boolean caught = prey != null && prey.isAlive();
        if (shot.cable == null) {
            shot.cable = new Cable(22, hand, hand, 1);
            shot.tip = hand.clone();
        }
        double far = Math.sqrt(Math.pow(goal[0] - hand[0], 2) + Math.pow(goal[1] - hand[1], 2) + Math.pow(goal[2] - hand[2], 2));
        if (shot.back < 0 && shot.age >= shot.reach && (!caught || far < 4 + prey.getBbWidth() / 2 || shot.age > shot.reach + 34)) {
            shot.back = shot.age;
        }
        shot.was = shot.tip.clone();
        double k = shot.back < 0 ? Math.min(1, shot.age / (double) shot.reach) : 1 - (shot.age - shot.back + 1) / 6.0;
        if (k <= 0 || mech.isBroken()) {
            shot.done = true;
            return;
        }
        for (int i = 0; i < 3; i++) {
            shot.tip[i] = hand[i] + (goal[i] - hand[i]) * k;
        }
        shot.cable.length = Math.max(1, far * k * (shot.age < shot.reach ? 1.12 : 1.005));
        shot.cable.tick(hand, shot.tip, solid);
        if (shot.spear) {
            mech.motion().spear = Math.max(mech.motion().spear, 8);
        } else {
            mech.motion().fired = 2;
        }
    }

    /** Кошка на тросе: летит, держит, а когда отцепили - сматывается обратно в руку. */
    private static void rope(Shot shot, Mech mech, Chips.Solid solid) {
        Hook hook = mech.hook();
        double[] hand = point(mech.place(MechGeometry.tips(mech.build(), mech.pose(1))[Math.max(0, mech.motion().hookArm())], 1));
        if (shot.cable == null) {
            shot.cable = new Cable(18, hand, hand, 1);
            shot.tip = hand.clone();
        }
        if (shot.back < 0 && (hook.mode() == Hook.NONE || hook.mode() == Hook.MISS && hook.age() > hook.reach())) {
            shot.back = 6;
        }
        shot.was = shot.tip.clone();
        double k;
        if (shot.back < 0) {
            double[] goal = point(hook.anchor(1));
            k = Math.min(1, hook.age() / (double) Math.max(1, hook.reach()));
            for (int i = 0; i < 3; i++) {
                shot.to[i] = goal[i];
                shot.tip[i] = hand[i] + (goal[i] - hand[i]) * k;
            }
        } else {
            if (--shot.back <= 0 || mech.isBroken()) {
                shot.done = true;
                return;
            }
            for (int i = 0; i < 3; i++) {
                shot.tip[i] += (hand[i] - shot.tip[i]) / shot.back;
            }
            k = 0;
        }
        double far = Math.sqrt(Math.pow(shot.tip[0] - hand[0], 2) + Math.pow(shot.tip[1] - hand[1], 2) + Math.pow(shot.tip[2] - hand[2], 2));
        shot.cable.length = Math.max(0.3, far * (k >= 1 ? 1.002 : 1.05));
        shot.cable.tick(hand, shot.tip, solid);
    }

    // ---------- Кадр ----------

    static void beams(ClientLevel level, float t, List<FxScene.Beam> all) {
        for (Shot shot : SHOTS) {
            if (shot.skill != Skill.ORBIT || !(level.getEntity(shot.mech) instanceof Mech mech)) {
                continue;
            }
            float age = shot.age + t - 1;
            float full = Mth.clamp((age - MechTuning.ORBIT_AIM) / 12, 0, 1);
            FxScene.Beam beam = new FxScene.Beam();
            beam.from = new double[] {shot.at[0], shot.at[1] + 90, shot.at[2]};
            beam.to = shot.at.clone();
            beam.hit = true;
            beam.power = 0.05F + 0.6F * full; // сначала тонкая наводка
            beam.giant = 0.12F * full; // толще нельзя: столб закроет весь экран
            beam.fade = Math.min(Mth.clamp(age / 5, 0.01F, 1), Mth.clamp((MechTuning.ORBIT_TIME + 8 - age) / 9, 0, 1));
            beam.tint = core(mech.build());
            all.add(beam);
        }
    }

    static void lasting(ClientLevel level, FxScene scene, float t) {
        scene.comets.clear();
        scene.holes.clear();
        scene.missiles.clear();
        scene.bolts.clear();
        for (Shot shot : SHOTS) {
            if (!(level.getEntity(shot.mech) instanceof Mech mech)) {
                continue;
            }
            float age = shot.age + t - 1;
            switch (shot.skill) {
                case ROCKETS -> {
                    FxScene.Missile missile = new FxScene.Missile();
                    missile.at = between(shot, t);
                    missile.dir = unit(shot.flight.way);
                    missile.tint = HeadFx.tint(mech.build());
                    scene.missiles.add(missile);
                }
                case VOLLEY -> {
                    FxScene.Bolt bolt = new FxScene.Bolt();
                    bolt.at = between(shot, t);
                    bolt.dir = unit(shot.dir);
                    bolt.size = shot.to[0] > 0 ? 1.35F : 0.85F;
                    bolt.tint = HeadFx.tint(mech.build());
                    scene.bolts.add(bolt);
                }
                case METEORS -> {
                    double left = Math.max(0, MechTuning.METEOR_FALL - age) * 3.4;
                    FxScene.Comet comet = new FxScene.Comet();
                    comet.nose = new double[] {shot.at[0] - shot.dir[0] * left, shot.at[1] - shot.dir[1] * left, shot.at[2] - shot.dir[2] * left};
                    comet.dir = shot.dir;
                    comet.size = 0.42F;
                    comet.power = Math.min(1, age / 4);
                    comet.tint = core(mech.build());
                    scene.comets.add(comet);
                }
                case BLACK_HOLE -> {
                    FxScene.Hole hole = new FxScene.Hole();
                    hole.center = shot.at;
                    float open = Mth.clamp(age / 14, 0, 1);
                    float end = Mth.clamp((MechTuning.HOLE_TIME - age) / 6, 0, 1); // перед взрывом сжимается
                    hole.radius = 2.6F * (0.3F + 0.7F * end);
                    hole.power = open;
                    hole.tint = core(mech.build());
                    scene.holes.add(hole);
                }
                default -> { }
            }
        }
        Minecraft minecraft = Minecraft.getInstance();
        for (Entity entity : level.entitiesForRendering()) {
            if (!(entity instanceof Mech mech)) {
                continue;
            }
            Build build = mech.build();
            float shield = mech.mode(Mech.SHIELD, t);
            if (shield > 0.02F) {
                FxScene.Field dome = new FxScene.Field();
                dome.calm = true;
                dome.core = point(mech.getPosition(t).add(0, (mech.waist() + build.torsoPart().high * 0.6) * Build.PIXEL, 0));
                float grow = 1 - shield;
                dome.radius = (float) MechTuning.SHIELD_RADIUS * (1 - grow * grow * grow);
                dome.power = (mech.has(Mech.SHIELD) ? 0.35F + 0.5F * mech.shieldLeft() : 0.35F) * shield; // чем меньше осталось, тем бледнее
                dome.tint = core(build);
                scene.fields.add(dome);
            }
            boolean mine = mech == MechClient.mount() && minecraft.options.getCameraType().isFirstPerson();
            if (mech.skill() == Skill.LEAP && mech.skillAge() >= MechTuning.LEAP_FALL && !mine) {
                FxScene.Comet comet = new FxScene.Comet();
                comet.nose = point(mech.getPosition(t).add(0, 0.5, 0));
                comet.dir = new double[] {0, -1, 0};
                comet.size = 0.8F;
                comet.power = Mth.clamp((mech.skillAge() - MechTuning.LEAP_FALL + t) / 4, 0.1F, 0.9F);
                comet.tint = HeadFx.tint(build);
                scene.comets.add(comet);
            }
        }
    }

    private static double[] between(Shot shot, float t) {
        double[] now = shot.flight != null ? shot.flight.at : shot.tip;
        double[] p = new double[3];
        for (int i = 0; i < 3; i++) {
            p[i] = shot.was[i] + (now[i] - shot.was[i]) * t;
        }
        return p;
    }

    /** Настоящие предметы в мире: шипы из блоков, цепь с кулаком, корпуса ракет. */
    static void render(ClientLevel level, FxScene scene, PoseStack stack, Vec3 camera, float t) {
        if (scene.spikes.isEmpty() && SHOTS.isEmpty()) {
            return;
        }
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        if (!scene.spikes.isEmpty()) {
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
            for (FxScene.Spike spike : scene.spikes) {
                spike(level, spike, buffer, stack, camera, t);
            }
        }
        for (Shot shot : SHOTS) {
            if (shot.was == null || !(level.getEntity(shot.mech) instanceof Mech mech)) {
                continue;
            }
            Build build = mech.build();
            if (shot.flight != null) {
                double[] p = between(shot, t);
                double[] d = unit(shot.flight.way);
                part(level, build, buffers, stack, camera, p, d, 0, sink -> MechGeometry.rocket(build, sink));
            } else if (shot.cable != null) {
                double[] from = null;
                double[] way = {0, 1, 0};
                int n = shot.cable.at.length;
                for (int i = 0; i < n; i++) {
                    double[] to = shot.cable.point(i, t);
                    if (from != null) {
                        double[] step = {to[0] - from[0], to[1] - from[1], to[2] - from[2]};
                        double length = Math.sqrt(step[0] * step[0] + step[1] * step[1] + step[2] * step[2]);
                        if (length > 0.02) {
                            way = unit(step);
                            float pixels = (float) length / Build.PIXEL;
                            int links = Math.max(1, Math.round(pixels / 4.2F)); // длинный пролёт - несколько звеньев
                            for (int k = 0; k < links; k++) {
                                double s = k / (double) links;
                                part(level, build, buffers, stack, camera, new double[] {from[0] + step[0] * s, from[1] + step[1] * s, from[2] + step[2] * s}, way, (i + k) % 2 * 90, sink -> MechGeometry.link(build, pixels / links, sink));
                            }
                        }
                    }
                    from = to;
                }
                double[] fist = shot.spear ? way : new double[] {-way[0], -way[1], -way[2]}; // остриём или костяшками вперёд
                part(level, build, buffers, stack, camera, from, fist, 0, sink -> hookOrSpear(shot, build, sink));
            }
        }
        buffers.endBatch();
    }

    /** На конце цепи: кулак или гарпун. Гарпун рисуется остриём вдоль Y, кулак - запястьем, поэтому ему ось не переворачиваем. */
    private static void hookOrSpear(Shot shot, Build build, Rig.Sink sink) {
        if (shot.skill == Skill.GRAPPLE) {
            MechGeometry.grapple(build, shot.back < 0 ? 1 : 0.4F, sink);
        } else if (shot.spear) {
            MechGeometry.spear(build, sink);
        } else {
            MechGeometry.hook(build, sink);
        }
    }

    private interface Drawn {
        void draw(Rig.Sink sink);
    }

    /** Кусок модели в точке мира: его ось Y смотрит вдоль dir, roll крутит вокруг неё. */
    private static void part(ClientLevel level, Build build, MultiBufferSource buffers, PoseStack stack, Vec3 camera, double[] at, double[] dir, float roll, Drawn drawn) {
        stack.pushPose();
        stack.translate(at[0] - camera.x, at[1] - camera.y, at[2] - camera.z);
        stack.mulPose(Axis.YP.rotation((float) Math.atan2(dir[0], dir[2])));
        stack.mulPose(Axis.XP.rotation((float) Math.acos(Mth.clamp(dir[1], -1, 1))));
        stack.mulPose(Axis.YP.rotationDegrees(roll));
        stack.scale(Build.PIXEL, Build.PIXEL, Build.PIXEL);
        int light = LevelRenderer.getLightColor(level, BlockPos.containing(at[0], at[1], at[2]));
        drawn.draw(MechRenderer.sink(buffers.getBuffer(RenderType.entityCutoutNoCull(MechRenderer.TEXTURE)), stack.last(), MechGeometry.palette(build, null), light, false, 0));
        stack.popPose();
    }

    /** Шип: гранёный клин, сужается кверху, текстура его блока по метру на ряд. */
    private static void spike(ClientLevel level, FxScene.Spike spike, VertexConsumer buffer, PoseStack stack, Vec3 camera, float t) {
        float grown = spike.grown(t);
        if (grown <= 0.01F) {
            return;
        }
        BlockState state = Block.stateById(spike.what);
        TextureAtlasSprite sprite = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(state);
        float high = spike.high * grown;
        float half = spike.wide * 0.7F;
        float lean = high * (float) Math.tan(spike.tilt * Mth.DEG_TO_RAD);
        float lx = Mth.sin(spike.yaw) * lean;
        float lz = Mth.cos(spike.yaw) * lean;
        int light = LevelRenderer.getLightColor(level, BlockPos.containing(spike.x, spike.y + 0.5, spike.z));
        int rows = Math.max(1, Mth.ceil(high / 1.3F));
        stack.pushPose();
        stack.translate(spike.x - camera.x, spike.y - camera.y, spike.z - camera.z);
        PoseStack.Pose pose = stack.last();
        for (int i = 0; i < 4; i++) {
            float a = spike.yaw + Mth.PI / 4 + i * Mth.PI / 2;
            float b = a + Mth.PI / 2;
            float middle = a + Mth.PI / 4;
            int shade = i % 2 == 0 ? 255 : 214;
            for (int row = 0; row < rows; row++) {
                float s0 = row / (float) rows;
                float s1 = (row + 1) / (float) rows;
                float r0 = half * (1 - 0.86F * s0);
                float r1 = half * (1 - 0.86F * s1);
                float y0 = -0.4F + (high + 0.4F) * s0;
                float y1 = -0.4F + (high + 0.4F) * s1;
                corner(buffer, pose, Mth.cos(a) * r1 + lx * s1, y1, Mth.sin(a) * r1 + lz * s1, sprite.getU0(), sprite.getV0(), shade, light, middle);
                corner(buffer, pose, Mth.cos(b) * r1 + lx * s1, y1, Mth.sin(b) * r1 + lz * s1, sprite.getU1(), sprite.getV0(), shade, light, middle);
                corner(buffer, pose, Mth.cos(b) * r0 + lx * s0, y0, Mth.sin(b) * r0 + lz * s0, sprite.getU1(), sprite.getV1(), shade, light, middle);
                corner(buffer, pose, Mth.cos(a) * r0 + lx * s0, y0, Mth.sin(a) * r0 + lz * s0, sprite.getU0(), sprite.getV1(), shade, light, middle);
            }
        }
        float r = half * 0.14F;
        for (int i = 0; i < 4; i++) { // срез на макушке, чтобы не было видно насквозь
            float a = spike.yaw + Mth.PI / 4 + i * Mth.PI / 2;
            buffer.addVertex(pose, Mth.cos(a) * r + lx, high, Mth.sin(a) * r + lz).setColor(255, 255, 255, 255)
                    .setUv(i == 0 || i == 3 ? sprite.getU0() : sprite.getU1(), i < 2 ? sprite.getV0() : sprite.getV1())
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
        }
        stack.popPose();
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v, int shade, int light, float facing) {
        buffer.addVertex(pose, x, y, z).setColor(shade, shade, shade, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, Mth.cos(facing) * 0.8F, 0.6F, Mth.sin(facing) * 0.8F);
    }

    private SkillFx() {}
}
