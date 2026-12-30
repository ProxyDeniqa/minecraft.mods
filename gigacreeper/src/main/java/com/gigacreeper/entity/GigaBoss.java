package com.gigacreeper.entity;

import com.gigacreeper.Blasts;
import com.gigacreeper.Config;
import com.gigacreeper.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Гигакрипер-Чад.
 * Фаза 1 (100-65%): мечи за спиной, срывает с себя шашки и кидается ими.
 * Фаза 2 (65-0%): достаёт мечи, зовёт криперов, телепортируется за спину. На 35% бросает один меч.
 * На 0%: встаёт на колени, вонзает меч в землю, сжигает себя, и меч детонирует.
 */
public class GigaBoss extends Monster {
    public static final int MAX_GRENADES = 13;
    public static final float PHASE_TWO = 0.65F;
    public static final float SWORD_THROW = 0.35F;
    public static final int FINALE_LENGTH = 200;

    /** 0: оба меча за спиной, 1: один в правой руке, 2: оба в руках, 3: меч в земле. */
    private static final EntityDataAccessor<Integer> SWORDS = SynchedEntityData.defineId(GigaBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(GigaBoss.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GRENADES = SynchedEntityData.defineId(GigaBoss.class, EntityDataSerializers.INT);

    private final ServerBossEvent bossEvent = new ServerBossEvent(this.getDisplayName(),
            BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_20);

    private int stateStart;          // клиент: когда началась анимация
    private int stateTicks;          // сервер: сколько длится состояние
    private int cooldown = 40;
    private int summonCooldown = 400;
    private int teleportCooldown = 160;
    private boolean phaseTwo;
    private boolean swordThrown;
    private boolean finale;
    private boolean finaleDone;
    private Vec3 strikeDir = Vec3.ZERO;
    private Player killer;
    private final List<UUID> guards = new ArrayList<>();
    private boolean guarded;

    public GigaBoss(EntityType<? extends GigaBoss> type, Level level) {
        super(type, level);
        this.xpReward = 500;
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 600.0D)
                .add(Attributes.ARMOR, 12.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.ATTACK_DAMAGE, 15.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.29D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.STEP_HEIGHT, 1.6D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SWORDS, 0);
        builder.define(STATE, BossState.IDLE);
        builder.define(GRENADES, MAX_GRENADES);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 32.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    @Override
    @SuppressWarnings("deprecation")
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData data) {
        int players = Math.max(1, level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(48.0D), p -> !p.isSpectator()).size());
        double hp = Config.HEALTH.get() * (1.0D + Config.HEALTH_PER_PLAYER.get() * (players - 1));
        this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.min(1024.0D, hp));
        this.setHealth(this.getMaxHealth());
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    // ---------------------------------------------------------------- состояние

    public int getState() {
        return this.entityData.get(STATE);
    }

    public int getSwords() {
        return this.entityData.get(SWORDS);
    }

    public int getGrenades() {
        return this.entityData.get(GRENADES);
    }

    public float getStateTime(float partial) {
        return this.tickCount - this.stateStart + partial;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) this.stateStart = this.tickCount;
    }

    private void begin(int state) {
        this.stateTicks = 0;
        this.entityData.set(STATE, state);
        if (state != BossState.IDLE) this.getNavigation().stop();
    }

    private void rest(int ticks) {
        this.cooldown = this.swordThrown ? ticks * 2 / 3 : ticks;
        this.begin(BossState.IDLE);
    }

    // ---------------------------------------------------------------- бой

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) this.level();
        int state = this.getState();
        int t = ++this.stateTicks;

        if (this.finale) {
            this.tickFinale(level, t);
            return;
        }
        this.bossEvent.setProgress(Mth.clamp(this.getHealth() / this.getMaxHealth(), 0.0F, 1.0F));
        if (this.tickCount % 10 == 0) {
            this.guards.removeIf(id -> !(level.getEntity(id) instanceof GuardCreeper g && g.isAlive()));
            this.guarded = !this.guards.isEmpty();
        }

        boolean airborne = state == BossState.LEAP;
        if (!this.phaseTwo && !airborne && this.getHealth() <= this.getMaxHealth() * PHASE_TWO) {
            this.phaseTwo = true;
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            this.begin(BossState.TRANSITION);
            return;
        }
        LivingEntity target = this.getTarget();
        if (target != null && !target.isAlive()) target = null;
        if (this.phaseTwo && !this.swordThrown && !airborne && target != null && state != BossState.TRANSITION
                && this.getHealth() <= this.getMaxHealth() * SWORD_THROW) {
            this.swordThrown = true;
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.36D);
            this.begin(BossState.SWORD_THROW);
            return;
        }

        switch (state) {
            case BossState.THROW -> this.tickThrow(level, target, t);
            case BossState.FAN -> this.tickFan(level, target, t);
            case BossState.PUNCH -> this.tickPunch(target, t);
            case BossState.LEAP -> this.tickLeap(target, t);
            case BossState.SLAM -> { if (t >= 16) this.rest(24); }
            case BossState.REGROW -> this.tickRegrow(level, t);
            case BossState.TRANSITION -> this.tickTransition(level, t);
            case BossState.COMBO -> this.tickCombo(target, t);
            case BossState.CLEAVE -> this.tickCleave(level, target, t);
            case BossState.BACKSTAB -> this.tickBackstab(target, t);
            case BossState.SUMMON -> {
                if (t == 15) this.summonMinis(level, 4);
                if (t >= 30) this.rest(16);
            }
            case BossState.SWORD_THROW -> this.tickSwordThrow(level, target, t);
            default -> this.tickIdle(level, target);
        }
    }

    private void tickIdle(ServerLevel level, LivingEntity target) {
        if (target == null) return;
        double dist = this.distanceTo(target);
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (this.tickCount % 5 == 0) {
            // в первой фазе держит дистанцию броска, во второй идёт вплотную
            if (this.phaseTwo ? dist > 3.5D : dist > 11.0D) this.getNavigation().moveTo(target, this.phaseTwo ? 1.15D : 1.0D);
            else this.getNavigation().stop();
        }
        this.cooldown--;
        this.summonCooldown--;
        this.teleportCooldown--;
        if (this.cooldown > 0) return;

        boolean awkward = dist > 22.0D || target.getY() - this.getY() > 4.0D || !this.hasLineOfSight(target);
        float roll = this.random.nextFloat();
        if (!this.phaseTwo) {
            if (this.getGrenades() <= 0) this.begin(BossState.REGROW);
            else if (dist < 5.5D && roll < 0.65F) this.begin(BossState.PUNCH);
            else if (awkward && this.onGround()) this.begin(BossState.LEAP);
            else if (roll < 0.55F || this.getGrenades() < 4) this.begin(BossState.THROW);
            else if (roll < 0.85F || !this.onGround()) this.begin(BossState.FAN);
            else this.begin(BossState.LEAP);
            return;
        }
        if (this.summonCooldown <= 0) {
            this.summonCooldown = 440;
            this.begin(BossState.SUMMON);
        } else if (this.teleportCooldown <= 0 || awkward) {
            this.teleportCooldown = 120 + this.random.nextInt(200);
            if (this.teleportBehind(level, target)) this.begin(BossState.BACKSTAB);
            else if (this.onGround()) this.begin(BossState.LEAP);
        } else if (dist < 6.0D) {
            this.begin(roll < 0.65F ? BossState.COMBO : BossState.CLEAVE);
        } else if (dist < 16.0D && roll < 0.04F) {
            this.begin(BossState.CLEAVE);
        }
    }

    private void tickThrow(ServerLevel level, LivingEntity target, int t) {
        this.face(target, 20.0F);
        if (t == 7) this.ripOff(level, 1);
        if (t == 14 && target != null) this.throwDynamite(level, target, 0.0F, 1.5F);
        if (t >= 22) this.rest(this.random.nextFloat() < 0.45F ? 4 : 20);
    }

    private int fanCount;

    private void tickFan(ServerLevel level, LivingEntity target, int t) {
        this.face(target, 20.0F);
        if (t == 10) {
            this.fanCount = Math.min(5, this.getGrenades());
            this.ripOff(level, this.fanCount);
        }
        if (t == 22 && target != null) {
            for (int i = 0; i < this.fanCount; i++) {
                this.throwDynamite(level, target, (i - (this.fanCount - 1) / 2.0F) * 14.0F, 2.0F);
            }
        }
        if (t >= 34) this.rest(30);
    }

    private void ripOff(ServerLevel level, int count) {
        this.entityData.set(GRENADES, Math.max(0, this.getGrenades() - count));
        this.playSound(SoundEvents.TNT_PRIMED, 1.5F, 1.4F);
        Vec3 p = this.position().add(this.forward().scale(1.0D));
        level.sendParticles(ParticleTypes.CRIT, p.x, this.getY() + 3.0D, p.z, 14, 0.4D, 0.4D, 0.4D, 0.2D);
    }

    private void throwDynamite(ServerLevel level, LivingEntity target, float spreadDegrees, float inaccuracy) {
        Dynamite d = new Dynamite(level, this);
        Vec3 from = this.position().add(this.forward().scale(1.2D)).add(0, 4.0D, 0);
        d.setPos(from.x, from.y, from.z);
        Vec3 to = target.position().add(target.getDeltaMovement().x * 6.0D, 0.4D, target.getDeltaMovement().z * 6.0D).subtract(from);
        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        Vec3 dir = new Vec3(to.x, to.y + flat * 0.22D, to.z).yRot(spreadDegrees * Mth.DEG_TO_RAD);
        d.shoot(dir.x, dir.y, dir.z, (float) Mth.clamp(0.55D + flat * 0.045D, 0.6D, 1.8D), inaccuracy);
        level.addFreshEntity(d);
        this.playSound(SoundEvents.SNOWBALL_THROW, 1.5F, 0.5F);
    }

    private void tickPunch(LivingEntity target, int t) {
        if (t < 7) this.face(target, 25.0F);
        if (t == 9) this.sweep(5.0D, 0.35D, 14.0F, 1.2D);
        if (t >= 18) this.rest(16);
    }

    private void tickLeap(LivingEntity target, int t) {
        if (t < 10) this.face(target, 25.0F);
        if (t == 10) {
            Vec3 d = target == null ? this.forward().scale(5.0D) : target.position().subtract(this.position());
            double flat = Math.max(0.1D, Math.sqrt(d.x * d.x + d.z * d.z));
            double speed = Math.min(2.4D, flat / 9.0D);
            this.setDeltaMovement(d.x / flat * speed, Mth.clamp(0.9D + Math.max(0.0D, d.y) * 0.07D, 0.9D, 1.7D), d.z / flat * speed);
            this.hasImpulse = true;
            this.playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 1.2F);
        }
        if (t > 13 && (this.onGround() || this.isInWater() || t > 70)) {
            this.setDeltaMovement(Vec3.ZERO);
            this.shock(7.0D, 16.0F, 0.9D, 0.65D);
            this.begin(BossState.SLAM);
        }
    }

    private void tickRegrow(ServerLevel level, int t) {
        if (t == 1) this.playSound(SoundEvents.RAVAGER_STUNNED, 2.0F, 0.8F);
        if (t >= 10 && t % 3 == 0 && this.getGrenades() < MAX_GRENADES) {
            this.entityData.set(GRENADES, this.getGrenades() + 1);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 2.5D, this.getZ(), 6, 0.7D, 0.7D, 0.7D, 0);
        }
        if (t >= 60) {
            this.entityData.set(GRENADES, MAX_GRENADES);
            this.rest(10);
        }
    }

    private void tickTransition(ServerLevel level, int t) {
        if (t == 22) {
            this.entityData.set(SWORDS, 2);
            this.playSound(SoundEvents.ANVIL_LAND, 1.5F, 1.4F);
        }
        if (t == 40) {
            this.playSound(SoundEvents.WITHER_SPAWN, 2.0F, 1.1F);
            this.shock(12.0D, 0.0F, 1.6D, 0.5D);
            this.strikeLightning(level);
            this.summonGuards(level);
            this.summonMinis(level, 6);
            this.summonCooldown = 440;
            this.teleportCooldown = 100;
        }
        if (t > 40 && t < 62 && t % 2 == 0) {
            Blasts.ring(level, ParticleTypes.FLAME, this.position(), (t - 40) * 0.6D, 40);
        }
        if (t >= 70) this.rest(14);
    }

    private void tickCombo(LivingEntity target, int t) {
        if (t < 8 || (t > 11 && t < 18)) this.face(target, 18.0F);
        if ((t == 8 || t == 17) && target != null && this.distanceTo(target) > 3.0D) {
            Vec3 f = this.forward().scale(0.75D);
            this.setDeltaMovement(f.x, this.getDeltaMovement().y, f.z);
        }
        if (t == 10 || t == 20) {
            this.sweep(6.0D, 0.1D, 15.0F, 0.7D);
            Vec3 p = this.position().add(this.forward().scale(3.0D));
            ((ServerLevel) this.level()).sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, this.getY() + 1.6D, p.z, 5, 1.0D, 0.4D, 1.0D, 0);
        }
        if (t >= 28) this.rest(18);
    }

    private void tickCleave(ServerLevel level, LivingEntity target, int t) {
        if (t < 13) this.face(target, 20.0F);
        if (t == 14) this.strikeDir = this.forward();
        if (t == 16) this.sweep(6.0D, 0.6D, 18.0F, 0.8D);
        // от удара по земле бежит дорожка взрывов
        if (t >= 17 && t <= 25) {
            Vec3 p = this.position().add(this.strikeDir.scale(4.0D + (t - 17) * 2.0D));
            Blasts.small(level, this, p.x, Blasts.groundY(level, p.x, this.getY(), p.z) + 0.3D, p.z, 1.9F);
        }
        if (t >= 30) this.rest(26);
    }

    private boolean teleportBehind(ServerLevel level, LivingEntity target) {
        Vec3 look = Vec3.directionFromRotation(0, target.getYRot());
        double oldX = this.getX(), oldY = this.getY(), oldZ = this.getZ();
        for (double back : new double[]{3.2D, 4.5D, 2.4D}) {
            Vec3 p = target.position().subtract(look.scale(back));
            if (this.randomTeleport(p.x, target.getY() + 0.5D, p.z, false)) {
                level.sendParticles(ParticleTypes.LARGE_SMOKE, oldX, oldY + 2.0D, oldZ, 40, 0.8D, 1.6D, 0.8D, 0.02D);
                level.sendParticles(ParticleTypes.REVERSE_PORTAL, this.getX(), this.getY() + 2.0D, this.getZ(), 50, 0.8D, 1.6D, 0.8D, 0.05D);
                this.playSound(SoundEvents.ENDERMAN_TELEPORT, 2.0F, 0.6F);
                this.face(target, 360.0F);
                return true;
            }
        }
        return false;
    }

    private void tickBackstab(LivingEntity target, int t) {
        if (t < 11) this.face(target, 25.0F);
        if (t == 14) this.sweep(6.0D, 0.2D, 18.0F, 1.0D);
        if (t >= 24) this.rest(20);
    }

    private void tickSwordThrow(ServerLevel level, LivingEntity target, int t) {
        this.face(target, 20.0F);
        if (t == 1) this.playSound(SoundEvents.RAVAGER_ROAR, 2.0F, 0.8F);
        if (t < 24) level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 4.6D, this.getZ(), 6, 0.6D, 0.6D, 0.6D, 0.02D);
        if (t == 25) {
            this.entityData.set(SWORDS, 1);
            ThrownSword sword = new ThrownSword(level, this);
            Vec3 from = this.position().add(this.forward().scale(1.4D)).add(0, 3.8D, 0);
            sword.setPos(from.x, from.y, from.z);
            Vec3 aim = (target == null ? this.position().add(this.forward().scale(8.0D)) : target.position().add(0, 0.6D, 0)).subtract(from);
            sword.shoot(aim.x, aim.y + aim.length() * 0.03D, aim.z, 1.9F, 0.0F);
            level.addFreshEntity(sword);
            this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.5F);
        }
        if (t >= 40) this.rest(12);
    }

    // ---------------------------------------------------------------- финал

    /** Смертельный удар не убивает сразу, а запускает жертвоприношение. */
    @Override
    public void setHealth(float health) {
        if (health <= 0.0F && !this.finaleDone && !this.level().isClientSide
                && this.getY() > this.level().getMinBuildHeight() - 32) {
            super.setHealth(1.0F);
            this.startFinale();
            return;
        }
        super.setHealth(health);
    }

    /** Команда /kill убивает без финала. */
    @Override
    public void kill() {
        this.finaleDone = true;
        super.kill();
    }

    private void startFinale() {
        if (this.finale) return;
        this.finale = true;
        this.phaseTwo = true;
        this.swordThrown = true;
        this.entityData.set(SWORDS, 1);
        this.setDeltaMovement(0, Math.min(0.0D, this.getDeltaMovement().y), 0);
        this.setTarget(null);
        this.begin(BossState.FINALE);
    }

    private void tickFinale(ServerLevel level, int t) {
        this.getNavigation().stop();
        this.setYRot(this.yBodyRot);
        this.yHeadRot = this.yBodyRot;
        if (this.lastHurtByPlayer != null) this.killer = this.lastHurtByPlayer;
        this.bossEvent.setColor(BossEvent.BossBarColor.YELLOW);
        this.bossEvent.setProgress(Mth.clamp(1.0F - (float) t / FINALE_LENGTH, 0.0F, 1.0F));
        double radius = Config.FINAL_RADIUS.get();
        Vec3 sword = this.position().add(this.forward().scale(1.4D));

        if (t == 1) this.playSound(SoundEvents.RAVAGER_STUNNED, 2.0F, 0.5F);
        if (t == 30) {
            this.entityData.set(SWORDS, 3);
            this.playSound(SoundEvents.ANVIL_LAND, 2.0F, 0.5F);
            this.shock(6.0D, 6.0F, 1.2D, 0.5D);
            this.strikeLightning(level);
        }
        if (t > 30) {
            if (t % 5 == 0) Blasts.ring(level, ParticleTypes.FLAME, this.position(), radius, 90);
            float power = (t - 30) / (float) (FINALE_LENGTH - 30);
            // пепел тела стекает в клинок
            for (int i = 0; i < 3 + power * 8; i++) {
                double x = this.getRandomX(1.1D), y = this.getY() + this.random.nextDouble() * 3.2D, z = this.getRandomZ(1.1D);
                Vec3 v = sword.add(0, 1.0D, 0).subtract(x, y, z).scale(0.08D);
                level.sendParticles(this.random.nextBoolean() ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE, x, y, z, 0, v.x, v.y, v.z, 1.0D);
            }
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sword.x, sword.y + 1.0D, sword.z, 2 + (int) (power * 10), 0.3D, 0.8D, 0.3D, 0.03D);
            int beat = Math.max(2, 16 - (int) (power * 15));
            if (t % beat == 0) {
                level.playSound(null, this.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), this.getSoundSource(), 4.0F, 0.6F + power * 1.4F);
            }
        }
        int left = FINALE_LENGTH - t;
        if (left > 0 && left % 20 == 0) {
            for (ServerPlayer p : level.players()) {
                if (p.distanceTo(this) < radius * 2.5D) {
                    p.displayClientMessage(Component.translatable("boss.gigacreeper.countdown", left / 20), true);
                }
            }
        }
        if (left <= 0) this.detonate(level, sword, radius);
    }

    private void detonate(ServerLevel level, Vec3 at, double radius) {
        for (BossMinion m : level.getEntitiesOfClass(BossMinion.class, this.getBoundingBox().inflate(64.0D))) m.vanish();
        Blasts.big(level, this, this, at.add(0, 1.2D, 0), radius, Config.FINAL_DAMAGE.get().floatValue());
        this.finaleDone = true;
        if (this.killer != null) {
            this.lastHurtByPlayer = this.killer;
            this.lastHurtByPlayerTime = 100;
        }
        this.setHealth(0.0F);
        this.die(this.damageSources().generic());
    }

    @Override
    protected void tickDeath() {
        // тело уже сгорело, лежать нечему
        if (!this.level().isClientSide && !this.isRemoved()) this.remove(Entity.RemovalReason.KILLED);
    }

    // ---------------------------------------------------------------- удары и призыв

    private Vec3 forward() {
        return Vec3.directionFromRotation(0, this.yBodyRot);
    }

    private void face(LivingEntity target, float speed) {
        if (target == null) return;
        double dx = target.getX() - this.getX(), dz = target.getZ() - this.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(Mth.approachDegrees(this.getYRot(), yaw, speed));
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
        this.getLookControl().setLookAt(target, 60.0F, 60.0F);
    }

    /** Удар перед собой. minDot: насколько узкий сектор (0 = полукруг, 1 = прямая). */
    private void sweep(double reach, double minDot, float damage, double knock) {
        Vec3 f = this.forward();
        for (LivingEntity e : this.enemies(reach)) {
            Vec3 d = new Vec3(e.getX() - this.getX(), 0, e.getZ() - this.getZ());
            double len = d.length();
            if (len > reach + e.getBbWidth() * 0.5D || (len > 1.6D && d.dot(f) / len < minDot)) continue;
            if (e.hurt(this.damageSources().mobAttack(this), damage * Config.DAMAGE.get().floatValue())) {
                Blasts.push(e, this.position(), knock, 0.35D);
            }
        }
        this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.6F);
    }

    private void shock(double radius, float damage, double knock, double up) {
        ServerLevel level = (ServerLevel) this.level();
        for (LivingEntity e : this.enemies(radius)) {
            double dist = this.distanceTo(e);
            if (dist > radius) continue;
            float k = (float) (1.0D - 0.6D * dist / radius);
            if (damage > 0.0F) e.hurt(this.damageSources().mobAttack(this), damage * k * Config.DAMAGE.get().floatValue());
            Blasts.push(e, this.position(), knock * k, up);
        }
        for (double r = 1.5D; r <= radius; r += 1.5D) Blasts.ring(level, ParticleTypes.CLOUD, this.position(), r, (int) (r * 8));
        level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.3D, this.getZ(), 6, 1.5D, 0.1D, 1.5D, 0);
        this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.8F);
    }

    private List<LivingEntity> enemies(double range) {
        AABB box = this.getBoundingBox().inflate(range, 2.5D, range);
        return this.level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && !Blasts.isBossSide(e));
    }

    private void strikeLightning(ServerLevel level) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(this.getX(), this.getY(), this.getZ());
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
    }

    private void summonGuards(ServerLevel level) {
        for (int i = 0; i < 2; i++) {
            GuardCreeper g = ModEntities.GUARD.get().create(level);
            if (g == null) continue;
            g.setKind(i == 0 ? GuardCreeper.SHIELD : GuardCreeper.RAM);
            Vec3 side = this.forward().yRot(i == 0 ? Mth.HALF_PI : -Mth.HALF_PI).scale(3.0D);
            this.place(level, g, this.getX() + side.x, this.getZ() + side.z);
            g.setMaster(this);
            level.addFreshEntity(g);
            this.guards.add(g.getUUID());
        }
        this.guarded = true;
    }

    private void summonMinis(ServerLevel level, int count) {
        int alive = level.getEntitiesOfClass(MiniCreeper.class, this.getBoundingBox().inflate(64.0D)).size();
        count = Math.min(count, Config.MAX_MINIS.get() - alive);
        int first = this.random.nextInt(6);
        for (int i = 0; i < count; i++) {
            MiniCreeper m = ModEntities.MINI.get().create(level);
            if (m == null) continue;
            // виды идут по кругу, чтобы в волне не было одинаковых; золотой выпадает редко
            m.setKind(this.random.nextInt(14) == 0 ? MiniCreeper.GOLD : (first + i) % 6);
            double a = this.random.nextDouble() * Mth.TWO_PI, r = 3.0D + this.random.nextDouble() * 4.0D;
            this.place(level, m, this.getX() + Math.cos(a) * r, this.getZ() + Math.sin(a) * r);
            m.setMaster(this);
            level.addFreshEntity(m);
        }
        this.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 2.0F, 0.8F);
    }

    private void place(ServerLevel level, BossMinion m, double x, double z) {
        m.moveTo(x, Blasts.groundY(level, x, this.getY(), z), z, this.random.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(m)) m.moveTo(this.getX(), this.getY(), this.getZ(), m.getYRot(), 0.0F);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + 0.8D, m.getZ(), 10, 0.3D, 0.5D, 0.3D, 0.01D);
    }

    // ---------------------------------------------------------------- урон

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        int state = this.getState();
        if (state == BossState.TRANSITION || state == BossState.FINALE) return false;
        Entity who = source.getEntity();
        if (who != null && Blasts.isBossSide(who)) {
            // взрывы собственных криперов его лечат
            if (who != this && source.is(DamageTypeTags.IS_EXPLOSION) && !this.level().isClientSide) this.heal(6.0F);
            return false;
        }
        if (state == BossState.REGROW) amount *= 1.5F;
        if (this.guarded) {
            amount *= 0.4F;
            if (this.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, this.getX(), this.getY() + 2.4D, this.getZ(), 10, 0.8D, 1.0D, 0.8D, 0.1D);
            }
        }
        // одним ударом нельзя снять больше 10% здоровья, иначе фазы пролетят мимо
        return super.hurt(source, Math.min(amount, this.getMaxHealth() * 0.1F));
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect().value().isBeneficial() && super.canBeAffected(effect);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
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

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_DEATH;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(4.0D);
    }

    // ---------------------------------------------------------------- полоска босса и сохранение

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("PhaseTwo", this.phaseTwo);
        tag.putBoolean("SwordThrown", this.swordThrown);
        tag.putBoolean("Finale", this.finale);
        tag.putInt("Grenades", this.getGrenades());
        CompoundTag list = new CompoundTag();
        for (int i = 0; i < this.guards.size(); i++) list.putUUID("G" + i, this.guards.get(i));
        tag.put("Guards", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.phaseTwo = tag.getBoolean("PhaseTwo");
        this.swordThrown = tag.getBoolean("SwordThrown");
        this.entityData.set(SWORDS, !this.phaseTwo ? 0 : this.swordThrown ? 1 : 2);
        if (tag.contains("Grenades")) this.entityData.set(GRENADES, tag.getInt("Grenades"));
        CompoundTag list = tag.getCompound("Guards");
        this.guards.clear();
        for (int i = 0; i < 2; i++) if (list.hasUUID("G" + i)) this.guards.add(list.getUUID("G" + i));
        if (this.phaseTwo) this.bossEvent.setColor(BossEvent.BossBarColor.RED);
        if (tag.getBoolean("Finale")) this.startFinale();
        if (this.hasCustomName()) this.bossEvent.setName(this.getDisplayName());
    }
}
