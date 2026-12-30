package com.gigacreeper.entity;

import com.gigacreeper.Blasts;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Два особенных телохранителя: «Щит» прикрывает босса, «Таран» разгоняется. Взрыв их не убивает. */
public class GuardCreeper extends BossMinion {
    public static final int SHIELD = 0, RAM = 1;

    private int recharge;
    private int chargeTicks;
    private Vec3 chargeDir = Vec3.ZERO;

    public GuardCreeper(EntityType<? extends GuardCreeper> type, Level level) {
        super(type, level);
        this.xpReward = 30;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D)
                .add(Attributes.STEP_HEIGHT, 1.1D)
                .add(Attributes.FOLLOW_RANGE, 64.0D);
    }

    @Override
    public int maxSwell() {
        return 26;
    }

    @Override
    public float visualScale() {
        return 1.4F;
    }

    @Override
    public int tint() {
        return this.getKind() == SHIELD ? 0xFF7FB6FF : 0xFFFF6A55;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) this.level();
        if (this.recharge > 0) {
            this.recharge--;
            this.getNavigation().stop();
            if (this.tickCount % 4 == 0) {
                level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 2.4D, this.getZ(), 3, 0.2D, 0.1D, 0.2D, 0.01D);
            }
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null) return;
        if (this.getKind() == SHIELD) this.shieldTick(target);
        else this.ramTick(level, target);
    }

    private void shieldTick(LivingEntity target) {
        double dist = this.distanceTo(target);
        if (dist < 3.5D) this.setSwelling(true);
        else if (dist > 7.0D) this.setSwelling(false);
        if (this.isSwelling()) {
            this.getNavigation().stop();
            return;
        }
        if (this.tickCount % 5 != 0) return;
        GigaBoss boss = this.getMaster();
        if (boss == null) {
            this.getNavigation().moveTo(target, 1.1D);
            return;
        }
        // встаёт между боссом и игроком
        Vec3 d = target.position().subtract(boss.position());
        Vec3 spot = boss.position().add(d.normalize().scale(Math.min(3.5D, d.length() * 0.5D)));
        this.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.4D);
    }

    private void ramTick(ServerLevel level, LivingEntity target) {
        if (this.chargeTicks > 0) {
            this.chargeTicks--;
            if (this.chargeTicks > 24) { // замах: видно, куда он бросится
                this.getNavigation().stop();
                Vec3 d = target.position().subtract(this.position());
                this.chargeDir = new Vec3(d.x, 0, d.z).normalize();
                this.getLookControl().setLookAt(target, 60.0F, 60.0F);
                level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.1D, this.getZ(), 3, 0.4D, 0, 0.4D, 0.02D);
                return;
            }
            this.setDeltaMovement(this.chargeDir.x * 0.85D, this.getDeltaMovement().y, this.chargeDir.z * 0.85D);
            level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 0.5D, this.getZ(), 4, 0.3D, 0.4D, 0.3D, 0.01D);
            boolean hit = this.getBoundingBox().inflate(0.7D).intersects(target.getBoundingBox());
            if (hit || (this.horizontalCollision && this.chargeTicks < 20)) {
                this.chargeTicks = 0;
                this.burst(level);
            }
            return;
        }
        double dist = this.distanceTo(target);
        if (dist > 4.0D && dist < 18.0D && this.onGround() && this.hasLineOfSight(target) && this.random.nextInt(30) == 0) {
            this.chargeTicks = 42;
            this.playSound(SoundEvents.RAVAGER_ROAR, 1.0F, 1.6F);
        } else if (this.tickCount % 5 == 0) {
            this.getNavigation().moveTo(target, 1.15D);
        }
    }

    @Override
    protected void burst(ServerLevel level) {
        Blasts.small(level, this, this.getX(), this.getY() + 1.0D, this.getZ(), 2.4F);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(5.0D), e -> !Blasts.isBossSide(e))) {
            Blasts.push(e, this.position(), this.getKind() == SHIELD ? 1.6D : 0.9D, 0.45D);
        }
        this.recharge = 70;
    }
}
