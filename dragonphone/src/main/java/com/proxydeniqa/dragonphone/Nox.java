package com.proxydeniqa.dragonphone;

import com.proxydeniqa.dragonphone.client.CyberGeometry;
import com.proxydeniqa.dragonphone.client.DragonMotion;
import com.proxydeniqa.dragonphone.client.DragonPose;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;

/** НОКС-9, кибердракон на вызов. Верхом слушается хозяина, без всадника сам его охраняет. */
public class Nox extends Mob {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Boolean> BREATHING = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SLAMMING = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> ROARING = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.INT);
    /** Номер цели, на которую смотрит дракон без всадника, или -1. */
    private static final EntityDataAccessor<Integer> TARGET = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> FUEL = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.FLOAT);
    /** Сколько тиков осталось до готовности: электрошок, рёв, метеор. */
    private static final EntityDataAccessor<Integer> EMP_WAIT = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ROAR_WAIT = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SLAM_WAIT = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.INT);

    /** Сколько тиков электрошока осталось: сначала заряд, потом аура. 0 = нет. */
    private static final EntityDataAccessor<Integer> EMP = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.INT);
    /** 0 = на ногах, 1 = лежит, 2 = спит. */
    private static final EntityDataAccessor<Integer> REST = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.INT);
    /** Чем занят от скуки, числа в DragonMotion. */
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.INT);
    /** На кого с любопытством смотрит, или -1. */
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.INT);

    /** Кто сейчас выходит через люк, или -1. */
    private static final EntityDataAccessor<Integer> EXIT = SynchedEntityData.defineId(Nox.class, EntityDataSerializers.INT);

    private static final int EMP_TOTAL = DragonTuning.EMP_CHARGE + DragonTuning.EMP_FIELD;

    /** Чанки на пути луча держатся загруженными 10 секунд. */
    private static final TicketType<ChunkPos> BEAM_WAY = TicketType.create("dragonphone_beam", Comparator.comparingLong(ChunkPos::toLong), 200);

    private enum Mode { ARRIVE, GUARD, LEAVE }

    private static final int ROAR_TICKS = 36;
    private static final int TAKEOFF = 30;

    // Сервер
    private Mode mode = Mode.GUARD;
    private int modeAge;
    private int slamAge;
    /** Сколько тиков подряд не видит цель. */
    private int blind;
    private int lonely;
    @Nullable
    private Vec3 landing;
    @Nullable
    private LivingEntity prey;
    /** Хозяин велел спать: сам не встанет, пока не позовут или не нападут. */
    private boolean ordered;
    private int calm;
    private int actLeft;
    private int actWait = 120;
    private int talkWait = 260;
    private int lookWait;
    private int stuck;
    private boolean hop;
    private double fallFrom;
    @Nullable
    private Crater crater;
    /** Кого держит током и на какой высоте. */
    private final Map<Integer, Double> held = new HashMap<>();
    private int stage;

    /** Сколько тиков зажат луч, считают обе стороны. */
    private int beamAge;
    private final BeamBurner burner = new BeamBurner();
    // Клиент: чем кончился прошлый луч, пока он гаснет
    private int beamLeft;
    private float beamLast;
    private float giantLast;
    /** Клиент: куда сейчас упирается луч, для звука плавления. */
    @Nullable
    public Vec3 impact;
    private int slamClock;
    /** После удара о землю проваливается на дно кратера. */
    private int settle;
    /** Сколько тиков летит, оторвавшись от земли: разгон доступен не сразу. */
    private int airTime;
    /** 0 = стоит, 1 = лежит, плавно, на обеих сторонах: по нему опускается седло. */
    private float lying;
    /** Ход посадки каждого пассажира и место, с которого он шёл к креслу. Считают обе стороны. */
    private final Map<Integer, Float> boarding = new HashMap<>();
    private final Map<Integer, Vec3> cameFrom = new HashMap<>();
    /** Кресло после выхода уезжает обратно пустым. */
    private float empty;

    // Клиент всадника: что зажато на клавиатуре
    public boolean wantsUp;
    public boolean wantsBoost;

    // Клиент: движения на пружинах
    private final DragonMotion motion = new DragonMotion();
    private int roarAge = -1;

    public Nox(EntityType<? extends Nox> type, Level level) {
        super(type, level);
        // Вес дракона считаем сами: так сервер не ругается на полёт.
        setNoGravity(true);
        noCulling = true;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, DragonTuning.HEALTH)
                .add(Attributes.ARMOR, DragonTuning.ARMOR)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.STEP_HEIGHT, 1.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty());
        builder.define(BREATHING, false);
        builder.define(SLAMMING, false);
        builder.define(ROARING, 0);
        builder.define(TARGET, -1);
        builder.define(FUEL, DragonTuning.FUEL_MAX);
        builder.define(EMP_WAIT, 0);
        builder.define(ROAR_WAIT, 0);
        builder.define(SLAM_WAIT, 0);
        builder.define(EMP, 0);
        builder.define(REST, 0);
        builder.define(ACT, 0);
        builder.define(LOOK, -1);
        builder.define(EXIT, -1);
    }

    /** Нужно только для перехода через портал: в мире дракон не хранится. */
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        entityData.get(OWNER).ifPresent(id -> tag.putUUID("Owner", id));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            entityData.set(OWNER, Optional.of(tag.getUUID("Owner")));
        }
        setNoGravity(true);
    }

    // ---------- Какой это дракон ----------

    public float bulk() {
        return DragonTuning.SCALE;
    }

    /** Размер относительно масштаба 2.2, на котором подбирались расстояния. */
    private float ratio() {
        return bulk() / 2.2F;
    }

    private void voice(DeferredHolder<SoundEvent, SoundEvent> robot, float volume) {
        sound(robot.get(), volume, 0.94F + random.nextFloat() * 0.12F);
    }

    // ---------- Сон и подъём ----------

    public boolean isResting() {
        return entityData.get(REST) > 0;
    }

    public boolean isAsleep() {
        return entityData.get(REST) == 2;
    }

    /** Команда хозяина: спит - встаёт, стоит - ложится спать. */
    void rest(ServerPlayer player) {
        if (mode != Mode.GUARD) {
            return;
        }
        if (isAsleep() || ordered) {
            Calls.say(player, "wake", 4);
            rise();
            return;
        }
        if (isVehicle() && !nearGround()) {
            player.displayClientMessage(Component.translatable("phone.dragonphone.sleep_high"), true);
            return;
        }
        ordered = true;
        Calls.say(player, "sleep", 4);
        if (nearGround()) {
            lie(2);
        } // иначе сначала сядет, см. guard()
    }

    private void lie(int how) {
        if (entityData.get(REST) == how) {
            return;
        }
        entityData.set(BREATHING, false);
        entityData.set(ACT, 0);
        entityData.set(REST, how);
        voice(NoxSounds.LIE, 0.9F);
    }

    /** Позвали по телефону: просыпается и идёт к хозяину. false = уже стоит рядом. */
    boolean come(Player owner) {
        rise();
        if (isVehicle() || distanceToSqr(owner) < 13 * 13) {
            return false;
        }
        // Пешком дойдёт сам, см. guard(). Далеко или высоко - перелетает.
        hop = distanceToSqr(owner) > 22 * 22 || Math.abs(owner.getY() - getY()) > 4;
        return true;
    }

    void rise() {
        ordered = false;
        calm = 0;
        if (isResting()) {
            entityData.set(REST, 0);
            voice(NoxSounds.WAKE, 1);
            actWait = 30; // сразу потянется
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return NoxSounds.CLANG.get();
    }

    /** Шаги звучат от каждой лапы отдельно, обычные не нужны. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    // ---------- Хозяин и всадники ----------

    void setOwner(Player player) {
        entityData.set(OWNER, Optional.of(player.getUUID()));
        mode = Mode.ARRIVE;
        modeAge = 0;
    }

    @Nullable
    private Player owner() {
        return entityData.get(OWNER).map(id -> level().getPlayerByUUID(id)).orElse(null);
    }

    private boolean isOwner(@Nullable Entity entity) {
        return entity != null && entityData.get(OWNER).filter(entity.getUUID()::equals).isPresent();
    }

    boolean isArriving() {
        return mode == Mode.ARRIVE;
    }

    boolean isLeaving() {
        return mode == Mode.LEAVE;
    }

    void leave() {
        ejectPassengers();
        mode = Mode.LEAVE;
        modeAge = 0;
        entityData.set(BREATHING, false);
        entityData.set(SLAMMING, false);
        entityData.set(TARGET, -1);
        entityData.set(REST, 0);
        entityData.set(ACT, 0);
        entityData.set(EMP, 0);
        voice(NoxSounds.SCREECH, 1);
    }

    /** ПКМ по дракону: медный слиток лечит, пустая рука сажает верхом, с Shift укладывает спать и будит. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (mode != Mode.GUARD) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.COPPER_INGOT) && getHealth() < getMaxHealth()) {
            if (!level().isClientSide) {
                heal(20);
                stack.consume(1, player);
                sound(SoundEvents.GENERIC_EAT, 1, 0.6F);
                voice(NoxSounds.GROWL, 0.8F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!level().isClientSide) {
            if (player.isShiftKeyDown() && player instanceof ServerPlayer owner && isOwner(owner)) {
                rest(owner);
            } else {
                player.startRiding(this);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Хозяин и один друг за спиной. */
    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().size() < 2;
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        for (Entity passenger : getPassengers()) {
            if (passenger instanceof Player player && isOwner(player)) {
                return player;
            }
        }
        return null;
    }

    // ---------- Кабина ----------

    private float boarded(Entity passenger) {
        return boarding.getOrDefault(passenger.getId(), 1F);
    }

    /** Уже внутри: снаружи не видно, стрелы не достают. */
    public boolean isInside(Entity passenger) {
        return passenger.getVehicle() == this && boarded(passenger) >= Boarding.INSIDE;
    }

    /** Люк закрыт, все на местах: можно двигаться и стрелять. */
    private boolean sealed() {
        for (Entity passenger : getPassengers()) {
            if (boarded(passenger) < 1) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void addPassenger(Entity passenger) {
        Vec3 from = passenger.position().subtract(position());
        super.addPassenger(passenger);
        if (!level().isClientSide && isResting()) {
            rise(); // лёжа люк не открыть
        }
        // В воздухе (или издалека, по телефону) кресло не спускаем к игроку через полмира.
        boarding.put(passenger.getId(), nearGround() ? 0F : 1F);
        if (from.lengthSqr() < 100) {
            cameFrom.put(passenger.getId(), from);
        }
    }

    /** Точка пассажира: сначала идёт к креслу, потом едет на нём вверх, внутри сидит в кабине. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        float p = boarded(passenger);
        float k = bulk() / 16;
        float floor = Mth.lerp(Boarding.drop(p), CyberGeometry.CABIN - CyberGeometry.LIE_DROP * lying, 1.5F);
        if (p < Boarding.GROUND) {
            floor = 1.5F; // кресло ещё едет вниз, а игрок уже стоит под люком
        }
        boolean second = getPassengers().indexOf(passenger) > 0;
        Vec3 seat = new Vec3(0, floor * k + 0.6, CyberGeometry.SEAT_FORWARD * k - (second ? 1.1 * (1 - Boarding.drop(p)) : 0)).yRot(-getYRot() * Mth.DEG_TO_RAD);
        Vec3 from = cameFrom.get(passenger.getId());
        return p < Boarding.GROUND && from != null ? from.add(0, 0.6, 0).lerp(seat, Boarding.walk(p)) : seat;
    }

    /** Выход: тоже через люк. false = выпускаем сразу (в воздухе, дракон улетает или пропал). */
    boolean startExit(Player player) {
        if (isRemoved() || mode == Mode.LEAVE || !nearGround() || boarded(player) <= Boarding.GROUND) {
            return false;
        }
        if (entityData.get(EXIT) < 0) {
            if (isResting()) {
                rise();
            }
            entityData.set(EXIT, player.getId());
            entityData.set(BREATHING, false);
            voice(NoxSounds.HATCH, 0.9F);
        }
        return true;
    }

    private void boardTick() {
        int exit = entityData.get(EXIT);
        empty = Math.max(0, empty - Boarding.OUT);
        float hatch = Boarding.hatch(empty);
        float drop = Boarding.drop(empty);
        for (Entity passenger : List.copyOf(getPassengers())) {
            float was = boarded(passenger);
            float now = passenger.getId() == exit ? was - Boarding.OUT : Math.min(1, was + Boarding.IN);
            boarding.put(passenger.getId(), now);
            hatch = Math.max(hatch, Boarding.hatch(now));
            drop = Math.max(drop, Boarding.drop(now));
            if (level().isClientSide) {
                continue;
            }
            if (was == 0) {
                voice(NoxSounds.HATCH, 0.9F);
            }
            if (was < 0.42F && now >= 0.42F || was > 0.84F && now <= 0.84F) {
                voice(NoxSounds.LIFT, 0.9F);
            }
            if (was < 0.9F && now >= 0.9F) {
                voice(NoxSounds.SEAL, 0.9F);
            }
            if (passenger.getId() == exit && now <= Boarding.GROUND) {
                passenger.stopRiding();
            }
        }
        if (!level().isClientSide && exit >= 0 && getPassengers().stream().noneMatch(passenger -> passenger.getId() == exit)) {
            entityData.set(EXIT, -1);
        }
        motion.hatchWas = motion.hatch;
        motion.dropWas = motion.drop;
        motion.hatch = hatch;
        motion.drop = drop;
    }

    /** Встаёт там, где стоит кресло. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 spot = position().add(new Vec3(0, 0.1, CyberGeometry.SEAT_FORWARD * bulk() / 16).yRot(-getYRot() * Mth.DEG_TO_RAD));
        return nearGround() && level().noCollision(passenger, passenger.getBoundingBox().move(spot.subtract(passenger.position()))) ? spot : super.getDismountLocationForPassenger(passenger);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (boarded(passenger) < 0.9F) {
            empty = Math.max(empty, Boarding.GROUND);
        }
        boarding.remove(passenger.getId());
        cameFrom.remove(passenger.getId());
        if (!level().isClientSide) {
            entityData.set(BREATHING, false);
            entityData.set(SLAMMING, false);
            // Слез в воздухе: не разобьёшься.
            if (passenger instanceof LivingEntity living && !nearGround()) {
                living.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 20 * 20));
            }
        }
    }

    // ---------- Движение ----------

    private boolean nearGround() {
        return !level().noCollision(this, getBoundingBox().move(0, -1.2, 0));
    }

    private void turnTo(float yaw, float limit) {
        float turn = Mth.clamp(Mth.wrapDegrees(yaw - getYRot()), -limit, limit);
        setYRot(getYRot() + turn);
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        // С тяжёлым лучом в пасти разворачивается медленнее.
        if (!isResting() && settle == 0 && sealed()) {
            turnTo(player.getYRot(), DragonTuning.TURN * (1 - 0.6F * beamPower(1)));
        }
        if (isControlledByLocalInstance()) {
            steer(player);
        }
    }

    /** Полёт у всадника на клиенте: W - туда, куда смотришь, прыжок - вверх. */
    private void steer(Player player) {
        Vec3 look = player.getLookAngle();
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        Vec3 speed = getDeltaMovement();
        if (entityData.get(SLAMMING)) {
            // Замах: зависает и складывается, потом срывается вниз и разгоняется.
            double fall = slamClock < DragonTuning.SLAM_WINDUP ? 0.42 - slamClock * 0.05 : -Math.min(DragonTuning.SLAM_SPEED, 1.2 + (slamClock - DragonTuning.SLAM_WINDUP) * 0.4);
            double slide = slamClock < DragonTuning.SLAM_WINDUP ? 0.1 : 0.7;
            setDeltaMovement(ahead.x * slide, fall, ahead.z * slide);
            return;
        }
        if (!sealed()) { // люк открыт: стоит смирно
            setDeltaMovement(0, onGround() ? -0.08 : -0.3, 0);
            return;
        }
        if (settle > 0 && !wantsUp) {
            setDeltaMovement(0, onGround() ? -0.08 : -0.9, 0);
            return;
        }
        if (isResting()) {
            setDeltaMovement(0, onGround() ? -0.08 : -0.4, 0);
            return;
        }
        boolean firing = firing();
        if (firing && beamAge == Melt.CHARGE) {
            speed = speed.subtract(look.scale(nearGround() ? 0.5 : 0.95)); // отдача первого выстрела
        }
        boolean forward = player.zza > 0;
        boolean ground = nearGround();
        // Ctrl на земле - бег, а не полётный рывок. Взлёт: пробел или взгляд вверх. На бреющем полёте не тормозим.
        airTime = onGround() ? 0 : ground ? airTime : Math.min(TAKEOFF, airTime + 1);
        boolean skims = airTime >= TAKEOFF && speed.x * speed.x + speed.z * speed.z > 1;
        if (ground && !wantsUp && !(forward && look.y > 0.45) && !skims) {
            // По земле шагом. Чуть над землёй - мягко опускаемся.
            double walk = player.zza > 0 ? wantsBoost ? DragonTuning.RUN : DragonTuning.WALK : player.zza < 0 ? -DragonTuning.WALK * 0.5 : 0;
            Vec3 want = ahead.scale(firing ? walk * 0.3 - 0.1 * beamPower(1) : walk);
            setDeltaMovement(Mth.lerp(0.25, speed.x, want.x), onGround() ? -0.08 : Math.max(speed.y - 0.08, -0.6), Mth.lerp(0.25, speed.z, want.z));
            return;
        }
        double power = forward ? wantsBoost ? DragonTuning.BOOST : DragonTuning.CRUISE : player.zza < 0 ? -0.25 : 0;
        // Взлёт: у земли не быстрее бега, полная скорость набирается за полторы секунды в воздухе.
        power = Math.min(power, Mth.lerp(airTime / (double) TAKEOFF, DragonTuning.RUN, DragonTuning.BOOST));
        // Горизонтально летит, куда повёрнут корпус, вверх и вниз - по взгляду.
        double level = Math.sqrt(Math.max(0, 1 - look.y * look.y));
        Vec3 want = new Vec3(ahead.x * level, look.y, ahead.z * level).scale(power);
        if (wantsUp) {
            want = want.add(0, DragonTuning.CLIMB, 0);
        }
        if (firing) {
            want = want.scale(1 - 0.5 * beamPower(1)).subtract(look.scale(0.1 + 0.3 * beamPower(1))); // луч толкает назад
        }
        setDeltaMovement(speed.lerp(want, DragonTuning.GRIP));
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
        }
        calculateEntityAnimation(true);
    }

    /** Летит к точке, у самой цели притормаживает. */
    private void flyTo(Vec3 goal, double speed, @Nullable Vec3 face) {
        Vec3 way = goal.subtract(position());
        double distance = way.length();
        Vec3 want = distance < 0.3 ? Vec3.ZERO : way.scale(Math.min(speed, distance * 0.12) / distance);
        if (horizontalCollision) {
            want = new Vec3(want.x, 0.6, want.z); // стена: перелетаем сверху
        }
        setDeltaMovement(getDeltaMovement().lerp(want, 0.12));
        Vec3 to = face != null ? face.subtract(position()) : way;
        if (to.x * to.x + to.z * to.z > 2) {
            turnTo((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90, 6);
        }
    }

    // ---------- Поведение без всадника ----------

    @Override
    protected void customServerAiStep() {
        Player owner = owner();
        if (owner == null || getControllingPassenger() != null) {
            return;
        }
        modeAge++;
        switch (mode) {
            case ARRIVE -> arrive(owner);
            case GUARD -> guard(owner);
            case LEAVE -> {
                Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
                setDeltaMovement(getDeltaMovement().lerp(ahead.scale(1.1).add(0, 0.8, 0), 0.06));
                if (modeAge > 90) {
                    discard();
                }
            }
        }
    }

    private Vec3 ground(double x, double z) {
        return new Vec3(x, Calls.surface((ServerLevel) level(), x, z), z);
    }

    private void arrive(Player owner) {
        if (landing == null) {
            // Садится перед хозяином, место выбирает один раз.
            Vec3 side = Calls.flat(owner.getLookAngle()).scale(11 * ratio());
            landing = ground(owner.getX() + side.x, owner.getZ() + side.z);
        }
        Vec3 spot = landing;
        double flat = Math.hypot(spot.x - getX(), spot.z - getZ());
        // Издалека держит высоту, потом круто заходит на посадку.
        flyTo(flat > 14 ? spot.add(0, 13, 0) : spot, flat > 14 ? 1.7 : 0.8, null);
        if (modeAge > 20 && (flat < 6 && (onGround() || getY() - spot.y < 0.7)) || modeAge > 240) {
            mode = Mode.GUARD;
            modeAge = 0;
            landing();
            if (owner instanceof ServerPlayer player) {
                Calls.say(player, "landed", 4);
            }
        }
    }

    private void landing() {
        voice(NoxSounds.BOOT, 1);
        show(DragonNetwork.FX_GROUND, position(), Vec3.ZERO, 5 * ratio());
        actWait = 25;
    }

    private void guard(Player owner) {
        prey = choosePrey(owner);
        entityData.set(TARGET, prey == null ? -1 : prey.getId());
        if (prey != null) {
            if (isResting() || ordered) {
                rise();
                voice(NoxSounds.SCREECH, 1); // разбудили дракой
            }
            entityData.set(ACT, 0);
            calm = 0;
            fight(prey);
            return;
        }
        entityData.set(BREATHING, false);
        double flat = Math.hypot(owner.getX() - getX(), owner.getZ() - getZ());
        boolean far = Math.abs(owner.getY() - getY()) > 14;
        if (ordered || isResting() && flat < 16 && !far) {
            if (!onGround()) {
                descend(owner);
                return;
            }
            if (ordered) {
                lie(2);
            } else if (owner.isSleeping()) {
                lie(2);
            } else if (isAsleep()) {
                rise(); // хозяин проснулся
            }
            stand();
            return;
        }
        if (isResting()) {
            rise();
        }
        if (flat > 28 || far && flat > 10) {
            hop = true;
        }
        if (hop) {
            Vec3 above = ground(owner.getX(), owner.getZ());
            flyTo(new Vec3(owner.getX(), Math.max(above.y, owner.getY()) + 12, owner.getZ()), 2, null);
            hop = flat > 12;
            calm = 0;
        } else if (!onGround()) {
            descend(owner);
        } else if (flat > 11) {
            stroll(owner);
            calm = 0;
        } else {
            stand();
            habits(owner);
        }
    }

    private void stand() {
        setDeltaMovement(getDeltaMovement().x * 0.5, -0.08, getDeltaMovement().z * 0.5);
    }

    private void descend(Player owner) {
        Vec3 spot = ground(getX(), getZ());
        if (getY() - spot.y > 0.2) {
            flyTo(new Vec3(getX(), spot.y - 1, getZ()), 0.6, owner.position());
        } else {
            setDeltaMovement(getDeltaMovement().scale(0.7)); // завис над водой
        }
    }

    /** Идёт за хозяином пешком. Упёрся в дерево или стену - перелетает. */
    private void stroll(Player owner) {
        entityData.set(ACT, 0);
        Vec3 way = Calls.flat(owner.position().subtract(position()));
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
        turnTo(yaw, 5);
        double facing = Math.max(0, Math.cos(Mth.wrapDegrees(yaw - getYRot()) * Mth.DEG_TO_RAD));
        double pace = (owner.isSprinting() ? DragonTuning.WALK : DragonTuning.STROLL) * facing * facing;
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        Vec3 speed = getDeltaMovement();
        setDeltaMovement(Mth.lerp(0.2, speed.x, ahead.x * pace), -0.3, Mth.lerp(0.2, speed.z, ahead.z * pace));
        stuck = horizontalCollision ? stuck + 1 : Math.max(0, stuck - 1);
        if (stuck > 12) {
            stuck = 0;
            hop = true;
        }
    }

    /** Живёт своей жизнью: осматривается, потягивается, роет землю, а заскучав, ложится. */
    private void habits(Player owner) {
        if (++calm > DragonTuning.LIE_AFTER || owner.isSleeping()) {
            lie(owner.isSleeping() ? 2 : 1);
            return;
        }
        if (--lookWait <= 0) {
            lookWait = 40 + random.nextInt(90);
            Entity who = owner;
            if (random.nextInt(5) < 2) {
                List<LivingEntity> near = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(18), entity -> entity != this && entity.isAlive() && entity.getVehicle() != this);
                who = near.isEmpty() ? null : near.get(random.nextInt(near.size()));
            }
            entityData.set(LOOK, who == null ? -1 : who.getId());
        }
        if (entityData.get(ACT) == 0) {
            // Давно стоит боком к хозяину - переступает и поворачивается.
            Vec3 to = owner.position().subtract(position());
            float off = Mth.wrapDegrees((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90 - getYRot());
            if (Math.abs(off) > 75) {
                turnTo(getYRot() + off, 2.2F);
            }
            if (--actWait <= 0) {
                actWait = 70 + random.nextInt(140);
                act(1 + random.nextInt(DragonMotion.TALK - 1)); // говорит он по своему таймеру
            }
        }
    }

    private void act(int what) {
        entityData.set(ACT, what);
        actLeft = DragonMotion.ACT_TICKS[what];
        switch (what) {
            case DragonMotion.STRETCH, DragonMotion.YAWN -> voice(NoxSounds.STRETCH, 0.9F);
            case DragonMotion.SHAKE -> voice(NoxSounds.SHAKE, 0.9F);
            case DragonMotion.SNORT -> {
                voice(NoxSounds.SNORT, 1);
                show(DragonNetwork.FX_SNORT, position(), Vec3.ZERO, 1);
            }
            case DragonMotion.TALK -> voice(NoxSounds.TALK, 1);
            case DragonMotion.PREEN -> voice(NoxSounds.CHATTER, 0.7F);
            case DragonMotion.TAIL -> voice(NoxSounds.GROWL, 0.7F);
            case DragonMotion.SNIFF -> voice(NoxSounds.GROWL, 0.6F);
            default -> { }
        }
    }

    @Nullable
    private LivingEntity choosePrey(Player owner) {
        if (isPrey(prey, owner)) {
            blind = hasLineOfSight(prey) ? 0 : blind + 1;
            if (blind < 60) {
                return prey;
            }
        }
        blind = 0;
        if (isPrey(owner.getLastHurtByMob(), owner) && hasLineOfSight(owner.getLastHurtByMob())) {
            return owner.getLastHurtByMob();
        }
        // Кого бьёт хозяин, того бьёт и дракон, но только монстров.
        return isPrey(owner.getLastHurtMob(), owner) && owner.getLastHurtMob() instanceof Enemy && hasLineOfSight(owner.getLastHurtMob()) ? owner.getLastHurtMob() : null;
    }

    private boolean isPrey(@Nullable LivingEntity entity, Player owner) {
        return entity != null && entity.isAlive() && entity.level() == level() && canHit(entity)
                && entity.distanceToSqr(owner) < DragonTuning.GUARD_RANGE * DragonTuning.GUARD_RANGE;
    }

    private void fight(LivingEntity target) {
        // Висит чуть в стороне и жжёт.
        Vec3 away = Calls.flat(position().subtract(target.position()));
        Vec3 spot = target.position().add(away.scale(13 * ratio())).add(0, 5, 0);
        flyTo(new Vec3(spot.x, Math.max(spot.y, ground(spot.x, spot.z).y + 3), spot.z), 1.5, target.position());
        double distance = Math.sqrt(distanceToSqr(target));
        boolean breathing = entityData.get(BREATHING);
        boolean ready = distance < DragonTuning.FIGHT_RANGE && hasLineOfSight(target);
        entityData.set(BREATHING, ready && entityData.get(FUEL) > (breathing ? 2 : 50));
        // Окружили или враг живучий - бьёт током.
        if (entityData.get(EMP_WAIT) == 0 && distance < DragonTuning.EMP_RADIUS - 1
                && (target.getMaxHealth() > 60 || around(position(), DragonTuning.EMP_RADIUS - 2).stream().filter(Enemy.class::isInstance).count() > 2)) {
            shock();
        }
    }

    // ---------- Способности ----------

    void order(ServerPlayer rider, int order) {
        if (!sealed()) {
            return;
        }
        if (isResting()) {
            rise();
            if (order == DragonNetwork.SLAM) {
                return;
            }
        }
        switch (order) {
            case DragonNetwork.FIRE_ON -> {
                if (entityData.get(FUEL) > 25 && !entityData.get(BREATHING)) {
                    entityData.set(BREATHING, true);
                }
            }
            case DragonNetwork.FIRE_OFF -> entityData.set(BREATHING, false);
            case DragonNetwork.EMP -> {
                if (entityData.get(EMP_WAIT) == 0 && !entityData.get(SLAMMING)) {
                    shock();
                }
            }
            case DragonNetwork.ROAR -> {
                if (entityData.get(ROAR_WAIT) == 0) {
                    roar();
                }
            }
            case DragonNetwork.SLAM -> {
                if (entityData.get(SLAM_WAIT) > 0 || entityData.get(SLAMMING)) {
                    return;
                }
                if (nearGround()) {
                    rider.displayClientMessage(Component.translatable("phone.dragonphone.slam_low"), true);
                    return;
                }
                entityData.set(SLAMMING, true);
                entityData.set(BREATHING, false);
                slamAge = 0;
                fallFrom = getY();
                voice(NoxSounds.SCREECH, 1);
            }
            default -> { }
        }
    }

    /** Свои не страдают: хозяин, всадники, питомцы и те, кого хозяину бить нельзя. */
    private boolean canHit(LivingEntity target) {
        if (target == this || !target.isAlive() || target.isSpectator() || isOwner(target) || target.getVehicle() == this || target instanceof Nox) {
            return false;
        }
        if (target instanceof OwnableEntity pet && pet.getOwnerUUID() != null && pet.getOwnerUUID().equals(entityData.get(OWNER).orElse(null))) {
            return false;
        }
        Player owner = owner();
        return !(target instanceof Player other) || owner != null && !other.isCreative() && owner.canHarmPlayer(other);
    }

    private DamageSource blame() {
        Player owner = owner();
        return owner != null ? damageSources().playerAttack(owner) : damageSources().mobAttack(this);
    }

    private List<LivingEntity> around(Vec3 at, double r) {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(at.x - r, at.y - r, at.z - r, at.x + r, at.y + r, at.z + r),
                entity -> canHit(entity) && entity.distanceToSqr(at) < r * r);
    }

    /** Точка, в которую целится всадник или на которую смотрит дракон. */
    public Vec3 aim(float partialTick) {
        LivingEntity rider = getControllingPassenger();
        if (rider != null) {
            Vec3 eye = rider.getEyePosition(partialTick);
            Vec3 end = reach(eye, rider.getViewVector(partialTick), DragonTuning.BEAM_RANGE);
            HitResult hit = level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, rider));
            // Слишком близкая точка выворачивала бы шею.
            return hit.getLocation().distanceToSqr(eye) < 144 ? eye.add(rider.getViewVector(partialTick).scale(12)) : hit.getLocation();
        }
        Entity target = level().getEntity(entityData.get(TARGET));
        if (target != null) {
            return target.getPosition(partialTick).add(0, target.getBbHeight() * 0.6, 0);
        }
        return position().add(Vec3.directionFromRotation(0, getYRot()).scale(20)).add(0, 4, 0);
    }

    /**
     * Конец отрезка длиной до range. На краю загруженного мира обрывается: проверка луча в пустых чанках
     * заставила бы сервер строить новый мир прямо во время выстрела.
     */
    private Vec3 reach(Vec3 from, Vec3 dir, double range) {
        if (level().isClientSide) {
            return from.add(dir.scale(range)); // за краем прорисовки луч уходит вдаль
        }
        double far = 0;
        while (far < range) {
            double next = Math.min(range, far + 8);
            if (!level().getChunkSource().hasChunk(Mth.floor((from.x + dir.x * next) / 16), Mth.floor((from.z + dir.z * next) / 16))) {
                break;
            }
            far = next;
        }
        return from.add(dir.scale(Math.max(far, 1)));
    }

    /** Откуда бьёт огонь на сервере: примерно перед мордой. */
    private Vec3 muzzle() {
        return position().add(Vec3.directionFromRotation(0, getYRot()).scale(7 * ratio())).add(0, (nearGround() ? 5.4 : 3.9) * ratio(), 0);
    }

    // ---------- Плазменный луч НОКС-9 ----------

    /** Луч уже бьёт, а не заряжается. */
    private boolean firing() {
        return entityData.get(BREATHING) && beamAge >= Melt.CHARGE;
    }

    /** Мощность 0..1. Пока луч гаснет, помнит последнюю. */
    public float beamPower(float partialTick) {
        return firing() ? Melt.power(beamAge - 1 + partialTick) : beamLeft > 0 ? beamLast : 0;
    }

    /** Гига-луч 0..1, тоже помнит последнее, пока гаснет. */
    public float beamGiant(float partialTick) {
        return firing() ? Melt.giant(beamAge - 1 + partialTick) : beamLeft > 0 ? giantLast : 0;
    }

    /** Зарядка 0..1, на выстреле снова 0. */
    public float charging(float partialTick) {
        return entityData.get(BREATHING) && beamAge > 0 && beamAge < Melt.CHARGE ? Mth.clamp((beamAge - 1 + partialTick) / Melt.CHARGE, 0, 1) : 0;
    }

    /** 1 = луч горит, дальше гаснет до 0. */
    public float beamFade(float partialTick) {
        return firing() ? Math.min(1, (beamAge - Melt.CHARGE + partialTick) / 2) : Math.max(0, (beamLeft - partialTick) / Melt.FADE);
    }

    /** Первое препятствие на пути луча из пасти. */
    public BlockHitResult beamHit(Vec3 from, float partialTick) {
        Vec3 dir = aim(partialTick).subtract(from).normalize();
        return level().clip(new ClipContext(from, reach(from, dir, DragonTuning.BEAM_RANGE), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
    }

    private void beam() {
        beamAge++;
        if (beamAge == 1) {
            sound(NoxSounds.CHARGE.get(), 1, 1);
            stage = 0;
        }
        if (beamAge < Melt.CHARGE) {
            return;
        }
        Vec3 from = muzzle();
        if (beamAge == Melt.CHARGE) {
            sound(NoxSounds.FIRE.get(), 1, 1);
            show(DragonNetwork.FX_FIRE, from, Vec3.ZERO, 3.2F);
        }
        float power = Melt.power(beamAge);
        if (Melt.stage(power) > stage) { // следующая ступень накала
            stage = Melt.stage(power);
            sound(NoxSounds.SURGE.get(), 0.7F + 0.075F * stage, 0.8F + 0.1F * stage);
            show(DragonNetwork.FX_SURGE, from, Vec3.ZERO, stage);
        }
        if (beamAge == Melt.GIANT_FROM) {
            sound(NoxSounds.SURGE.get(), 1, 0.6F);
            sound(NoxSounds.ROAR.get(), 1, 0.8F);
            show(DragonNetwork.FX_SURGE, from, Vec3.ZERO, 7);
        }
        BlockHitResult hit = beamHit(from, 1);
        if (hit.getType() == HitResult.Type.MISS && getControllingPassenger() != null) {
            openWay(from, hit.getLocation());
        }
        if (beamAge % 5 == 0) {
            cut(from, hit.getLocation(), power, Melt.width(power, Melt.giant(beamAge)));
        }
        ServerPlayer rider = getControllingPassenger() instanceof ServerPlayer player ? player : null;
        burner.burn(this, rider, from, hit.getLocation(), hit.getType() != HitResult.Type.MISS, power, Melt.giant(beamAge), beamAge);
    }

    /** Луч дошёл до края загруженного мира: просим подгрузить следующие чанки на его пути, без остановки игры. */
    private void openWay(Vec3 from, Vec3 end) {
        Vec3 dir = end.subtract(from).normalize();
        double far = end.subtract(from).length();
        for (int i = 1; i <= 4 && far + i * 12 < DragonTuning.BEAM_RANGE; i++) {
            Vec3 at = end.add(dir.scale(i * 12));
            if (at.y < level().getMinBuildHeight() || at.y > level().getMaxBuildHeight()) {
                return; // в небе и под миром ломать нечего
            }
            ChunkPos chunk = new ChunkPos(Mth.floor(at.x / 16), Mth.floor(at.z / 16));
            ((ServerLevel) level()).getChunkSource().addRegionTicket(BEAM_WAY, chunk, 0, chunk);
        }
    }

    /** Кнопку отпустили или запас кончился. */
    private void endBeam() {
        if (beamAge >= Melt.CHARGE) {
            sound(NoxSounds.FADE.get(), 1, 1);
            if (Melt.power(beamAge) >= Melt.OVERLOAD && mode != Mode.LEAVE) {
                overload();
            }
        }
        beamAge = 0;
    }

    /** Луч дошёл до предела: прожжённый туннель взрывается. */
    private void overload() {
        Vec3 from = muzzle();
        ServerPlayer rider = getControllingPassenger() instanceof ServerPlayer player ? player : null;
        Vec3 at = burner.burst(this, rider, from);
        if (at == null) {
            return;
        }
        sound(at, NoxSounds.OVERLOAD.get(), 1, 1);
        show(DragonNetwork.FX_BURST, at, from.subtract(at).normalize(), 14);
        for (LivingEntity target : around(at, 13)) {
            Vec3 away = target.position().subtract(at).normalize();
            target.invulnerableTime = 0;
            target.hurt(blame(), DragonTuning.BURST_DAMAGE);
            target.setDeltaMovement(away.x * 1.4, 0.9, away.z * 1.4);
            target.hurtMarked = true;
            target.igniteForSeconds(8);
        }
    }

    /** Урон всем на линии. Чем мощнее луч, тем он шире и больнее. */
    private void cut(Vec3 from, Vec3 to, float power, float wide) {
        Vec3 way = to.subtract(from);
        double length = way.length();
        Vec3 dir = way.normalize();
        // Ищем цели кусками по 32 блока вдоль луча. Стены проверять не надо: луч сам кончается на первой.
        Set<LivingEntity> line = new LinkedHashSet<>();
        for (double s = 0; s < length + 2; s += 32) {
            line.addAll(level().getEntitiesOfClass(LivingEntity.class, new AABB(from.add(dir.scale(s)), from.add(dir.scale(Math.min(length + 2, s + 32)))).inflate(wide + 3), this::canHit));
        }
        for (LivingEntity target : line) {
            Vec3 at = target.position().add(0, target.getBbHeight() / 2, 0).subtract(from);
            double along = at.dot(dir);
            if (along > -1 && along < length + 2 && at.subtract(dir.scale(along)).length() < Math.min(wide, 1.5 + Math.max(0, along) * 0.5) + 0.8 + target.getBbWidth() / 2) {
                target.invulnerableTime = 0; // бьёт часто и понемногу
                target.hurt(blame(), Mth.lerp(power * power, DragonTuning.BEAM_DAMAGE, DragonTuning.BEAM_DAMAGE_MAX));
                target.setDeltaMovement(target.getDeltaMovement().add(dir.scale(0.12 + 0.3 * power)).add(0, 0.06, 0));
                target.hurtMarked = true;
                target.igniteForSeconds(5);
            }
        }
    }

    /** Отсчёт луча и его угасания на клиенте. */
    private void beamClock(boolean breath) {
        if (breath) {
            beamAge++;
            beamLeft = 0;
            return;
        }
        if (beamAge >= Melt.CHARGE) {
            beamLast = Melt.power(beamAge);
            giantLast = Melt.giant(beamAge);
            beamLeft = Melt.FADE + 1;
        }
        beamAge = 0;
        if (beamLeft > 0) {
            beamLeft--;
        }
    }

    // ---------- Электрошок ----------

    private void shock() {
        entityData.set(EMP_WAIT, DragonTuning.EMP_COOLDOWN);
        entityData.set(EMP, EMP_TOTAL);
        entityData.set(ACT, 0);
        held.clear();
        voice(NoxSounds.EMP_CHARGE, 1);
    }

    /** Середина ауры, в блоках. */
    public Vec3 core(float partialTick) {
        return getPosition(partialTick).add(0, 2.4 * ratio(), 0);
    }

    /** Заряд перед разрядом 0..1. */
    public float shockCharge(float partialTick) {
        float age = EMP_TOTAL - entityData.get(EMP) + partialTick;
        return entityData.get(EMP) > 0 && age < DragonTuning.EMP_CHARGE ? age / DragonTuning.EMP_CHARGE : 0;
    }

    /** Сила ауры 0..1: вспыхивает сразу, в конце гаснет. */
    public float field(float partialTick) {
        float left = entityData.get(EMP) - partialTick;
        return entityData.get(EMP) <= 0 || left > DragonTuning.EMP_FIELD ? 0 : Mth.clamp(left / 14, 0, 1);
    }

    /** Радиус ауры: купол раскрывается за полсекунды. */
    public float fieldRadius(float partialTick) {
        float age = Mth.clamp((DragonTuning.EMP_FIELD - entityData.get(EMP) + partialTick) / 10, 0, 1);
        return (float) DragonTuning.EMP_RADIUS * (1 - (1 - age) * (1 - age) * (1 - age));
    }

    private void shockTick() {
        int left = entityData.get(EMP);
        if (left <= 0) {
            return;
        }
        entityData.set(EMP, left - 1);
        int age = EMP_TOTAL - left - DragonTuning.EMP_CHARGE;
        if (age < 0) {
            return;
        }
        if (age == 0) {
            voice(NoxSounds.EMP, 1);
            show(DragonNetwork.FX_EMP, core(1), Vec3.ZERO, (float) DragonTuning.EMP_RADIUS);
        }
        boolean ridden = getControllingPassenger() != null;
        List<Integer> caught = new ArrayList<>();
        for (LivingEntity target : around(core(1), fieldRadius(1))) {
            // Без всадника бьёт только врагов, верхом - всё живое.
            if (!(target instanceof Enemy) && target != prey && (!ridden || DragonTuning.EMP_SPARES_PEACEFUL && !(target instanceof Player))) {
                continue;
            }
            hold(target);
            caught.add(target.getId());
            boolean last = left <= 8;
            if ((age + target.getId()) % 8 == 0 || last) {
                float whole = target.getMaxHealth();
                target.invulnerableTime = 0;
                target.hurt(blame(), last ? whole + 20 : Math.max(DragonTuning.EMP_DAMAGE, whole * DragonTuning.EMP_PART));
                if (random.nextInt(3) == 0) {
                    sound(target.position(), NoxSounds.ZAP.get(), 0.7F, 0.85F + random.nextFloat() * 0.35F);
                }
            }
        }
        held.keySet().retainAll(caught);
        if (age % 3 == 0 && !caught.isEmpty()) {
            PacketDistributor.sendToPlayersTrackingEntity(this, new DragonNetwork.Shocked(getId(), caught));
        }
    }

    /** Ток поднимает над землёй, трясёт и не даёт ни ходить, ни драться. */
    private void hold(LivingEntity target) {
        double home = held.computeIfAbsent(target.getId(), id -> target.getY() + 1.3);
        double up = Mth.clamp((home - target.getY()) * 0.2, -0.3, 0.3) + (target.isNoGravity() ? 0 : 0.08);
        target.setDeltaMovement((random.nextDouble() - 0.5) * 0.14, up, (random.nextDouble() - 0.5) * 0.14);
        target.hurtMarked = true;
        target.resetFallDistance();
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 25, 9, false, false));
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, 9, false, false));
        if (target instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setTarget(null);
        }
        if (target instanceof Creeper creeper) {
            creeper.setSwellDir(-1);
        }
    }

    /** Рёв: врагов сдувает, они слабеют и забывают, кого били. */
    private void roar() {
        entityData.set(ROAR_WAIT, DragonTuning.ROAR_COOLDOWN);
        entityData.set(ROARING, ROAR_TICKS);
    }

    /** Сначала вдох, через 7 тиков бросок шеи: волна и звук приходят вместе с ним. */
    private void roarOut() {
        voice(NoxSounds.ROAR, 1);
        for (LivingEntity target : around(position(), DragonTuning.ROAR_RADIUS)) {
            if (!(target instanceof Enemy)) {
                continue;
            }
            Vec3 away = Calls.flat(target.position().subtract(position()));
            target.knockback(1.8, -away.x, -away.z);
            target.hurtMarked = true;
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
            if (target instanceof Mob mob) {
                mob.setTarget(null);
            }
        }
        Vec3 to = aim(1).subtract(muzzle());
        show(DragonNetwork.FX_ROAR, muzzle(), to.normalize(), 1);
    }

    private void crash() {
        entityData.set(SLAMMING, false);
        entityData.set(SLAM_WAIT, DragonTuning.SLAM_COOLDOWN);
        for (LivingEntity target : around(position(), DragonTuning.SLAM_RADIUS)) {
            double close = 1 - Math.sqrt(target.distanceToSqr(this)) / DragonTuning.SLAM_RADIUS * 0.6;
            target.invulnerableTime = 0;
            target.hurt(blame(), (float) (DragonTuning.SLAM_DAMAGE * close));
            Vec3 away = Calls.flat(target.position().subtract(position()));
            target.setDeltaMovement(away.x * 1.7 * close, 1.2 * close, away.z * 1.7 * close);
            target.hurtMarked = true;
            target.igniteForSeconds(4);
        }
        double fell = Math.max(0, fallFrom - getY());
        double radius = Mth.clamp(DragonTuning.CRATER_MIN + fell / 9, DragonTuning.CRATER_MIN, DragonTuning.CRATER_MAX);
        show(DragonNetwork.FX_IMPACT, position(), Vec3.ZERO, (float) radius);
        voice(NoxSounds.BLAST, 1);
        voice(NoxSounds.CRUMBLE, 1);
        if (!isInWater()) {
            crater = new Crater((ServerLevel) level(), position(), radius);
        }
    }

    void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
        level().playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    private void show(int what, Vec3 a, Vec3 b, float size) {
        PacketDistributor.sendToPlayersTrackingEntity(this, new DragonNetwork.Shown(what, getId(), a.toVector3f(), b.toVector3f(), size));
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY() + 3, getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    // ---------- Каждый тик ----------

    @Override
    public void tick() {
        super.tick();
        lying += ((isResting() ? 1 : 0) - lying) * 0.12F;
        boardTick();
        if (level().isClientSide) {
            animate();
        } else {
            serverTick();
        }
    }

    private void serverTick() {
        if (owner() instanceof ServerPlayer player) {
            lonely = 0;
            Calls.keep(player, this);
        } else if (++lonely > 40) {
            discard(); // хозяин вышел или ушёл в другой мир
            return;
        }
        countDown(EMP_WAIT);
        countDown(ROAR_WAIT);
        countDown(SLAM_WAIT);
        countDown(ROARING);
        shockTick();
        if (entityData.get(ACT) > 0 && --actLeft <= 0) {
            entityData.set(ACT, 0);
        }
        if (isVehicle()) {
            hop = false;
            calm = 0;
            if (entityData.get(ACT) != DragonMotion.TALK) {
                entityData.set(ACT, 0);
            }
        }
        // Пробует говорить: и на земле, и в полёте, и лёжа.
        if (--talkWait <= 0) {
            talkWait = 420 + random.nextInt(700);
            if (!isAsleep() && !entityData.get(BREATHING) && !entityData.get(SLAMMING) && entityData.get(ACT) == 0 && entityData.get(EMP) == 0 && mode == Mode.GUARD) {
                act(DragonMotion.TALK);
            }
        }
        if (crater != null && crater.tick(this, burner, getControllingPassenger() instanceof ServerPlayer player ? player : null)) {
            crater = null;
        }
        if (entityData.get(ROARING) == ROAR_TICKS - 8) {
            roarOut();
        }
        float fuel = entityData.get(FUEL);
        if (entityData.get(BREATHING)) {
            fuel -= DragonTuning.BEAM_USE;
            beam();
            if (fuel <= 0) {
                entityData.set(BREATHING, false);
            }
        } else {
            fuel += DragonTuning.FUEL_BACK;
            endBeam();
        }
        burner.cool();
        entityData.set(FUEL, Mth.clamp(fuel, 0, DragonTuning.FUEL_MAX));
        if (entityData.get(SLAMMING)) {
            slamAge++;
            boolean landed = slamAge > DragonTuning.SLAM_WINDUP && !level().noCollision(this, getBoundingBox().move(0, -0.6, 0));
            if (landed || slamAge > DragonTuning.SLAM_WINDUP && isInWater()) {
                crash();
            } else if (slamAge > 120) {
                entityData.set(SLAMMING, false); // под нами пустота
                entityData.set(SLAM_WAIT, DragonTuning.SLAM_COOLDOWN);
            }
        }
        if (isAsleep()) {
            if (tickCount % 78 == 0) { // дышит во сне
                sound(NoxSounds.BREATH.get(), 0.8F, 0.92F + random.nextFloat() * 0.12F);
                show(DragonNetwork.FX_SNORT, position(), Vec3.ZERO, 0.35F);
            }
        } else if (random.nextInt(170) == 0) {
            sound(random.nextInt(3) == 0 ? NoxSounds.GROWL.get() : NoxSounds.CHATTER.get(), 0.8F, 0.85F + random.nextFloat() * 0.3F);
        }
        if (tickCount % 40 == 0) {
            heal(isAsleep() ? 6 : 1); // во сне чинится быстрее
        }
    }

    private void countDown(EntityDataAccessor<Integer> timer) {
        int left = entityData.get(timer);
        if (left > 0) {
            entityData.set(timer, left - 1);
        }
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || isOwner(source.getEntity()) || mode == Mode.LEAVE || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_DROWNING)
                || source.is(DamageTypeTags.IS_LIGHTNING);
    }

    /** Дракон не умирает: на последнем издыхании улетает лечиться. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && amount >= getHealth() - 1 && !isInvulnerableTo(source)
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (owner() instanceof ServerPlayer player) {
                Calls.tired(player);
            }
            setHealth(1);
            leave();
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public void checkDespawn() {}

    // ---------- Анимация, только клиент ----------

    private void animate() {
        Vec3 moved = new Vec3(getX() - xo, getY() - yo, getZ() - zo);
        boolean slam = entityData.get(SLAMMING);
        boolean breath = entityData.get(BREATHING);
        motion.bulk = ratio();
        motion.speed = Math.sqrt(moved.x * moved.x + moved.z * moved.z);
        motion.rise = moved.y;
        settle = slamClock > DragonTuning.SLAM_WINDUP && !slam ? 34 : Math.max(0, settle - 1);
        slamClock = slam ? slamClock + 1 : 0;
        motion.air = settle == 0 && (!nearGround() || moved.y > 0.15);
        motion.slamAge = slamClock;
        motion.settle = settle;
        motion.rest = entityData.get(REST);
        motion.act = entityData.get(ACT);
        motion.shock = entityData.get(EMP) <= 0 ? 0 : EMP_TOTAL - entityData.get(EMP) + 1;
        motion.pain = hurtTime > 7;
        motion.slam = slam;
        motion.turn = Mth.wrapDegrees(getYRot() - yRotO);

        // Голова смотрит туда, куда целится.
        Vec3 to = aim(1).subtract(position().add(0, 4.5 * ratio(), 0));
        float yaw = Mth.wrapDegrees((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90 - getYRot());
        float pitch = (float) (-Mth.atan2(to.y, Math.sqrt(to.x * to.x + to.z * to.z)) * Mth.RAD_TO_DEG);
        if (!breath && getControllingPassenger() == null && entityData.get(TARGET) < 0) {
            // Без дела осматривается по сторонам.
            Entity seen = level().getEntity(entityData.get(LOOK));
            if (seen != null && !isResting()) {
                Vec3 at = seen.getEyePosition(1).subtract(position().add(0, 4.5 * ratio(), 0));
                yaw = Mth.clamp(Mth.wrapDegrees((float) (Mth.atan2(at.z, at.x) * Mth.RAD_TO_DEG) - 90 - getYRot()), -75, 75);
                pitch = (float) (-Mth.atan2(at.y, Math.max(3, Math.sqrt(at.x * at.x + at.z * at.z))) * Mth.RAD_TO_DEG) * 0.8F;
            }
            yaw += (seen == null ? 26 : 5) * Mth.sin(tickCount * 0.023F) * Mth.sin(tickCount * 0.011F + getId());
            pitch += 9 * Mth.sin(tickCount * 0.017F + 2);
        }
        motion.aimYaw = -yaw;
        motion.aimPitch = pitch;

        int roaring = entityData.get(ROARING);
        roarAge = roaring <= 0 ? -1 : roarAge < 0 ? 0 : roarAge + 1;
        motion.roar = roarAge;
        beamClock(breath);
        motion.breath = breath;
        motion.beamAge = beamAge;
        motion.tick();

        if (motion.slapped) {
            Vec3 tail = position().add(point(0, 0, 62));
            level().playLocalSound(tail.x, tail.y, tail.z, NoxSounds.STEP.get(), SoundSource.PLAYERS, 1, 0.75F, false);
        }
        if (motion.snapped) {
            level().playLocalSound(getX(), getY() + 5, getZ(), NoxSounds.CLANG.get(), SoundSource.PLAYERS, 0.35F, 1.5F + random.nextFloat() * 0.3F, false);
        }
        if (motion.flapped) {
            level().playLocalSound(getX(), getY() + 4, getZ(), NoxSounds.FLAP.get(), SoundSource.PLAYERS, 0.9F, 0.92F + random.nextFloat() * 0.1F, false);
        }
        for (int i = 0; i < 4; i++) {
            if ((motion.landed >> i & 1) != 0) { // каждая лапа звучит там, где встала
                Vec3 foot = foot(i);
                level().playLocalSound(foot.x, foot.y, foot.z, NoxSounds.STEP.get(), SoundSource.PLAYERS, motion.act == DragonMotion.DIG ? 0.5F : i < 2 ? 0.75F : 0.95F,
                        0.88F + random.nextFloat() * 0.2F, false);
                if (motion.act == DragonMotion.DIG) {
                    level().playLocalSound(foot.x, foot.y, foot.z, NoxSounds.SCRAPE.get(), SoundSource.PLAYERS, 0.8F, 0.9F + random.nextFloat() * 0.2F, false);
                }
            }
        }
    }

    /** Где стоит лапа: 0 и 1 передние, 2 и 3 задние, чётная справа. */
    public Vec3 foot(int leg) {
        return position().add(point((leg % 2 == 0 ? 1 : -1) * (leg < 2 ? 19 : 9.5F), 0, leg < 2 ? -14 : 8));
    }

    /** Какие лапы только что коснулись земли. Читается один раз. */
    public int landedFeet() {
        int feet = motion.landed;
        motion.landed = 0;
        return feet;
    }

    /** Дракон падает метеором 0..1. */
    public float falling(float partialTick) {
        return slamClock <= DragonTuning.SLAM_WINDUP ? 0 : Mth.clamp((slamClock - DragonTuning.SLAM_WINDUP + partialTick) / 6, 0, 1);
    }

    public boolean isDigging() {
        return motion.act == DragonMotion.DIG;
    }

    public boolean slapped() {
        return motion.slapped;
    }

    /** Скорость и полёт для свиста ветра. */
    public float windy() {
        return motion.air ? (float) Mth.clamp((Math.hypot(motion.speed, motion.rise) - 0.9) / 2.2, 0, 1) : 0;
    }

    /** Пар из сопел после выстрела 0..1. */
    public float venting() {
        return motion.venting();
    }

    /** Точка модели в мире относительно ног, координаты в пикселях модели. */
    public Vec3 point(float x, float y, float z) {
        float k = bulk() / 16;
        return new Vec3(x * k, -y * k, -z * k).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** Пасть относительно ног дракона, в блоках. Из пикселей модели в мир: так же, как рисует NoxRenderer. */
    public Vec3 mouth(float partialTick) {
        DragonPose pose = pose(partialTick);
        float[] m = CyberGeometry.mouth(pose);
        float k = bulk() / 16;
        return new Vec3(m[0] * k, -m[1] * k, -m[2] * k).yRot(-Mth.rotLerp(partialTick, yRotO, getYRot()) * Mth.DEG_TO_RAD);
    }

    public boolean isBreathing() {
        return entityData.get(BREATHING);
    }

    public DragonPose pose(float partialTick) {
        return motion.pose(tickCount + partialTick, partialTick);
    }

    public float fuel() {
        return entityData.get(FUEL) / DragonTuning.FUEL_MAX;
    }

    public int waitFor(int order) {
        return entityData.get(order == DragonNetwork.EMP ? EMP_WAIT : order == DragonNetwork.ROAR ? ROAR_WAIT : SLAM_WAIT);
    }
}
