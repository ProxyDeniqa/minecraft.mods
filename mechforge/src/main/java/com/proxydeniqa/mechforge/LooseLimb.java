package com.proxydeniqa.mechforge;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Оторванная деталь на земле. Сервер решает, где она лежит и кому её отдать,
 * а как она кувыркается и ложится, считает каждый клиент сам: client/LimbFx.
 */
public class LooseLimb extends Entity {
    private static final EntityDataAccessor<Integer> PARTS = SynchedEntityData.defineId(LooseLimb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LEVELS = SynchedEntityData.defineId(LooseLimb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ARMOR = SynchedEntityData.defineId(LooseLimb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRIM = SynchedEntityData.defineId(LooseLimb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> NEON = SynchedEntityData.defineId(LooseLimb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LIMB = SynchedEntityData.defineId(LooseLimb.class, EntityDataSerializers.INT);
    /** Номер робота в мире, от которого оторвана, -1 = его рядом нет. */
    private static final EntityDataAccessor<Integer> MECH = SynchedEntityData.defineId(LooseLimb.class, EntityDataSerializers.INT);
    /** Куда её отбросило. */
    private static final EntityDataAccessor<Vector3f> PUSH = SynchedEntityData.defineId(LooseLimb.class, EntityDataSerializers.VECTOR3);
    /** Летит обратно к роботу. */
    private static final EntityDataAccessor<Boolean> HOMING = SynchedEntityData.defineId(LooseLimb.class, EntityDataSerializers.BOOLEAN);
    /** Уже лежит: кто увидел её позже, полёта не показывает. */
    private static final EntityDataAccessor<Boolean> SETTLED = SynchedEntityData.defineId(LooseLimb.class, EntityDataSerializers.BOOLEAN);

    // Сервер
    @Nullable
    private UUID owner;
    /** Ничья: с титана или снятая с чужого робота. Её может взять любой. */
    private boolean wild;
    /** Лежит в логове: не пропадает, пока не возьмут. */
    private boolean junk;
    private int serial;
    private int age;
    private int homing;

    public LooseLimb(EntityType<? extends LooseLimb> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PARTS, Build.DEFAULT.parts());
        builder.define(LEVELS, 0);
        builder.define(ARMOR, Build.DEFAULT.armor());
        builder.define(TRIM, Build.DEFAULT.trim());
        builder.define(NEON, Build.DEFAULT.neon());
        builder.define(LIMB, Limbs.HEAD);
        builder.define(MECH, -1);
        builder.define(PUSH, new Vector3f());
        builder.define(HOMING, false);
        builder.define(SETTLED, false);
    }

    private void setBuild(Build build) {
        entityData.set(PARTS, build.parts());
        entityData.set(LEVELS, build.levels());
        entityData.set(ARMOR, build.armor());
        entityData.set(TRIM, build.trim());
        entityData.set(NEON, build.neon());
    }

    /** Только что оторвана от этого робота. at - середина детали. */
    void tornFrom(Mech mech, Build build, @Nullable UUID owner, int serial, int limb, Vec3 at, Vec3 push) {
        this.owner = owner;
        this.wild = owner == null;
        this.serial = serial;
        setBuild(build);
        entityData.set(LIMB, limb);
        entityData.set(MECH, mech.getId());
        entityData.set(PUSH, push.toVector3f());
        moveTo(at.x, at.y - 0.5, at.z, mech.getYRot(), 0);
        setDeltaMovement(push);
    }

    /** Обломок в логове. */
    void lie(Build build, int limb, Vec3 at, float yaw) {
        wild = true;
        junk = true;
        setBuild(build);
        entityData.set(LIMB, limb);
        entityData.set(SETTLED, true);
        moveTo(at.x, at.y, at.z, yaw, 0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Wild", wild);
        tag.putBoolean("Junk", junk);
        Garage.writeBuild(tag, build());
        tag.putInt("Limb", limb());
        tag.putInt("Serial", serial);
        tag.putInt("Age", age);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(LIMB, Math.floorMod(tag.getInt("Limb"), Limbs.COUNT));
        setBuild(Garage.readBuild(tag, limb()));
        entityData.set(MECH, -1);
        entityData.set(SETTLED, true);
        serial = tag.getInt("Serial");
        age = tag.getInt("Age");
        wild = tag.getBoolean("Wild");
        junk = tag.getBoolean("Junk");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
    }

    public Build build() {
        return Build.of(entityData.get(PARTS), entityData.get(LEVELS), entityData.get(ARMOR), entityData.get(TRIM), entityData.get(NEON));
    }

    public int limb() {
        return entityData.get(LIMB);
    }

    public Vec3 pushed() {
        return new Vec3(entityData.get(PUSH));
    }

    public boolean homing() {
        return entityData.get(HOMING);
    }

    public boolean settled() {
        return entityData.get(SETTLED);
    }

    /** Робот, от которого она оторвана, если он рядом. */
    @Nullable
    public Mech mech() {
        return level().getEntity(entityData.get(MECH)) instanceof Mech mech && !mech.isRemoved() ? mech : null;
    }

    /** Своя ли это деталь для такого робота. */
    boolean belongs(@Nullable Mech mech) {
        return mech != null && !wild && owner != null && mech.level() instanceof ServerLevel world && Garage.mech(world, owner) == mech;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel world)) {
            return;
        }
        age += junk ? 0 : 1;
        if (age > MechTuning.LOOSE_TIME || owner == null && !wild) {
            discard();
            return;
        }
        if (age == 40) {
            entityData.set(SETTLED, true);
        }
        if (tickCount % 20 == 1 && !homing() && !wild) {
            Mech mine = Garage.mech(world, owner);
            // Робот пересобран или деталь уже стоит на нём: эта больше не нужна.
            if (!Garage.current(world, owner, serial) || mine != null && mine.whole(limb()) && !mine.borrowed(limb())) {
                discard();
                return;
            }
            entityData.set(MECH, mine == null ? -1 : mine.getId());
        }
        if (homing()) {
            fly();
            return;
        }
        Vec3 speed = getDeltaMovement().add(0, -MechTuning.GRAVITY, 0).scale(0.99);
        double fall = speed.y;
        move(MoverType.SELF, speed);
        if (horizontalCollision) {
            speed = speed.multiply(0.3, 1, 0.3);
        }
        setDeltaMovement(onGround() ? new Vec3(speed.x * 0.72, fall < -0.3 ? -fall * 0.18 : 0, speed.z * 0.72) : speed);
    }

    private void fly() {
        Mech mech = mech();
        if (mech == null || mech.whole(limb()) || mech.distanceToSqr(this) > 48 * 48) {
            entityData.set(HOMING, false);
            homing = 0;
            return;
        }
        Vec3 goal = mech.limbAt(limb());
        Vec3 next = position().lerp(goal, 1.0 / Math.max(1, MechTuning.WELD_TIME - homing));
        setPos(next.x, next.y, next.z);
        setDeltaMovement(Vec3.ZERO);
        if (++homing >= MechTuning.WELD_TIME) {
            if (belongs(mech)) {
                mech.welded(limb(), MechTuning.WELD_HEALTH);
                mech.feat("weld");
            } else {
                mech.graft(limb(), build(), MechTuning.WELD_HEALTH);
            }
            discard();
        }
    }

    /** Летит к роботу и приваривается. */
    void call(Mech mech) {
        homing = 0;
        entityData.set(MECH, mech.getId());
        entityData.set(SETTLED, true);
        entityData.set(HOMING, true);
    }

    /** ПКМ: деталь летит к роботу того, кто нажал. Своя встаёт на место, чужая - вместо своей. Робот должен стоять недалеко. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!(level() instanceof ServerLevel world)) {
            return InteractionResult.SUCCESS;
        }
        if (homing()) {
            return InteractionResult.CONSUME;
        }
        Mech mech = Garage.mech(world, player.getUUID());
        String say = null;
        if (mech == null || mech.distanceToSqr(this) > MechTuning.WELD_REACH * MechTuning.WELD_REACH) {
            say = "limb_far";
        } else if (!mech.roomFor(this)) {
            say = "limb_room";
        } else if (!belongs(mech) && mech.whole(limb()) && mech.same(this)) {
            say = "limb_same";
        } else if (!mech.isAssembling()) {
            mech.take(this);
        }
        if (say != null) {
            player.displayClientMessage(Component.translatable("message.mechforge." + say), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    /** Модель крупнее коробки и может лежать чуть в стороне. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(6);
    }
}
