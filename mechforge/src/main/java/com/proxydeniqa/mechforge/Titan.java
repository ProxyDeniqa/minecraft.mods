package com.proxydeniqa.mechforge;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

/**
 * Дикий титан: тот же робот из случайных деталей, но без пилота, управляет собой сам.
 * Что делать в бою, выбирает Titans.choose, здесь ходьба, прицел, пролом стен и гибель.
 */
public class Titan extends Mech implements Enemy {
    private static final EntityDataAccessor<Boolean> LORD = SynchedEntityData.defineId(Titan.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> AWAKE = SynchedEntityData.defineId(Titan.class, EntityDataSerializers.BOOLEAN);

    /** Фаза хозяина логова: 1, 2, 3. */
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(Titan.class, EntityDataSerializers.INT);

    /** Середина логова. У бродячего нет. */
    @Nullable
    private BlockPos home;
    @Nullable
    private LivingEntity quarry;
    /** Куда целится: доходит до цели не сразу, поэтому от удара можно уйти. */
    private Vec3 aim = Vec3.ZERO;
    /** В какую часть чужого робота целит, -2 = в середину. */
    private int focus = -2;
    private int act;
    private int actLeft;
    private int rest = 30;
    private Vec3 roam = Vec3.ZERO;
    private int roamLeft;
    /** Толчок от чужого удара: робота с пилотом сдвигает его клиент, титана - сервер. */
    private Vec3 pushed = Vec3.ZERO;
    /** Сколько тиков подряд никого не видел. */
    private int bored;
    private int stuckFor;
    private int crushWait;
    private int fallen;
    /** Меняет фазу: сколько тиков осталось. */
    private int turning;
    /** Что ещё отвалится в этой смене фазы. */
    private int[] sheds = {};
    private final Random dice = new Random();
    private final ServerBossEvent bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6);

    public Titan(EntityType<? extends Titan> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LORD, false);
        builder.define(AWAKE, false);
        builder.define(PHASE, 1);
    }

    /** Собирает титана. home - середина логова, null = бродячий. */
    void wake(Build build, boolean lord, @Nullable BlockPos home) {
        entityData.set(LORD, lord);
        entityData.set(AWAKE, !lord);
        this.home = home;
        setBuild(build);
        setHealth(getMaxHealth());
        wear(1, false, build.energy());
        Component name = Component.translatable("titan.mechforge." + dice.nextInt(Titans.NAMES));
        Build.Look look = build.look();
        setCustomName(look == null || look == Build.Look.RUST ? name : Component.translatable("titan.mechforge.clan." + look.name().toLowerCase(java.util.Locale.ROOT), name));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Lord", lord());
        tag.putInt("Phase", phase());
        if (home != null) {
            tag.putLong("Home", home.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(LORD, tag.getBoolean("Lord")); // раньше остального: от этого зависит прочность
        entityData.set(PHASE, Mth.clamp(tag.getInt("Phase"), 1, 3));
        super.readAdditionalSaveData(tag);
        paintBar();
        home = tag.contains("Home") ? BlockPos.of(tag.getLong("Home")) : null;
        entityData.set(AWAKE, !lord());
    }

    public boolean lord() {
        return entityData.get(LORD);
    }

    public boolean isAwake() {
        return entityData.get(AWAKE);
    }

    // ---------- Три фазы хозяина логова: числа и порядок в Titans ----------

    public int phase() {
        return entityData.get(PHASE);
    }

    @Override
    float fury() {
        return (phase() - 1) / 2F;
    }

    /** Один удар не проскочит фазу: на её границе прочность останавливается. */
    @Override
    public void setHealth(float health) {
        if (level() instanceof ServerLevel && lord() && tickCount > 0 && !isBroken() && !isDoomed() && phase() < 3) {
            float gate = Titans.gate(phase()) * getMaxHealth();
            if (health < gate * 0.999F) {
                super.setHealth(gate);
                if (turning == 0) {
                    turn();
                }
                return;
            }
        }
        super.setHealth(health);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return super.isInvulnerableTo(source) || turning > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    /** Начало новой фазы: замирает, раскаляется, скоро посыплются детали. */
    private void turn() {
        entityData.set(PHASE, phase() + 1);
        turning = MechTuning.PHASE_TIME;
        int whole = 0;
        for (int limb = 0; limb < Limbs.COUNT; limb++) {
            whole |= whole(limb) ? 1 << limb : 0;
        }
        sheds = Titans.sheds(phase(), whole);
        calm();
        act = Titans.REST;
        actLeft = 0;
        paintBar();
        sound(MechSounds.SURGE, 1, 0.6F);
    }

    /** Каждый тик смены фазы: детали отлетают по одной, в конце взрыв отбрасывает всех рядом. */
    private void turning() {
        turning--;
        press(false, false);
        int age = MechTuning.PHASE_TIME - turning;
        if (age % 9 == 0 && age / 9 <= sheds.length) {
            int limb = sheds[age / 9 - 1];
            if (whole(limb)) {
                shed(limb, new Vec3(random(1), 0, random(1)));
            }
        }
        if (age == 36) {
            setBuild(own().painted(2, Titans.glow(phase(), own().neon())));
            shout();
        }
        if (turning == 0) {
            show(MechNetwork.FX_PHASE, position(), new Vec3(0, 1, 0), phase());
            sound(MechSounds.BOOM, 1, 0.8F);
            for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7, 3, 7), this::canHit)) {
                push(target, target.position().subtract(position()).multiply(1, 0, 1).normalize().scale(1.6), 0.5);
            }
            rest = 14;
        }
    }

    private void paintBar() {
        bar.setColor(phase() == 1 ? BossEvent.BossBarColor.RED : phase() == 2 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.WHITE);
    }

    // ---------- Чем отличается от робота с пилотом ----------    // ---------- Чем отличается от робота с пилотом ----------

    @Override
    boolean driven() {
        return isAwake() && !isBroken();
    }

    @Override
    boolean gazes() {
        return isAwake() && !isBroken();
    }

    @Override
    float toughness() {
        return lord() ? MechTuning.LORD_HEALTH : MechTuning.ROAMER_HEALTH;
    }

    @Override
    float might() {
        return lord() ? MechTuning.LORD_MIGHT : MechTuning.ROAMER_MIGHT;
    }

    @Override
    float limbHealth() {
        return build().health() * MechTuning.TITAN_LIMBS;
    }

    @Override
    Vec3 look() {
        return aim.lengthSqr() < 0.5 ? Vec3.directionFromRotation(0, getYRot()) : aim;
    }

    @Override
    Vec3 gaze(float partialTick) {
        return level().isClientSide ? getViewVector(partialTick) : look();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return false;
    }

    /** Бьёт игроков и роботов с пилотом. Своих, мобов и пустых роботов не трогает. */
    @Override
    boolean canHit(LivingEntity target) {
        if (target == this || !target.isAlive() || target.isSpectator() || target instanceof Titan) {
            return false;
        }
        if (target instanceof Player player) {
            return !player.isCreative() && !(player.getVehicle() instanceof Mech cabin && cabin.isInside(player));
        }
        return target instanceof Mech mech ? mech.isVehicle() && !mech.isBroken() : !(target instanceof Enemy) && target == quarry;
    }

    @Override
    void shove(Vec3 to) {
        pushed = pushed.add(to.scale(MechTuning.SHOVE * Mth.clamp(100.0 / build().weight(), 0.5, 1.5) * (lord() ? 0.7 : 1)));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        // Shift + ПКМ: код сборки, как у любого робота. Чинить и заправлять титана нельзя.
        return player.isShiftKeyDown() ? super.mobInteract(player, hand) : InteractionResult.PASS;
    }

    /** Бродячий в файл мира не пишется: ушли далеко - пропал. Хозяин логова остаётся. */
    @Override
    public boolean shouldBeSaved() {
        return (home != null || lord()) && super.shouldBeSaved(); // босс из портала дома не имеет, но пропадать не должен
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, phase() == 3 ? amount * MechTuning.PHASE_OPEN : amount);
        if (hit && !level().isClientSide) {
            rouse();
            LivingEntity from = target(source.getEntity());
            if (from == null && source.getEntity() instanceof Mob mob && !(mob instanceof Enemy) && !(mob instanceof Mech)) {
                from = mob; // голем напал первым
            }
            if (from != null && (quarry == null || dice.nextInt(4) == 0)) {
                hunt(from);
            }
        }
        return hit;
    }

    // ---------- Цель ----------

    /** По кому бить на самом деле: пилота закрывает его робот. */
    @Nullable
    private LivingEntity target(@Nullable Entity entity) {
        LivingEntity who = entity instanceof Player player && player.getVehicle() instanceof Mech cabin ? cabin : entity instanceof LivingEntity living ? living : null;
        return who != null && canHit(who) ? who : null;
    }

    private void hunt(@Nullable LivingEntity target) {
        setTarget(target);
        // Призрака игра целью не примет: см. Skills.unseen.
        quarry = target != null && getTarget() == target ? target : null;
    }

    private void rouse() {
        if (!isAwake() && !isBroken()) {
            entityData.set(AWAKE, true);
            rest = 45;
            aim = Vec3.directionFromRotation(0, getYRot());
            shout();
        }
    }

    private void seek() {
        double far = lord() && !isAwake() ? MechTuning.TITAN_WAKES : MechTuning.TITAN_SEES;
        LivingEntity best = null;
        double least = far * far;
        for (Player player : level().players()) {
            LivingEntity who = target(player);
            double d = who == null ? 1.0E9 : who.distanceToSqr(this);
            if (d < least && !(who instanceof Mech mech && mech.has(PHANTOM)) && (d < 14 * 14 || sees(who))) {
                least = d;
                best = who;
            }
        }
        if (best != null) {
            rouse();
            hunt(best);
        }
    }

    private boolean sees(LivingEntity who) {
        return level().clip(new ClipContext(chest(), who.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.BLOCK;
    }

    private boolean gone(LivingEntity who) {
        return !canHit(who) || who.isRemoved() || who.level() != level() || who instanceof Mech mech && mech.has(PHANTOM) || who.distanceToSqr(this) > 60 * 60
                || home != null && !home.closerToCenterThan(who.position(), MechTuning.TITAN_LEASH);
    }

    // ---------- Каждый тик ----------

    @Override
    void serverTick() {
        if (isBroken()) {
            super.serverTick();
            collapse();
            return;
        }
        if (level().getDifficulty() == Difficulty.PEACEFUL) {
            hunt(null);
            press(false, false);
            entityData.set(AWAKE, false);
        } else if (turning > 0) {
            turning();
        } else {
            think();
        }
        if (phase() == 3 && isAwake() && quarry != null) {
            charge(1F / MechTuning.PHASE_CHARGE); // раскрытое ядро копит ультимейт само
        }
        super.serverTick();
        spend(-4 / build().thrift()); // мотор титана понемногу восстанавливается сам
        // Взгляд уходит клиентам обычным поворотом головы.
        Vec3 look = look();
        setYHeadRot((float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90);
        setXRot((float) (-Mth.atan2(look.y, Math.sqrt(look.x * look.x + look.z * look.z)) * Mth.RAD_TO_DEG));
        if (lord()) {
            bar.setName(getDisplayName());
            bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
            bar.setVisible(isAwake());
        }
    }

    private void think() {
        if (quarry != null && gone(quarry)) {
            hunt(null);
        }
        if (quarry == null ? tickCount % 10 == 0 : tickCount % 60 == 0) {
            seek();
        }
        bored = quarry == null ? bored + 1 : 0;
        if (!isAwake()) {
            press(false, false);
            return;
        }
        if (quarry == null) {
            idle();
            return;
        }
        if (tickCount % 70 == 0) {
            focus = dice.nextInt(3) == 0 ? -2 : dice.nextInt(Limbs.COUNT);
        }
        Vec3 goal = quarry instanceof Mech mech && focus >= 0 && mech.whole(focus) ? mech.limbAt(focus) : quarry.getBoundingBox().getCenter();
        Vec3 want = goal.subtract(chest());
        if (want.lengthSqr() > 0.01) {
            aim = look().lerp(want.normalize(), act == Titans.GUN ? 0.09 : 0.2).normalize();
        }
        fight();
    }

    /** Без цели: хозяин возвращается домой, чинится и засыпает, бродячий гуляет. */
    private void idle() {
        press(false, false);
        act = Titans.REST;
        actLeft = 0;
        aim = look().lerp(Vec3.directionFromRotation(4, getYRot()), 0.1).normalize();
        if (home != null) {
            if (bored > 100 && tickCount % 20 == 0 && getHealth() < getMaxHealth() * Titans.top(phase())) {
                repair(getMaxHealth() * 0.03F);
            }
            if (bored > 200 && home.closerToCenterThan(position(), 5)) {
                entityData.set(AWAKE, false);
            }
            return;
        }
        if (bored > MechTuning.ROAMER_LIFE && level().getNearestPlayer(this, 70) == null) {
            discard();
            return;
        }
        if (--roamLeft <= 0) {
            roamLeft = 160 + dice.nextInt(240);
            float yaw = dice.nextFloat() * 360;
            // У края мира поворачивает назад.
            roam = dice.nextInt(4) == 0 ? Vec3.ZERO : Wilds.allowed((ServerLevel) level(), getX(), getZ()) ? Vec3.directionFromRotation(0, yaw)
                    : level().getSharedSpawnPos().getCenter().subtract(position()).multiply(1, 0, 1).normalize();
        }
    }

    private double gap() {
        return (getBbWidth() + quarry.getBbWidth()) / 2;
    }

    private double far() {
        return quarry.position().subtract(position()).multiply(1, 0, 1).length();
    }

    @Nullable
    private Build.Arms arms() {
        return whole(Limbs.ARM_RIGHT) || whole(Limbs.ARM_LEFT) ? build().armsPart() : null;
    }

    private void fight() {
        if (actLeft > 0) {
            actLeft--;
            press(act == Titans.ARMS, act == Titans.GUN);
            if (actLeft == 0) {
                rest = Titans.pause(lord(), phase(), dice);
                act = Titans.REST;
            }
            return;
        }
        press(false, false);
        if (--rest > 0 || frozen()) {
            return;
        }
        Build build = build();
        int ready = 0;
        for (int key = 0; key < Skill.KEYS; key++) {
            boolean paid = key == Skill.ULTIMATE ? charged() >= 1 : energy() >= Skill.of(build, key).cost;
            ready |= paid && free(key) && able(key) ? 1 << key : 0;
        }
        Build.Arms arms = arms();
        act = Titans.choose(build, far(), gap(), arms != null, arms == Build.Arms.CANNONS, gunReady(), lashes(), ready, whole(Limbs.LEGS) && nearGround(), phase(), dice);
        actLeft = Titans.hold(build, act, dice);
        if (act == Titans.TAIL) {
            lash();
        } else if (act >= Titans.SKILL) {
            use(act - Titans.SKILL);
        }
    }

    // ---------- Ходьба ----------

    @Override
    Vec3 drift(Vec3 speed) {
        double fall = onGround() ? -0.08 : Math.max(speed.y - MechTuning.GRAVITY, -MechTuning.SINK);
        Vec3 kick = pushed;
        pushed = pushed.scale(0.55);
        if (!driven() || turning > 0) {
            return new Vec3(speed.x * 0.5 + kick.x, fall, speed.z * 0.5 + kick.z);
        }
        Vec3 look = look();
        Vec3 leap = skillMove((float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90, look, speed, fall);
        if (leap != null) {
            return leap;
        }
        Vec3 way = Vec3.ZERO;
        Vec3 face = Vec3.ZERO;
        boolean hurry = false;
        if (quarry != null) {
            Vec3 to = quarry.position().subtract(position()).multiply(1, 0, 1);
            double far = to.length();
            face = to;
            double want = Titans.distance(build(), arms(), gap());
            if (act == Titans.GUN && actLeft > 0) {
                way = Vec3.ZERO; // с лучом стоит, как вкопанный
            } else if (far > want + 1) {
                way = to.scale(1 / Math.max(0.1, far));
                hurry = far > want + 7;
            } else if (far < want * 0.55) {
                way = to.scale(-0.6 / Math.max(0.1, far));
            } else if (want > 9) { // стрелок ходит вокруг
                way = new Vec3(-to.z, 0, to.x).scale((tickCount / 90 % 2 == 0 ? 0.6 : -0.6) / Math.max(0.1, far));
            }
        } else if (home != null) {
            Vec3 to = home.getCenter().subtract(position()).multiply(1, 0, 1);
            way = to.length() < 3 ? Vec3.ZERO : to.normalize().scale(0.8);
            face = way;
        } else {
            way = roam.scale(0.6);
            face = way;
        }
        if (face.lengthSqr() > 0.01) {
            float off = Mth.wrapDegrees((float) (Mth.atan2(face.z, face.x) * Mth.RAD_TO_DEG) - 90 - getYRot());
            turnTo(off, onGround() ? MechTuning.TURN * 0.7F : MechTuning.TURN * 0.3F);
        }
        Build build = build();
        boolean stands = whole(Limbs.LEGS);
        double pace = (hurry && stands ? build.run() * 0.85 : build.walk() * 0.8) * (stands ? 1 : arms() == null ? MechTuning.CRAWL * 0.4 : MechTuning.CRAWL)
                * (isTired() ? MechTuning.EMPTY_PACE : 1) * (hasEffect(MobEffects.MOVEMENT_SLOWDOWN) ? MechTuning.SLOWED : 1) * (isInWater() ? MechTuning.IN_WATER : 1);
        way = way.scale(phase() == 2 ? pace * MechTuning.PHASE_HASTE : pace);
        if (way.lengthSqr() > 0.001 && horizontalCollision) {
            stuckFor++;
            if (--crushWait <= 0 && breakThrough(way.normalize())) {
                crushWait = 7;
            } else if (stuckFor > 12 && onGround() && stands && build.jump() > 0) { // не проломил - перепрыгивает
                stuckFor = 0;
                fall = build.jump();
                if (quarry == null) {
                    roamLeft = 0;
                }
            }
        } else {
            stuckFor = 0;
        }
        double grip = onGround() ? MechTuning.GRIP : MechTuning.GRIP * 0.25;
        return new Vec3(Mth.lerp(grip, speed.x, way.x) + kick.x, fall, Mth.lerp(grip, speed.z, way.z) + kick.z);
    }

    // ---------- Крушит ----------

    /** Проламывает то, во что упёрся: от ног до макушки. */
    private boolean breakThrough(Vec3 way) {
        AABB box = getBoundingBox();
        AABB ahead = new AABB(box.minX, box.minY + 0.05, box.minZ, box.maxX, box.maxY, box.maxZ).move(way.x * 1.1, 0, way.z * 1.1);
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(ahead.minX, ahead.minY, ahead.minZ), BlockPos.containing(ahead.maxX, ahead.maxY, ahead.maxZ))) {
            all.add(pos.immutable());
        }
        return smash(all, way);
    }

    /** Удар мимо цели, в стену: выбивает дыру. */
    @Override
    void crush(BlockHitResult hit) {
        List<BlockPos> all = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(hit.getBlockPos().offset(-1, -1, -1), hit.getBlockPos().offset(1, 1, 1))) {
            if (pos.getY() >= getY() - 0.5 || quarry != null && quarry.getY() < getY() - 2) { // пол под собой не роет, если цель не внизу
                all.add(pos.immutable());
            }
        }
        smash(all, look());
    }

    private boolean smash(List<BlockPos> all, Vec3 way) {
        if (!MechTuning.TITAN_BREAKS || !(level() instanceof ServerLevel world) || !EventHooks.canEntityGrief(world, this)) {
            return false;
        }
        List<Long> broken = new ArrayList<>();
        List<Integer> states = new ArrayList<>();
        for (BlockPos pos : all) {
            BlockState state = world.getBlockState(pos);
            float hard = state.getDestroySpeed(world, pos);
            // Сундуки, ангар, вода, бедрок и всё крепче железа целы.
            if (state.isAir() || hard < 0 || hard > MechTuning.TITAN_HARDEST || state.hasBlockEntity() || !state.getFluidState().isEmpty() || state.getBlock() instanceof HangarBlock
                    || !EventHooks.onEntityDestroyBlock(this, pos, state)) {
                continue;
            }
            if (!Wilds.natural(state) && !(home != null && home.closerThan(pos, LairPlan.EDGE + 4))) { // постройку можно собрать обратно: блоки падают на землю
                Block.dropResources(state, world, pos, null, this, new ItemStack(Items.IRON_PICKAXE));
            }
            world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            if (broken.size() < 40) {
                broken.add(pos.asLong());
                states.add(Block.getId(state));
            }
        }
        if (broken.isEmpty()) {
            return false;
        }
        PacketDistributor.sendToPlayersTrackingEntity(this, new MechNetwork.Broken(broken, states, new Vector3f((float) way.x, 0.35F, (float) way.z), 0.3F));
        sound(chest(), MechSounds.SHATTER, 0.9F, 0.75F + dice.nextFloat() * 0.2F);
        return true;
    }

    // ---------- Гибель ----------

    /** Сломанный титан разваливается: детали отлетают одна за другой, потом рвётся корпус. */
    private void collapse() {
        fallen++;
        bar.setProgress(0);
        if (fallen % 8 == 4) {
            for (int limb : new int[] {Limbs.WING_RIGHT, Limbs.TAIL, Limbs.ARM_LEFT, Limbs.WING_LEFT, Limbs.ARM_RIGHT, Limbs.HEAD, Limbs.LEGS}) {
                if (whole(limb)) {
                    shed(limb, new Vec3(random(1), 0, random(1)));
                    break;
                }
            }
        }
        if (fallen < MechTuning.TITAN_FALL || !(level() instanceof ServerLevel world)) {
            return;
        }
        sound(chest(), MechSounds.BOOM, 1, 0.65F);
        show(MechNetwork.FX_BOOM, chest(), Vec3.ZERO, 2.5F);
        show(MechNetwork.FX_BREAK, chest(), new Vec3(0, 1, 0), 1);
        boolean lord = lord();
        spawnAtLocation(new ItemStack(Items.IRON_INGOT, lord ? 14 + dice.nextInt(9) : 5 + dice.nextInt(5)));
        spawnAtLocation(new ItemStack(Items.COPPER_INGOT, lord ? 16 + dice.nextInt(13) : 6 + dice.nextInt(7)));
        if (lord && build().core() > 0) {
            spawnAtLocation(new ItemStack(MechForgeMod.HEARTS.get(build().core() - 1).get()));
        }
        for (ServerPlayer player : world.players()) { // дрались вместе - получат все, кто рядом
            if (player.distanceToSqr(this) < 48 * 48) {
                Feats.give(player, "titan");
                if (lord) {
                    Feats.give(player, "lord");
                }
            }
        }
        ExperienceOrb.award(world, position().add(0, 1, 0), lord ? 160 : 45);
        discard();
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        super.remove(reason);
        if (reason.shouldDestroy() && home != null && level() instanceof ServerLevel world) {
            Wilds.of(world).fell(world, home);
        }
        bar.removeAllPlayers();
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (lord()) {
            bar.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }
}
