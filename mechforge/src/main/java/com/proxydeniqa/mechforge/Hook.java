package com.proxydeniqa.mechforge;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Рука-крюк. Сервер решает, за что зацепились и когда отцепились, качается на тросе клиент пилота (как и вся ходьба робота).
 * Нового робота в другом измерении создаёт игра, а крюк не сохраняется: поэтому при переходе он отцеплен сам.
 */
public final class Hook {
    /** Кошка смотана. */
    public static final int NONE = 0;
    /** Летит мимо и вернётся. */
    public static final int MISS = 1;
    /** Держится за блок. */
    public static final int WALL = 2;
    /** Держит лёгкого: тащит его к роботу. */
    public static final int LIGHT = 3;
    /** Держит тяжёлого: робот летит к нему. */
    public static final int HEAVY = 4;

    private final Mech mech;
    private final EntityDataAccessor<Integer> state;
    private final EntityDataAccessor<Vector3f> place;
    private final EntityDataAccessor<Integer> target;
    private int seen;
    private int age;
    private BlockPos block = BlockPos.ZERO;
    /** Короче всего с момента зацепа: топливо берём только за новое. */
    private double best;
    private int rest;
    /** Длина троса, её знает только клиент пилота. */
    private double length;
    private int coast;

    Hook(Mech mech, EntityDataAccessor<Integer> state, EntityDataAccessor<Vector3f> place, EntityDataAccessor<Integer> target) {
        this.mech = mech;
        this.state = state;
        this.place = place;
        this.target = target;
    }

    // ---------- Что видно всем ----------

    /** Состояние в младших трёх битах, дальше номер выстрела: по нему видно, что крюк бросили заново. */
    public int mode() {
        return mech.getEntityData().get(state) & 7;
    }

    /** Сколько тиков кошка летит на такое расстояние. */
    private static int flight(double far) {
        return 1 + (int) Math.ceil(far / MechTuning.HOOK_SPEED);
    }

    /** Куда зацепился или летит. */
    public Vec3 anchor(float t) {
        if (mode() >= LIGHT && mech.level().getEntity(mech.getEntityData().get(target)) instanceof LivingEntity prey) {
            return prey.getPosition(t).add(0, prey.getBbHeight() * 0.55, 0);
        }
        return new Vec3(mech.getEntityData().get(place));
    }

    private double far() {
        return anchor(1).distanceTo(mech.chest());
    }

    public int age() {
        return age;
    }

    /** Кошка долетела и держит. */
    public boolean latched() {
        return mode() >= WALL && age >= reach;
    }

    /** Трос держит самого робота, а не добычу. */
    public boolean carries() {
        return latched() && mode() != LIGHT;
    }

    private int reach;

    public int reach() {
        return reach;
    }

    /** Номер руки с крюком из Limbs, -1 = нет. Правая важнее. */
    public int arm() {
        return has(Limbs.ARM_RIGHT) ? Limbs.ARM_RIGHT : has(Limbs.ARM_LEFT) ? Limbs.ARM_LEFT : -1;
    }

    private boolean has(int limb) {
        return mech.whole(limb) && mech.hand(limb).armsPart() == Build.Arms.HOOK;
    }

    // ---------- Сервер ----------

    private void set(int mode) {
        mech.getEntityData().set(state, (mech.getEntityData().get(state) >> 3) + 1 << 3 | mode);
    }

    /** Кнопка: бросить или отцепить. */
    void toggle() {
        if (mode() != NONE) {
            release();
            return;
        }
        int arm = arm();
        if (arm < 0 || rest > 0 || mech.isTired() || mech.energy() < Skill.GRAPPLE.cost || mech.frozen() || mech.has(Mech.SIEGE)) {
            return;
        }
        rest = Skill.GRAPPLE.cooldown;
        mech.spend(Skill.GRAPPLE.cost);
        LivingEntity pilot = mech.getControllingPassenger();
        Vec3 eye = pilot == null ? mech.chest() : pilot.getEyePosition();
        Vec3 look = mech.look();
        BlockHitResult wall = mech.level().clip(new ClipContext(eye, eye.add(look.scale(MechTuning.HOOK_REACH)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mech));
        LivingEntity prey = null;
        for (LivingEntity one : mech.along(eye, look, wall.getLocation().distanceTo(eye), 1.2)) {
            prey = prey == null || one.distanceToSqr(mech) < prey.distanceToSqr(mech) ? one : prey;
        }
        block = wall.getBlockPos();
        mech.getEntityData().set(place, (prey == null ? wall.getLocation() : prey.getBoundingBox().getCenter()).toVector3f());
        mech.getEntityData().set(target, prey == null ? -1 : prey.getId());
        set(prey != null ? light(prey) ? LIGHT : HEAVY : wall.getType() == HitResult.Type.BLOCK ? WALL : MISS);
        mech.sound(MechSounds.HOOK, 1, 1.05F);
        Feats.give(pilot, "skill");
    }

    /** Кого лебёдка утащит. Робота - никогда. */
    static boolean light(LivingEntity prey) {
        return !(prey instanceof Mech) && prey.getBbWidth() * prey.getBbWidth() * prey.getBbHeight() < MechTuning.HOOK_LIGHT;
    }

    void release() {
        if (mode() != NONE) {
            set(NONE);
        }
    }

    /** Каждый тик на обеих сторонах. */
    void tick() {
        rest = Math.max(0, rest - 1);
        int now = mech.getEntityData().get(state);
        if (now != seen) {
            seen = now;
            age = 0;
            length = -1;
            reach = flight(far());
            best = 1.0E9;
        } else if (mode() != NONE) {
            age++;
        }
        if (!mech.level().isClientSide && mode() != NONE) {
            serve();
        }
    }

    private void serve() {
        int mode = mode();
        if (arm() < 0 || mech.isBroken() || mech.isAssembling() || mech.frozen() || mech.getControllingPassenger() == null) {
            release();
            return;
        }
        if (mode == MISS) {
            if (age >= reach * 2) {
                release();
            }
            return;
        }
        double far = far();
        if (far > MechTuning.HOOK_REACH + 14) {
            release();
            return;
        }
        if (age < reach) {
            return;
        }
        Vec3 at = anchor(1);
        LivingEntity prey = mode == WALL ? null : mech.level().getEntity(mech.getEntityData().get(target)) instanceof LivingEntity one && one.isAlive() ? one : null;
        if (mode != WALL && prey == null) {
            release();
            return;
        }
        if (age == reach) {
            if (prey != null) {
                mech.hooked(prey, MechTuning.HOOK_DAMAGE * Skill.GRAPPLE.power * mech.hand(arm()).force(2));
            }
            mech.sound(at, MechSounds.HIT, 0.8F, 1.35F);
            mech.show(MechNetwork.FX_HIT, at, mech.look().scale(-1), 0.6F);
        }
        if (mode == WALL) {
            if (age % 4 == 0 && mech.level().getBlockState(block).getCollisionShape(mech.level(), block).isEmpty()) {
                release(); // блок сломали
                return;
            }
        } else if (mode == LIGHT) {
            drag(prey);
        } else if (far < 2.6 + (mech.getBbWidth() + prey.getBbWidth()) / 2 || age > reach + 60) {
            if (age <= reach + 60) {
                mech.hooked(prey, 2 * MechTuning.HOOK_DAMAGE * Skill.GRAPPLE.power * mech.hand(arm()).force(2)); // врезался с разгона
                mech.sound(at, MechSounds.HIT, 1, 0.8F);
                mech.show(MechNetwork.FX_HIT, at, mech.look(), 1.2F);
            }
            release();
            return;
        }
        if (mode != LIGHT) {
            if (best > 1.0E8) {
                best = far;
            } else if (far < best) { // лебёдка тянет вес: каждый новый блок стоит топлива
                mech.spend((float) (best - far) * MechTuning.HOOK_REEL_COST);
                best = far;
            }
        }
    }

    private void drag(LivingEntity prey) {
        Vec3 goal = mech.position().add(Vec3.directionFromRotation(0, mech.getYRot()).scale(3 + mech.getBbWidth() / 2)).add(0, 0.5, 0);
        Vec3 way = goal.subtract(prey.position());
        double left = way.length();
        if (left < 1.8 || age > reach + 40) {
            release();
            return;
        }
        double k = Math.max(0.35, 1 - prey.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) * Math.min(1.4, 0.3 + left * 0.2) / left;
        prey.setDeltaMovement(way.scale(k));
        prey.hurtMarked = true;
        prey.resetFallDistance();
    }

    // ---------- Клиент пилота ----------

    /** Скорость на тросе, null = трос не держит и робот движется как обычно. */
    Vec3 swing(Player player, Vec3 speed, boolean up, boolean out, boolean tired) {
        if (!carries()) {
            if (length >= 0 && mode() == NONE) {
                length = -1;
            }
            return null;
        }
        Vec3 anchor = anchor(1);
        Vec3 chest = mech.chest();
        Vec3 rope = anchor.subtract(chest);
        double far = rope.length();
        if (length < 0) {
            length = far;
        }
        coast = 80;
        if (mode() == HEAVY) { // робот сам летит к добыче
            Vec3 want = rope.normalize().scale(Math.min(1.5, 0.15 + Math.max(0, far - 4) * 0.15));
            return new Vec3(Mth.lerp(0.3, speed.x, want.x), Mth.lerp(0.3, speed.y, want.y + 0.05), Mth.lerp(0.3, speed.z, want.z));
        }
        boolean reel = up && !tired;
        if (mech.onGround() && !reel) { // на земле трос свободно сматывается следом
            length = Mth.clamp(far, MechTuning.HOOK_SHORT, MechTuning.HOOK_REACH + 8);
            return null;
        }
        if (reel) {
            length = Math.max(MechTuning.HOOK_SHORT, Math.min(length, far) - MechTuning.HOOK_REEL);
        } else if (out) {
            length = Math.min(MechTuning.HOOK_REACH + 8, length + MechTuning.HOOK_SLACK);
        }
        Vec3 push = Vec3.directionFromRotation(0, player.getYRot()).scale(Math.signum(player.zza)).add(Vec3.directionFromRotation(0, player.getYRot() + 90).scale(-Math.signum(player.xxa)));
        Vec3 now = speed.add(push.scale(MechTuning.HOOK_PUMP)).add(0, -MechTuning.GRAVITY, 0).scale(MechTuning.HOOK_KEEP);
        Vec3 next = chest.add(now).subtract(anchor);
        if (next.length() > length) { // трос натянут: остаёмся на сфере
            now = anchor.add(next.normalize().scale(length)).subtract(chest);
        }
        double fast = now.length();
        return fast > MechTuning.HOOK_FAST ? now.scale(MechTuning.HOOK_FAST / fast) : now;
    }

    /** Сразу после троса робот летит по инерции: шаги в воздухе его не тормозят. */
    boolean coasting() {
        coast = mech.onGround() ? 0 : Math.max(0, coast - 1);
        return coast > 0;
    }

    /** Кнопка у пилота: висел и подтягивался - на отцепе подбрасывает, чтобы перемахнуть через край. */
    public void letGo(boolean up) {
        if (carries() && up && !mech.isTired()) {
            Vec3 speed = mech.getDeltaMovement();
            // У самой кошки подброс сильный, как прыжок: хватает забраться на уступ, за который зацепился.
            mech.setDeltaMovement(speed.x, Math.max(speed.y, 0) + (far() < MechTuning.HOOK_SHORT + 2 ? MechTuning.HOOK_VAULT : MechTuning.HOOK_HOP), speed.z);
        }
    }
}
