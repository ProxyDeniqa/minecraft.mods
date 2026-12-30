package com.gigacreeper.entity;

import com.gigacreeper.Blasts;
import com.gigacreeper.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Шашка, которую босс срывает с тела. Её можно отбить ударом обратно. */
public class Dynamite extends ThrowableProjectile {
    private boolean landed;
    private int fuse = 22;
    private float power = 2.3F;

    public Dynamite(EntityType<? extends Dynamite> type, Level level) {
        super(type, level);
    }

    public Dynamite(Level level, LivingEntity owner) {
        super(ModEntities.DYNAMITE.get(), owner, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected double getDefaultGravity() {
        return 0.05D;
    }

    public boolean isLanded() {
        return this.landed;
    }

    @Override
    public void tick() {
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.5D, this.getZ(), 0, 0.03D, 0);
            this.level().addParticle(ParticleTypes.SMALL_FLAME, this.getX(), this.getY() + 0.45D, this.getZ(), 0, 0.01D, 0);
        }
        if (this.landed) {
            this.baseTick();
            if (!this.level().isClientSide && --this.fuse <= 0) this.blow();
        } else {
            super.tick();
            if (!this.level().isClientSide && this.tickCount > 160) this.blow();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        this.landed = true;
        this.setDeltaMovement(Vec3.ZERO);
        Vec3 at = result.getLocation();
        this.setPos(at.x, at.y, at.z);
        if (!this.level().isClientSide) this.playSound(SoundEvents.TNT_PRIMED, 0.8F, 1.3F);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (!this.level().isClientSide) this.blow();
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        if (entity instanceof Dynamite || entity instanceof ThrownSword) return false;
        if (this.getOwner() instanceof GigaBoss && Blasts.isBossSide(entity)) return false;
        return super.canHitEntity(entity);
    }

    private void blow() {
        if (this.isRemoved()) return;
        Blasts.small(this.level(), this, this.getX(), this.getY() + 0.2D, this.getZ(), this.power);
        this.discard();
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public float getPickRadius() {
        return 0.5F;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(source.getDirectEntity() instanceof Player player)) return false;
        if (!this.level().isClientSide) {
            // отбитая шашка летит, куда смотрит игрок, и ранит уже самого босса
            Dynamite back = new Dynamite(this.level(), player);
            back.setPos(this.getX(), this.getY() + 0.4D, this.getZ());
            Vec3 look = player.getLookAngle();
            back.shoot(look.x, look.y + 0.12D, look.z, 1.7F, 0.0F);
            back.power = 2.8F;
            this.level().addFreshEntity(back);
            this.playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, 1.2F);
            this.discard();
        }
        return true;
    }
}
