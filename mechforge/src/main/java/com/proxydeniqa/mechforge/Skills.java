package com.proxydeniqa.mechforge;

import com.proxydeniqa.mechforge.MechNetwork.Cast;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/**
 * Приёмы, ультимейты и свойства ядра одного робота. Только сервер.
 * Весь урон робота идёт через harm(): там ядро и заряд ультимейта. Блоки приёмы не ломают.
 */
final class Skills {
    /** Обычный удар: срабатывает ядро и копится заряд. */
    static final int STRIKE = 0;
    /** Копит заряд, но ядро не срабатывает: скачок тока не должен скакать дальше. */
    static final int EXTRA = 1;
    /** Ультимейт сам себя не заряжает. */
    static final int ULTIMATE = 2;

    /** Начатый приём: живёт дольше, чем робот занят движением. */
    private static final class Run {
        private final Skill skill;
        private int age;
        private Vec3 at = Vec3.ZERO;
        private Vec3 dir = Vec3.ZERO;
        @Nullable
        private LivingEntity prey;
        private int reach;
        /** Гарпун подводного набора: стреляет пушка на плече, руки свободны. */
        private boolean spear;
        private final List<HurledBlock> blocks = new ArrayList<>();
        private final Set<Integer> hit = new HashSet<>();
        private final List<Shot> shots = new ArrayList<>();
        private final List<Fall> falls = new ArrayList<>();

        private Run(Skill skill) {
            this.skill = skill;
        }
    }

    private record Shot(Flight flight, @Nullable LivingEntity prey, double[] goal) {
        private double[] goal(boolean alive) {
            if (!alive) {
                return goal;
            }
            Vec3 now = prey.getBoundingBox().getCenter();
            goal[0] = now.x;
            goal[1] = now.y;
            goal[2] = now.z;
            return goal;
        }
    }

    private record Fall(int tick, Vec3 at) {}

    private static final class Mark {
        private int hits;
        private int last;
        private int safe;
    }

    private static final class Held {
        private int left;
        private boolean cold;
        /** Только оглушён: летит от толчка, но никого не видит. */
        private boolean deaf;
    }

    /** Заряд плазмы: летит прямо. Клиент ведёт такой же по той же скорости, поэтому след и вспышка совпадают. */
    private static final class Bolt {
        private Vec3 at;
        private final Vec3 way;
        private final boolean heavy;
        private final float power;
        private int age;

        private Bolt(Vec3 at, Vec3 way, boolean heavy, float power) {
            this.power = power;
            this.at = at;
            this.way = way;
            this.heavy = heavy;
        }
    }

    /** Поднятые щиты всех роботов. */
    private static final List<Skills> DOMES = new ArrayList<>();

    private final Mech mech;
    private final List<Run> runs = new ArrayList<>();
    private final Map<LivingEntity, Held> held = new HashMap<>();
    private final Map<Integer, Mark> marks = new HashMap<>();
    private int siege;
    private int phantom;
    private int shield;
    private float shieldLeft;
    private float shieldFull = 1;
    /** Идёт метеорный прыжок: приземление ударит сильнее обычного. */
    private boolean slam;
    /** Тик, в котором призрак ударил: весь этот удар вдвое сильнее, сколько бы целей он ни задел. */
    private int ambush = -1;
    private int stormWait;
    /** Множитель приёма, который бьёт прямо сейчас: Skill.power из файла. */
    private float power = 1;
    private final List<Bolt> bolts = new ArrayList<>();
    /** Клешни: сколько попаданий подряд и когда было последнее. */
    private int furious;
    private int furyLast;

    private final Budget budget = new Budget();

    Skills(Mech mech) {
        this.mech = mech;
    }

    // ---------- Урон и ядро ----------

    /** Наносит урон и возвращает, сколько прошло. how: STRIKE, EXTRA или ULTIMATE. */
    float harm(LivingEntity target, float damage, int how) {
        damage *= mech.might() * power;
        if (how != ULTIMATE) {
            if (phantom > 0) {
                phantom = 0;
                ambush = mech.tickCount;
                publish();
            }
            if (ambush == mech.tickCount) {
                damage *= MechTuning.PHANTOM_HIT;
            }
            if (siege > 0) {
                damage *= MechTuning.SIEGE_HIT;
            }
        }
        boolean boss = !(target instanceof Mech) && target.getMaxHealth() >= Upgrade.GREAT;
        if (boss) {
            // Дракон Края берёт от удара в тело четверть и ещё единицу, так считает сама игра.
            damage = Math.min(damage, budget.most(target.getId(), target.getMaxHealth(), mech.tickCount, target instanceof EnderDragon));
            if (damage < 0.1F) {
                return 0;
            }
        }
        float before = target.getHealth() + target.getAbsorptionAmount();
        if (!target.hurt(mech.blame(), damage)) {
            return 0;
        }
        float dealt = Math.max(0, before - target.getHealth() - target.getAbsorptionAmount());
        if (boss) {
            budget.took(dealt);
        }
        if (target instanceof EnderDragon && dealt > 0) {
            mech.hunted(target.getUUID());
        }
        if (how != ULTIMATE) {
            mech.charge(dealt / MechTuning.CHARGE);
        }
        if (how == STRIKE) {
            core(target, damage, dealt);
        }
        return dealt;
    }

    /** То же для частых ударов: не ждёт, пока у цели пройдёт краснота. */
    private float sharp(LivingEntity target, float damage, int how) {
        target.invulnerableTime = 0;
        return harm(target, damage, how);
    }

    private void core(LivingEntity target, float damage, float dealt) {
        Build build = mech.build();
        float force = build.coreForce();
        switch (build.corePart()) {
            case PULSE -> mech.spend(-Math.min(MechTuning.PULSE_MOST, dealt * MechTuning.PULSE_BACK) * force);
            case FLAME -> {
                if (target instanceof Mech other) {
                    other.spend(dealt * MechTuning.FLAME_DRAIN * force);
                } else {
                    target.igniteForSeconds(MechTuning.FLAME_BURN * force);
                }
            }
            case FROST -> chill(target);
            case STORM -> {
                if (stormWait > 0) {
                    return;
                }
                stormWait = MechTuning.CORE_REST;
                Vec3 at = target.getBoundingBox().getCenter();
                int jumps = MechTuning.STORM_JUMPS;
                for (LivingEntity next : foes(at, MechTuning.STORM_REACH)) {
                    if (next != target && jumps-- > 0) {
                        sharp(next, damage * MechTuning.STORM_SHARE * force, EXTRA);
                        mech.show(MechNetwork.FX_JOLT, at, next.getBoundingBox().getCenter().subtract(at), 1);
                    }
                }
            }
            case VOID -> mech.heal(dealt * MechTuning.VOID_HEAL * force);
        }
    }

    /** Лёд: каждый удар замедляет, пятый замораживает. */
    private void chill(LivingEntity target) {
        int now = mech.tickCount;
        Mark mark = marks.computeIfAbsent(target.getId(), id -> new Mark());
        if (now < mark.safe || mark.hits > 0 && now - mark.last < MechTuning.CORE_REST) {
            return;
        }
        mark.last = now;
        if (++mark.hits < MechTuning.FROST_HITS) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1, false, false));
            return;
        }
        mark.hits = 0;
        int ticks = Math.round(MechTuning.FROST_HOLD * mech.build().coreForce());
        mark.safe = now + ticks + MechTuning.FROST_REST;
        hold(target, ticks, true);
    }

    /** Толчок от удара. Бездна вместо него тянет к себе. */
    void knock(LivingEntity target, Vec3 to, double up) {
        if (mech.build().corePart() != Build.Core.VOID) {
            Mech.push(target, to, up);
            return;
        }
        Vec3 in = mech.position().subtract(target.position()).multiply(1, 0, 1);
        if (in.length() > 5) {
            Mech.push(target, in.normalize().scale(0.8), 0.25);
        }
    }

    /** Держит на месте. cold - заморожен: ещё и не стреляет. Великанов и боссов не держит, только бьёт. */
    private void hold(LivingEntity target, int ticks, boolean cold) {
        if (!target.isAlive() || !(target instanceof Mech) && target.getMaxHealth() >= Upgrade.GREAT) {
            return;
        }
        if (cold) {
            mech.show(MechNetwork.FX_FREEZE, target.position(), Vec3.ZERO, Math.max(target.getBbWidth(), 0.8F));
        }
        if (target instanceof Mech other) {
            other.freeze(Math.min(ticks, MechTuning.MECH_HOLD));
            return;
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 9, false, false));
        Held now = held.computeIfAbsent(target, key -> new Held());
        now.left = Math.max(now.left, ticks);
        now.cold |= cold;
        now.deaf = false;
    }

    /** Оглушает: моб забывает цель и стоит, робот не стреляет. Двигать его удары могут. */
    private void deafen(LivingEntity target, int ticks) {
        if (target instanceof Mech other) {
            other.deafen(ticks);
            return;
        }
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 3, false, false));
        if (target.isAlive() && target.getMaxHealth() < Upgrade.GREAT && !held.containsKey(target)) {
            Held now = new Held();
            now.left = ticks;
            now.deaf = true;
            held.put(target, now);
        }
    }

    private void holding() {
        for (Iterator<Map.Entry<LivingEntity, Held>> all = held.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<LivingEntity, Held> one = all.next();
            LivingEntity target = one.getKey();
            Held state = one.getValue();
            if (--state.left <= 0 || !target.isAlive() || target.isRemoved()) {
                all.remove();
                continue;
            }
            if (state.deaf) {
                if (target instanceof Mob mob) {
                    mob.getNavigation().stop();
                    mob.setTarget(null);
                }
                continue;
            }
            Vec3 speed = target.getDeltaMovement();
            target.setDeltaMovement(0, Math.min(0, speed.y), 0);
            if (target instanceof Player) {
                target.hurtMarked = true;
            }
            if (state.cold) {
                target.setTicksFrozen(target.getTicksRequiredToFreeze() + 2); // игра сама покажет дрожь и иней
            }
            if (target instanceof Mob mob) {
                mob.getNavigation().stop();
                if (state.cold) {
                    mob.setTarget(null);
                }
            }
        }
    }

    // ---------- Кто рядом ----------

    /** Кристаллы Края - не живые, обычный удар их не замечает. Взрывает те, что ближе wide к отрезку. true = хоть один. */
    boolean crystals(Vec3 from, Vec3 to, double wide) {
        boolean any = false;
        for (EndCrystal crystal : mech.level().getEntitiesOfClass(EndCrystal.class, new AABB(from, to).inflate(wide + 1), crystal -> crystal.isAlive())) {
            AABB box = crystal.getBoundingBox().inflate(wide);
            if (box.contains(from) || box.contains(to) || box.clip(from, to).isPresent()) {
                crystal.hurt(mech.blame(), 1);
                Feats.give(mech.getControllingPassenger(), "crystal");
                any = true;
            }
        }
        return any;
    }

    /** Стоит ли тратить на него самонаводящийся    /** Стоит ли тратить на него самонаводящийся удар: враги, а не мирные животные. */
    boolean foe(LivingEntity target) {
        if (target.getVehicle() instanceof Mech cabin && cabin.isInside(target)) {
            return false;
        }
        return target instanceof Enemy || target instanceof Player || target instanceof Mech other && other.driven() || target instanceof Mob mob && mob.getTarget() != null;
    }

    private List<LivingEntity> foes(Vec3 at, double radius) {
        List<LivingEntity> all = near(at, radius);
        all.removeIf(target -> !foe(target));
        return all;
    }

    private List<LivingEntity> near(Vec3 at, double radius) {
        return new ArrayList<>(mech.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius),
                target -> mech.canHit(target) && far(target, at) < radius));
    }

    /** Расстояние от точки до тела, а не до его середины: роботы большие. */
    private static double far(LivingEntity target, Vec3 at) {
        AABB box = target.getBoundingBox();
        double x = Math.max(0, Math.max(box.minX - at.x, at.x - box.maxX));
        double y = Math.max(0, Math.max(box.minY - at.y, at.y - box.maxY));
        double z = Math.max(0, Math.max(box.minZ - at.z, at.z - box.maxZ));
        return Math.sqrt(x * x + y * y + z * z);
    }

    @Nullable
    private LivingEntity closest(List<LivingEntity> all) {
        return all.stream().min(Comparator.comparingDouble(target -> target.distanceToSqr(mech))).orElse(null);
    }

    /** Точка, в которую смотрит пилот. */
    private Vec3 aim(double reach) {
        LivingEntity pilot = mech.getControllingPassenger();
        Vec3 eye = pilot == null ? mech.chest() : pilot.getEyePosition();
        return mech.level().clip(new ClipContext(eye, eye.add(mech.look().scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mech)).getLocation();
    }

    /** Земля под точкой прицела: в небо ультимейты не бьют. */
    private Vec3 below(Vec3 at) {
        BlockHitResult hit = mech.level().clip(new ClipContext(at.add(0, 0.5, 0), at.add(0, -70, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mech));
        return hit.getType() == HitResult.Type.BLOCK ? hit.getLocation() : at;
    }

    private static boolean solid(Level level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }

    /** Высота пола рядом с y: ищет ближайший пол вверх и вниз, поэтому годится и для пещер. Нет пола - само y. */
    static double floor(Level level, double x, double y, double z) {
        int from = Mth.floor(y);
        for (int i = 0; i < 24; i++) {
            int up = (i + 1) / 2 * (i % 2 == 0 ? 1 : -1);
            BlockPos pos = BlockPos.containing(x, from + up, z);
            if (solid(level, pos) && !solid(level, pos.above())) {
                return from + up + 1;
            }
        }
        return y;
    }

    // ---------- Клешни, пушки, крик ----------

    /** Во сколько раз сильнее следующий удар клешнёй. */
    float rage() {
        if (mech.tickCount - furyLast > MechTuning.CLAW_REST) {
            furious = 0;
        }
        return 1 + MechTuning.CLAW_STEP * furious;
    }

    void enrage() {
        furious = Math.min(MechTuning.CLAW_MOST, furious + 1);
        furyLast = mech.tickCount;
    }

    /** Выстрел из ствола: hand 1 = правый. fan - поворот от прицела, градусы. */
    void shoot(int hand, float fan, boolean heavy, float power) {
        LivingEntity pilot = mech.getControllingPassenger();
        Vec3 look = mech.look();
        Vec3 eye = pilot == null ? mech.chest() : pilot.getEyePosition();
        // Ствол сбоку от глаз: бьём в то, что под прицелом, а не параллельно ему.
        Vec3 goal = aim(MechTuning.BOLT_REACH);
        LivingEntity seen = null;
        for (LivingEntity target : mech.along(eye, look, goal.distanceTo(eye), 0.4)) {
            if (seen == null || target.distanceToSqr(mech) < seen.distanceToSqr(mech)) {
                seen = target;
            }
        }
        if (seen != null) {
            goal = eye.add(look.scale(Math.max(3, seen.getBoundingBox().getCenter().subtract(eye).dot(look))));
        }
        Build.Torso torso = mech.build().torsoPart();
        Vec3 side = Vec3.directionFromRotation(0, mech.getYRot() + 90);
        Vec3 from = mech.position().add(0, (mech.waist() + torso.high - 4) * Build.PIXEL, 0)
                .add(side.scale(hand * (torso.wide / 2.0 + 2.5) * Build.PIXEL)).add(look.scale(15 * Build.PIXEL));
        Vec3 way = goal.subtract(from);
        way = way.dot(look) < 2 ? look : way.normalize(); // стена вплотную: просто вперёд
        way = way.yRot(-fan * Mth.DEG_TO_RAD).scale(MechTuning.BOLT_SPEED);
        bolts.add(new Bolt(from, way, heavy, power));
        PacketDistributor.sendToPlayersTrackingEntity(mech, new Cast(mech.getId(), Skill.VOLLEY.ordinal(), from.toVector3f(), way.toVector3f(), new Vec3(heavy ? 1 : 0, 0, 0).toVector3f(), hand > 0 ? 0 : 1));
        if (!heavy) {
            mech.sound(from, MechSounds.CANNON, 0.75F, 0.96F + (float) mech.random(0.06));
        }
    }

    /** Один тик заряда. true = кончился. */
    private boolean fly(Bolt bolt) {
        Vec3 to = bolt.at.add(bolt.way);
        BlockHitResult wall = mech.level().clip(new ClipContext(bolt.at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mech));
        boolean stop = wall.getType() == HitResult.Type.BLOCK;
        Vec3 end = stop ? wall.getLocation() : to;
        LivingEntity first = null;
        double near = 1.0E9;
        for (LivingEntity target : mech.level().getEntitiesOfClass(LivingEntity.class, new AABB(bolt.at, end).inflate(1), mech::canHit)) {
            if (target.getVehicle() instanceof Mech) {
                continue; // пилота закрывает корпус
            }
            AABB box = target.getBoundingBox().inflate(0.35);
            Vec3 hit = box.contains(bolt.at) ? bolt.at : box.clip(bolt.at, end).orElse(null);
            if (hit != null && hit.distanceToSqr(bolt.at) < near) {
                near = hit.distanceToSqr(bolt.at);
                first = target;
            }
        }
        stop |= crystals(bolt.at, end, 0.4);
        if (first == null && !stop) {
            bolt.at = to;
            return ++bolt.age * MechTuning.BOLT_SPEED >= MechTuning.BOLT_REACH;
        }
        Build build = mech.build();
        Vec3 dir = bolt.way.normalize();
        Vec3 at = first == null ? end : bolt.at.add(dir.scale(Math.sqrt(near)));
        if (bolt.heavy) {
            power = Skill.VOLLEY.power;
            for (LivingEntity target : near(at, MechTuning.VOLLEY_RADIUS)) {
                sharp(target, MechTuning.VOLLEY_DAMAGE * build.force(2) * (target == first ? 1 : 0.5F), STRIKE);
                knock(target, dir.multiply(1, 0, 1).scale(0.7), 0.25);
            }
            power = 1;
        } else if (first != null) {
            harm(first, bolt.power, STRIKE);
            knock(first, dir.multiply(1, 0, 1).scale(0.35), 0.08);
        }
        mech.sound(at, MechSounds.SPLASH, bolt.heavy ? 1 : 0.7F, (bolt.heavy ? 0.8F : 1) + (float) mech.random(0.06));
        mech.show(MechNetwork.FX_SPLASH, at, wall.getType() == HitResult.Type.BLOCK && first == null ? Vec3.atLowerCornerOf(wall.getDirection().getNormal()) : dir.scale(-1), bolt.heavy ? 1.5F : 0.7F);
        return true;
    }

    /** Крик ворона: всех врагов в конусе отбрасывает и глушит. Стена защищает. */
    void scream(Vec3 from) {
        Build build = mech.build();
        Vec3 look = mech.look();
        double reach = MechTuning.screamReach(build);
        mech.sound(from, MechSounds.SCREAM, 1, 0.97F + (float) mech.random(0.05));
        mech.show(MechNetwork.FX_SCREAM, from, look, (float) reach);
        for (LivingEntity target : foes(from, reach)) {
            Vec3 way = target.getBoundingBox().getCenter().subtract(from);
            double far = Math.max(0.1, way.length());
            // Вплотную конус шире: у самого клюва нет мёртвой зоны.
            if (way.dot(look) / far < MechTuning.SCREAM_CONE - (far < 5 ? 0.35 : 0)
                    || mech.level().clip(new ClipContext(from, target.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mech)).getType() == HitResult.Type.BLOCK) {
                continue;
            }
            double k = 1 - 0.55 * far / reach;
            sharp(target, (float) (MechTuning.SCREAM_DAMAGE * build.gunGrow() * k), STRIKE);
            Mech.push(target, way.multiply(1, 0, 1).normalize().scale(MechTuning.SCREAM_PUSH * k), 0.45 * k);
            deafen(target, MechTuning.SCREAM_DEAF);
        }
    }

    // ---------- Начало ----------

    /** Пилот нажал 1-4. */
    void press(int key) {
        if (key == 1 && siege > 0) { // второе нажатие снимает осаду раньше
            siege = 0;
            publish();
            return;
        }
        Build build = mech.build();
        Skill skill = Skill.of(build, key);
        boolean ultimate = key == Skill.ULTIMATE;
        if (!mech.free(key) || (ultimate ? mech.charged() < 1 : mech.energy() < skill.cost)) {
            return;
        }
        boolean stands = mech.nearGround() && !mech.isFlying();
        if ((skill == Skill.QUAKE || skill == Skill.SIEGE || skill == Skill.LEAP || skill == Skill.POUNCE) && !stands) {
            return;
        }
        if (ultimate) {
            mech.charge(-1);
        } else {
            mech.spend(skill.cost);
        }
        mech.begin(key);
        Feats.give(mech.getControllingPassenger(), ultimate ? "ultimate" : "skill");
        Run run = new Run(skill);
        run.at = mech.position();
        Vec3 flat = mech.look().multiply(1, 0, 1);
        run.dir = flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, mech.getYRot()) : flat.normalize();
        switch (skill) {
            case HARPOON -> mech.sound(MechSounds.SWING, 0.8F, 0.8F);
            case DASH -> mech.sound(MechSounds.BOOST, 1, 1.15F);
            case VOLLEY -> mech.sound(MechSounds.INHALE, 0.8F, 1.5F);
            case GRAB -> mech.sound(MechSounds.SLASH, 1, 0.7F);
            case HURL -> mech.sound(MechSounds.INHALE, 1, 0.6F);
            case LEAP -> {
                slam = true;
                mech.sound(MechSounds.JUMP, 1, 0.75F);
            }
            case POUNCE -> {
                run.prey = closest(mech.along(mech.chest(), mech.look(), MechTuning.POUNCE_REACH, 3.5).stream().filter(this::foe).toList());
                mech.prey = run.prey;
                cast(run, mech.position(), run.dir, Vec3.ZERO, run.prey);
                mech.sound(MechSounds.JUMP, 1, 1.2F);
            }
            case SIEGE -> {
                siege = MechTuning.SIEGE_TIME;
                mech.sound(MechSounds.SIEGE, 1, 1);
            }
            case PHANTOM -> {
                phantom = MechTuning.PHANTOM_TIME;
                mech.sound(MechSounds.PHANTOM, 1, 1);
                for (Mob mob : mech.level().getEntitiesOfClass(Mob.class, mech.getBoundingBox().inflate(48), mob -> hidden(mob.getTarget()))) {
                    mob.setTarget(null);
                }
            }
            case SHIELD -> {
                shield = MechTuning.SHIELD_TIME;
                shieldFull = shieldLeft = MechTuning.SHIELD_POWER * build.force(1);
                DOMES.add(this);
                mech.sound(MechSounds.GUARD, 1, 1);
                for (LivingEntity target : foes(mech.chest(), MechTuning.SHIELD_RADIUS)) {
                    Mech.push(target, target.position().subtract(mech.position()).multiply(1, 0, 1).normalize().scale(1.3), 0.4);
                }
            }
            case ORBIT, METEORS -> run.at = below(aim(MechTuning.AIM_REACH));
            case BLACK_HOLE -> {
                Vec3 at = aim(MechTuning.HOLE_REACH);
                double floor = below(at).y;
                run.at = new Vec3(at.x, Math.max(at.y, floor + 5), at.z);
            }
            default -> { }
        }
        if (ultimate) {
            mech.shout();
            mech.sound(MechSounds.SURGE, 1, 0.8F);
        }
        if (skill == Skill.ORBIT || skill == Skill.BLACK_HOLE) {
            cast(run, run.at, run.dir, Vec3.ZERO, null);
            mech.sound(run.at, skill == Skill.ORBIT ? MechSounds.ORBIT : MechSounds.HOLE, 1, 1);
        }
        publish();
        if (skill != Skill.SIEGE && skill != Skill.PHANTOM && skill != Skill.SHIELD) {
            runs.add(run);
        }
    }

    private void cast(Run run, Vec3 at, Vec3 dir, Vec3 to, @Nullable LivingEntity prey) {
        PacketDistributor.sendToPlayersTrackingEntity(mech, new Cast(mech.getId(), run.skill.ordinal(), at.toVector3f(), dir.toVector3f(), to.toVector3f(), prey == null ? -1 : prey.getId()));
    }

    // ---------- Каждый тик ----------

    void tick() {
        stormWait = Math.max(0, stormWait - 1);
        if (mech.tickCount % 100 == 0) {
            marks.values().removeIf(mark -> mech.tickCount - mark.last > 300);
        }
        boolean changed = siege == 1 || phantom == 1 || shield == 1;
        siege = Math.max(0, siege - 1);
        phantom = Math.max(0, phantom - 1);
        if (shield > 0 && --shield == 0) {
            DOMES.remove(this);
            mech.sound(MechSounds.BEAM_FADE, 0.6F, 1.3F);
        }
        if (changed) {
            publish();
        }
        holding();
        bolts.removeIf(this::fly);
        runs.removeIf(run -> {
            run.age++;
            power = run.skill.power;
            boolean over = !step(run);
            power = 1;
            return over;
        });
    }

    private void publish() {
        mech.switchModes((siege > 0 ? Mech.SIEGE : 0) | (phantom > 0 ? Mech.PHANTOM : 0) | (shield > 0 ? Mech.SHIELD : 0), shield > 0 ? shieldLeft / shieldFull : 0);
    }

    /** Пилот вышел или робот сломался: всё, что держит сам робот, выключается. Ультимейт в мире доживает. */
    void stop() {
        runs.removeIf(run -> run.skill.key != Skill.ULTIMATE && run.skill != Skill.ROCKETS && run.skill != Skill.QUAKE);
        slam = false;
        if (siege + phantom + shield > 0) {
            siege = phantom = shield = 0;
            DOMES.remove(this);
            publish();
        }
    }

    /** Ноги оторвало: упоры и прыжок кончились. */
    void legless() {
        runs.removeIf(run -> run.skill.key == 1);
        slam = false;
        if (siege > 0) {
            siege = 0;
            publish();
        }
    }

    /** Рук нет: рывок, гарпун и волна обрываются. */
    void armless() {
        runs.removeIf(run -> run.skill.key == 0 && !run.spear);
    }

    boolean slams() {
        return slam;
    }

    void landed() {
        slam = false;
        runs.removeIf(run -> run.skill == Skill.LEAP);
    }

    /** Один тик приёма. false = кончился. */
    private boolean step(Run run) {
        Build build = mech.build();
        int age = run.age;
        return switch (run.skill) {
            case GRAPPLE -> false; // крюком занят Hook
            case HARPOON -> harpoon(run, build);
            case DASH -> {
                Vec3 now = mech.position();
                if (age >= MechTuning.DASH_FROM) {
                    AABB path = mech.getBoundingBox().expandTowards(run.at.subtract(now)).inflate(2.4, 0.6, 2.4);
                    for (LivingEntity target : mech.level().getEntitiesOfClass(LivingEntity.class, path, mech::canHit)) {
                        if (run.hit.add(target.getId())) {
                            Vec3 at = target.getBoundingBox().getCenter();
                            sharp(target, MechTuning.DASH_DAMAGE * build.force(2), STRIKE);
                            mech.sound(at, MechSounds.CUT, 1, 1.1F);
                            mech.show(MechNetwork.FX_CUT, at, run.dir, 1.3F);
                        }
                    }
                }
                run.at = now;
                yield age < MechTuning.DASH_TILL + 3; // с запасом на задержку сети
            }
            case QUAKE -> {
                int i = age - MechTuning.QUAKE_AT;
                if (i == 0) {
                    run.at = mech.position().add(run.dir.scale(2.5));
                    cast(run, run.at, run.dir, Vec3.ZERO, null);
                    mech.sound(MechSounds.QUAKE, 1, 1);
                } else if (i > 1) {
                    Vec3 at = run.at.add(run.dir.scale(i * 1.15));
                    double y = floor(mech.level(), at.x, at.y, at.z);
                    double wide = 1.8 + 0.1 * i;
                    for (LivingEntity target : mech.level().getEntitiesOfClass(LivingEntity.class, new AABB(at.x, y, at.z, at.x, y + 2.5, at.z).inflate(wide, 0.5, wide), mech::canHit)) {
                        if (run.hit.add(target.getId())) {
                            sharp(target, MechTuning.QUAKE_DAMAGE * build.force(2), STRIKE);
                            Mech.push(target, run.dir.scale(0.4), 0.95);
                        }
                    }
                }
                yield i < MechTuning.QUAKE_LENGTH;
            }
            case LEAP -> {
                slam &= age < 100;
                yield slam;
            }
            case POUNCE -> pounce(run, build);
            case VOLLEY -> {
                if (age == MechTuning.VOLLEY_AT) {
                    for (int i = 0; i < MechTuning.VOLLEY_SHOTS; i++) {
                        shoot(i % 2 == 0 ? 1 : -1, (i / 2 + 0.5F) * MechTuning.VOLLEY_FAN * (i % 2 == 0 ? 1 : -1), true, 0);
                    }
                    mech.sound(MechSounds.CANNON, 1, 0.65F);
                }
                yield age < MechTuning.VOLLEY_AT;
            }
            case GRAB -> grab(run, build);
            case HURL -> hurl(run);
            case ROCKETS -> rockets(run, build);
            case ORBIT -> {
                if (age >= MechTuning.ORBIT_AIM && age % 5 == 0) {
                    for (LivingEntity target : near(run.at, MechTuning.ORBIT_RADIUS)) {
                        sharp(target, MechTuning.ORBIT_DAMAGE * build.coreForce(), ULTIMATE);
                    }
                }
                yield age < MechTuning.ORBIT_TIME;
            }
            case METEORS -> meteors(run, build);
            case ICE_AGE -> {
                if (age == 9) {
                    cast(run, mech.position(), run.dir, Vec3.ZERO, null);
                    mech.sound(MechSounds.ICE, 1, 1);
                    for (LivingEntity target : foes(mech.position().add(0, 2, 0), MechTuning.ICE_RADIUS)) {
                        sharp(target, MechTuning.ICE_DAMAGE * build.coreForce(), ULTIMATE);
                        hold(target, MechTuning.ICE_HOLD, true);
                    }
                }
                yield age < 9;
            }
            case TEMPEST -> {
                if (age >= 10 && age % 5 == 0) {
                    bolt(build);
                }
                yield age < 10 + 5 * (MechTuning.TEMPEST_BOLTS - 1);
            }
            case BLACK_HOLE -> hole(run, build);
            case SIEGE, PHANTOM, SHIELD -> false;
        };
    }

    private boolean harpoon(Run run, Build build) {
        int age = run.age;
        int fires = run.spear ? 1 : 6;
        if (age < fires) {
            return true;
        }
        if (age == fires) {
            Vec3 from = mech.chest();
            Vec3 look = mech.look();
            BlockHitResult wall = mech.level().clip(new ClipContext(from, from.add(look.scale(run.spear ? MechTuning.SPEAR_REACH : MechTuning.HARPOON_REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mech));
            double reach = wall.getLocation().distanceTo(from);
            run.prey = closest(mech.along(from, look, reach, 1.4));
            Vec3 to = run.prey == null ? wall.getLocation() : run.prey.getBoundingBox().getCenter();
            run.reach = fires + 1 + (int) Math.ceil(to.distanceTo(from) / 4);
            crystals(from, to, 0.6);
            cast(run, from, run.spear ? look.scale(2) : look, to, run.prey); // длина 2 - знак, что это гарпун с плеча, а не кулак
            mech.sound(MechSounds.HOOK, 1, 1);
            return run.prey != null;
        }
        LivingEntity prey = run.prey;
        if (prey == null || !prey.isAlive() || age > run.reach + 30) {
            return false;
        }
        if (age < run.reach) {
            return true;
        }
        if (age == run.reach) {
            Vec3 at = prey.getBoundingBox().getCenter();
            sharp(prey, run.spear ? MechTuning.SPEAR_DAMAGE * build.force(1) : MechTuning.HARPOON_DAMAGE * build.force(2), STRIKE);
            mech.sound(at, MechSounds.HIT, 1, 1.1F);
            mech.show(MechNetwork.FX_HIT, at, mech.look().scale(-1), 0.9F);
        }
        Vec3 goal = mech.position().add(Vec3.directionFromRotation(0, mech.getYRot()).scale(3.5 + mech.getBbWidth() / 2)).add(0, 0.5, 0);
        Vec3 way = goal.subtract(prey.position());
        double left = way.length();
        if (left < 1.8) {
            hold(prey, 12, false);
            return false;
        }
        if (prey instanceof Mech other) { // роботом управляет его пилот: дёргаем толчками
            if ((age - run.reach) % 3 == 0) {
                other.shove(way.scale(1.7 / left));
            }
            return left > 5;
        }
        double k = Math.max(0.35, 1 - prey.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) * Math.min(1.3, 0.3 + left * 0.2) / left;
        prey.setDeltaMovement(way.scale(k));
        prey.hurtMarked = true;
        prey.resetFallDistance();
        return true;
    }

    /** Выстрел гарпунной пушки подводного набора. */
    void spear() {
        Run run = new Run(Skill.HARPOON);
        run.spear = true;
        runs.add(run);
    }

    // ---------- Магниты ----------

    /** Вырывает блоки из земли, крутит их над роботом и по одному швыряет под прицел. */
    private boolean hurl(Run run) {
        int age = run.age;
        if (age == MechTuning.HURL_LIFT) {
            lift(run);
            mech.sound(MechSounds.QUAKE, 0.7F, 1.4F);
        }
        run.blocks.removeIf(Entity::isRemoved);
        if (age < MechTuning.HURL_LIFT) {
            return true;
        }
        int shot = age - MechTuning.HURL_AT;
        if (shot >= 0 && shot % MechTuning.HURL_EVERY == 0 && !run.blocks.isEmpty()) {
            HurledBlock block = run.blocks.remove(0);
            Vec3 way = target(MechTuning.HURL_REACH).subtract(block.position());
            block.hurl((way.lengthSqr() < 1 ? mech.look() : way.normalize()).scale(MechTuning.HURL_SPEED).add(0, Math.min(0.3, way.length() * 0.0102), 0)); // упреждение на падение
            mech.sound(MechSounds.SWING, 1, 0.8F);
        }
        double high = mech.getBbHeight() + 1.4;
        for (int i = 0; i < run.blocks.size(); i++) {
            double turn = age * 0.17 + i * Math.PI * 2 / MechTuning.HURL_BLOCKS;
            double r = 1.2 + mech.getBbWidth() / 2;
            run.blocks.get(i).hover(mech.position().add(Math.cos(turn) * r, high + 0.4 * Math.sin(turn * 2), Math.sin(turn) * r));
        }
        return !run.blocks.isEmpty() && shot < MechTuning.HURL_EVERY * (MechTuning.HURL_BLOCKS + 1);
    }

    /** То, что под прицелом: враг, если он на линии, иначе точка в мире. */
    private Vec3 target(double reach) {
        LivingEntity pilot = mech.getControllingPassenger();
        Vec3 eye = pilot == null ? mech.chest() : pilot.getEyePosition();
        Vec3 goal = aim(reach);
        LivingEntity seen = closest(mech.along(eye, mech.look(), goal.distanceTo(eye), 1.2));
        return seen == null ? goal : seen.getBoundingBox().getCenter();
    }

    /** Берёт верхние природные блоки вокруг робота. Постройки не трогает: вместо них в руках копии здешней земли. */
    private void lift(Run run) {
        if (!(mech.level() instanceof ServerLevel world)) {
            return;
        }
        ServerPlayer pilot = mech.getControllingPassenger() instanceof ServerPlayer player ? player : null;
        boolean digs = MechTuning.HURL_BREAKS && EventHooks.canEntityGrief(world, mech) && (pilot == null || world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING));
        BlockState copy = null;
        for (int tries = 0; tries < 40 && run.blocks.size() < MechTuning.HURL_BLOCKS; tries++) {
            double turn = tries * 2.4;
            double r = mech.getBbWidth() / 2 + 1.5 + tries % 7 * 0.6;
            double x = mech.getX() + Math.cos(turn) * r;
            double z = mech.getZ() + Math.sin(turn) * r;
            BlockPos pos = BlockPos.containing(x, floor(world, x, mech.getY(), z) - 0.5, z);
            BlockState state = world.getBlockState(pos);
            if (!state.isSolidRender(world, pos) || state.hasBlockEntity()) {
                continue;
            }
            float hard = state.getDestroySpeed(world, pos);
            copy = copy == null && hard >= 0 ? state : copy;
            if (!digs || hard < 0 || hard > MechTuning.HURL_HARDEST || !Wilds.natural(state) || !world.getFluidState(pos.above()).isEmpty()
                    || pilot != null && (!world.mayInteract(pilot, pos) || NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(world, pos, state, pilot)).isCanceled())
                    || pilot == null && !EventHooks.onEntityDestroyBlock(mech, pos, state)) {
                continue;
            }
            world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            hold(run, state, true, Vec3.atBottomCenterOf(pos));
        }
        for (int i = run.blocks.size(); i < MechTuning.HURL_BLOCKS; i++) {
            double turn = i * 2.4;
            hold(run, copy == null ? Blocks.COBBLESTONE.defaultBlockState() : copy, false, mech.position().add(Math.cos(turn) * 3, 0.2, Math.sin(turn) * 3));
        }
    }

    private void hold(Run run, BlockState state, boolean real, Vec3 at) {
        HurledBlock block = MechForgeMod.HURLED_BLOCK.get().create(mech.level());
        if (block != null) {
            block.lift(this, mech, state, real, at);
            mech.level().addFreshEntity(block);
            run.blocks.add(block);
        }
    }

    /** Первый, кого задел летящий блок. */
    @Nullable
    LivingEntity struck(Vec3 from, Vec3 to) {
        LivingEntity first = null;
        double near = 1.0E9;
        for (LivingEntity target : mech.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.2), mech::canHit)) {
            if (target.getVehicle() instanceof Mech) {
                continue; // пилота закрывает корпус
            }
            AABB box = target.getBoundingBox().inflate(0.6);
            Vec3 hit = box.contains(from) ? from : box.clip(from, to).orElse(null);
            if (hit != null && hit.distanceToSqr(from) < near) {
                near = hit.distanceToSqr(from);
                first = target;
            }
        }
        return first;
    }

    /** Блок разбился: достаётся всем вокруг, больше всего тому, в кого попал. */
    void crash(HurledBlock block, Vec3 at, Vec3 way, @Nullable LivingEntity first) {
        for (LivingEntity target : near(at, MechTuning.HURL_RADIUS)) {
            sharp(target, Skill.HURL.power * MechTuning.HURL_DAMAGE * mech.build().force(2) * (target == first ? 1 : 0.5F), STRIKE);
            knock(target, way.multiply(1, 0, 1).normalize().scale(0.7), 0.3);
        }
        crystals(at, at, MechTuning.HURL_RADIUS);
        mech.sound(at, MechSounds.SHATTER, 0.9F, 1.1F + (float) mech.random(0.1));
        Vec3 back = way.normalize().scale(-0.4);
        PacketDistributor.sendToPlayersTrackingEntity(mech, new MechNetwork.Broken(List.of(BlockPos.containing(at).asLong()), List.of(Block.getId(block.state())), new Vector3f((float) back.x, 0.35F, (float) back.z), 0.4F));
    }

    /** Клешни сомкнулись на враге    /** Клешни сомкнулись на враге, подняли его над головой и швырнули туда, куда смотрит пилот. */
    private boolean grab(Run run, Build build) {
        int age = run.age;
        Vec3 look = mech.look();
        if (age < MechTuning.GRAB_AT) {
            return true;
        }
        if (age == MechTuning.GRAB_AT) {
            run.prey = closest(mech.along(mech.chest(), look, MechTuning.GRAB_REACH, 2.2).stream().filter(target -> !(target.getVehicle() instanceof Mech)).toList()); // пилота из кабины не вынуть
            mech.sound(MechSounds.SNAP, 1, 0.6F);
            if (run.prey == null) {
                return false;
            }
            LivingEntity prey = run.prey;
            Vec3 at = prey.getBoundingBox().getCenter();
            // Робота и великана не поднять: сжимает и бьёт сразу за оба удара, робота ещё и отшвыривает.
            boolean big = prey instanceof Mech || prey.getMaxHealth() >= Upgrade.GREAT || prey.getBbWidth() > 3.2F;
            sharp(prey, (MechTuning.GRAB_DAMAGE + (big ? MechTuning.THROW_DAMAGE * 0.7F : 0)) * build.force(2), STRIKE);
            mech.show(MechNetwork.FX_CLAW, at, look, 0.6F);
            if (big) {
                Mech.push(prey, look.multiply(1, 0, 1).normalize().scale(2), 0.3);
            }
            return !big;
        }
        LivingEntity prey = run.prey;
        if (prey == null || !prey.isAlive()) {
            return false;
        }
        prey.resetFallDistance();
        if (age < MechTuning.GRAB_THROW) {
            float up = Mth.clamp((age - MechTuning.GRAB_AT) / 9F, 0, 1);
            Build.Torso torso = build.torsoPart();
            Vec3 ahead = Vec3.directionFromRotation(0, mech.getYRot());
            double high = (mech.waist() + torso.high * 0.5 + up * (torso.high * 0.5 + 15)) * Build.PIXEL;
            Vec3 goal = mech.position().add(ahead.scale(Mth.lerp(up, 3.4, 1.2) + prey.getBbWidth() / 2 * (1 - up))).add(0, high - prey.getBbHeight() * 0.5 * (1 - up), 0);
            prey.setDeltaMovement(goal.subtract(prey.position()).scale(0.55));
            prey.hurtMarked = true;
            if (prey instanceof Mob mob) {
                mob.getNavigation().stop();
            }
            return true;
        }
        if (age == MechTuning.GRAB_THROW) {
            run.dir = look;
            prey.setDeltaMovement(look.scale(MechTuning.THROW_SPEED).add(0, 0.25, 0));
            prey.hurtMarked = true;
            mech.sound(MechSounds.SWING, 1, 0.7F);
            deafen(prey, 30);
            return true;
        }
        boolean lands = age > MechTuning.GRAB_THROW + 1 && (prey.onGround() || prey.horizontalCollision || prey.verticalCollision);
        LivingEntity struck = null;
        for (LivingEntity other : mech.level().getEntitiesOfClass(LivingEntity.class, prey.getBoundingBox().inflate(0.4), mech::canHit)) {
            struck = other != prey ? other : struck; // врезался в другого
        }
        if (!lands && struck == null) {
            return age < MechTuning.GRAB_THROW + 45;
        }
        Vec3 at = prey.position();
        for (LivingEntity target : near(at, MechTuning.THROW_RADIUS)) {
            sharp(target, MechTuning.THROW_DAMAGE * build.force(2) * (target == prey ? 1 : 0.6F), STRIKE);
            if (target != prey) {
                knock(target, target.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.6), 0.35);
            }
        }
        mech.sound(at, MechSounds.HIT, 1, 0.75F);
        mech.show(MechNetwork.FX_LAND, at, new Vec3(0, 1, 0), 0.7F);
        return false;
    }

    /** Прыгнул на цель: бьёт и прижимает. Без цели - всех, кто оказался под лапами. */
    private boolean pounce(Run run, Build build) {
        int age = run.age;
        int lands = MechTuning.POUNCE_AT + MechTuning.POUNCE_AIR;
        if (age < lands - 4) {
            return true;
        }
        List<LivingEntity> caught = new ArrayList<>();
        if (run.prey != null && run.prey.isAlive() && mech.canHit(run.prey) && far(run.prey, mech.position().add(0, 1.5, 0)) < 6.5) {
            caught.add(run.prey);
        }
        if (age >= lands) {
            for (LivingEntity target : near(mech.position().add(run.dir.scale(3)), 3.5)) {
                if (!caught.contains(target)) {
                    caught.add(target);
                }
            }
        }
        if (caught.isEmpty()) {
            return age < lands + 6;
        }
        for (LivingEntity target : caught) {
            sharp(target, MechTuning.POUNCE_DAMAGE * build.force(3), STRIKE);
            hold(target, MechTuning.POUNCE_HOLD, false);
        }
        Vec3 at = caught.get(0).getBoundingBox().getCenter();
        mech.sound(at, MechSounds.HIT, 1, 0.8F);
        mech.show(MechNetwork.FX_HIT, at, new Vec3(0, 1, 0), 1.2F);
        return false;
    }

    private boolean rockets(Run run, Build build) {
        int age = run.age;
        int number = (age - 6) / 2;
        if (age >= 6 && age % 2 == 0 && number < MechTuning.ROCKETS) {
            List<LivingEntity> targets = foes(mech.chest(), MechTuning.ROCKET_REACH);
            Vec3 look = mech.look();
            targets.removeIf(target -> target.position().subtract(mech.position()).normalize().dot(look) < -0.1);
            targets.sort(Comparator.comparingDouble(target -> target.distanceToSqr(mech)));
            LivingEntity prey = targets.isEmpty() ? null : targets.get(number % targets.size());
            Vec3 goal = prey != null ? prey.getBoundingBox().getCenter() : aim(MechTuning.ROCKET_REACH).add(mech.random(3), 0, mech.random(3));
            int side = number % 2 == 0 ? 1 : -1;
            Build.Torso torso = build.torsoPart();
            Vec3 from = mech.position().add(mech.point(side * (torso.wide / 2.0 - 3), mech.waist() + torso.high + 5, -torso.deep / 2.0 + number / 2));
            Vec3 way = mech.point(side * 1.6, 5.2, -1.2);
            run.shots.add(new Shot(new Flight(array(from), array(way)), prey, array(goal)));
            cast(run, from, way, goal, prey);
            mech.sound(from, MechSounds.ROCKET, 0.9F, 0.92F + 0.03F * number);
        }
        run.shots.removeIf(shot -> {
            boolean alive = shot.prey != null && shot.prey.isAlive();
            double[] goal = shot.goal(alive);
            shot.flight.step(goal);
            double[] p = shot.flight.at;
            Vec3 at = new Vec3(p[0], p[1], p[2]);
            boolean hit = shot.flight.far(goal) < 0.8 || alive && far(shot.prey, at) < 0.7;
            if (!hit && shot.flight.age < Flight.LIFE && !(shot.flight.age > 5 && solid(mech.level(), BlockPos.containing(at)))) {
                return false;
            }
            for (LivingEntity target : near(at, MechTuning.ROCKET_RADIUS)) {
                sharp(target, MechTuning.ROCKET_DAMAGE * build.force(1) * (float) (1 - 0.5 * far(target, at) / MechTuning.ROCKET_RADIUS), STRIKE);
                knock(target, target.position().subtract(at).multiply(1, 0, 1).normalize().scale(0.35), 0.2);
            }
            crystals(at, at, MechTuning.ROCKET_RADIUS);
            mech.sound(at, MechSounds.BOOM, 0.9F, 0.9F + 0.2F * (float) Math.abs(mech.random(1)));
            mech.show(MechNetwork.FX_BOOM, at, Vec3.ZERO, 1);
            return true;
        });
        return age < 24 || !run.shots.isEmpty();
    }

    private static double[] array(Vec3 v) {
        return new double[] {v.x, v.y, v.z};
    }

    private boolean meteors(Run run, Build build) {
        int age = run.age;
        int number = (age - 8) / 5;
        if (age >= 8 && (age - 8) % 5 == 0 && number < MechTuning.METEOR_COUNT) {
            // Два из трёх летят во врагов, остальные рядом: дождь, а не снайпер.
            List<LivingEntity> targets = number % 3 == 2 ? List.of() : foes(run.at, MechTuning.METEOR_SPREAD);
            Vec3 at;
            if (targets.isEmpty()) {
                double yaw = mech.random(Math.PI);
                double r = MechTuning.METEOR_SPREAD * Math.sqrt(Math.abs(mech.random(1)));
                at = run.at.add(Math.cos(yaw) * r, 0, Math.sin(yaw) * r);
            } else {
                at = targets.get(mech.getRandom().nextInt(targets.size())).position();
            }
            at = new Vec3(at.x, floor(mech.level(), at.x, at.y, at.z), at.z);
            run.falls.add(new Fall(age + MechTuning.METEOR_FALL, at));
            cast(run, at, new Vec3(0.34 + mech.random(0.14), -0.9, 0.2 + mech.random(0.14)).normalize(), Vec3.ZERO, null);
        }
        run.falls.removeIf(fall -> {
            if (age < fall.tick) {
                return false;
            }
            for (LivingEntity target : near(fall.at, MechTuning.METEOR_RADIUS)) {
                sharp(target, MechTuning.METEOR_DAMAGE * build.coreForce() * (float) (1 - 0.5 * far(target, fall.at) / MechTuning.METEOR_RADIUS), ULTIMATE);
                target.igniteForSeconds(6);
                Mech.push(target, target.position().subtract(fall.at).multiply(1, 0, 1).normalize().scale(0.6), 0.5);
            }
            mech.sound(fall.at, MechSounds.METEOR, 1, 0.9F + (float) Math.abs(mech.random(0.2)));
            mech.show(MechNetwork.FX_METEOR, fall.at, Vec3.ZERO, 1);
            return true;
        });
        return number < MechTuning.METEOR_COUNT || !run.falls.isEmpty();
    }

    /** Молния в случайного врага рядом с роботом, а если их нет, просто в землю. */
    private void bolt(Build build) {
        List<LivingEntity> targets = foes(mech.chest(), MechTuning.TEMPEST_REACH);
        Vec3 at;
        if (targets.isEmpty()) {
            Vec3 spot = mech.position().add(mech.random(14), 0, mech.random(14));
            at = new Vec3(spot.x, floor(mech.level(), spot.x, spot.y, spot.z), spot.z);
        } else {
            at = targets.get(mech.getRandom().nextInt(targets.size())).position();
        }
        for (LivingEntity target : near(at, 2.5)) {
            mech.zap(target, MechTuning.TEMPEST_DAMAGE * build.coreForce(), ULTIMATE);
        }
        mech.sound(at, MechSounds.THUNDER, 1, 0.9F + (float) Math.abs(mech.random(0.2)));
        mech.show(MechNetwork.FX_BOLT, at, Vec3.ZERO, 1);
    }

    private boolean hole(Run run, Build build) {
        int age = run.age;
        if (age >= MechTuning.HOLE_TIME) {
            for (LivingEntity target : near(run.at, MechTuning.HOLE_RADIUS * 0.7)) {
                sharp(target, MechTuning.HOLE_END * build.coreForce() * (float) (1 - 0.6 * far(target, run.at) / (MechTuning.HOLE_RADIUS * 0.7)), ULTIMATE);
                Mech.push(target, target.position().subtract(run.at).multiply(1, 0, 1).normalize().scale(1.6), 0.7);
            }
            mech.sound(run.at, MechSounds.BOOM, 1, 0.6F);
            mech.show(MechNetwork.FX_COLLAPSE, run.at, Vec3.ZERO, 1);
            return false;
        }
        if (age < 10) {
            return true;
        }
        for (LivingEntity target : foes(run.at, MechTuning.HOLE_RADIUS)) {
            Vec3 way = run.at.subtract(target.getBoundingBox().getCenter());
            double left = Math.max(0.5, way.length());
            if (target instanceof Mech other) {
                if (age % 4 == 0 && left > 4) {
                    other.shove(way.scale(0.9 / left));
                }
            } else {
                double k = Math.max(0.15, 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
                // Втягивает по спирали, у самой дыры держит.
                Vec3 swirl = new Vec3(-way.z, 0, way.x).scale(0.45 / left);
                target.setDeltaMovement(target.getDeltaMovement().scale(0.6).add(way.scale(Math.min(0.42, left * 0.12) / left).add(swirl.scale(0.4)).scale(k)));
                target.hurtMarked = true;
                target.resetFallDistance();
            }
            if (age % 10 == 0) {
                sharp(target, MechTuning.HOLE_DAMAGE * build.coreForce(), ULTIMATE);
            }
        }
        return true;
    }

    // ---------- События ----------

    /** Прячется ли тот, кого выбрали целью. */
    private static boolean hidden(@Nullable LivingEntity target) {
        Mech mech = target instanceof Mech self ? self : target != null && target.getVehicle() instanceof Mech cabin ? cabin : null;
        return mech != null && mech.has(Mech.PHANTOM);
    }

    /** Мобы не видят призрака. */
    static void unseen(LivingChangeTargetEvent event) {
        if (hidden(event.getNewAboutToBeSetTarget())) {
            event.setNewAboutToBeSetTarget(null);
        }
    }

    /** Щит принимает урон за робота и всех, кто не враг, внутри купола. */
    static void guard(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (DOMES.isEmpty() || target instanceof Enemy && !(target instanceof Titan) || source.getEntity() == null && source.getDirectEntity() == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        DOMES.removeIf(dome -> dome.mech.isRemoved());
        for (Skills dome : DOMES) {
            Mech mech = dome.mech;
            Vec3 core = mech.chest();
            // Купол титана закрывает только его самого, купол игрока - всех, кроме врагов.
            if (mech instanceof Titan ? target != mech : target instanceof Enemy) {
                continue;
            }
            if (target.level() != mech.level() || source.getEntity() == mech || mech.isOwner(source.getEntity()) || far(target, core) > MechTuning.SHIELD_RADIUS) {
                continue;
            }
            event.setCanceled(true);
            dome.shieldLeft -= event.getAmount();
            Vec3 from = source.getSourcePosition();
            Vec3 way = (from == null ? target.position().add(0, 1, 0) : from).subtract(core);
            Vec3 at = core.add(way.normalize().scale(MechTuning.SHIELD_RADIUS));
            mech.sound(at, MechSounds.STING, 0.6F, 1.3F);
            mech.show(MechNetwork.FX_GUARD, at, way.normalize(), dome.shieldLeft <= 0 ? 1 : 0.35F);
            if (dome.shieldLeft <= 0) {
                dome.shield = 0;
                DOMES.remove(dome);
                mech.sound(MechSounds.SHATTER, 1, 1.3F);
            }
            dome.publish();
            return;
        }
    }
}
