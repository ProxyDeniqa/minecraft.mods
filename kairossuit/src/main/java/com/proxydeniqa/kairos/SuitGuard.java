package com.proxydeniqa.kairos;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Пустой костюм, который дерётся рядом с хозяином. Парит на струях, вблизи рубит клинком, издалека бьёт импульсом
 * и отвлекает врагов на себя. В мире не сохраняется: уходит вместе с хозяином.
 */
public class SuitGuard extends Mob {
    private static final EntityDataAccessor<Integer> FLAGS = SynchedEntityData.defineId(SuitGuard.class, EntityDataSerializers.INT);

    private static final int ON = 1;
    private static final int AIM = 2;
    private static final int BLADE = 128;

    /** Только на сервере. */
    private ServerPlayer owner;
    private Mob prey;
    private int age;
    private int leaving;
    private int shotWait = 20;
    private int cutWait;
    private int combo;
    private double side = 1;
    /** Для клиента: те же флаги в том же виде, что у игрока. */
    private final Suit.State look = new Suit.State();

    public SuitGuard(EntityType<? extends SuitGuard> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, SuitTuning.GUARD_HEALTH).add(Attributes.ARMOR, SuitTuning.GUARD_ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FLAGS, 0);
    }

    void serve(ServerPlayer player) {
        owner = player;
        setHealth(getMaxHealth());
        entityData.set(FLAGS, ON | BLADE);
    }

    public Suit.State look() {
        look.show(entityData.get(FLAGS));
        return look;
    }

    boolean isLeaving() {
        return leaving > 0;
    }

    /** Рассыпаться: частицы улетают к хозяину. */
    void leave() {
        if (leaving == 0) {
            leaving = 1;
            entityData.set(FLAGS, 0);
        }
    }

    @Override
    protected void customServerAiStep() {
        age++;
        if (owner == null || owner.isRemoved() || !owner.isAlive() || owner.level() != level() || Suit.of(owner).guard() != this && leaving == 0) {
            discard();
            return;
        }
        if (leaving > 0) {
            setDeltaMovement(getDeltaMovement().scale(0.7));
            if (++leaving > SuitTuning.DISSOLVE_TICKS) {
                discard();
            }
            return;
        }
        if (distanceToSqr(owner) > 40 * 40) { // отстал: догоняет прыжком
            setPos(owner.getX(), owner.getY() + 1, owner.getZ());
        }
        if (age < SuitTuning.ASSEMBLE_TICKS) {
            return;
        }
        if (prey != null && (!prey.isAlive() || prey.distanceToSqr(owner) > Suit.sq(SuitTuning.GUARD_RANGE * 1.5))) {
            prey = null;
        }
        if (age % 10 == 0) {
            for (Mob mob : Suit.enemies(owner, owner.position(), SuitTuning.GUARD_RANGE)) {
                if (prey == null || mob.distanceToSqr(this) < prey.distanceToSqr(this) * 0.6) {
                    if (hasLineOfSight(mob)) {
                        prey = mob;
                    }
                }
                if (mob.distanceToSqr(this) < 64 && mob.getTarget() == owner) { // принимает бой на себя
                    mob.setTarget(this);
                }
            }
        }
        shotWait--;
        cutWait--;
        Vec3 want;
        Vec3 face;
        if (prey == null) {
            double yaw = Math.toRadians(owner.getYRot());
            want = owner.position().add(Math.cos(yaw) * 1.8 + Math.sin(yaw) * 1.2, 0.5 + 0.12 * Math.sin(age * 0.09), Math.sin(yaw) * 1.8 - Math.cos(yaw) * 1.2);
            face = owner.getLookAngle();
            entityData.set(FLAGS, ON | BLADE);
        } else {
            Vec3 middle = prey.position().add(0, prey.getBbHeight() * 0.5, 0);
            Vec3 eye = getEyePosition();
            face = middle.subtract(eye);
            double far = face.length();
            boolean near = far < 5;
            // Кружит вокруг врага: подлетает рубить, потом отходит и стреляет.
            boolean rush = cutWait < 12;
            Vec3 out = new Vec3(-face.x, 0, -face.z);
            out = out.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : out.normalize();
            if (age % 70 == 0) {
                side = -side;
            }
            double keep = rush ? 2.4 + prey.getBbWidth() * 0.5 : 6.5;
            want = prey.position().add(out.scale(keep)).add(-out.z * side * 1.6, 0.4, out.x * side * 1.6);
            Vec3 aim = far < 0.01 ? new Vec3(0, 0, 1) : face.scale(1 / far);
            if (near && cutWait <= 0) {
                Suit.slash(owner, this, eye.add(aim.scale(0.6)).add(0, -0.3, 0), aim, combo);
                combo = (combo + 1) % 3;
                cutWait = combo == 0 ? 34 : 9;
            } else if (!near && shotWait == 5) {
                entityData.set(FLAGS, ON | BLADE | AIM); // сначала поднимает руку
            } else if (!near && shotWait <= 0 && hasLineOfSight(prey)) {
                Suit.guardPulse(owner, this, prey, aim);
                shotWait = 18;
                entityData.set(FLAGS, ON | BLADE);
            }
            if (shotWait < 0) {
                shotWait = 12;
            }
        }
        double flat = Math.sqrt(face.x * face.x + face.z * face.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-face.x, face.z));
        setYRot(getYRot() + Mth.wrapDegrees(yaw - getYRot()) * 0.35F);
        setXRot((float) -Math.toDegrees(Math.atan2(face.y, Math.max(0.01, flat))));
        yHeadRot = getYRot();
        yBodyRot = getYRot();
        Vec3 way = want.subtract(position());
        double speed = Math.min(0.75, way.length() * 0.22);
        Vec3 push = way.lengthSqr() < 1.0E-4 ? Vec3.ZERO : way.normalize().scale(speed);
        setDeltaMovement(getDeltaMovement().lerp(push, 0.3));
    }

    /** Летит сам, без трения и тяжести. */
    @Override
    public void travel(Vec3 input) {
        if (!level().isClientSide) {
            move(MoverType.SELF, getDeltaMovement());
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player || source.getEntity() == this || leaving > 0) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide && owner != null) {
            Suit.guardBroken(owner, this);
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float scale, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }
}
