package com.gigacreeper.entity;

import com.gigacreeper.Blasts;
import com.gigacreeper.ModEntities;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Мелкие криперы. У каждого вида своя механика. */
public class MiniCreeper extends BossMinion {
    public static final int FIRE = 0, FROST = 1, TOXIC = 2, ENDER = 3, MAGNET = 4, SPLIT = 5, GOLD = 6, SPLITLING = 7;
    private static final int[] TINTS = {0xFFFF7A3C, 0xFF8FD8FF, 0xFFB8F04A, 0xFFA66BFF, 0xFFFF6FA8, 0xFFFFFFFF, 0xFFFFD84A, 0xFFE4FFE0};

    private int life;
    private int blinkCooldown = 40;
    private boolean split;

    public MiniCreeper(EntityType<? extends MiniCreeper> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 14.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    public int maxSwell() {
        return this.getKind() == SPLITLING ? 14 : 24;
    }

    @Override
    public float visualScale() {
        return this.getKind() == SPLITLING ? 0.42F : 0.65F;
    }

    @Override
    public int tint() {
        return TINTS[Math.floorMod(this.getKind(), TINTS.length)];
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide && this.random.nextInt(4) == 0) {
            ParticleOptions p = switch (this.getKind()) {
                case FIRE -> ParticleTypes.FLAME;
                case FROST -> ParticleTypes.SNOWFLAKE;
                case TOXIC -> ParticleTypes.SNEEZE;
                case ENDER -> ParticleTypes.PORTAL;
                case MAGNET -> ParticleTypes.ENCHANT;
                case GOLD -> ParticleTypes.WAX_ON;
                default -> ParticleTypes.SMOKE;
            };
            this.level().addParticle(p, this.getRandomX(0.7D), this.getRandomY(), this.getRandomZ(0.7D), 0, 0.02D, 0);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.life++;
        LivingEntity target = this.getTarget();
        if (this.getKind() == GOLD) {
            if (this.life > 600) this.vanish();
            else if (target != null && this.tickCount % 10 == 0) {
                Vec3 away = this.position().subtract(target.position()).normalize().scale(8.0D).add(this.position());
                this.getNavigation().moveTo(away.x, this.getY(), away.z, 1.5D);
            }
            return;
        }
        if (target == null || !target.isAlive()) {
            this.setSwelling(false);
            return;
        }
        double dist = this.distanceTo(target);
        if (dist < 2.8D && this.hasLineOfSight(target)) {
            this.setSwelling(true);
        } else if (dist > 6.0D) {
            this.setSwelling(false);
        }
        if (this.isSwelling()) {
            this.getNavigation().stop();
            if (this.getKind() == MAGNET) this.pull();
        } else if (this.tickCount % 5 == 0) {
            this.getNavigation().moveTo(target, 1.25D);
        }
        if (this.getKind() == ENDER && --this.blinkCooldown <= 0 && dist > 4.0D) {
            this.blinkCooldown = 80 + this.random.nextInt(60);
            Vec3 back = target.position().subtract(Vec3.directionFromRotation(0, target.getYRot()).scale(2.0D));
            if (this.randomTeleport(back.x, target.getY(), back.z, true)) {
                this.playSound(SoundEvents.ENDERMAN_TELEPORT, 1.0F, 1.6F);
            }
        }
    }

    private void pull() {
        for (Player p : this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(9.0D))) {
            if (p.isCreative() || p.isSpectator()) continue;
            Vec3 d = this.position().subtract(p.position());
            if (d.lengthSqr() < 1.0D) continue;
            Vec3 v = d.normalize().scale(0.13D);
            p.push(v.x, 0.02D, v.z);
            p.hurtMarked = true;
        }
    }

    @Override
    protected void burst(ServerLevel level) {
        Vec3 at = this.position();
        Blasts.small(level, this, at.x, at.y + 0.5D, at.z, this.getKind() == SPLITLING ? 1.2F : 1.8F);
        switch (this.getKind()) {
            case FIRE -> {
                for (LivingEntity e : this.victims(4.0D)) e.igniteForSeconds(6.0F);
                level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.5D, at.z, 60, 1.5D, 0.5D, 1.5D, 0.05D);
            }
            case FROST -> {
                for (LivingEntity e : this.victims(4.5D)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                    e.setTicksFrozen(Math.max(e.getTicksFrozen(), 260));
                }
                level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.5D, at.z, 80, 2.0D, 0.6D, 2.0D, 0.03D);
            }
            case TOXIC -> {
                AreaEffectCloud cloud = new AreaEffectCloud(level, at.x, at.y, at.z);
                cloud.setRadius(3.0F);
                cloud.setDuration(140);
                cloud.setRadiusPerTick(-0.012F);
                cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 90, 1));
                level.addFreshEntity(cloud);
            }
            case SPLIT -> this.spawnSplitlings(level);
            default -> {}
        }
        this.discard();
    }

    private Iterable<LivingEntity> victims(double range) {
        return this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(range), e -> !Blasts.isBossSide(e));
    }

    private void spawnSplitlings(ServerLevel level) {
        if (this.split) return;
        this.split = true;
        GigaBoss boss = this.getMaster();
        for (int i = 0; i < 3; i++) {
            MiniCreeper kid = ModEntities.MINI.get().create(level);
            if (kid == null) continue;
            kid.setKind(SPLITLING);
            kid.moveTo(this.getX(), this.getY() + 0.3D, this.getZ(), this.random.nextFloat() * 360.0F, 0.0F);
            kid.setDeltaMovement((this.random.nextDouble() - 0.5D) * 0.7D, 0.4D, (this.random.nextDouble() - 0.5D) * 0.7D);
            if (boss != null) kid.setMaster(boss);
            level.addFreshEntity(kid);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(this.level() instanceof ServerLevel level)) return;
        if (this.getKind() == SPLIT) this.spawnSplitlings(level);
        if (this.getKind() == GOLD && source.getEntity() instanceof Player player) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1));
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 0));
            this.playSound(SoundEvents.PLAYER_LEVELUP, 1.0F, 1.2F);
        }
    }
}
