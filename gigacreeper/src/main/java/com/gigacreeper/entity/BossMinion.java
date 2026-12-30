package com.gigacreeper.entity;

import com.gigacreeper.Blasts;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.UUID;

/** База для криперов босса: вид, раздувание перед взрывом, связь с хозяином. */
public abstract class BossMinion extends Monster {
    protected static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(BossMinion.class, EntityDataSerializers.INT);
    protected static final EntityDataAccessor<Boolean> SWELLING = SynchedEntityData.defineId(BossMinion.class, EntityDataSerializers.BOOLEAN);

    private UUID master;
    private int orphanTicks;
    protected int swell;
    private int oldSwell;

    protected BossMinion(EntityType<? extends BossMinion> type, Level level) {
        super(type, level);
        this.xpReward = 3;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(KIND, 0);
        builder.define(SWELLING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    public int getKind() {
        return this.entityData.get(KIND);
    }

    public void setKind(int kind) {
        this.entityData.set(KIND, kind);
    }

    public void setMaster(GigaBoss boss) {
        this.master = boss.getUUID();
    }

    protected GigaBoss getMaster() {
        if (this.master == null || !(this.level() instanceof ServerLevel server)) return null;
        return server.getEntity(this.master) instanceof GigaBoss boss && boss.isAlive() ? boss : null;
    }

    public abstract int maxSwell();

    public abstract float visualScale();

    public abstract int tint();

    protected abstract void burst(ServerLevel level);

    public float getSwelling(float partial) {
        return Mth.lerp(partial, this.oldSwell, this.swell) / (float) (this.maxSwell() - 2);
    }

    protected void setSwelling(boolean value) {
        if (value && !this.entityData.get(SWELLING)) {
            this.playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 0.8F + this.random.nextFloat() * 0.4F);
        }
        this.entityData.set(SWELLING, value);
    }

    protected boolean isSwelling() {
        return this.entityData.get(SWELLING);
    }

    @Override
    public void tick() {
        this.oldSwell = this.swell;
        if (this.isAlive()) {
            this.swell = Mth.clamp(this.swell + (this.isSwelling() ? 1 : -1), 0, this.maxSwell());
            if (this.level() instanceof ServerLevel server && this.swell >= this.maxSwell()) {
                this.swell = 0;
                this.setSwelling(false);
                this.burst(server);
            }
        }
        super.tick();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // без хозяина прислужники исчезают
        if (this.master != null) {
            this.orphanTicks = this.getMaster() == null ? this.orphanTicks + 1 : 0;
            if (this.orphanTicks > 60) this.vanish();
        }
    }

    public void vanish() {
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.6D, this.getZ(), 12, 0.3D, 0.4D, 0.3D, 0.02D);
        }
        this.discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity who = source.getEntity();
        if (who != null && Blasts.isBossSide(who)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CREEPER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CREEPER_DEATH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kind", this.getKind());
        if (this.master != null) tag.putUUID("Master", this.master);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setKind(tag.getInt("Kind"));
        if (tag.hasUUID("Master")) this.master = tag.getUUID("Master");
    }
}
