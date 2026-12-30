package com.gigacreeper.entity;

import com.gigacreeper.Blasts;
import com.gigacreeper.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Меч, брошенный на 35% здоровья: вонзается, мигает и мощно взрывается. */
public class ThrownSword extends ThrowableProjectile {
    private static final EntityDataAccessor<Boolean> STUCK = SynchedEntityData.defineId(ThrownSword.class, EntityDataSerializers.BOOLEAN);
    private static final int FUSE = 40;
    private static final double RADIUS = 8.0D;

    private int stuckTicks;
    private boolean struck;

    public ThrownSword(EntityType<? extends ThrownSword> type, Level level) {
        super(type, level);
    }

    public ThrownSword(Level level, LivingEntity owner) {
        super(ModEntities.SWORD.get(), owner, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STUCK, false);
    }

    @Override
    protected double getDefaultGravity() {
        return 0.03D;
    }

    public boolean isStuck() {
        return this.entityData.get(STUCK);
    }

    public int getStuckTicks() {
        return this.stuckTicks;
    }

    @Override
    public void tick() {
        if (!this.isStuck()) {
            super.tick();
            if (this.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(), 4, 0.2D, 0.2D, 0.2D, 0.01D);
                if (this.tickCount > 80) this.explode(level);
            }
            return;
        }
        this.baseTick();
        this.stuckTicks++;
        if (this.level() instanceof ServerLevel level) {
            int left = FUSE - this.stuckTicks;
            if (this.stuckTicks % 4 == 1) Blasts.ring(level, ParticleTypes.FLAME, this.position(), RADIUS, 48);
            if (this.stuckTicks % Math.max(2, left / 5) == 0) {
                level.playSound(null, this.blockPosition(), SoundEvents.NOTE_BLOCK_PLING.value(), this.getSoundSource(), 2.0F, 2.0F - left / 40.0F);
            }
            if (left <= 0) this.explode(level);
        }
    }

    private void explode(ServerLevel level) {
        if (this.isRemoved()) return;
        Entity owner = this.getOwner();
        Blasts.big(level, this, owner == null ? this : owner, this.position().add(0, 1.0D, 0), RADIUS, 45.0F);
        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (this.level().isClientSide) return;
        Vec3 at = result.getLocation();
        this.setPos(at.x, at.y, at.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.entityData.set(STUCK, true);
        this.playSound(SoundEvents.ANVIL_LAND, 2.0F, 0.6F);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (this.level().isClientSide) return;
        this.struck = true;
        Entity owner = this.getOwner();
        result.getEntity().hurt(this.damageSources().thrown(this, owner), 14.0F);
        this.setDeltaMovement(0, -0.6D, 0); // падает и вонзается рядом
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return !this.struck && !Blasts.isBossSide(entity) && super.canHitEntity(entity);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(3.5D);
    }
}
