package com.proxydeniqa.deepwell;

import com.proxydeniqa.deepwell.life.Mind;
import com.proxydeniqa.deepwell.life.Mind.Act;
import com.proxydeniqa.deepwell.life.Nature;
import com.proxydeniqa.mechforge.Mech;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Зверь бездны: решает Mind, тело двигается и рисуется у клиента (Gait). Здесь только руки и ноги решения. */
public class Beast extends PathfinderMob {
    /** Те же числа, что у клиента в Gait: удар попадает в свой тик. */
    private static final int HIT = 11;
    private static final int STRIKE = 26;
    /** Дальше стольких блоков от игроков зверь не думает вовсе. */
    private static final double AWAKE = 96;
    private static final int HEAL = 1200;
    private static final Vector3f NOWHERE = new Vector3f(0, -9999, 0);

    private static final EntityDataAccessor<Byte> ACT = SynchedEntityData.defineId(Beast.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> ALARM = SynchedEntityData.defineId(Beast.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> WOUNDS = SynchedEntityData.defineId(Beast.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> CLIMBS = SynchedEntityData.defineId(Beast.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> STRIKES = SynchedEntityData.defineId(Beast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> GAZE = SynchedEntityData.defineId(Beast.class, EntityDataSerializers.VECTOR3);

    public final Nature nature;
    public final Mind mind;
    /** Движение у клиента: Gait. Сервер его не создаёт. */
    public Object motion;
    /** Последний толчок, чтобы тело вздрогнуло и упало в нужную сторону. */
    public Vec3 shove = Vec3.ZERO;
    public float shoved;

    private final Map<UUID, Float> known = new HashMap<>();
    private final Map<Integer, Vec3> spots = new HashMap<>();
    private long thought;
    private int strike = -1;
    private int rest;
    private int healing;
    @Nullable
    private BlockPos home;
    @Nullable
    private BlockPos food;

    public Beast(EntityType<? extends Beast> type, Level level, Nature nature) {
        super(type, level);
        this.nature = nature;
        mind = new Mind(nature);
        mind.hunger = random.nextFloat() * 0.6F;
        mind.fatigue = random.nextFloat() * 0.5F;
        xpReward = nature.hunter() ? 8 : 3;
    }

    static AttributeSupplier.Builder attributes(double health, double armor, double speed, double damage) {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ARMOR, armor).add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.ATTACK_DAMAGE, damage)
                .add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACT, (byte) 0).define(ALARM, (byte) 0).define(WOUNDS, (byte) 0).define(CLIMBS, false).define(STRIKES, 0).define(GAZE, NOWHERE);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return getType() == DeepwellMod.GNAWER.get() ? new WallClimberNavigation(this, level) : super.createNavigation(level);
    }

    // ---------- Что видит клиент ----------

    public Act act() {
        return Act.values()[entityData.get(ACT)];
    }

    public float alarm() {
        return (entityData.get(ALARM) & 255) / 255F;
    }

    public int wounds() {
        return entityData.get(WOUNDS);
    }

    public int strikes() {
        return entityData.get(STRIKES);
    }

    @Nullable
    public Vec3 gaze() {
        Vector3f at = entityData.get(GAZE);
        return at.y < -5000 ? null : new Vec3(at);
    }

    public boolean climbs() {
        return entityData.get(CLIMBS);
    }

    @Override
    public boolean onClimbable() {
        return climbs();
    }

    // ---------- Ум ----------

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        if (nature == Nature.GNAWER) {
            entityData.set(CLIMBS, horizontalCollision && !getNavigation().isDone());
        }
        if (home == null) {
            home = blockPosition();
        }
        if (healing > 0 && --healing == 0) {
            entityData.set(WOUNDS, (byte) 0);
        }
        Player near = level.getNearestPlayer(this, AWAKE);
        if (near == null) {
            return;
        }
        // Вразнобой: у каждого свой тик, вдали мысли реже.
        int every = near.distanceToSqr(this) < 40 * 40 ? 5 : 10;
        if ((tickCount + getId()) % every == 0) {
            think(level, every);
        }
        if (strike >= 0) {
            strike(level);
        } else {
            live(level);
        }
    }

    private void think(ServerLevel level, int ticks) {
        float eyes = Math.max(Math.max(nature.sight(), nature.nose() * 2), 24);
        List<Mind.Seen> seen = new ArrayList<>();
        Vec3 eye = getEyePosition();
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(eyes, eyes * 0.6, eyes))) {
            if (one == this || !one.isAlive() || one.isSpectator() || one.getVehicle() instanceof Mech) {
                continue;
            }
            Vec3 at = one.position();
            Vec3 was = spots.put(one.getId(), at);
            float speed = was == null ? 0 : (float) Math.min(1, was.distanceTo(at) / ticks);
            boolean kin = one instanceof Beast beast && beast.nature == nature;
            float weight = Math.min(8, one.getBbWidth() * one.getBbHeight() / 1.08F);
            if (one instanceof Player player && !mind.trust.containsKey(one.getId()) && known.containsKey(player.getUUID())) {
                mind.trust.put(one.getId(), known.get(player.getUUID()));
            }
            boolean prey = nature.hunter() && !kin && !(one instanceof Player player && (player.isCreative() || level.getDifficulty().getId() == 0)) && weight < nature.weight() * 1.7F
                    && (one instanceof Player || one instanceof Animal || one instanceof AbstractVillager || one instanceof Beast);
            seen.add(new Mind.Seen(one.getId(), at.x, at.y + one.getBbHeight() * 0.6, at.z, weight, speed, one.isCrouching(), nature.sight() > 0 && !kin && hasLineOfSight(one),
                    level.getMaxLocalRawBrightness(BlockPos.containing(one.getEyePosition())) / 15F, glow(one), Math.max(0, 1 - one.getHealth() / one.getMaxHealth() / 0.6F), kin, prey));
        }
        if (spots.size() > 64) {
            spots.clear();
        }
        List<Mind.Noise> noises = Noises.near(level, position(), nature.ears(), thought, getId());
        thought = level.getGameTime();
        mind.health = getHealth() / getMaxHealth();
        if (food == null || !edible(level, food)) {
            food = nature.hunter() ? null : sniff(level);
        }
        Vec3 look = Vec3.directionFromRotation(0, yHeadRot);
        Act was = mind.act;
        Act act = mind.think(ticks, eye.x, eye.y, eye.z, look.x, look.z, seen, noises, food != null, home == null ? 0 : Math.sqrt(home.distSqr(blockPosition())), level.isNight());
        if (act != was) {
            getNavigation().stop();
            rest = 0;
            voice(was, act);
        }
        if (mind.cries && mind.focus != null) {
            say(DeepwellMod.CRY.get(), 1.4F, 1);
            for (Beast beast : level.getEntitiesOfClass(Beast.class, getBoundingBox().inflate(24), one -> one != this && one.nature == nature)) {
                beast.mind.warned(mind.focus);
            }
        }
        entityData.set(ACT, (byte) act.ordinal());
        entityData.set(ALARM, (byte) Math.round(mind.alarm() * 255));
        Mind.Trace focus = mind.focus;
        entityData.set(GAZE, focus != null && focus.level > 0.12F && act != Act.EAT ? new Vector3f((float) focus.x, (float) focus.y, (float) focus.z) : NOWHERE);
    }

    private static float glow(LivingEntity one) {
        float most = 0;
        for (InteractionHand hand : InteractionHand.values()) {
            most = Math.max(most, Block.byItem(one.getItemInHand(hand).getItem()).defaultBlockState().getLightEmission() / 15F);
        }
        return most;
    }

    private boolean edible(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return pos.closerToCenterThan(position(), 12) && (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.BASE_STONE_NETHER));
    }

    /** Ищет камень, до которого дотянется мордой. */
    @Nullable
    private BlockPos sniff(ServerLevel level) {
        for (int i = 0; i < 12; i++) {
            BlockPos pos = blockPosition().offset(random.nextInt(15) - 7, random.nextInt(3), random.nextInt(15) - 7);
            if (edible(level, pos)) {
                for (net.minecraft.core.Direction side : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    if (level.getBlockState(pos.relative(side)).isAir()) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }

    // ---------- Дела ----------

    private double pace(double pace) {
        return entityData.get(WOUNDS) != 0 ? pace * 0.62 : pace;
    }

    private void live(ServerLevel level) {
        Mind.Trace focus = mind.focus;
        rest--;
        switch (mind.act) {
            case WANDER -> {
                if (getNavigation().isDone() && rest <= 0) {
                    rest = 40 + random.nextInt(100);
                    Vec3 to = DefaultRandomPos.getPos(this, 10, 5);
                    if (to != null) {
                        getNavigation().moveTo(to.x, to.y, to.z, pace(0.9));
                    }
                }
            }
            case HOME -> {
                if (getNavigation().isDone() && home != null) {
                    getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, pace(1));
                }
            }
            case EAT -> eat(level);
            case WATCH -> face(focus, 6);
            case WARN -> {
                face(focus, 14);
                if (tickCount % 44 == 0) {
                    say(nature.hunter() ? DeepwellMod.HISS.get() : DeepwellMod.GRUNT.get(), 1, 0.85F);
                }
            }
            case CHECK -> {
                if (focus != null && tickCount % 8 == 0) {
                    getNavigation().moveTo(focus.x, focus.y, focus.z, pace(0.75));
                }
                if (focus != null && focus.far < 2.6) { // дошёл, а там никого
                    focus.level -= 0.02F;
                    if (nature.hunter() && tickCount % 24 == 0) {
                        say(DeepwellMod.CLICK.get(), 0.6F, 1);
                    }
                }
            }
            case FLEE -> {
                if (focus != null && (getNavigation().isDone() || rest <= 0)) {
                    rest = 25;
                    Vec3 to = DefaultRandomPos.getPosAway(this, 16, 7, new Vec3(focus.x, focus.y, focus.z));
                    if (to != null) {
                        getNavigation().moveTo(to.x, to.y, to.z, pace(nature.run()));
                    }
                }
            }
            case HUNT -> hunt(focus);
            default -> {}
        }
    }

    private void hunt(@Nullable Mind.Trace focus) {
        if (focus == null) {
            return;
        }
        // Слепой идёт туда, где звучало, а не туда, где ты сейчас.
        double x = focus.x, y = focus.y, z = focus.z;
        if (nature.sight() > 0 && level().getEntity(focus.id) instanceof LivingEntity prey) {
            x = prey.getX();
            y = prey.getY();
            z = prey.getZ();
        }
        if (tickCount % 4 == 0) {
            getNavigation().moveTo(x, y, z, pace(nature.run()));
        }
        if (distanceToSqr(x, y, z) < Mth.square(getBbWidth() + 1.5) && rest <= 0) {
            face(focus, 60);
            getNavigation().stop();
            strike = 0;
            entityData.set(STRIKES, strikes() + 1);
            say(DeepwellMod.HISS.get(), 0.8F, 1.2F);
        }
    }

    private void strike(ServerLevel level) {
        strike++;
        Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot);
        if (strike == HIT - 2) {
            setDeltaMovement(getDeltaMovement().add(ahead.scale(0.45)));
        }
        if (strike == HIT) {
            boolean any = false;
            for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().move(ahead.scale(1.5)).inflate(0.7, 0.4, 0.7), one -> one != this && one.isAlive())) {
                if (one instanceof Beast beast && beast.nature == nature || !doHurtTarget(one)) {
                    continue;
                }
                any = true;
                if (!one.isAlive()) {
                    mind.ate(0.7F);
                    mind.forget(one.getId());
                }
            }
            say(DeepwellMod.SNAP.get(), any ? 1 : 0.7F, any ? 0.9F : 1.15F);
            if (!any && mind.focus != null) { // промах: опять прислушивается
                mind.focus.level = Math.min(mind.focus.level, nature.sight() > 0 ? 0.95F : 0.55F);
            }
        }
        if (strike >= STRIKE) {
            strike = -1;
            rest = 12;
        }
    }

    private void eat(ServerLevel level) {
        if (food == null) {
            return;
        }
        Vec3 at = Vec3.atCenterOf(food);
        if (distanceToSqr(at) > 6) {
            if (getNavigation().isDone()) {
                getNavigation().moveTo(at.x, at.y, at.z, pace(0.9));
                if (rest-- < -80) { // не дотянуться
                    food = null;
                    rest = 0;
                }
            }
            return;
        }
        getNavigation().stop();
        turn(at.x, at.z, 8);
        mind.ate(0.0016F);
        if (tickCount % 13 == 0) {
            say(DeepwellMod.CRUNCH.get(), 0.5F, 0.9F + random.nextFloat() * 0.2F);
            level.destroyBlockProgress(getId(), food, Math.min(6, (int) ((1 - mind.hunger) * 7)));
        }
    }

    private void face(@Nullable Mind.Trace focus, float speed) {
        if (focus != null) {
            turn(focus.x, focus.z, speed);
        }
    }

    private void turn(double x, double z, float speed) {
        float to = (float) Math.toDegrees(Math.atan2(-(x - getX()), z - getZ()));
        setYRot(Mth.approachDegrees(getYRot(), to, speed));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    private void voice(Act was, Act act) {
        if (act == Act.WATCH && was != Act.CHECK) {
            say(nature.hunter() ? DeepwellMod.CLICK.get() : DeepwellMod.GRUNT.get(), 0.6F, 1.1F);
        }
    }

    private void say(SoundEvent sound, float volume, float pitch) {
        Noises.maker = getId();
        level().playSound(null, getX(), getY() + 1, getZ(), sound, getSoundSource(), volume, pitch * (0.95F + random.nextFloat() * 0.1F));
        Noises.maker = -1;
    }

    // ---------- Обиды и угощение ----------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && level() instanceof ServerLevel && source.getEntity() instanceof LivingEntity from) {
            float power = amount / getMaxHealth();
            LivingEntity who = from.getVehicle() instanceof Mech mech ? mech : from;
            mind.hit(who.getId(), who.getX(), who.getY() + 1, who.getZ(), power);
            remember(who);
            thought = 0;
            if (power > 0.12F) { // хромает на ту ногу, которая ближе к удару
                Vec3 to = who.position().subtract(position()).yRot((float) Math.toRadians(yBodyRot));
                entityData.set(WOUNDS, (byte) (1 << ((to.z > 0 ? 0 : 2) + (to.x > 0 ? 0 : 1))));
                healing = HEAL;
            }
        }
        return hurt;
    }

    /** У клиента: вздрогнуть от удара. */
    @Override
    public void handleDamageEvent(DamageSource source) {
        super.handleDamageEvent(source);
        Vec3 from = source.getSourcePosition();
        shove = from == null ? Vec3.directionFromRotation(0, yBodyRot).scale(-1) : position().subtract(from).multiply(1, 0, 1).normalize();
        shoved = 0.35F;
    }

    private void remember(LivingEntity who) {
        if (who instanceof Player) {
            known.put(who.getUUID(), mind.trust.getOrDefault(who.getId(), 0F));
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean likes = nature.hunter() ? stack.is(ItemTags.MEAT) : stack.is(ItemTags.COALS) || stack.is(net.minecraft.world.item.Items.AMETHYST_SHARD);
        if (!likes || mind.act == Act.HUNT) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide) {
            stack.consume(1, player);
            mind.fed(player.getId());
            remember(player);
            say(DeepwellMod.CRUNCH.get(), 0.7F, 1.1F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        CompoundTag trust = new CompoundTag();
        known.forEach((id, much) -> trust.putFloat(id.toString(), much));
        tag.put("Trust", trust);
        tag.putFloat("Hunger", mind.hunger);
        tag.putFloat("Fatigue", mind.fatigue);
        if (home != null) {
            tag.putLong("Home", home.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        CompoundTag trust = tag.getCompound("Trust");
        for (String id : trust.getAllKeys()) {
            known.put(UUID.fromString(id), trust.getFloat(id));
        }
        mind.hunger = tag.contains("Hunger") ? tag.getFloat("Hunger") : mind.hunger;
        mind.fatigue = tag.contains("Fatigue") ? tag.getFloat("Fatigue") : mind.fatigue;
        home = tag.contains("Home") ? BlockPos.of(tag.getLong("Home")) : null;
    }

    // ---------- Мелочи ----------

    /** Шаги звучат у клиента, когда лапа правда встала. Другие звери их слышат. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (level() instanceof ServerLevel level) {
            Noises.make(level, position(), 4 * nature.weight(), getId());
        }
    }

    @Override
    protected void tickDeath() {
        if (++deathTime >= 90 && !level().isClientSide && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DeepwellMod.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DeepwellMod.DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return (nature.hunter() ? 0.8F : 1) * (0.95F + random.nextFloat() * 0.1F);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return super.causeFallDamage(distance, multiplier * 0.4F, source);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public int getMaxHeadYRot() {
        return 80;
    }
}
