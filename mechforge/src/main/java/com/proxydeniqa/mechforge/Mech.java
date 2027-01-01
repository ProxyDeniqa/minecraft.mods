package com.proxydeniqa.mechforge;

import com.proxydeniqa.mechforge.client.MechMotion;
import com.proxydeniqa.mechforge.client.MechPose;
import com.proxydeniqa.mechforge.client.fx.Melt;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;

import org.joml.Vector3f;

/** Робот игрока. Сборка, посадка в кабину, ходьба, полёт, удары и оружие головы. Без пилота стоит на месте и ждёт хозяина. */
public class Mech extends Mob {
    private static final EntityDataAccessor<Optional<UUID>> OWNER = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> PARTS = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> LEVELS = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    /** Левая рука, если она не такая, как правая: см. Build.left. */
    private static final EntityDataAccessor<Integer> LEFT = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    /** Сундук за спиной: 1 = крышка открыта, 2 = внутри что-то есть. */
    private static final EntityDataAccessor<Integer> CHEST = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ARMOR = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TRIM = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> NEON = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> ENERGY = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.FLOAT);
    /** Номер удара: растёт с каждым, чётный бьёт правой рукой. */
    private static final EntityDataAccessor<Integer> SWING = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DRILLING = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> BROKEN = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.BOOLEAN);
    /** Сколько тиков осталось собирать, 0 = готов. */
    private static final EntityDataAccessor<Integer> ASSEMBLING = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    /** Номер пилота, который выходит, или -1. */
    private static final EntityDataAccessor<Integer> EXIT = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FLYING = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.BOOLEAN);
    /** Номер удара хвостом: растёт с каждым. */
    private static final EntityDataAccessor<Integer> HOOK = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> HOOK_AT = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> HOOK_PREY = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TAIL_HIT = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BEAM = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.BOOLEAN);
    /** Номер электрошока. */
    private static final EntityDataAccessor<Integer> SHOCK = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    /** Последний приём: номер * 16 + клавиша + 1. Сменился - начался новый. */
    private static final EntityDataAccessor<Integer> SKILL = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    /** Что сейчас включено: SIEGE, PHANTOM, SHIELD. */
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SHIELD_LEFT = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.FLOAT);
    /** Заряд ультимейта 0..1. */
    private static final EntityDataAccessor<Float> CHARGE = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.FLOAT);
    /** Прочность деталей, по 4 бита: см. Limbs. 0 = оторвана. */
    private static final EntityDataAccessor<Integer> LIMBS = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    /** Чужие детали: номер из Limbs -> сборка робота, с которого сняты. */
    private static final EntityDataAccessor<CompoundTag> GRAFTS = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.COMPOUND_TAG);
    /** Медь: ступень зелени 0..3, плюс 4 = натёрта воском. */
    private static final EntityDataAccessor<Integer> PATINA = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    /** Подводный набор стоит. */
    private static final EntityDataAccessor<Boolean> MARINE = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.BOOLEAN);
    /** Номер выстрела гарпуном. */
    private static final EntityDataAccessor<Integer> SPEAR = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.INT);
    /** Затонувший корабль, который нашёл сонар: высоты в нём нет. */
    private static final EntityDataAccessor<Optional<BlockPos>> SHIP = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    /** Пластинка в кабине. */
    private static final EntityDataAccessor<ItemStack> DISC = SynchedEntityData.defineId(Mech.class, EntityDataSerializers.ITEM_STACK);
    public static final int SIEGE = 1;
    public static final int PHANTOM = 2;
    public static final int SHIELD = 4;
    /** Замедление такой силы значит «заморожен» или «прижат»: его видят и сервер, и клиент пилота. */
    private static final int FROZEN = 9;
    private static final byte VOICE_EVENT = 72;

    // Сборка с учётом чужих деталей: считается заново, когда меняется хоть что-то. Без начальных значений: поля нужны раньше, чем отработает конструктор
    @Nullable
    private Build whole;
    @Nullable
    private Build[] grafted;

    // Нажатые кнопки пилота: заполняет клиент
    public boolean wantsUp;
    public boolean wantsRun;

    private final Map<Integer, Float> boarding = new HashMap<>();
    private final Map<Integer, Vec3> cameFrom = new HashMap<>();
    /** Пустой лифт едет обратно в грудь. */
    private float empty;
    /** Ступенька до 3 блоков проходится плавно: на столько модель ещё не поднялась. */
    private float climb;
    private float climbWas;
    /** Без ног корпус оседает на землю: 0 = стоит, 1 = лежит. */
    private float sunk;
    private boolean tired;
    private int jumpWait;
    private int airTime;
    private int flightTime;
    private boolean upWas;

    // Оружие головы: обе стороны считают сами по одному флажку
    /** Тиков с нажатия, -1 = луча нет. */
    private int beamAge = -1;
    /** Луч гаснет: осталось тиков и с какой мощности. */
    private int beamLeft;
    private float beamLast;
    /** Тиков с начала электрошока, -1 = нет. */
    private int shockAge = -1;
    private int shockWait;
    private int shockSeen = Integer.MIN_VALUE;

    // Приёмы: обе стороны считают сами по номеру SKILL
    @Nullable
    private Skill skill;
    private int skillAge = -1;
    private int skillSeen = Integer.MIN_VALUE;
    private final int[] waits = new int[Skill.KEYS];
    /** Куда летит рывок или бросок: выбирает клиент пилота. */
    private Vec3 skillWay = Vec3.ZERO;
    /** На кого прыгает хищник: сервер присылает клиенту. */
    @Nullable
    public Entity prey;
    /** Щит, призрак и осада появляются и гаснут плавно: было и стало. */
    private final float[] modes = new float[3];
    private final float[] modesWas = new float[3];

    // Сервер
    private final Skills skills = new Skills(this);
    private final Hook hook = new Hook(this, HOOK, HOOK_AT, HOOK_PREY);
    /** Пока не ноль, снова не заморозить. */
    private int thaw;
    /** Оглушён криком: оружие головы и приёмы молчат. */
    private int deaf;
    /** Насколько поднялся за тик: на стене паук не считается падающим. */
    private double lifted;
    private int serial;
    /** Сколько тиков темнела медь. */
    private int aged;
    /** Для достижений: сколько прошёл пешком и сколько тиков летел. */
    private double walked;
    private int flown;
    private final Limbs limbs = new Limbs();
    private int regrow;
    private boolean attacking;
    private boolean firing;
    private int tailLeft;
    private int stage;
    private int spearWait;
    private int sonarWait;
    /** По каким числам посчитана прочность: см. Numbers. */
    private int tuned = -1;
    /** Рывок ранца: осталось тиков, пауза и куда. Считают обе стороны. */
    private int dodge;
    private int dodgeWait;
    private Vec3 dodgeWay = Vec3.ZERO;
    /** Дракон, которого робот ранил: за него будет чешуя. */
    @Nullable
    private UUID dragon;
    private final Burner burner = new Burner();
    private int swingLeft;
    private int voiceWait;
    private double top = -1.0E9;
    private Vec3 last = Vec3.ZERO;
    private boolean doomed;
    /** Что бурим: середина слоя, его ось и сколько тиков уже. */
    @Nullable
    private BlockPos digAt;
    private Direction.Axis digAxis = Direction.Axis.Y;
    private float digTicks;

    // Клиент
    private final MechMotion motion = new MechMotion();
    private int awake = 40;
    /** Иней на броне 0..1, -1 = ещё не смотрели, где стоит. */
    private float frost = -1;
    private boolean cold;
    private int spearSeen = Integer.MIN_VALUE;
    private boolean fast;
    /** В этом тике рванул вперёд. */
    public boolean dashed;

    public Mech(EntityType<? extends Mech> type, Level level) {
        super(type, level);
        // Вес считаем сами: так сервер не ругается на прыжок.
        setNoGravity(true);
        setPersistenceRequired();
        noCulling = true;
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 120)
                .add(Attributes.ARMOR, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.STEP_HEIGHT, 2.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER, Optional.empty());
        builder.define(PARTS, Build.DEFAULT.parts());
        builder.define(LEVELS, 0);
        builder.define(ARMOR, Build.DEFAULT.armor());
        builder.define(TRIM, Build.DEFAULT.trim());
        builder.define(LEFT, 0);
        builder.define(CHEST, 0);
        builder.define(NEON, Build.DEFAULT.neon());
        builder.define(ENERGY, Build.DEFAULT.energy());
        builder.define(FLYING, false);
        builder.define(TAIL_HIT, 0);
        builder.define(BEAM, false);
        builder.define(SHOCK, 0);
        builder.define(SKILL, 0);
        builder.define(MODE, 0);
        builder.define(SHIELD_LEFT, 0F);
        builder.define(CHARGE, 0F);
        builder.define(LIMBS, Limbs.FULL);
        builder.define(GRAFTS, new CompoundTag());
        builder.define(HOOK, 0);
        builder.define(HOOK_AT, new Vector3f());
        builder.define(HOOK_PREY, -1);
        builder.define(SWING, 0);
        builder.define(DRILLING, false);
        builder.define(BROKEN, false);
        builder.define(ASSEMBLING, 0);
        builder.define(EXIT, -1);
        builder.define(PATINA, 0);
        builder.define(MARINE, false);
        builder.define(SPEAR, 0);
        builder.define(SHIP, Optional.empty());
        builder.define(DISC, ItemStack.EMPTY);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        entityData.get(OWNER).ifPresent(id -> tag.putUUID("Owner", id));
        tag.putInt("Serial", serial);
        Garage.writeBuild(tag, own());
        tag.put("Grafts", entityData.get(GRAFTS).copy());
        tag.putFloat("Fuel", Math.min(build().energy(), energy() + pour)); // что не успело влиться, не пропадёт
        tag.putFloat("Charge", charged());
        tag.putInt("Limbs", limbs.packed());
        tag.putBoolean("Broken", isBroken());
        tag.putInt("Aged", aged);
        tag.putBoolean("Waxed", waxed());
        tag.putBoolean("Marine", marine());
        ship().ifPresent(pos -> tag.putLong("Ship", pos.asLong()));
        if (!disc().isEmpty()) {
            tag.put("Disc", disc().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) {
            entityData.set(OWNER, Optional.of(tag.getUUID("Owner")));
        }
        serial = tag.getInt("Serial");
        if (tag.contains("Parts")) {
            float health = tag.contains("Health") ? tag.getFloat("Health") : getHealth();
            entityData.set(GRAFTS, tag.getCompound("Grafts").copy());
            setBuild(Garage.readBuild(tag));
            // Роботы до 0.5.5 хранили большую прочность и маленький запас энергии: переводим в новые числа.
            boolean old = !tag.contains("Fuel");
            setHealth(old ? health * 0.35F : health);
            entityData.set(ENERGY, Math.min(build().energy(), old ? tag.getFloat("Energy") * 20 : tag.getFloat("Fuel")));
            entityData.set(CHARGE, Mth.clamp(tag.getFloat("Charge"), 0, 1));
            entityData.set(BROKEN, tag.getBoolean("Broken"));
            limbs.unpack(tag.contains("Limbs") ? tag.getInt("Limbs") : Limbs.FULL);
            syncLimbs();
            setHealth(old ? getHealth() : health); // чужая голова могла поднять потолок прочности
            sunk = whole(Limbs.LEGS) ? 0 : 1;
            age(tag.getInt("Aged"), tag.getBoolean("Waxed"));
        }
        entityData.set(MARINE, tag.getBoolean("Marine"));
        entityData.set(SHIP, tag.contains("Ship") ? Optional.of(BlockPos.of(tag.getLong("Ship"))) : Optional.empty());
        entityData.set(DISC, tag.contains("Disc") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Disc")) : ItemStack.EMPTY);
        setNoGravity(true);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (PARTS.equals(key) || LEFT.equals(key) || LEVELS.equals(key) || ARMOR.equals(key) || TRIM.equals(key) || NEON.equals(key) || LIMBS.equals(key) || GRAFTS.equals(key)) {
            whole = null;
            grafted = null;
        }
        if (PARTS.equals(key) || LIMBS.equals(key) || GRAFTS.equals(key)) {
            refreshDimensions();
        }
    }

    // ---------- Какой это робот ----------

    /** Каким робот работает прямо сейчас: вместе с чужими деталями. */
    public Build build() {
        if (whole == null) {
            whole = mixed();
        }
        return whole;
    }

    /** Своя сборка: её помнит ангар. */
    public Build own() {
        return Build.of(entityData.get(PARTS), entityData.get(LEVELS), entityData.get(ARMOR), entityData.get(TRIM), entityData.get(NEON), entityData.get(LEFT));
    }

    // ---------- Чужие детали: стоят, пока робот не вернётся к ангару ----------

    /** По номерам Limbs: сборка, с которой снята чужая деталь, или null. */
    public Build[] grafts() {
        if (grafted == null) {
            Build[] all = new Build[Limbs.COUNT];
            CompoundTag tag = entityData.get(GRAFTS);
            for (int limb = 0; limb < Limbs.COUNT; limb++) {
                String key = String.valueOf(limb);
                all[limb] = tag.contains(key) ? Garage.readBuild(tag.getCompound(key), limb) : null;
            }
            grafted = all;
        }
        return grafted;
    }

    boolean borrowed(int limb) {
        return grafts()[limb] != null;
    }

    private boolean held(int limb) {
        return Limbs.part(entityData.get(LIMBS), limb) > 0;
    }

    /** Свои детали и чужие вместе. Пара рук или крыльев считается чужой, только если других нет или обе одинаковые. */
    private Build mixed() {
        Build build = own();
        Build[] from = grafts();
        for (int limb : new int[] {Limbs.HEAD, Limbs.LEGS}) {
            build = from[limb] == null ? build : build.grafted(Limbs.slot(limb), from[limb]);
        }
        Build right = from[Limbs.ARM_RIGHT] == null ? build.sided(false) : build.grafted(2, from[Limbs.ARM_RIGHT]);
        Build left = from[Limbs.ARM_LEFT] == null ? build.sided(true) : build.grafted(2, from[Limbs.ARM_LEFT]);
        boolean one = held(Limbs.ARM_RIGHT);
        boolean two = held(Limbs.ARM_LEFT);
        Build arms = one && (!two || right.arms() == left.arms()) ? right : two && !one ? left : build;
        Build wing = from[Limbs.WING_RIGHT] != null ? from[Limbs.WING_RIGHT] : from[Limbs.WING_LEFT];
        boolean pair = from[Limbs.WING_RIGHT] != null && from[Limbs.WING_LEFT] != null && from[Limbs.WING_RIGHT].back() == from[Limbs.WING_LEFT].back();
        if (wing == null) { // на спине одно место: чужой хвост встаёт только на пустое
            return from[Limbs.TAIL] != null && build.back() == 0 ? arms.grafted(4, from[Limbs.TAIL]) : arms;
        }
        return build.back() == 0 || build.flies() && pair ? arms.grafted(4, wing) : arms;
    }

    /** Сборка с точки зрения одной руки: какой деталью и с каким уровнем бьёт она. */
    Build hand(int limb) {
        Build from = grafts()[limb];
        return from == null ? build().grafted(2, own().sided(limb == Limbs.ARM_LEFT)) : build().grafted(2, from);
    }

    /** Руки разные: приём рук им не сделать, зато бьёт каждая по-своему. */
    public boolean oddArms() {
        return bothArms() && hand(Limbs.ARM_RIGHT).arms() != hand(Limbs.ARM_LEFT).arms();
    }

    private void setGraft(int limb, @Nullable Build from) {
        CompoundTag tag = entityData.get(GRAFTS).copy();
        if (from == null) {
            tag.remove(String.valueOf(limb));
        } else {
            CompoundTag one = new CompoundTag();
            Garage.writeBuild(one, from);
            tag.put(String.valueOf(limb), one);
        }
        entityData.set(GRAFTS, tag);
    }

    /** Чужая деталь приварилась. */
    void graft(int limb, Build from, float part) {
        int other = limb == Limbs.WING_RIGHT ? Limbs.WING_LEFT : limb == Limbs.WING_LEFT ? Limbs.WING_RIGHT : -1;
        if (other >= 0 && !own().flies() && !borrowed(other)) {
            limbs.set(other, 0); // крыльев не было вовсе: второго всё ещё нет
        }
        setGraft(limb, from);
        welded(limb, part);
        refit();
        feat("alien");
        if (Feats.titans(grafts()) >= Feats.TITANS) {
            feat("five");
        }
    }

    /** Чужой детали больше нет: на её месте снова своя, если такая есть в сборке. part - с какой прочностью, 0 = место пустое. */
    private void ungraft(int limb, float part) {
        setGraft(limb, null);
        int slot = Limbs.slot(limb);
        boolean exists = Limbs.exists(own(), limb);
        limbs.set(limb, exists ? part : 1);
        int other = limb == Limbs.WING_RIGHT ? Limbs.WING_LEFT : Limbs.WING_RIGHT;
        if (slot == 4 && !exists && !borrowed(other)) {
            limbs.set(other, 1);
        }
        syncLimbs();
        refit();
    }

    // ---------- Медь зеленеет, воск это останавливает ----------

    int aged() {
        return aged;
    }

    public boolean waxed() {
        return (entityData.get(PATINA) & 4) != 0;
    }

    void age(int ticks, boolean wax) {
        aged = Mth.clamp(ticks, 0, MechTuning.PATINA_TIME * Patina.MOST);
        entityData.set(PATINA, Patina.stage(aged) | (wax ? 4 : 0));
    }

    /** Каким робот выглядит: медь с зеленью. Характеристики те же. */
    public Build shown() {
        return Patina.on(build(), entityData.get(PATINA) & 3);
    }

    private void oxidize() {
        if (tickCount % 20 != 0 || waxed() || !Patina.bare(own()) || isAssembling()) {
            return;
        }
        int was = Patina.stage(aged);
        age(aged + 20 * (level().isRainingAt(BlockPos.containing(getX(), getBoundingBox().maxY, getZ())) ? MechTuning.PATINA_RAIN : 1), false);
        if (was < Patina.MOST && Patina.stage(aged) == Patina.MOST) {
            feat("patina");
        }
    }

    /** Соты натирают медь воском, топор снимает воск, а потом зелень по ступени. */
    private boolean polish(Player player, InteractionHand hand, ItemStack stack) {
        boolean axe = stack.is(ItemTags.AXES);
        if (!isOwner(player) || !Patina.bare(own()) || !(axe ? waxed() || (entityData.get(PATINA) & 3) > 0 : stack.is(Items.HONEYCOMB) && !waxed())) {
            return false;
        }
        if (level().isClientSide) {
            return true;
        }
        if (!axe) {
            age(aged, true);
            stack.consume(1, player);
            level().playSound(null, getX(), getY() + 2, getZ(), SoundEvents.HONEYCOMB_WAX_ON, SoundSource.PLAYERS, 1, 1);
            Feats.give(player, "wax");
        } else {
            boolean wax = waxed();
            age(wax ? aged : (Patina.stage(aged) - 1) * MechTuning.PATINA_TIME, false);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            level().playSound(null, getX(), getY() + 2, getZ(), wax ? SoundEvents.AXE_WAX_OFF : SoundEvents.AXE_SCRAPE, SoundSource.PLAYERS, 1, 1);
        }
        return true;
    }

    // ---------- Окраска красителем, как овцу ----------

    /** Краска палитры ангара под каждый краситель: код сборки помнит такие цвета точно. */
    private static int paint(DyeColor dye, int channel) {
        return Build.PAINTS[channel][switch (dye) {
            case WHITE -> 0;
            case LIGHT_GRAY -> 1;
            case GRAY -> 2;
            case BLACK -> 3;
            case RED -> 4;
            case ORANGE -> 5;
            case YELLOW -> 6;
            case LIME -> 7;
            case GREEN -> 8;
            case CYAN -> 9;
            case LIGHT_BLUE -> 10;
            case BLUE -> 11;
            case PURPLE -> 12;
            case MAGENTA -> 13;
            case PINK -> 14;
            case BROWN -> 15;
        }];
    }

    /** ПКМ красителем - броня, Shift + ПКМ - вставки. Ангар запоминает новый цвет. */
    private boolean dye(Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof DyeItem dye) || !isOwner(player)) {
            return false;
        }
        int channel = player.isShiftKeyDown() ? 1 : 0;
        int color = paint(dye.getDyeColor(), channel);
        if (own().paint(channel) == color) {
            return false;
        }
        if (level() instanceof ServerLevel world) {
            entityData.set(channel == 0 ? ARMOR : TRIM, color);
            if (channel == 1) {
                age(0, false); // вставки новые, зелень осталась под краской
            }
            Garage.paint(world, player.getUUID(), channel, color);
            stack.consume(1, player);
            level().playSound(null, getX(), getY() + 2, getZ(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 1, 0.8F);
            show(MechNetwork.FX_PAINT, chest(), Vec3.ZERO, color);
            Feats.give(player, "paint");
        }
        return true;
    }

    // ---------- Пластинка в кабине ----------

    public ItemStack disc() {
        return entityData.get(DISC);
    }

    /** Песня на пластинке или null. */
    @Nullable
    public JukeboxSong song() {
        ItemStack disc = disc();
        return disc.isEmpty() ? null : JukeboxSong.fromStack(registryAccess(), disc).map(song -> song.value()).orElse(null);
    }

    /** Играет, пока пилот внутри. */
    public boolean plays() {
        return !disc().isEmpty() && getControllingPassenger() != null && sealed() && !isBroken();
    }

    private boolean isDisc(ItemStack stack) {
        return !stack.isEmpty() && JukeboxSong.fromStack(registryAccess(), stack).isPresent();
    }

    /** Ставит одну пластинку из стопки и возвращает прежнюю. */
    private void insert(Player player, ItemStack stack) {
        ItemStack old = disc();
        entityData.set(DISC, stack.copyWithCount(1));
        stack.shrink(1);
        give(player, old);
        sound(MechSounds.DOCK, 0.6F, 1.5F);
        Feats.give(player, "disc");
    }

    private static void give(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack.copy())) {
            player.drop(stack.copy(), false);
        }
    }

    /** Кнопка в кабине: вынуть пластинку, а если её нет, поставить первую из сумки. */
    private void music(ServerPlayer pilot) {
        if (!disc().isEmpty()) {
            ItemStack old = disc();
            entityData.set(DISC, ItemStack.EMPTY);
            give(pilot, old);
            sound(MechSounds.DOCK, 0.6F, 1.2F);
            return;
        }
        for (int slot = 0; slot < pilot.getInventory().getContainerSize(); slot++) {
            ItemStack stack = pilot.getInventory().getItem(slot);
            if (isDisc(stack)) {
                insert(pilot, stack);
                return;
            }
        }
        tell(pilot, "no_disc");
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (reason.shouldDestroy() && !level().isClientSide && !disc().isEmpty()) {
            spawnAtLocation(disc().copy()); // робота разобрали: пластинка не пропадает
            entityData.set(DISC, ItemStack.EMPTY);
        }
        super.remove(reason);
    }

    // ---------- Подводный набор ----------

    public boolean marine() {
        return entityData.get(MARINE);
    }

    void fitMarine(boolean fit) {
        entityData.set(MARINE, fit);
    }

    /** Вода робота накрыла, а не просто по щиколотку. */
    public boolean submerged() {
        return isInWater() && getFluidHeight(FluidTags.WATER) > getBbHeight() * 0.55;
    }

    /** Затонувший корабль, который показывает сонар. */
    public Optional<BlockPos> ship() {
        return entityData.get(SHIP);
    }

    /** Выстрел гарпуном из кабины. */
    private void spear(ServerPlayer pilot) {
        if (!marine()) {
            tell(pilot, "no_marine");
        } else if (spearWait == 0 && !tired && !frozen() && deaf == 0) {
            spearWait = MechTuning.SPEAR_REST;
            spend(MechTuning.SPEAR_COST);
            entityData.set(SPEAR, entityData.get(SPEAR) + 1);
            skills.spear();
        }
    }

    /** Ищет затонувший корабль. Пока до найденного не доплыли, показывает его, потом ищет следующий. */
    private void sonar(ServerPlayer pilot) {
        if (!marine()) {
            tell(pilot, "no_marine");
            return;
        }
        if (sonarWait > 0 || !(level() instanceof ServerLevel world)) {
            return;
        }
        sonarWait = MechTuning.SONAR_REST;
        level().playSound(null, getX(), getY() + 3, getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.5F, 0.6F);
        BlockPos ship = ship().orElse(null);
        if (ship == null || away(ship) < MechTuning.SONAR_FOUND) {
            ship = search(world);
            entityData.set(SHIP, Optional.ofNullable(ship));
        }
        if (ship == null) {
            tell(pilot, "no_ship");
        } else {
            pilot.displayClientMessage(Component.translatable("message.mechforge.ship", ship.getX(), ship.getZ(), Math.round(away(ship))), true);
        }
    }

    /** Ближайший корабль, где ещё не были, внутри границы мира. */
    @Nullable
    private BlockPos search(ServerLevel world) {
        for (int tries = 0; tries < 4; tries++) {
            // true: игра помечает найденное, поэтому в следующий раз вернёт другой корабль.
            BlockPos found = world.findNearestMapStructure(SHIPWRECKS, blockPosition(), MechTuning.SONAR_CELLS, true);
            if (found == null) {
                return null;
            }
            if (world.getWorldBorder().isWithinBounds(found)) {
                return found;
            }
        }
        return null;
    }

    private static final TagKey<Structure> SHIPWRECKS = TagKey.create(Registries.STRUCTURE, ResourceLocation.withDefaultNamespace("shipwreck"));

    /** Сколько блоков до точки по карте. */
    public double away(BlockPos pos) {
        double x = pos.getX() + 0.5 - getX();
        double z = pos.getZ() + 0.5 - getZ();
        return Math.sqrt(x * x + z * z);
    }

    private void dive() {
        spearWait = Math.max(0, spearWait - 1);
        sonarWait = Math.max(0, sonarWait - 1);
        if (!marine() || tickCount % 20 != 0 || !(getControllingPassenger() instanceof ServerPlayer pilot)) {
            return;
        }
        if (submerged()) { // прожектор кабины: под водой видно далеко
            pilot.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
        }
        if (ship().isPresent() && away(ship().get()) < MechTuning.SONAR_FOUND) {
            Feats.give(pilot, "ship");
        }
    }

    // ---------- Реактивный ранец и дракон Края ----------

    public boolean jet() {
        return build().backPart() == Build.Back.JET && canFly();
    }

    public float dodgeReady() {
        return 1 - dodgeWait / (float) MechTuning.DODGE_REST;
    }

    /** Клиент пилота: рывок туда, куда жмут W A S D и пробел, без кнопок - вперёд. */
    public void dodge(Player player) {
        if (!jet() || !isFlying() || dodgeWait > 0 || tired || stuck()) {
            return;
        }
        Vec3 way = player.getLookAngle().scale(Math.signum(player.zza)).add(Vec3.directionFromRotation(0, getYRot() + 90).scale(-Math.signum(player.xxa))).add(0, wantsUp ? 1 : 0, 0);
        dodgeWay = way.lengthSqr() < 0.1 ? player.getLookAngle() : way.normalize();
        dodge = MechTuning.DODGE_TIME;
        dodgeWait = MechTuning.DODGE_REST;
        PacketDistributor.sendToServer(new MechNetwork.Order(MechNetwork.DODGE));
    }

    /** Сервер: рывок стоит топлива и на это время прячет от урона. */
    private void dodged() {
        if (jet() && isFlying() && dodgeWait <= 6 && !tired) { // запас на задержку сети
            dodge = MechTuning.DODGE_TIME;
            dodgeWait = MechTuning.DODGE_REST;
            spend(MechTuning.DODGE_COST);
            sound(MechSounds.BOOST, 1, 1.3F);
        }
    }

    /** Падает в бездну: ранец включается сам, даже с пустым мотором. */
    private boolean falls() {
        return jet() && !isBroken() && getY() < level().getMinBuildHeight() + MechTuning.RESCUE_HEIGHT && nearVoid();
    }

    /** Под роботом до самого дна мира пусто: в пещерах у бедрока ранец не дёргает. */
    private boolean nearVoid() {
        Vec3 at = position();
        return level().clip(new ClipContext(at.add(0, 0.5, 0), new Vec3(at.x, level().getMinBuildHeight() - 1, at.z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.BLOCK;
    }

    void hunted(UUID id) {
        dragon = id;
    }

    /** Дракон умирает: хозяину робота, который его ранил, достаётся чешуя. */
    private void trophyOfEnd() {
        if (dragon == null || tickCount % 10 != 0 || !(level() instanceof ServerLevel world)) {
            return;
        }
        Entity foe = world.getEntity(dragon);
        if (!(foe instanceof EnderDragon beast)) {
            if (foe == null && tickCount % 1200 == 0) {
                dragon = null; // улетел из памяти: бой не состоялся
            }
            return;
        }
        if (beast.dragonDeathTime > 60 && owner() instanceof ServerPlayer player) {
            dragon = null;
            give(player, new ItemStack(MechForgeMod.DRAGON_SCALE.get(), MechTuning.SCALES));
            Feats.give(player, "dragon");
            player.displayClientMessage(Component.translatable("message.mechforge.scales", MechTuning.SCALES), false);
        }
    }

    // ---------- Магниты ----------
    // ---------- Магниты ----------

    /** Тянут к роботу всё, что лежит вокруг, вплотную предметы уходят пилоту в сумку. */
    private void attract() {
        if (!(getControllingPassenger() instanceof ServerPlayer pilot) || !sealed() || tired || isBroken()
                || !(whole(Limbs.ARM_RIGHT) && hand(Limbs.ARM_RIGHT).armsPart() == Build.Arms.MAGNETS || whole(Limbs.ARM_LEFT) && hand(Limbs.ARM_LEFT).armsPart() == Build.Arms.MAGNETS)) {
            return;
        }
        Vec3 core = position().add(0, getBbHeight() * 0.4, 0);
        for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(MechTuning.MAGNET_REACH), item -> item.isAlive() && !item.hasPickUpDelay())) {
            Vec3 way = core.subtract(item.position());
            double far = way.length();
            if (far < 1 + getBbWidth()) {
                item.playerTouch(pilot);
            }
            if (item.isAlive()) { // сумка полная - просто висит рядом
                item.setDeltaMovement(item.getDeltaMovement().scale(0.75).add(way.scale(Math.min(0.28, far * 0.09) / Math.max(0.5, far))));
                item.hasImpulse = true;
            }
        }
    }

    /** Достижение хозяину, если он в игре. */
    void feat(String name) {
        Feats.give(owner(), name);
    }

    /** Ангар забрал чужую деталь: она теперь трофей хозяина, а на роботе снова своя. */
    void hang(int limb) {
        ungraft(limb, MechTuning.WELD_HEALTH);
        Vec3 at = limbAt(limb);
        sound(at, MechSounds.UPGRADE, 1, 0.9F);
        show(MechNetwork.FX_UPGRADE, position(), Vec3.ZERO, Limbs.slot(limb));
    }

    /** Характеристики по нынешней сборке: доля прочности остаётся прежней. */
    private void refit() {
        float part = getHealth() / getMaxHealth();
        attributesFrom(build());
        if (getHealth() > 1) {
            super.setHealth(Math.max(1, part * getMaxHealth()));
        }
    }

    private void attributesFrom(Build build) {
        base(Attributes.MAX_HEALTH, build.health() * toughness());
        base(Attributes.ARMOR, build.armorPoints());
        base(Attributes.STEP_HEIGHT, whole(Limbs.LEGS) ? build.legsPart().step : 1.1);
        refreshDimensions();
    }

    // ---------- Чем титан отличается от робота с пилотом: см. Titan ----------

    /** Кто-то управляет: пилот в кабине или сам титан. */
    boolean driven() {
        return isVehicle();
    }

    float toughness() {
        return 1;
    }

    /** Во сколько раз сильнее или слабее бьёт. */
    float might() {
        return 1;
    }

    /** Прочность, от которой считается доля каждой детали. */
    float limbHealth() {
        return getMaxHealth();
    }

    /** Смотрит сам, без пилота: взгляд берётся из поворота головы. */
    boolean gazes() {
        return false;
    }

    /** Куда смотрит, с плавностью между тиками. */
    Vec3 gaze(float partialTick) {
        LivingEntity pilot = getControllingPassenger();
        return pilot == null ? Vec3.directionFromRotation(0, getYRot()) : pilot.getViewVector(partialTick);
    }

    /** Насколько разъярён титан: 0, 0.5 и 1 по фазам. */
    float fury() {
        return 0;
    }

    /** Движение без пилота: просто стоит и падает. */
    Vec3 drift(Vec3 speed) {
        return new Vec3(speed.x * 0.5, onGround() ? -0.08 : Math.max(speed.y - MechTuning.GRAVITY, -MechTuning.SINK), speed.z * 0.5);
    }

    /** Удар пришёлся в стену. */
    void crush(BlockHitResult hit) {}

    void setBuild(Build build) {
        entityData.set(PARTS, build.parts());
        entityData.set(LEFT, build.left());
        entityData.set(LEVELS, build.levels());
        entityData.set(ARMOR, build.armor());
        entityData.set(TRIM, build.trim());
        entityData.set(NEON, build.neon());
        attributesFrom(build());
    }

    private void base(net.minecraft.core.Holder<Attribute> attribute, double value) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    private static EntityDimensions size(Build build, boolean stands) {
        float wide = build.torsoPart().wide * Build.PIXEL;
        float tall = (build.tall() - (stands ? 0 : build.torsoPart().waist - build.stump())) * Build.PIXEL;
        return EntityDimensions.scalable(wide, tall).withEyeHeight(tall * 0.75F);
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return size(build(), whole(Limbs.LEGS));
    }

    /** Поместится ли такая сборка в этой точке. */
    boolean fits(Build build, Vec3 at) {
        return level().noCollision(this, size(build, true).makeBoundingBox(at).deflate(0.05));
    }

    void setOwner(Player player, int serial) {
        entityData.set(OWNER, Optional.of(player.getUUID()));
        this.serial = serial;
    }

    /** Ангар собирает робота заново: доля здоровья остаётся прежней. */
    void assemble(Build build, String name) {
        float part = getHealth() / getMaxHealth();
        entityData.set(GRAFTS, new CompoundTag());
        if (own().trim() != build.trim()) {
            age(0, false); // вставки новые
        }
        setBuild(build);
        setHealth(Math.max(1, part * getMaxHealth()));
        for (int limb = 0; limb < Limbs.COUNT; limb++) {
            limbs.set(limb, 1); // пересобран: всё новое, старые обломки исчезнут сами
        }
        syncLimbs();
        setCustomName(name.isEmpty() ? null : Component.literal(name));
        entityData.set(ASSEMBLING, MechTuning.ASSEMBLE);
        entityData.set(ENERGY, Math.min(energy(), build.energy()));
        calm();
    }

    /** Новые уровни деталей: доля здоровья и топливо остаются прежними. slot - что прокачали, -1 = молча. */
    void tune(int levels, int slot) {
        float part = getHealth() / getMaxHealth();
        setBuild(own().leveled(levels));
        setHealth(Math.max(1, part * getMaxHealth()));
        if (slot >= 0) {
            show(MechNetwork.FX_UPGRADE, position(), Vec3.ZERO, slot);
        }
    }

    void shout() {
        if (!whole(Limbs.HEAD)) {
            return; // нечем
        }
        sound(switch (build().headPart()) {
            case DRAGON -> MechSounds.VOICE_DRAGON;
            case KNIGHT -> MechSounds.VOICE_KNIGHT;
            case CYCLOPS -> MechSounds.VOICE_CYCLOPS;
            case RAVEN -> MechSounds.VOICE_RAVEN;
        }, 1);
        level().broadcastEntityEvent(this, VOICE_EVENT);
        if (!level().isClientSide) {
            Herd.scare(this, 24, 1.7);
        }
    }

    /** Удар сдвигает и робота: лёгкого сильнее. */
    void shove(Vec3 to) {
        if (getControllingPassenger() instanceof ServerPlayer pilot) {
            double k = MechTuning.SHOVE * Mth.clamp(100.0 / build().weight(), 0.5, 1.5);
            PacketDistributor.sendToPlayer(pilot, new MechNetwork.Shoved(to.scale(k).toVector3f()));
        }
    }

    /** Всё выключает: оружие, крылья, удары. */
    void calm() {
        entityData.set(DRILLING, false);
        entityData.set(BEAM, false);
        entityData.set(FLYING, false);
        attacking = false;
        firing = false;
        skills.stop();
    }

    /** Новый корпус взамен потерянного не лечит: износ переносится. */
    void wear(float part, boolean broken, float fuel) {
        entityData.set(ENERGY, fuel < 0 ? build().energy() * MechTuning.FRESH_FUEL : Math.min(fuel, build().energy()));
        setHealth(Math.max(1, Mth.clamp(part, 0, 1) * getMaxHealth()));
        entityData.set(BROKEN, broken);
    }

    public boolean isAssembling() {
        return entityData.get(ASSEMBLING) > 0;
    }

    public boolean isBroken() {
        return entityData.get(BROKEN);
    }

    public float energy() {
        return entityData.get(ENERGY);
    }

    public boolean isFlying() {
        return entityData.get(FLYING);
    }

    /** Мотор пуст: ждёт топлива. */
    public boolean isTired() {
        return tired;
    }

    boolean isOwner(@Nullable Entity entity) {
        return entity != null && entity.getUUID().equals(entityData.get(OWNER).orElse(null));
    }

    @Nullable
    private Player owner() {
        return entityData.get(OWNER).map(id -> level().getPlayerByUUID(id)).orElse(null);
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void checkDespawn() {}

    // ---------- Посадка ----------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isAssembling()) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        boolean server = !level().isClientSide;
        boolean scrap = stack.is(MechForgeMod.SCRAP.get());
        if ((scrap || stack.is(Items.IRON_INGOT)) && (getHealth() < getMaxHealth() || worn())) {
            if (server) {
                repair(scrap ? MechTuning.SCRAP : MechTuning.INGOT);
                stack.consume(1, player);
                Vec3 at = player.getEyePosition().add(player.getLookAngle().scale(2));
                sound(at, MechSounds.REPAIR, 0.9F, 0.95F + random.nextFloat() * 0.1F);
                show(MechNetwork.FX_REPAIR, at, player.getLookAngle().scale(-1), 1);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (polish(player, hand, stack)) {
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (dye(player, stack)) {
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isOwner(player) && isDisc(stack)) {
            if (server) {
                insert(player, stack);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (isOwner(player) && !marine() && stack.is(MechForgeMod.MARINE_KIT.get())) {
            if (server) {
                fitMarine(true);
                stack.consume(1, player);
                sound(MechSounds.UPGRADE, 1, 0.9F);
                show(MechNetwork.FX_WELD, chest(), new Vec3(0, 0.6, 0), 1);
                tell(player, "marine");
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        Fuels.Fuel fuel = server ? Fuels.of(stack) : null;
        if (fuel != null && fuel.gives(build()) > 0 && energy() + pour < build().energy()) {
            refuel(player, hand, stack, fuel);
            return InteractionResult.CONSUME;
        }
        if (server) {
            if (player.isShiftKeyDown()) {
                shareCode(player);
            } else if (!isOwner(player)) {
                player.displayClientMessage(Component.translatable("message.mechforge.stranger"), true);
            } else if (own().carries() && behind(player)) {
                Garage.trunk((ServerPlayer) player, this);
            } else if (isBroken()) {
                player.displayClientMessage(Component.translatable("message.mechforge.broken"), true);
            } else if (!isVehicle()) {
                player.startRiding(this);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Подошёл со спины, где сундук. */
    private boolean behind(Player player) {
        return player.position().subtract(position()).dot(Vec3.directionFromRotation(0, getYRot())) < -0.35 * getBbWidth();
    }

    void trunk(boolean lid, boolean full) {
        entityData.set(CHEST, (lid ? 1 : 0) | (full ? 2 : 0));
    }


    /** Топливо, которое ещё вливается: сколько осталось, сколько за тик и каким звуком. */
    private float pour, pourStep;
    @Nullable
    private Fuels.Fuel poured;

    private void refuel(Player player, InteractionHand hand, ItemStack stack, Fuels.Fuel fuel) {
        float gives = fuel.gives(build());
        if (fuel.time() > 0) {
            pour += gives;
            pourStep = gives / fuel.time();
            poured = fuel;
        } else {
            fillUp(gives);
        }
        if (stack.is(Items.LAVA_BUCKET)) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
            level().playSound(null, getX(), getY() + 2, getZ(), SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.PLAYERS, 1, 1);
        } else {
            stack.consume(1, player);
            level().playSound(null, getX(), getY() + 2, getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.6F, 1.2F);
        }
        Feats.give(player, "fuel");
        player.displayClientMessage(Component.translatable("message.mechforge.fuel", Math.round(100 * Math.min(1, (energy() + pour) / build().energy()))), true);
    }

    /** Влить запас. Возвращает, сколько влезло. */
    float fillUp(float amount) {
        float room = Math.max(0, Math.min(amount, build().energy() - energy()));
        if (room > 0) {
            entityData.set(ENERGY, energy() + room);
        }
        return room;
    }

    /** Сервер, каждый тик: медленное топливо вливается, гудит и искрит. */
    private void pouring() {
        if (pour <= 0) {
            return;
        }
        float now = Math.min(pour, Math.max(1, pourStep));
        pour = fillUp(now) < now ? 0 : pour - now;
        if (tickCount % 16 == 0) {
            if (poured != null && poured.sound() != null) {
                level().playSound(null, getX(), getY() + 2, getZ(), poured.sound(), SoundSource.NEUTRAL, poured.volume(), poured.pitch() * (0.94F + 0.12F * random.nextFloat()));
            }
            show(MechNetwork.FX_WELD, chest(), new Vec3(0, 0.6, 0), 1);
        }
    }

    /** Shift + ПКМ по любому роботу: его код сборки в чат, нажатие копирует. */
    private void shareCode(Player player) {
        String code = BuildCode.of(build());
        player.sendSystemMessage(Component.translatable("message.mechforge.code", getDisplayName(), Component.literal(code).withStyle(style -> style
                .withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, code))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.translatable("message.mechforge.code_copy"))))));
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().isEmpty();
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player && isOwner(player) ? player : null;
    }

    private float boarded(Entity passenger) {
        return boarding.getOrDefault(passenger.getId(), 1F);
    }

    /** Уже внутри: снаружи не видно, стрелы не достают. */
    public boolean isInside(Entity passenger) {
        return passenger.getVehicle() == this && boarded(passenger) >= Boarding.INSIDE;
    }

    /** Грудь закрыта, пилот на месте: можно идти и бить. */
    public boolean sealed() {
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
        // Зашёл в мир уже в кабине - посадку не повторяем.
        boarding.put(passenger.getId(), tickCount > 5 && nearGround() ? 0F : 1F);
        if (from.lengthSqr() < 160) {
            cameFrom.put(passenger.getId(), from);
        }
    }

    /** Точка пилота: идёт к креслу, едет на нём вверх и внутрь, потом сидит в кабине. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        float p = boarded(passenger);
        Build build = build();
        float drop = p < Boarding.GROUND ? 1 : Boarding.drop(p);
        float slide = p < Boarding.GROUND ? 1 : Boarding.slide(p);
        float floor = Mth.lerp(drop, waist() + build.torsoPart().floor, 1);
        // Сиденье гиганта не на оси: оно едет вокруг неё вместе с торсом. Поворот торса знает только клиент.
        float turn = level().isClientSide ? motion.twisted() : 0;
        // 0.6 - точка, которой игрок садится на сиденье: её вычитает сама игра.
        Vec3 seat = new Vec3(0, floor * Build.PIXEL + 0.6 + climb, Mth.lerp(slide, build.torsoPart().seat, build.torsoPart().exit) * Build.PIXEL).yRot(-(getYRot() + turn) * Mth.DEG_TO_RAD);
        Vec3 from = cameFrom.get(passenger.getId());
        return p < Boarding.GROUND && from != null ? from.add(0, 0.6, 0).lerp(seat, Boarding.walk(p)) : seat;
    }

    /** Выход через люк. false = выпускаем сразу: уже на земле или робот пропал. */
    boolean startExit(Player player) {
        if (isRemoved() || boarded(player) <= Boarding.GROUND) {
            return false;
        }
        if (nearGround() && entityData.get(EXIT) < 0) {
            entityData.set(EXIT, player.getId());
            calm();
            sound(MechSounds.HATCH, 0.9F);
        }
        return true; // в воздухе люк не откроется, пока робот не встанет на ноги
    }

    private void boardTick() {
        int exit = entityData.get(EXIT);
        empty = Math.max(0, empty - Boarding.OUT);
        float hatch = Boarding.hatch(empty);
        float slide = Boarding.slide(empty);
        float drop = Boarding.drop(empty);
        for (Entity passenger : List.copyOf(getPassengers())) {
            float was = boarded(passenger);
            float now = passenger.getId() == exit ? was - Boarding.OUT : Math.min(1, was + Boarding.IN);
            boarding.put(passenger.getId(), now);
            hatch = Math.max(hatch, Boarding.hatch(now));
            slide = Math.max(slide, Boarding.slide(now));
            drop = Math.max(drop, Boarding.drop(now));
            if (level().isClientSide) {
                continue;
            }
            if (was == 0) {
                sound(MechSounds.HATCH, 0.9F);
            }
            if (was < 0.18F && now >= 0.18F || was < 0.46F && now >= 0.46F || was > 0.75F && now <= 0.75F) {
                sound(MechSounds.LIFT, 0.8F);
            }
            if (was < 0.92F && now >= 0.92F) {
                sound(MechSounds.SEAL, 0.9F);
            }
            if (passenger instanceof Player player && now >= Boarding.INSIDE) {
                player.setAirSupply(player.getMaxAirSupply()); // кабина герметична
            }
            if (passenger.getId() == exit && now <= Boarding.GROUND) {
                passenger.stopRiding();
            }
        }
        if (!level().isClientSide && exit >= 0 && getPassengers().stream().noneMatch(passenger -> passenger.getId() == exit)) {
            entityData.set(EXIT, -1);
        }
        motion.hatch = hatch;
        motion.slide = slide;
        motion.drop = drop;
    }

    /** Встаёт там, где стоит кресло. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 spot = position().add(new Vec3(0, 0.15, build().torsoPart().exit * Build.PIXEL).yRot(-getYRot() * Mth.DEG_TO_RAD));
        return level().noCollision(passenger, passenger.getBoundingBox().move(spot.subtract(passenger.position()))) ? spot : super.getDismountLocationForPassenger(passenger);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (boarded(passenger) < 0.9F) {
            empty = Math.max(empty, Boarding.GROUND);
        }
        boarding.remove(passenger.getId());
        cameFrom.remove(passenger.getId());
        wantsUp = false;
        wantsRun = false;
        if (!level().isClientSide) {
            calm();
        }
    }

    // ---------- Движение ----------

    boolean nearGround() {
        return !level().noCollision(this, getBoundingBox().move(0, -0.6, 0));
    }

    void turnTo(float degrees, float limit) {
        setYRot(getYRot() + Mth.clamp(degrees, -limit, limit));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    boolean stuck() {
        return !sealed() || isBroken() || isAssembling();
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        if (!stuck()) {
            // На ходу ноги догоняют взгляд, на месте сначала поворачивается один торс.
            float free = isFlying() || player.zza != 0 || player.xxa != 0 ? 0 : MechTuning.TWIST;
            float off = Mth.wrapDegrees(player.getYRot() - getYRot());
            float turn = Math.abs(off) <= free ? 0 : off - Math.signum(off) * free;
            turnTo(turn, onGround() || isFlying() ? MechTuning.TURN : MechTuning.TURN * 0.4F);
        }
        if (isControlledByLocalInstance()) {
            steer(player);
        }
    }

    /** Ходит на клиенте пилота: W A S D, Ctrl - бег, пробел - прыжок, второй пробел в воздухе - крылья. */
    private void steer(Player player) {
        Vec3 speed = getDeltaMovement();
        double fall = onGround() ? -0.08 : Math.max(speed.y - MechTuning.GRAVITY, -MechTuning.SINK);
        if (stuck()) {
            setDeltaMovement(speed.x * 0.5, fall, speed.z * 0.5);
            return;
        }
        Build build = build();
        if (falls() && !hook.carries()) {
            if (!isFlying()) {
                wings(true);
            }
            setDeltaMovement(speed.x * 0.9, Math.min(MechTuning.RESCUE_UP, Math.max(speed.y, -0.4) + 0.4), speed.z * 0.9);
            return;
        }
        if (dodge > 0 && isFlying()) {
            setDeltaMovement(dodgeWay.scale(dodge == 1 ? 0.8 : MechTuning.DODGE_SPEED));
            return;
        }
        Vec3 rope = hook.swing(player, speed, wantsUp, wantsRun, tired);
        if (rope != null) {
            if (isFlying()) {
                wings(false);
            }
            upWas = wantsUp;
            airTime = 0;
            setDeltaMovement(rope);
            return;
        }
        boolean coasts = hook.coasting();
        Vec3 leap = skillMove(player.getYRot(), player.getLookAngle(), speed, fall);
        if (leap != null) {
            upWas = wantsUp;
            setDeltaMovement(leap);
            return;
        }
        airTime = onGround() ? 0 : airTime + 1;
        boolean pressed = wantsUp && !upWas;
        upWas = wantsUp;
        // Гусеницы не прыгают, поэтому с крыльями взлетают прямо с земли.
        if (!isFlying() && pressed && canFly() && !isInWater() && (airTime > 3 || build.jump() <= 0 || !whole(Limbs.LEGS))) {
            wings(true);
        }
        if (isFlying()) {
            flightTime++;
            if (onGround() && !wantsUp && flightTime > 10 || isInWater()) {
                wings(false);
            } else {
                setDeltaMovement(flight(player, build, speed));
                return;
            }
        }
        if (marine() && submerged()) {
            setDeltaMovement(swim(player, build, speed));
            return;
        }
        double ahead = player.zza > 0 ? wantsRun && !tired ? build.run() : build.walk() : player.zza < 0 ? -build.walk() * 0.6 : 0;
        double right = player.xxa == 0 ? 0 : -Math.signum(player.xxa) * build.walk() * 0.7;
        if (isInWater()) {
            ahead *= MechTuning.IN_WATER;
            right *= MechTuning.IN_WATER;
        }
        boolean stands = whole(Limbs.LEGS);
        if (!stands) { // ползёт на руках, а без рук еле-еле
            double crawl = armed() ? MechTuning.CRAWL : MechTuning.CRAWL * 0.4;
            ahead = Mth.clamp(ahead, -build.walk(), build.walk()) * crawl;
            right *= crawl;
        }
        if (entityData.get(DRILLING)) {
            ahead *= 0.45; // в бур надо упереться
        }
        if (tired) { // пустой мотор
            ahead *= MechTuning.EMPTY_PACE;
            right *= MechTuning.EMPTY_PACE;
        }
        if (hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) { // держит ток
            ahead *= MechTuning.SLOWED;
            right *= MechTuning.SLOWED;
        }
        Vec3 want = Vec3.directionFromRotation(0, getYRot()).scale(ahead).add(Vec3.directionFromRotation(0, getYRot() + 90).scale(right));
        jumpWait--;
        if (wantsUp && onGround() && jumpWait <= 0 && build.jump() > 0 && stands && energy() > MechTuning.JUMP_COST) {
            jumpWait = 12;
            fall = build.jump() * (isInWater() ? 0.7 : 1);
            speed = speed.add(want.scale(0.25));
            PacketDistributor.sendToServer(new MechNetwork.Order(MechNetwork.JUMP));
        }
        double grip = onGround() ? MechTuning.GRIP : coasts ? 0.012 : MechTuning.GRIP * 0.25;
        setDeltaMovement(Mth.lerp(grip, speed.x, want.x), fall, Mth.lerp(grip, speed.z, want.z));
    }

    /** С подводным набором: по дну идёт обычным шагом, пробел - винты вверх, Ctrl - плывёт туда, куда смотришь. */
    private Vec3 swim(Player player, Build build, Vec3 speed) {
        double pace = tired ? MechTuning.EMPTY_PACE : 1;
        boolean fast = wantsRun && !tired && player.zza > 0;
        boolean walks = onGround() && !wantsUp && !fast;
        double ahead = player.zza > 0 ? walks ? build.walk() : MechTuning.SWIM_FAST * 0.6 : player.zza < 0 ? -build.walk() * 0.6 : 0;
        double right = player.xxa == 0 ? 0 : -Math.signum(player.xxa) * build.walk() * 0.7;
        Vec3 want = Vec3.directionFromRotation(0, getYRot()).scale(ahead).add(Vec3.directionFromRotation(0, getYRot() + 90).scale(right)).scale(pace);
        want = new Vec3(want.x, wantsUp && !tired ? MechTuning.SWIM_UP : walks ? -0.08 : -MechTuning.SWIM_SINK, want.z);
        if (fast) {
            Vec3 look = player.getLookAngle().scale(MechTuning.SWIM_FAST);
            want = new Vec3(look.x, wantsUp ? Math.max(look.y, MechTuning.SWIM_UP) : look.y, look.z);
        }
        double grip = walks ? MechTuning.GRIP : 0.11;
        return new Vec3(Mth.lerp(grip, speed.x, want.x), walks ? want.y : Mth.lerp(0.14, speed.y, want.y), Mth.lerp(grip, speed.z, want.z));
    }

    /** Движение, которое задаёт приём.    /** Движение, которое задаёт приём. null = робот идёт как обычно. */
    @Nullable
    Vec3 skillMove(float yaw, Vec3 look, Vec3 speed, double fall) {
        if (frozen()) {
            return new Vec3(speed.x * 0.3, isFlying() ? Math.max(fall, -MechTuning.GLIDE_SINK) : fall, speed.z * 0.3);
        }
        if (has(SIEGE)) {
            return new Vec3(speed.x * 0.4, fall, speed.z * 0.4);
        }
        if (skill == null) {
            return null;
        }
        Vec3 flat = Vec3.directionFromRotation(0, yaw);
        switch (skill) {
            case DASH -> {
                if (skillAge < MechTuning.DASH_FROM || skillWay == Vec3.ZERO && skillAge > MechTuning.DASH_FROM + 3) {
                    return null;
                }
                if (skillWay == Vec3.ZERO) {
                    skillWay = isFlying() ? look : flat;
                }
                if (skillAge >= MechTuning.DASH_TILL) {
                    return skillAge == MechTuning.DASH_TILL ? skillWay.scale(0.5) : null;
                }
                return skillWay.scale(MechTuning.DASH_SPEED).add(0, isFlying() ? 0 : -0.08, 0);
            }
            case LEAP -> {
                if (skillAge < MechTuning.LEAP_AT) {
                    return new Vec3(speed.x * 0.5, fall, speed.z * 0.5);
                }
                if (skillWay == Vec3.ZERO) {
                    skillWay = flat;
                    return flat.scale(MechTuning.LEAP_AHEAD).add(0, MechTuning.LEAP_UP, 0);
                }
                if (skillAge >= MechTuning.LEAP_FALL || skillAge > MechTuning.LEAP_AT + 3 && verticalCollision) {
                    return new Vec3(speed.x * 0.9, -MechTuning.LEAP_DOWN, speed.z * 0.9);
                }
                Vec3 want = flat.scale(MechTuning.LEAP_AHEAD); // в воздухе можно довернуть
                return new Vec3(Mth.lerp(0.12, speed.x, want.x), speed.y - MechTuning.GRAVITY, Mth.lerp(0.12, speed.z, want.z));
            }
            case POUNCE -> {
                if (skillAge < MechTuning.POUNCE_AT) {
                    return new Vec3(speed.x * 0.5, fall, speed.z * 0.5);
                }
                int air = MechTuning.POUNCE_AIR;
                if (skillWay == Vec3.ZERO) {
                    skillWay = flat;
                    Vec3 way = flat.scale(13);
                    if (prey != null && prey.isAlive()) { // встаёт над целью, а не в ней
                        Vec3 to = prey.position().subtract(position());
                        double far = Math.max(0.1, Math.sqrt(to.x * to.x + to.z * to.z));
                        double k = Math.max(0, far - 4) / far;
                        way = new Vec3(to.x * k, Mth.clamp(to.y, -8, 8), to.z * k);
                    }
                    return new Vec3(way.x / air, way.y / air + MechTuning.GRAVITY * air / 2, way.z / air);
                }
                if (skillAge > MechTuning.POUNCE_AT + air) {
                    return null;
                }
                return new Vec3(speed.x, speed.y - MechTuning.GRAVITY, speed.z);
            }
            case VOLLEY -> { // отдача шести стволов толкает назад
                return skillAge == MechTuning.VOLLEY_AT ? flat.scale(-0.55).add(0, isFlying() ? 0 : 0.12, 0) : null;
            }
            case GRAB -> { // выпад вперёд, потом стоит с добычей
                double k = skillAge > 1 && skillAge < MechTuning.GRAB_AT ? 0.55 : 0;
                Vec3 step = flat.scale(k);
                return isFlying() ? new Vec3(speed.x * 0.8 + step.x * 0.4, speed.y * 0.7, speed.z * 0.8 + step.z * 0.4) : new Vec3(speed.x * 0.4 + step.x, fall, speed.z * 0.4 + step.z);
            }
            case QUAKE, ORBIT, METEORS, ICE_AGE, TEMPEST, BLACK_HOLE -> { // стоит и вкладывается в удар
                return isFlying() ? new Vec3(speed.x * 0.85, speed.y * 0.7, speed.z * 0.85) : new Vec3(speed.x * 0.5, fall, speed.z * 0.5);
            }
            default -> {
                return null;
            }
        }
    }

    /** Клиент пилота раскрывает крылья сразу, сервер подтверждает или отменяет. */
    public void wings(boolean open) {
        if (open != isFlying()) {
            flightTime = 0;
            entityData.set(FLYING, open);
            PacketDistributor.sendToServer(new MechNetwork.Order(open ? MechNetwork.WINGS_ON : MechNetwork.WINGS_OFF));
        }
    }

    /** Полёт: W - туда, куда смотришь, пробел - вверх, Ctrl - быстрее. Без тяги крылья плавно несут вниз. */
    private Vec3 flight(Player player, Build build, Vec3 speed) {
        Build.Back wings = build.backPart();
        Vec3 look = player.getLookAngle();
        boolean thrust = !tired;
        Vec3 want = new Vec3(0, thrust ? -wings.sink : -MechTuning.GLIDE_SINK, 0);
        double grip = wings.grip;
        if (player.zza > 0) {
            want = look.scale(!thrust ? build.cruise() * 0.7 : wantsRun ? build.boost() : build.cruise());
            if (look.y < -0.12) { // пикирует - разгоняется
                want = want.scale(1 - MechTuning.DIVE * look.y);
            } else if (!thrust || build.onlyGlides()) {
                want = new Vec3(want.x, thrust ? -0.06 : -MechTuning.GLIDE_SINK, want.z);
            }
        } else if (player.zza < 0) {
            want = want.add(Vec3.directionFromRotation(0, getYRot()).scale(-build.cruise() * 0.35));
        } else {
            grip *= 0.6; // отпустил - ещё летит по инерции
        }
        if (player.xxa != 0) {
            want = want.add(Vec3.directionFromRotation(0, getYRot() + 90).scale(-Math.signum(player.xxa) * build.cruise() * 0.5));
        }
        if (wantsUp && thrust) {
            want = new Vec3(want.x, build.onlyGlides() ? -0.02 : Math.max(want.y, 0) + build.climb(), want.z);
        }
        return new Vec3(Mth.lerp(grip, speed.x, want.x), Math.max(-MechTuning.SINK, Mth.lerp(Math.max(0.12, grip), speed.y, want.y)), Mth.lerp(grip, speed.z, want.z));
    }

    @Override
    public void travel(Vec3 input) {
        if (isControlledByLocalInstance()) {
            if (getControllingPassenger() == null) { // без пилота просто стоит и падает
                setDeltaMovement(drift(getDeltaMovement()));
            }
            move(MoverType.SELF, getDeltaMovement());
        }
        calculateEntityAnimation(false);
    }

    // ---------- Каждый тик ----------

    @Override
    public void tick() {
        double before = getY();
        boolean stood = onGround();
        super.tick();
        climbWas = climb;
        double up = getY() - before;
        if (stood && onGround() && Math.abs(up) > 0.4 && Math.abs(up) < 3.3 && getDeltaMovement().y <= 0.1) {
            climb -= (float) up;
        }
        climb = Math.abs(climb) < 0.01F ? 0 : Mth.clamp(climb * 0.74F, -3, 3);
        tired = energy() <= 0.5F;
        sunk += Mth.clamp((whole(Limbs.LEGS) ? 0 : 1) - sunk, -0.09F, 0.17F);
        resetFallDistance();
        dodge = Math.max(0, dodge - 1);
        dodgeWait = Math.max(0, dodgeWait - 1);
        boardTick();
        weapons();
        skillTick();
        hook.tick();
        if (level().isClientSide) {
            animate();
        } else {
            serverTick();
        }
    }

    void serverTick() {
        UUID owner = entityData.get(OWNER).orElse(null);
        if (owner != null && (tickCount % 40 == 1) && !Garage.keep(this, owner, serial)) {
            ejectPassengers();
            discard(); // хозяин собрал нового
            return;
        }
        Vec3 moved = position().subtract(last);
        double speed = Math.sqrt(moved.x * moved.x + moved.z * moved.z);
        last = position();
        lifted = moved.y;
        oxidize();
        if (getControllingPassenger() instanceof ServerPlayer pilot && sealed()) {
            if (isFlying() && ++flown == 200) {
                Feats.give(pilot, "fly");
            }
            if (nearGround() && speed < 3 && walked < 20 && (walked += speed) >= 20) {
                Feats.give(pilot, "step");
            }
        }
        if (tuned != Numbers.version()) { // файлы деталей поменялись по /reload
            tuned = Numbers.version();
            refit();
        }
        if (tickCount % 10 == 0 && speed > 0.05 && speed < 3 && nearGround()) {
            Herd.scare(this, speed > build().walk() * 1.12 ? 13 : 7, 1.35);
        }
        landing();
        skills.tick();
        dive();
        trophyOfEnd();
        attract();
        thaw = Math.max(0, thaw - 1);
        deaf = Math.max(0, deaf - 1);
        if (isAssembling()) {
            entityData.set(ASSEMBLING, entityData.get(ASSEMBLING) - 1);
            return;
        }
        voiceWait--;
        pouring();
        Build build = build();
        boolean able = driven() && !stuck() && !tired && !frozen();
        boolean ready = attacking && able && armed();
        // Стоит даром, движение и оружие жгут топливо.
        float use = 0;
        if (marine() && driven() && submerged() && !nearGround()) {
            use += speed > 0.05 || moved.y > 0.03 ? MechTuning.SWIM_COST : 0;
        } else if (isFlying()) {
            use += able ? airUse(build, moved, speed) : 0;
        } else if (driven() && speed > build.walk() * 1.12 && speed < 3 && nearGround()) {
            use += MechTuning.RUN_COST;
        } else if (driven() && speed > 0.05 && nearGround()) {
            use += MechTuning.WALK_COST;
        }
        use += arsenal(build, able);
        if (--tailLeft == MechTuning.TAIL_PERIOD - MechTuning.TAIL_HIT && driven() && !isBroken() && whole(Limbs.TAIL)) {
            tailStrike(build);
        }
        burner.cool();
        boolean odd = oddArms();
        Build bore = odd ? bore() : build.armsPart() == Build.Arms.DRILL ? build : null;
        if (odd && bore != null && !(ready && rock(bore))) {
            bore = null; // бур рядом с другой рукой копает, когда перед ним порода, а врага бьёт по очереди с ней
        }
        if (bore != null) {
            if (entityData.get(DRILLING) != ready) {
                entityData.set(DRILLING, ready);
            }
            if (ready) {
                use += MechTuning.DRILL_COST;
                // Одним буром вдвое медленнее.
                if (tickCount % (bore.armsPart().period * (bothArms() && !odd ? 1 : 2)) == 0) {
                    bite(bore);
                }
            } else {
                stopDig();
            }
        } else {
            stopDig();
            if (entityData.get(DRILLING)) {
                entityData.set(DRILLING, false); // второй бур только что сменился другой рукой
            }
            swingLeft--;
            if (ready && swingLeft <= (bothArms() ? 0 : -MechTuning.ONE_ARM)) {
                int next = entityData.get(SWING) + 1;
                next = whole(arm(next)) ? next : next + 1;
                entityData.set(SWING, next);
                Build.Arms arms = hand(arm(next)).armsPart();
                swingLeft = arms.swing();
                use += arms == Build.Arms.CANNONS ? MechTuning.CANNON_COST : MechTuning.PUNCH_COST;
            }
            int now = arm(entityData.get(SWING));
            Build.Arms arms = hand(now).armsPart();
            if (swingLeft == arms.swing() - arms.lands() && driven() && !isBroken() && whole(now)) {
                strike(hand(now));
            }
        }
        spend(isBroken() ? 0 : use);
        if (tickCount % 40 == 0 && owner != null && !isVehicle() && (getHealth() < getMaxHealth() || worn() || torn() || !entityData.get(GRAFTS).isEmpty()) && Garage.atHome(this, owner)) {
            Garage.claim(this, owner);
            repair(MechTuning.REPAIR);
            regrow();
        }
    }

    void spend(float amount) {
        if (getControllingPassenger() instanceof Player pilot && pilot.isCreative()) {
            amount = -build().energy() / build().thrift(); // в творческом бак всегда полный
        }
        float now = Mth.clamp(energy() - amount * build().thrift(), 0, build().energy());
        if (now != energy()) {
            entityData.set(ENERGY, now);
        }
    }

    void repair(float amount) {
        heal(amount);
        limbs.heal(1.5F * amount / getMaxHealth());
        syncLimbs();
        if (isBroken() && getHealth() >= getMaxHealth() * MechTuning.REVIVE) {
            entityData.set(BROKEN, false);
        }
    }

    /** Приземлился с высоты: бьёт по земле вокруг. */
    private void landing() {
        if (isFlying()) {
            top = getY(); // высота считается с того места, где сложил крылья
            return;
        }
        if (!nearGround()) {
            top = Math.max(top, getY());
            return;
        }
        double fell = top - getY();
        top = -1.0E9;
        if (fell < MechTuning.STOMP_FROM || isInWater()) {
            return;
        }
        boolean slam = skills.slams(); // метеорный прыжок
        float power = slam ? 1 : (float) Mth.clamp(fell / 14, 0.2, 1);
        double radius = slam ? MechTuning.LEAP_RADIUS : MechTuning.STOMP_RADIUS * (0.5 + 0.5 * power);
        float damage = slam ? Skill.LEAP.power * MechTuning.LEAP_DAMAGE * build().force(3) : MechTuning.STOMP_DAMAGE * power;
        if (driven()) {
            for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius, 1.5, radius), this::canHit)) {
                if (target.getY() > getY() + 3) {
                    continue;
                }
                Vec3 away = target.position().subtract(position());
                double k = 1 - Mth.clamp((Math.sqrt(away.x * away.x + away.z * away.z) - getBbWidth() / 2) / radius, 0, 1);
                if (k > 0) {
                    skills.harm(target, (float) (damage * k), Skills.STRIKE);
                    skills.knock(target, away.multiply(1, 0, 1).normalize().scale(0.9 * k), 0.35 + 0.45 * k * power);
                }
            }
        }
        if (slam) {
            skills.landed();
            sound(MechSounds.METEOR, 1, 1);
        }
        Herd.scare(this, 18, 1.7);
        sound(MechSounds.LAND, 0.6F + 0.4F * power);
        show(slam ? MechNetwork.FX_SLAM : MechNetwork.FX_LAND, position(), new Vec3(0, 1, 0), power);
    }

    // ---------- Удары ----------

    void order(ServerPlayer pilot, int order) {
        // Кнопку удара запоминаем всегда: ударит, как только закроется люк.
        if (stuck() && order != MechNetwork.ATTACK_ON && order != MechNetwork.ATTACK_OFF && order != MechNetwork.FIRE_ON && order != MechNetwork.FIRE_OFF) {
            if (order == MechNetwork.WINGS_ON) {
                entityData.set(FLYING, false, true); // клиент поспешил: возвращаем как было
            }
            return;
        }
        switch (order) {
            case MechNetwork.ATTACK_ON -> attacking = true;
            case MechNetwork.ATTACK_OFF -> attacking = false;
            case MechNetwork.FIRE_ON -> firing = true;
            case MechNetwork.FIRE_OFF -> firing = false;
            case MechNetwork.WINGS_ON -> {
                boolean can = canFly() && !isInWater() && !has(SIEGE) && !skills.slams() && !frozen();
                entityData.set(FLYING, can, true);
            }
            case MechNetwork.WINGS_OFF -> entityData.set(FLYING, false, true);
            case MechNetwork.TAIL -> {
                lash();
            }
            case MechNetwork.JUMP -> {
                if (nearGround()) {
                    spend(MechTuning.JUMP_COST);
                    sound(MechSounds.JUMP, 0.9F);
                }
            }
            case MechNetwork.HOOK -> hook.toggle();
            case MechNetwork.SKILL_1, MechNetwork.SKILL_2, MechNetwork.SKILL_3, MechNetwork.SKILL_4 -> {
                int key = order - MechNetwork.SKILL_1;
                if (Skill.of(build(), key) == Skill.GRAPPLE) {
                    hook.toggle();
                    return;
                }
                if (able(key)) {
                    skills.press(key);
                } else {
                    tell(pilot, key == 0 && oddArms() ? "limb_pair" : "limb_need");
                }
            }
            case MechNetwork.WELD -> callLimb(pilot);
            case MechNetwork.SPEAR -> spear(pilot);
            case MechNetwork.SONAR -> sonar(pilot);
            case MechNetwork.MUSIC -> music(pilot);
            case MechNetwork.DODGE -> dodged();
            case MechNetwork.CHEST -> {
                if (own().carries() && isOwner(pilot)) {
                    Garage.trunk(pilot, this);
                }
            }
            case MechNetwork.VOICE -> {
                if (voiceWait <= 0 && whole(Limbs.HEAD)) {
                    voiceWait = 60;
                    shout();
                }
            }
            default -> { }
        }
    }

    /** Начинает приём без команды пилота. */
    void use(int key) {
        if (Skill.of(build(), key) == Skill.GRAPPLE) {
            hook.toggle();
            return;
        }
        skills.press(key);
    }

    /** Нажаты ли кнопки удара и оружия головы: пилот шлёт команды, титан решает сам. */
    void press(boolean attack, boolean fire) {
        attacking = attack;
        firing = fire;
    }

    /** Начинает удар хвостом. */
    void lash() {
        if (lashes()) {
            tailLeft = MechTuning.TAIL_PERIOD;
            entityData.set(TAIL_HIT, entityData.get(TAIL_HIT) + 1);
            spend(MechTuning.TAIL_COST);
        }
    }

    boolean lashes() {
        return whole(Limbs.TAIL) && tailLeft <= 0 && !tired && energy() > MechTuning.TAIL_COST;
    }

    /** Голова цела, не оглушена и её разряд готов. */
    boolean gunReady() {
        return whole(Limbs.HEAD) && deaf == 0 && (!MechTuning.bursts(build()) || shockWait == 0);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == VOICE_EVENT) {
            motion.voice = 34;
        } else {
            super.handleEntityEvent(event);
        }
    }

    /** Грудь: отсюда меряется удар. */
    public Vec3 chest() {
        Build build = build();
        return position().add(0, (waist() + build.torsoPart().high * 0.6) * Build.PIXEL, 0);
    }

    Vec3 look() {
        LivingEntity pilot = getControllingPassenger();
        return pilot == null ? Vec3.directionFromRotation(0, getYRot()) : pilot.getLookAngle();
    }

    /** Свои не страдают: хозяин, его питомцы и те, кого хозяину бить нельзя. */
    boolean canHit(LivingEntity target) {
        if (target == this || !target.isAlive() || target.isSpectator() || isOwner(target) || target.getVehicle() == this) {
            return false;
        }
        UUID mine = entityData.get(OWNER).orElse(null);
        if (target instanceof OwnableEntity pet && pet.getOwnerUUID() != null && pet.getOwnerUUID().equals(mine)) {
            return false;
        }
        Player owner = owner();
        return !(target instanceof Player other) || owner != null && !other.isCreative() && owner.canHarmPlayer(other);
    }

    DamageSource blame() {
        Player owner = owner();
        return owner != null ? damageSources().playerAttack(owner) : damageSources().mobAttack(this);
    }

    static void push(LivingEntity target, Vec3 to, double up) {
        if (target instanceof Mech mech) {
            mech.shove(to);
            return;
        }
        double hold = 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        if (hold > 0) {
            Vec3 speed = target.getDeltaMovement();
            target.setDeltaMovement(speed.x * 0.4 + to.x * hold, Math.max(speed.y, up * hold), speed.z * 0.4 + to.z * hold);
            target.hurtMarked = true;
        }
    }

    /** Все, кто ближе wide к отрезку удара. */
    List<LivingEntity> along(Vec3 from, Vec3 dir, double reach, double wide) {
        Vec3 to = from.add(dir.scale(reach));
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(wide), target -> {
            if (!canHit(target)) {
                return false;
            }
            Vec3 middle = target.getBoundingBox().getCenter();
            double t = Mth.clamp(middle.subtract(from).dot(dir), 0, reach);
            double body = Math.max(target.getBbWidth(), target.getBbHeight()) / 2;
            return middle.distanceTo(from.add(dir.scale(t))) < wide + body;
        });
    }

    /** Рука с буром, когда вторая рука другая. */
    @Nullable
    private Build bore() {
        for (int limb : new int[] {Limbs.ARM_RIGHT, Limbs.ARM_LEFT}) {
            Build hand = whole(limb) ? hand(limb) : null;
            if (hand != null && hand.armsPart() == Build.Arms.DRILL) {
                return hand;
            }
        }
        return null;
    }

    /** В прицеле порода, до которой бур достаёт, и никого живого перед ней. */
    private boolean rock(Build bore) {
        if (!MechTuning.DRILL_BREAKS || !(level() instanceof ServerLevel world) || !world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                || !(getControllingPassenger() instanceof ServerPlayer pilot)) {
            return false;
        }
        Vec3 from = chest();
        BlockHitResult hit = world.clip(new ClipContext(from, from.add(look().scale(bore.reach() + 1)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() == HitResult.Type.BLOCK && diggable(world, pilot, hit.getBlockPos()) && along(from, look(), bore.reach(), bore.armsPart().wide).isEmpty();
    }

    private void strike(Build build) {
        Build.Arms arms = build.armsPart();
        if (arms == Build.Arms.CANNONS) {
            skills.shoot(arm(entityData.get(SWING)) == Limbs.ARM_RIGHT ? 1 : -1, 0, false, build.hit());
            return;
        }
        boolean claws = arms == Build.Arms.CLAWS;
        boolean cuts = arms == Build.Arms.BLADES || claws;
        boolean pulls = arms == Build.Arms.MAGNETS;
        Vec3 from = chest();
        Vec3 dir = look();
        List<LivingEntity> targets = along(from, dir, build.reach(), arms.wide);
        skills.crystals(from, from.add(dir.scale(build.reach())), 0.8);
        // Бур рядом с другой рукой бьёт раз в 16 тиков, зато сразу за три укуса.
        float rage = claws ? skills.rage() : arms == Build.Arms.DRILL ? 3 : 1;
        for (LivingEntity target : targets) {
            if (claws) {
                target.invulnerableTime = 0; // бьют чаще, чем проходит краснота
            }
            skills.harm(target, build.hit() * rage, Skills.STRIKE);
            // Клешни держат врага рядом, чтобы разгон не сбивался.
            if (pulls) { // волна дёргает врага к роботу
                Vec3 way = position().subtract(target.position()).multiply(1, 0, 1);
                if (way.length() > 3) {
                    push(target, way.normalize().scale(MechTuning.MAGNET_PULL), 0.22);
                }
                continue;
            }
            skills.knock(target, dir.multiply(1, 0, 1).scale(claws ? 0.2 : cuts ? 0.6 : 1.7), claws ? 0.05 : cuts ? 0.2 : 0.5);
        }
        if (claws && !targets.isEmpty()) {
            Vec3 at = targets.get(0).getBoundingBox().getCenter();
            sound(at, MechSounds.SNAP, 0.9F, 0.85F + 0.55F * (rage - 1)); // разгон слышно: выше и выше
            show(MechNetwork.FX_CLAW, at, dir, rage - 1);
            skills.enrage();
            return;
        }
        if (!targets.isEmpty()) {
            Vec3 at = targets.get(0).getBoundingBox().getCenter();
            sound(at, cuts ? MechSounds.CUT : MechSounds.HIT, 1, 0.94F + random.nextFloat() * 0.12F);
            show(cuts ? MechNetwork.FX_CUT : MechNetwork.FX_HIT, at, dir, 1);
            return;
        }
        BlockHitResult hit = level().clip(new ClipContext(from, from.add(dir.scale(build.reach())), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.BLOCK) {
            sound(hit.getLocation(), cuts ? MechSounds.CUT : MechSounds.HIT, 0.7F, 0.8F + random.nextFloat() * 0.1F);
            show(cuts ? MechNetwork.FX_CUT : MechNetwork.FX_HIT, hit.getLocation(), Vec3.atLowerCornerOf(hit.getDirection().getNormal()), 0.6F);
            crush(hit);
        }
    }

    /** Укус бура: ранит всех перед собой и вгрызается в породу. */
    private void bite(Build build) {
        Build.Arms arms = build.armsPart();
        Vec3 from = chest();
        Vec3 dir = look();
        List<LivingEntity> targets = along(from, dir, build.reach(), arms.wide);
        skills.crystals(from, from.add(dir.scale(build.reach())), 0.8);
        for (LivingEntity target : targets) {
            target.invulnerableTime = 0;
            skills.harm(target, build.hit(), Skills.STRIKE);
            skills.knock(target, dir.multiply(1, 0, 1).scale(0.15), 0);
        }
        BlockHitResult hit = level().clip(new ClipContext(from, from.add(dir.scale(build.reach() + 1)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean rock = hit.getType() == HitResult.Type.BLOCK;
        if (!rock) {
            stopDig();
            if (!targets.isEmpty()) {
                Vec3 at = targets.get(0).getBoundingBox().getCenter();
                sound(at, MechSounds.GRIND, 0.7F, 1.1F);
                show(MechNetwork.FX_DIG, at, dir.scale(-1), 0.5F);
            }
            return;
        }
        Vec3 out = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
        sound(hit.getLocation(), MechSounds.GRIND, 0.8F, 0.95F);
        show(MechNetwork.FX_DIG, hit.getLocation(), out, 0.5F);
        if (MechTuning.DRILL_BREAKS && level() instanceof ServerLevel world && world.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)
                && getControllingPassenger() instanceof ServerPlayer pilot) {
            dig(world, pilot, hit, build);
        }
    }

    // ---------- Крюк ----------

    public Hook hook() {
        return hook;
    }

    /** Удар кошкой. */
    void hooked(LivingEntity prey, float damage) {
        skills.harm(prey, damage, Skills.STRIKE);
    }

    // ---------- Полёт и хвост ----------

    /** Сколько энергии просит полёт в этом тике. */
    private float airUse(Build build, Vec3 moved, double flat) {
        Build.Back wings = build.backPart();
        double all = moved.length();
        float cost = moved.y > 0.12 ? wings.climbCost : flat > 0.16 ? wings.cruiseCost : wings.hoverCost;
        // Пикирует даром: разгоняет вес, а не мотор.
        if (all > build.cruise() * 1.2 && build.boost() > build.cruise() * 1.05 && moved.y > -0.3 * all) {
            cost = wings.cruiseCost * MechTuning.BOOST_COST;
        } else if (moved.y < -0.3 * all && all > 0.2) {
            cost *= 0.3F;
        }
        return cost * build.airCost();
    }

    /** Хвост клюёт того, кто впереди. Бить некого - подваривает самую помятую деталь. */
    private void tailStrike(Build build) {
        LivingEntity first = null;
        for (LivingEntity target : along(chest(), look(), build.tailReach(), 1.8)) {
            first = first == null || target.distanceToSqr(this) < first.distanceToSqr(this) ? target : first;
        }
        if (first != null) {
            zap(first, build.tailDamage(), Skills.STRIKE);
            Vec3 at = first.getBoundingBox().getCenter();
            sound(at, MechSounds.STING, 1, 0.95F + random.nextFloat() * 0.1F);
            show(MechNetwork.FX_STING, at, Vec3.ZERO, 1);
            return;
        }
        int worst = -1;
        for (int limb = 0; limb < Limbs.COUNT; limb++) {
            if (whole(limb) && limbPart(limb) < 0.95F && (worst < 0 || limbPart(limb) < limbPart(worst))) {
                worst = limb;
            }
        }
        if (worst >= 0 && energy() > MechTuning.TAIL_MEND_COST) {
            spend(MechTuning.TAIL_MEND_COST);
            limbs.mend(worst, MechTuning.TAIL_MEND * build.force(4));
            syncLimbs();
            Vec3 at = limbAt(worst);
            sound(at, MechSounds.WELD, 0.8F, 1);
            show(MechNetwork.FX_WELD, at, new Vec3(0, 0.6, 0), worst);
        }
    }

    void zap(LivingEntity target, float damage, int how) {
        target.invulnerableTime = 0;
        skills.harm(target, damage, how);
        // Без частиц: ток рисуем сами.
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 4, false, false));
    }

    // ---------- Оружие головы ----------

    /** Считает возраст луча и купола одинаково на сервере и у каждого клиента. */
    private void weapons() {
        int charge = MechTuning.charge(build());
        if (entityData.get(BEAM)) {
            beamAge++;
            beamLeft = 0;
        } else {
            if (beamAge >= charge) {
                beamLeft = MechTuning.BEAM_FADE;
                beamLast = MechTuning.beamPower(build(), beamAge);
            } else if (beamLeft > 0) {
                beamLeft--;
            }
            beamAge = -1;
        }
        int serial = entityData.get(SHOCK);
        if (shockSeen == Integer.MIN_VALUE) {
            shockSeen = serial;
        }
        if (serial != shockSeen) {
            shockSeen = serial;
            shockAge = 0;
            shockWait = MechTuning.shockCooldown(build());
        } else if (shockAge >= 0 && ++shockAge >= MechTuning.burstCharge(build()) + MechTuning.burstTime(build()) || isBroken()) {
            shockAge = -1;
        }
        shockWait = Math.max(0, shockWait - 1);
    }

    /** Сервер: включает и ведёт оружие. Возвращает расход за тик. */
    private float arsenal(Build build, boolean able) {
        able &= whole(Limbs.HEAD) && deaf == 0;
        if (MechTuning.bursts(build)) {
            boolean raven = build.headPart() == Build.Head.RAVEN;
            float cost = raven ? MechTuning.SCREAM_COST : MechTuning.SHOCK_COST;
            if (firing && able && shockWait == 0 && shockAge < 0 && energy() >= cost) {
                entityData.set(SHOCK, entityData.get(SHOCK) + 1);
                spend(cost);
                sound(raven ? MechSounds.INHALE : MechSounds.SHOCK_CHARGE, 1);
            }
            if (!raven) {
                shock();
            } else if (shockAge == MechTuning.SCREAM_CHARGE && able) {
                skills.scream(muzzle());
            }
            return 0;
        }
        boolean on = firing && able && (beamAge >= 0 || energy() > 12);
        if (on != entityData.get(BEAM)) {
            entityData.set(BEAM, on);
            if (!on && beamAge >= MechTuning.charge(build)) {
                sound(MechSounds.BEAM_FADE, 0.7F);
                show(MechNetwork.FX_FUME, muzzle(), Vec3.ZERO, 1);
            }
        }
        return on ? beam(build) : 0;
    }

    /** Примерное дуло на сервере: точное есть только в модели у клиента. */
    private Vec3 muzzle() {
        Build build = build();
        LivingEntity pilot = getControllingPassenger();
        Vec3 flat = gaze(1).multiply(1, 0, 1);
        Vec3 ahead = pilot != null ? Vec3.directionFromRotation(0, pilot.getYRot()) : flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, getYRot()) : flat.normalize();
        return position().add(ahead.scale(12 * Build.PIXEL)).add(0, (waist() + build.torsoPart().high + 7) * Build.PIXEL, 0);
    }

    /** Куда упрётся луч из дула: пилот целится прицелом, голова бьёт туда же. */
    public BlockHitResult beamHit(Vec3 from, float partialTick) {
        double range = MechTuning.beamRange(build());
        LivingEntity pilot = getControllingPassenger();
        Vec3 look = gaze(partialTick);
        Vec3 eye = pilot == null ? gazes() ? chest() : from : pilot.getEyePosition(partialTick);
        Vec3 goal = level().clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
        Vec3 dir = goal.subtract(from);
        // Стена вплотную к голове: бьём просто вперёд.
        dir = dir.dot(look) < 1.5 ? look : dir.normalize();
        return level().clip(new ClipContext(from, from.add(dir.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
    }

    private float beam(Build build) {
        boolean laser = build.headPart() == Build.Head.CYCLOPS;
        int charge = MechTuning.charge(build);
        if (beamAge == 0) {
            sound(MechSounds.BEAM_CHARGE, 0.9F, laser ? 1.7F : 1);
            stage = 0;
        }
        if (beamAge < charge) {
            return 0.4F;
        }
        Vec3 from = muzzle();
        BlockHitResult hit = beamHit(from, 1);
        Vec3 way = hit.getLocation().subtract(from);
        Vec3 dir = way.normalize();
        float power = MechTuning.beamPower(build, beamAge);
        if (beamAge == charge) {
            sound(laser ? MechSounds.LASER_FIRE : MechSounds.BEAM_FIRE, 1);
            show(laser ? MechNetwork.FX_LASER : MechNetwork.FX_FIRE, from, dir, 1);
        }
        if (Melt.stage(power) > stage) { // разгорелся ещё на ступень
            stage = Melt.stage(power);
            if (!laser) {
                sound(MechSounds.SURGE, 0.7F + 0.08F * stage, 0.85F + 0.1F * stage);
                show(MechNetwork.FX_SURGE, from, dir, stage);
            }
        }
        float full = laser ? 0 : power / MechTuning.beamTop(build);
        if (beamAge % 5 == 0) {
            skills.crystals(from, hit.getLocation(), 0.5);
            for (LivingEntity target : along(from, dir, way.length(), laser ? 0.5 : 0.6 + 0.6 * Melt.width(power))) {
                target.invulnerableTime = 0;
                skills.harm(target, build.gunGrow() * (laser ? MechTuning.LASER_DAMAGE : MechTuning.BEAM_DAMAGE + MechTuning.BEAM_DAMAGE_MORE * full), Skills.STRIKE);
                if (!laser) {
                    target.igniteForSeconds(4);
                    skills.knock(target, dir.multiply(1, 0, 1).scale(0.3), 0.05);
                }
            }
        }
        if (!laser && hit.getType() == HitResult.Type.BLOCK) {
            burner.burn(this, getControllingPassenger() instanceof ServerPlayer pilot ? pilot : null, from, hit.getLocation(), power, MechTuning.melts(build, power), beamAge);
        }
        return laser ? MechTuning.LASER_COST : MechTuning.BEAM_COST + MechTuning.BEAM_COST_MORE * full;
    }

    /** Купол тока вокруг робота: первый удар сильный, потом жжёт всех внутри и держит на месте. Мирных не трогает. */
    private void shock() {
        int age = shockAge - MechTuning.SHOCK_CHARGE;
        if (age < 0 || age % 5 != 0) {
            return;
        }
        Vec3 core = chest();
        if (age == 0) {
            sound(MechSounds.SHOCK, 1);
            show(MechNetwork.FX_SHOCK, core, Vec3.ZERO, (float) MechTuning.shockRadius(build()));
        }
        double r = MechTuning.shockRadius(build());
        List<Integer> caught = new ArrayList<>();
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, new AABB(core, core).inflate(r), this::canHit)) {
            if (!skills.foe(target) || target.getBoundingBox().getCenter().distanceTo(core) > r + 1) {
                continue;
            }
            caught.add(target.getId());
            if (age % 10 == 0) {
                zap(target, build().gunGrow() * (age == 0 ? MechTuning.SHOCK_DAMAGE : MechTuning.SHOCK_DAMAGE_MORE), Skills.STRIKE);
            }
        }
        if (!caught.isEmpty()) {
            PacketDistributor.sendToPlayersTrackingEntity(this, new MechNetwork.Shocked(getId(), caught));
        }
    }

    /** Заряд луча 0..1, иначе 0. */
    public float charging(float partialTick) {
        int charge = MechTuning.charge(build());
        return beamAge < 0 || beamAge >= charge ? 0 : Mth.clamp((beamAge + partialTick) / charge, 0.01F, 1);
    }

    public float beamPower(float partialTick) {
        return beamAge >= 0 ? MechTuning.beamPower(build(), beamAge + partialTick) : beamLast;
    }

    /** Луч виден: 1 = горит, к нулю гаснет. */
    public float beamFade(float partialTick) {
        int charge = MechTuning.charge(build());
        return beamAge >= charge ? Math.min(1, (beamAge - charge + partialTick) / 2) : Math.max(0, (beamLeft - partialTick) / MechTuning.BEAM_FADE);
    }

    public float shockCharge(float partialTick) {
        int charge = MechTuning.burstCharge(build());
        return shockAge < 0 || shockAge >= charge ? 0 : Mth.clamp((shockAge + partialTick) / charge, 0.01F, 1);
    }

    /** Сила купола: в конце гаснет. */
    public float field(float partialTick) {
        return shockAge < MechTuning.SHOCK_CHARGE || build().headPart() != Build.Head.KNIGHT ? 0 : Mth.clamp((MechTuning.SHOCK_CHARGE + MechTuning.SHOCK_FIELD - shockAge - partialTick) / 14, 0, 1);
    }

    /** Купол раскрывается за полсекунды. */
    public float fieldRadius(float partialTick) {
        float t = 1 - Mth.clamp((shockAge - MechTuning.SHOCK_CHARGE + partialTick) / 10, 0, 1);
        return (float) MechTuning.shockRadius(build()) * (1 - t * t * t);
    }

    /** Готовность разряда рыцаря 0..1. */
    public float shockReady() {
        return 1 - shockWait / (float) MechTuning.shockCooldown(build());
    }

    // ---------- Приёмы: см. Skill и Skills ----------

    /** Возраст приёма, перезарядка и плавные переходы: одинаково на сервере и у каждого клиента. */
    private void skillTick() {
        int now = entityData.get(SKILL);
        if (skillSeen == Integer.MIN_VALUE) {
            skillSeen = now;
        }
        for (int key = 0; key < waits.length; key++) {
            waits[key] = Math.max(0, waits[key] - 1);
        }
        if (now != skillSeen) {
            skillSeen = now;
            int key = (now & 15) - 1;
            skill = Skill.of(build(), key);
            skillAge = 0;
            waits[key] = skill.cooldown;
            skillWay = Vec3.ZERO;
        } else if (skill != null && (++skillAge > skill.busy || isBroken() || skill == Skill.LEAP && skillAge > MechTuning.LEAP_AT + 9 && nearGround())) {
            skill = null;
            skillAge = -1;
            prey = null;
        }
        for (int i = 0; i < modes.length; i++) {
            modesWas[i] = modes[i];
            float goal = has(1 << i) ? 1 : 0;
            modes[i] += Mth.clamp(goal - modes[i], -0.12F, 0.12F);
        }
    }

    void begin(int key) {
        entityData.set(SKILL, ((entityData.get(SKILL) >> 4) + 1 & 0xFFFFF) << 4 | key + 1);
    }

    /** Можно ли начать приём прямо сейчас. */
    boolean free(int key) {
        return waits[key] == 0 && skill == null && driven() && !tired && !frozen() && deaf == 0;
    }

    void switchModes(int bits, float shieldLeft) {
        entityData.set(MODE, bits);
        entityData.set(SHIELD_LEFT, shieldLeft);
    }

    public boolean has(int mode) {
        return (entityData.get(MODE) & mode) != 0;
    }

    /** Насколько включён режим 0..1, с плавностью. */
    public float mode(int mode, float partialTick) {
        int i = mode == SIEGE ? 0 : mode == PHANTOM ? 1 : 2;
        return Mth.lerp(partialTick, modesWas[i], modes[i]);
    }

    public float shieldLeft() {
        return entityData.get(SHIELD_LEFT);
    }

    /** Заряд ультимейта 0..1. */
    public float charged() {
        return entityData.get(CHARGE);
    }

    void charge(float add) {
        float was = charged();
        float now = Mth.clamp(was + add, 0, 1);
        if (now != was) {
            entityData.set(CHARGE, now);
            if (now >= 1) {
                sound(MechSounds.READY, 0.9F, 1);
            }
        }
    }

    /** Гарпун заряжен: по анимации, поэтому только на клиенте. */
    public float spearReady() {
        return 1 - motion.spear / (float) (MechTuning.SPEAR_REST - 14);
    }

    /** Готовность приёма 0..1. */
    public float ready(int key) {
        return key == Skill.ULTIMATE ? charged() : 1 - waits[key] / (float) Skill.of(build(), key).cooldown;
    }

    @Nullable
    public Skill skill() {
        return skill;
    }

    public int skillAge() {
        return skillAge;
    }

    /** Заморожен или прижат: не ходит и не бьёт. */
    public boolean frozen() {
        MobEffectInstance slow = getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        return slow != null && slow.getAmplifier() >= FROZEN;
    }

    void freeze(int ticks) {
        if (thaw == 0) {
            thaw = ticks + MechTuning.FROST_REST;
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, FROZEN, false, false));
        }
    }

    /** Крик оглушил: луч гаснет, оружие и приёмы на время молчат. */
    void deafen(int ticks) {
        deaf = Math.max(deaf, ticks);
        addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1, false, false));
    }

    /** Высота пола рядом с y: см. Skills.floor. Клиенту нужна та же земля, что и серверу. */
    public static double floor(Level level, double x, double y, double z) {
        return Skills.floor(level, x, y, z);
    }

    /** Случайное число от -most до most. */
    double random(double most) {
        return (random.nextDouble() * 2 - 1) * most;
    }

    /** Блоки слоя, который сейчас грызёт бур. */
    private List<BlockPos> layer(BlockPos middle, Direction.Axis axis, int r) {
        List<BlockPos> all = new ArrayList<>();
        for (int a = -r; a <= r; a++) {
            for (int b = -r; b <= r; b++) {
                all.add(switch (axis) {
                    case X -> middle.offset(0, a, b);
                    case Y -> middle.offset(a, 0, b);
                    case Z -> middle.offset(a, b, 0);
                });
            }
        }
        return all;
    }

    /** Трещины на блоках, как от кирки. stage -1 = убрать. У каждого блока слоя свой номер, иначе игра покажет одну трещину. */
    private void cracks(ServerLevel world, int stage) {
        int number = 0;
        for (BlockPos pos : layer(digAt, digAxis, 2)) {
            boolean ours = Math.max(Math.abs(pos.getX() - digAt.getX()), Math.max(Math.abs(pos.getY() - digAt.getY()), Math.abs(pos.getZ() - digAt.getZ()))) <= build().drillSize();
            world.destroyBlockProgress(-(getId() * 32 + number++ + 1), pos, ours && !world.getBlockState(pos).isAir() ? stage : -1);
        }
    }

    private void stopDig() {
        if (digAt != null && level() instanceof ServerLevel world) {
            cracks(world, -1);
        }
        digAt = null;
        digTicks = 0;
    }

    /** Воду, бедрок, сундуки и сам ангар не трогаем. */
    private static boolean diggable(ServerLevel world, ServerPlayer pilot, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        float hard = state.getDestroySpeed(world, pos);
        return !state.isAir() && hard >= 0 && hard <= MechTuning.DRILL_HARDEST && !state.hasBlockEntity() && state.getFluidState().isEmpty()
                && !(state.getBlock() instanceof HangarBlock) && world.mayInteract(pilot, pos);
    }

    /** Слой ломается целиком, когда поддастся самый крепкий его блок. Добыча падает на землю, как от алмазной кирки. */
    private void dig(ServerLevel world, ServerPlayer pilot, BlockHitResult hit, Build build) {
        Direction.Axis axis = hit.getDirection().getAxis();
        int r = build.drillSize();
        if (digAt == null || axis != digAxis || !layer(digAt, digAxis, r).contains(hit.getBlockPos())) {
            stopDig();
            digAt = hit.getBlockPos().immutable();
            digAxis = axis;
        }
        List<BlockPos> blocks = layer(digAt, axis, r).stream().filter(pos -> diggable(world, pilot, pos)).toList();
        if (blocks.isEmpty()) {
            stopDig();
            return;
        }
        digTicks += build.armsPart().period;
        float need = 1;
        for (BlockPos pos : blocks) {
            need = Math.max(need, build.drillTime(world.getBlockState(pos).getDestroySpeed(world, pos)));
        }
        if (digTicks < need && !pilot.isCreative()) {
            cracks(world, Math.min(9, (int) (10 * digTicks / need)));
            return;
        }
        BlockState first = null;
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        for (BlockPos pos : blocks) {
            BlockState state = world.getBlockState(pos);
            if (state.isAir() || NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(world, pos, state, pilot)).isCanceled()) {
                continue;
            }
            world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            if (!pilot.isCreative()) {
                Block.dropResources(state, world, pos, null, pilot, tool);
            }
            first = first == null ? state : first;
        }
        BlockPos middle = digAt;
        stopDig();
        if (first != null) {
            world.playSound(null, middle, first.getSoundType().getBreakSound(), SoundSource.BLOCKS, 0.9F, 0.8F);
        }
    }

    // ---------- Урон ----------

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        return super.isInvulnerableTo(source) || dodge > 0 || isAssembling() || isBroken() || isOwner(source.getEntity()) || source.is(DamageTypes.IN_WALL)
                || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_DROWNING);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        doomed = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY); // /kill и падение в пустоту
        float before = getHealth();
        boolean hit = super.hurt(source, has(SIEGE) && !doomed ? amount * MechTuning.SIEGE_TAKE : amount);
        if (hit && source.getDirectEntity() instanceof EnderDragon beast) { // дракон сшибает и робота: ходит он у клиента, поэтому толчок шлём туда
            shove(position().subtract(beast.position()).multiply(1, 0, 1).normalize().scale(2.2).add(0, 0.5, 0));
        }
        if (hit && !doomed && level() instanceof ServerLevel) {
            wound(source, before - getHealth());
        }
        return hit;
    }

    // ---------- Тело по частям: см. Limbs ----------

    /** Прошедший урон достаётся ещё и той детали, в которую попали. */
    private void wound(DamageSource source, float dealt) {
        if (dealt <= 0) {
            return;
        }
        Entity by = source.getDirectEntity();
        Build build = build();
        int packed = entityData.get(LIMBS);
        int limb;
        Vec3 dir = new Vec3(random(1), 0, random(1));
        if (by == null) {
            limb = Limbs.any(build, packed, random::nextDouble);
        } else {
            Vec3 from = by.position();
            if (by instanceof Mech other) { // титан бьёт туда, куда целится
                from = other.chest();
                dir = other.look();
            } else if (by instanceof LivingEntity living) { // пилот бьёт туда, куда смотрит, моб - прямо перед собой
                from = living.getEyePosition();
                dir = living instanceof Player ? living.getLookAngle() : getBoundingBox().getCenter().subtract(from).multiply(1, 0, 1);
            } else { // стрела или снаряд: вдоль полёта
                dir = by.getDeltaMovement().lengthSqr() > 0.001 ? by.getDeltaMovement() : getBoundingBox().getCenter().subtract(from);
            }
            dir = dir.lengthSqr() < 1.0E-6 ? new Vec3(0, -1, 0) : dir.normalize();
            if (!(by instanceof LivingEntity)) {
                from = from.subtract(dir.scale(4));
            }
            limb = Limbs.aim(build, packed, waist(), isFlying(), inside(from.subtract(position()), 1 / Build.PIXEL), inside(dir, 1), random::nextDouble);
        }
        if (limb == Limbs.TORSO) {
            return;
        }
        // Мелочь вроде зомби только царапает: отрывают роботы и сильные удары.
        boolean scratch = dealt < MechTuning.HEAVY_BLOW && !(by instanceof Player) && !(by instanceof Mech);
        boolean off = limbs.hurt(limb, scratch ? dealt * MechTuning.SCRATCH : dealt, limbHealth());
        if (off) {
            tear(limb, dir);
        }
        syncLimbs();
    }

    /** Направление или точка в осях модели: вправо, вверх, назад. */
    private double[] inside(Vec3 v, double k) {
        return new double[] {v.dot(Vec3.directionFromRotation(0, getYRot() + 90)) * k, v.y * k, -v.dot(Vec3.directionFromRotation(0, getYRot())) * k};
    }

    /** Оторвёт деталь сама, без удара: титан разваливается, или на её место ставят другую. */
    void shed(int limb, Vec3 dir) {
        limbs.set(limb, 0);
        tear(limb, dir);
        syncLimbs();
    }

    private void tear(int limb, Vec3 dir) {
        Vec3 at = limbAt(limb);
        Vec3 side = at.subtract(position()).multiply(1, 0, 1);
        Vec3 out = side.lengthSqr() < 0.04 ? new Vec3(random(1), 0, random(1)) : side.normalize();
        // Ноги вылетают из-под корпуса дальше остального: иначе он ляжет прямо на них.
        Vec3 flat = dir.multiply(1, 0, 1);
        Vec3 push = limb == Limbs.LEGS ? (flat.lengthSqr() < 0.04 ? out : flat.normalize()).scale(0.62).add(0, 0.26, 0)
                : flat.scale(0.26).add(out.scale(0.16)).add(random(0.05), 0.38, random(0.05));
        LooseLimb loose = MechForgeMod.LOOSE_LIMB.get().create(level());
        if (loose != null) {
            Build alien = grafts()[limb];
            loose.tornFrom(this, alien == null ? Limbs.slot(limb) == 2 ? shown().grafted(2, own().sided(limb == Limbs.ARM_LEFT)) : shown() : build().grafted(Limbs.slot(limb), alien).colored(alien), alien == null ? entityData.get(OWNER).orElse(null) : null, serial, limb, at, push);
            level().addFreshEntity(loose);
        }
        if (borrowed(limb)) { // чужая улетела: место пустое, своя, может быть, ещё лежит рядом
            ungraft(limb, 0);
        }
        sound(at, MechSounds.TEAR, 1, 0.94F + random.nextFloat() * 0.12F);
        show(MechNetwork.FX_TEAR, at, push, limb);
        if ((limb == Limbs.WING_RIGHT || limb == Limbs.WING_LEFT) && isFlying()) {
            entityData.set(FLYING, false, true); // на одном крыле не летают
        }
        if (limb == Limbs.LEGS) {
            skills.legless();
        }
        if (limb == Limbs.ARM_RIGHT || limb == Limbs.ARM_LEFT) {
            skills.armless();
        }
        if (getControllingPassenger() instanceof Player pilot) {
            pilot.displayClientMessage(Component.translatable("message.mechforge.limb_torn", limbName(limb)), true);
        }
    }

    private static Component limbName(int limb) {
        return Component.translatable("limb.mechforge." + limb);
    }

    private static void tell(Player player, String what) {
        player.displayClientMessage(Component.translatable("message.mechforge." + what), true);
    }

    /** Из кабины: сначала своя оторванная, потом чужая на пустое место, а если всё цело, чужая вместо своей. */
    private void callLimb(ServerPlayer pilot) {
        LooseLimb best = null;
        double least = 1.0E9;
        for (LooseLimb loose : level().getEntitiesOfClass(LooseLimb.class, getBoundingBox().inflate(MechTuning.WELD_REACH_PILOT), one -> !one.homing())) {
            int limb = loose.limb();
            boolean mine = loose.belongs(this);
            if (mine && whole(limb) || !roomFor(loose) || !mine && whole(limb) && same(loose)) {
                continue;
            }
            double rank = loose.distanceToSqr(this) + (mine ? 0 : whole(limb) ? 2.0E6 : 1.0E6);
            if (rank < least) {
                least = rank;
                best = loose;
            }
        }
        if (best == null) {
            tell(pilot, "limb_none");
        } else if (energy() < MechTuning.WELD_COST) {
            tell(pilot, "limb_fuel");
        } else {
            spend(MechTuning.WELD_COST);
            take(best);
        }
    }

    /** Точно такая же деталь уже стоит: менять незачем. */
    boolean same(LooseLimb loose) {
        int slot = Limbs.slot(loose.limb());
        Build now = slot == 2 ? hand(loose.limb()) : grafts()[loose.limb()] != null ? grafts()[loose.limb()] : build();
        Build other = loose.build();
        return now.slot(slot) == other.slot(slot) && now.level(slot) == other.level(slot) && now.trophy(slot) == other.trophy(slot);
    }

    /** Деталь летит к роботу. Место занято - прежняя отваливается. */
    void take(LooseLimb loose) {
        if (whole(loose.limb())) {
            shed(loose.limb(), Vec3.directionFromRotation(0, getYRot()).scale(-0.6));
        }
        loose.call(this);
    }

    /** Деталь встала на место. */
    void welded(int limb, float part) {
        limbs.set(limb, part);
        syncLimbs();
        Vec3 at = limbAt(limb);
        sound(at, MechSounds.DOCK, 1, 1);
        show(MechNetwork.FX_WELD, at, new Vec3(0, 0.6, 0), limb);
        if (getControllingPassenger() instanceof Player pilot) {
            pilot.displayClientMessage(Component.translatable("message.mechforge.limb_back", limbName(limb)), true);
        }
    }

    /** У ангара пропавшие детали появляются снова, по одной. */
    private void regrow() {
        regrow = torn() ? regrow + 40 : 0;
        if (regrow < MechTuning.REGROW) {
            return;
        }
        for (int limb = 0; limb < Limbs.COUNT; limb++) {
            if (Limbs.exists(build(), limb) && !whole(limb) && roomFor(limb)) {
                regrow = 0;
                welded(limb, MechTuning.WELD_HEALTH);
                return;
            }
        }
    }

    private void syncLimbs() {
        if (entityData.get(LIMBS) != limbs.packed()) {
            entityData.set(LIMBS, limbs.packed());
        }
        base(Attributes.STEP_HEIGHT, whole(Limbs.LEGS) ? build().legsPart().step : 1.1);
    }

    /** Деталь есть в сборке и не оторвана. */
    public boolean whole(int limb) {
        return limbPart(limb) > 0 && Limbs.exists(build(), limb);
    }

    /** Прочность детали 0..1, 0 = оторвана. */
    public float limbPart(int limb) {
        return Limbs.part(entityData.get(LIMBS), limb);
    }

    /** Чего-то не хватает. */
    private boolean torn() {
        for (int limb = 0; limb < Limbs.COUNT; limb++) {
            if (Limbs.exists(build(), limb) && !whole(limb)) {
                return true;
            }
        }
        return false;
    }

    /** Что-то помято, но держится. */
    private boolean worn() {
        for (int limb = 0; limb < Limbs.COUNT; limb++) {
            if (whole(limb) && limbPart(limb) < 1) {
                return true;
            }
        }
        return false;
    }

    /** С ногами робот снова встанет во весь рост: хватит ли места. */
    boolean roomFor(int limb) {
        return limb != Limbs.LEGS || fits(build(), position());
    }

    boolean roomFor(LooseLimb loose) {
        if (Limbs.slot(loose.limb()) == 4 && !backFor(loose.limb())) {
            return false;
        }
        return loose.limb() != Limbs.LEGS || fits(build().grafted(3, loose.build()), position());
    }

    /** Спина одна: крылу мешают хвост и сундук, хвосту - всё остальное. */
    private boolean backFor(int limb) {
        Build now = build();
        return now.back() == 0 || (limb == Limbs.TAIL ? now.tailed() : now.flies());
    }

    private static int arm(int swing) {
        return Math.floorMod(swing, 2) == 0 ? Limbs.ARM_RIGHT : Limbs.ARM_LEFT;
    }

    private boolean armed() {
        return whole(Limbs.ARM_RIGHT) || whole(Limbs.ARM_LEFT);
    }

    private boolean bothArms() {
        return whole(Limbs.ARM_RIGHT) && whole(Limbs.ARM_LEFT);
    }

    public boolean canFly() {
        return whole(Limbs.WING_RIGHT) && whole(Limbs.WING_LEFT);
    }

    /** Хватает ли деталей для приёма: рукам нужны обе руки, ногам ноги. */
    public boolean able(int key) {
        if (Skill.of(build(), key) == Skill.GRAPPLE) {
            return hook.arm() >= 0;
        }
        if (key == 0 && bothArms() && oddArms()) { // эти два приёма делает одна правая рука
            Skill skill = Skill.of(build(), 0);
            return (skill == Skill.QUAKE || skill == Skill.HARPOON) && hand(Limbs.ARM_RIGHT).arms() == build().arms();
        }
        return key == 0 ? bothArms() : key != 1 || whole(Limbs.LEGS);
    }

    /** Высота пояса сейчас, пиксели модели: без ног робот лежит. */
    public float waist() {
        return Mth.lerp(sunk, build().torsoPart().waist, build().stump());
    }

    /** Середина детали в мире. */
    public Vec3 limbAt(int limb) {
        float[] box = Limbs.box(build(), limb, waist(), isFlying());
        return position().add(point((box[0] + box[3]) / 2, (box[1] + box[4]) / 2, -(box[2] + box[5]) / 2));
    }

    /** Робот не умирает, а ломается: оседает и ждёт ремонта. */
    @Override
    public void setHealth(float health) {
        if (health <= 0 && !doomed && level() instanceof ServerLevel) {
            super.setHealth(1);
            if (!isBroken()) {
                breakDown();
            }
            return;
        }
        super.setHealth(health);
    }

    /** Урон, от которого не спасает ничто: /kill и пустота. */
    boolean isDoomed() {
        return doomed;
    }

    void breakDown() {
        entityData.set(BROKEN, true);
        calm();
        sound(MechSounds.BREAK, 1);
        show(MechNetwork.FX_BREAK, chest(), new Vec3(0, 1, 0), 1);
        if (getFirstPassenger() instanceof Player pilot) {
            pilot.displayClientMessage(Component.translatable("message.mechforge.broken"), true);
            startExit(pilot);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return MechSounds.DOCK.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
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

    // ---------- Звук и эффекты ----------

    private void sound(DeferredHolder<SoundEvent, SoundEvent> sound, float volume) {
        sound(position().add(0, 3, 0), sound, volume, 0.95F + random.nextFloat() * 0.1F);
    }

    void sound(DeferredHolder<SoundEvent, SoundEvent> sound, float volume, float pitch) {
        sound(position().add(0, 5, 0), sound, volume, pitch);
    }

    void sound(Vec3 at, DeferredHolder<SoundEvent, SoundEvent> sound, float volume, float pitch) {
        level().playSound(null, at.x, at.y, at.z, sound.get(), SoundSource.PLAYERS, volume, pitch);
    }

    void show(int what, Vec3 at, Vec3 dir, float power) {
        PacketDistributor.sendToPlayersTrackingEntity(this, new MechNetwork.Shown(what, getId(), at.toVector3f(), dir.toVector3f(), power));
    }

    private void play(Vec3 at, DeferredHolder<SoundEvent, SoundEvent> sound, float volume, float pitch) {
        level().playLocalSound(at.x, at.y, at.z, sound.get(), SoundSource.PLAYERS, volume, pitch, false);
    }

    // ---------- Анимация, только клиент ----------

    private void animate() {
        Vec3 moved = new Vec3(getX() - xo, getY() - yo, getZ() - zo);
        Vec3 ahead = Vec3.directionFromRotation(0, getYRot());
        Vec3 right = Vec3.directionFromRotation(0, getYRot() + 90);
        LivingEntity pilot = getControllingPassenger();
        boolean sealed = sealed();
        motion.build = build();
        motion.grafts = grafts();
        motion.hands = new Build.Arms[] {hand(Limbs.ARM_RIGHT).armsPart(), hand(Limbs.ARM_LEFT).armsPart()};
        motion.ahead = moved.dot(ahead);
        motion.right = moved.dot(right);
        motion.rise = moved.y;
        motion.air = !isBroken() && !nearGround();
        motion.turn = Mth.wrapDegrees(getYRot() - yRotO);
        motion.swing = entityData.get(SWING);
        motion.drilling = entityData.get(DRILLING);
        motion.lid = (entityData.get(CHEST) & 1) != 0;
        motion.full = (entityData.get(CHEST) & 2) != 0;
        motion.flying = isFlying();
        motion.tailHit = entityData.get(TAIL_HIT);
        motion.hookArm = hook.mode() == Hook.NONE ? -1 : hook.arm() == Limbs.ARM_LEFT ? 1 : 0;
        if (motion.hookArm >= 0) { // рука смотрит на кошку, лебёдка крутится вслед за тросом
            Vec3 way = hook.anchor(1).subtract(chest());
            double side = way.dot(right);
            motion.hookYaw = (float) (Mth.atan2(side, way.dot(ahead)) * Mth.RAD_TO_DEG);
            motion.hookPitch = (float) (Mth.atan2(way.y, Math.sqrt(way.x * way.x + way.z * way.z)) * Mth.RAD_TO_DEG);
            motion.hookFar = (float) Math.min(way.length(), hook.age() * MechTuning.HOOK_SPEED);
            motion.hookHolds = hook.latched();
        }
        motion.beam = beamAge;
        motion.shock = shockAge;
        motion.skill = skill;
        motion.skillAge = skillAge;
        motion.siege = has(SIEGE);
        motion.charge = charged();
        motion.gone = 0;
        for (int limb = 0; limb < Limbs.COUNT; limb++) {
            motion.gone |= limbPart(limb) > 0 ? 0 : 1 << limb;
        }
        motion.sunk = sunk;
        motion.marine = marine();
        motion.swims = marine() && submerged() && !nearGround();
        motion.music = plays();
        motion.fury = fury();
        int shot = entityData.get(SPEAR);
        if (spearSeen != Integer.MIN_VALUE && shot != spearSeen) {
            motion.spear = MechTuning.SPEAR_REST - 14;
        }
        spearSeen = shot;
        boolean quick = isFlying() && moved.length() > motion.build.cruise() * 1.3 && moved.y > -0.5 * moved.length();
        dashed = quick && !fast;
        fast = quick;
        motion.broken = isBroken();
        motion.assembling = entityData.get(ASSEMBLING);
        motion.pain = hurtTime > 8;
        motion.piloted = pilot != null || gazes();
        Player owner = owner();
        // Засыпает, когда хозяин ушёл, и просыпается, когда он рядом.
        awake = driven() || owner != null && owner.distanceToSqr(this) < 18 * 18 ? 160 : Math.max(0, awake - 1);
        motion.powered = awake > 0;
        motion.twist = 0;
        motion.headYaw = 0;
        motion.headPitch = 0;
        motion.aim = 0;
        if (pilot != null && sealed || gazes()) {
            float yaw = pilot == null ? getYHeadRot() : pilot.getYRot();
            float pitch = pilot == null ? getXRot() : pilot.getXRot();
            float limit = MechTuning.TWIST;
            float off = Mth.wrapDegrees(yaw - getYRot());
            motion.twist = Mth.clamp(off, -limit, limit);
            motion.headYaw = Mth.clamp(off - motion.twist, -60, 60);
            motion.aim = pitch;
            // С лучом и в полёте голова задирается сильнее: дуло должно смотреть в цель.
            boolean free = beamAge >= 0 || isFlying() || hook.carries();
            motion.headPitch = Mth.clamp(pitch, free ? -58 : -35, free ? 52 : 40);
        } else if (pilot == null && motion.powered) {
            Player seen = level().getNearestPlayer(this, 16);
            if (seen != null) { // провожает взглядом того, кто рядом
                Vec3 to = seen.getEyePosition().subtract(position().add(0, motion.build.tall() * Build.PIXEL - 0.8, 0));
                float yaw = Mth.wrapDegrees((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90 - getYRot());
                if (Math.abs(yaw) < 110) {
                    motion.headYaw = Mth.clamp(yaw, -58, 58);
                    motion.headPitch = Mth.clamp((float) (-Mth.atan2(to.y, Math.max(2, Math.sqrt(to.x * to.x + to.z * to.z))) * Mth.RAD_TO_DEG), -20, 34);
                }
            }
        }
        Player watcher = level().getNearestPlayer(this, 56);
        motion.ground = watcher == null ? null : this::groundAt; // вдалеке ступни не разглядеть
        motion.hoist = (float) (moved.y + climb - climbWas) / Build.PIXEL;
        motion.tick();
        freeze();

        for (int leg = 0; leg < 2; leg++) {
            if ((motion.landed >> leg & 1) != 0) { // каждая нога звучит там, где встала
                Vec3 foot = foot(leg);
                play(foot, MechSounds.STEP, 0.75F + 0.25F * motion.running(), (motion.build.torsoPart() == Build.Torso.GIANT ? 0.84F : motion.build.torsoPart() == Build.Torso.SCOUT ? 1.1F : 0.96F) + random.nextFloat() * 0.1F);
                if (random.nextInt(2) == 0) {
                    play(foot.add(0, 3, 0), MechSounds.SERVO, 0.35F, 0.85F + random.nextFloat() * 0.3F);
                }
            }
        }
        if (motion.swung) {
            Build.Arms arms = motion.hands[motion.hand()];
            play(position().add(0, 5, 0), arms == Build.Arms.BLADES || arms == Build.Arms.CLAWS ? MechSounds.SLASH : arms == Build.Arms.CANNONS ? MechSounds.SERVO : MechSounds.SWING, arms == Build.Arms.CANNONS ? 0.3F : 0.8F, 0.92F + random.nextFloat() * 0.16F);
        }
        if (motion.tailSwung) {
            play(position().add(0, 4, 0), MechSounds.TAIL, 0.9F, 1.05F + random.nextFloat() * 0.1F);
        }
        if (motion.opened) {
            play(position().add(0, 6, 0), MechSounds.WINGS_OPEN, 0.9F, 0.95F + random.nextFloat() * 0.1F);
        }
        if (motion.closed) {
            play(position().add(0, 6, 0), MechSounds.WINGS_CLOSE, 0.8F, 0.95F + random.nextFloat() * 0.1F);
        }
        if (motion.flapped) {
            play(position().add(0, 6, 0), MechSounds.FLAP, 0.8F, 0.9F + random.nextFloat() * 0.12F);
        }
        if (dashed) {
            play(position().add(0, 5, 0), MechSounds.BOOST, 0.9F, 0.95F + random.nextFloat() * 0.1F);
        }
        if (motion.docked) {
            play(position().add(0, 3, 0), MechSounds.DOCK, 0.9F, 0.9F + random.nextFloat() * 0.15F);
        } else if (motion.assembling > 14 && motion.assembling % 9 == 0) {
            play(position().add(0, 3, 0), MechSounds.WELD, 0.6F, 0.9F + random.nextFloat() * 0.25F);
        }
        if (motion.woke) {
            play(position().add(0, 6, 0), MechSounds.BOOT, 0.8F, 1);
        }
        if (motion.slept) {
            play(position().add(0, 6, 0), MechSounds.SLEEP, 0.6F, 1);
        }
        if (motion.quirked) {
            play(position().add(0, 6, 0), MechSounds.SERVO, 0.5F, 0.8F + random.nextFloat() * 0.3F);
        }
    }

    /** В снежных местах под открытым небом броня покрывается инеем, в тепле он тает. Только картинка. */
    private void freeze() {
        if (frost < 0 || tickCount % 20 == 0) {
            BlockPos top = BlockPos.containing(getX(), getBoundingBox().maxY, getZ());
            cold = level().canSeeSky(top) && level().getBiome(top).value().coldEnoughToSnow(top) && build().corePart() != Build.Core.FLAME;
            frost = frost < 0 ? cold ? 0.6F : 0 : frost;
        }
        // Минута в мороз, в снегопад втрое быстрее. Луч греет.
        float to = cold && beamAge < 0 ? level().isRaining() ? 1 / 400F : 1 / 1200F : -1 / 200F;
        frost = Mth.clamp(frost + to, 0, 1);
    }

    /** Земля под точкой модели (вправо, назад) относительно ног нарисованного робота, пиксели. Стена или обрыв - 0. */
    private float groundAt(float x, float z) {
        Vec3 at = position().add(point(x, 0, -z));
        BlockHitResult hit = level().clip(new ClipContext(at.add(0, 1.3, 0), at.add(0, -1.25, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        double high = hit.getType() == HitResult.Type.BLOCK && !hit.isInside() ? hit.getLocation().y - getY() : 0;
        return (float) (high - climb) / Build.PIXEL;
    }

    /** Точка модели в мире относительно ног: вправо, вверх, вперёд, в пикселях модели. */
    public Vec3 point(double right, double up, double ahead) {
        double k = Build.PIXEL;
        return Vec3.directionFromRotation(0, getYRot() + 90).scale(right * k).add(Vec3.directionFromRotation(0, getYRot()).scale(ahead * k)).add(0, up * k, 0);
    }

    /** Точка модели в мире: x вправо, y вверх, z назад, в пикселях модели. С плавностью между тиками. */
    public Vec3 place(float[] p, float partialTick) {
        float yaw = Mth.rotLerp(partialTick, yRotO, getYRot());
        double k = Build.PIXEL;
        return getPosition(partialTick).add(Vec3.directionFromRotation(0, yaw + 90).scale(p[0] * k)).add(Vec3.directionFromRotation(0, yaw).scale(-p[2] * k)).add(0, p[1] * k + climb(partialTick), 0);
    }

    /** Где стоит нога: 0 - правая. */
    public Vec3 foot(int leg) {
        Build.Torso torso = motion.build.torsoPart();
        return position().add(point((leg == 0 ? 1 : -1) * torso.hip * 1.08, motion.lifted(leg), 9 * torso.leg));
    }

    public MechMotion motion() {
        return motion;
    }

    public MechPose pose(float partialTick) {
        MechPose pose = motion.pose(tickCount + partialTick, partialTick);
        pose.frost = Math.max(0, frost);
        return pose;
    }

    public float climb(float partialTick) {
        return Mth.lerp(partialTick, climbWas, climb);
    }
}
