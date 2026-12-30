package com.gigacreeper;

import com.gigacreeper.entity.BossMinion;
import com.gigacreeper.entity.GigaBoss;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Общие взрывы и частицы. */
public final class Blasts {
    private Blasts() {}

    public static boolean isBossSide(Entity e) {
        return e instanceof GigaBoss || e instanceof BossMinion;
    }

    /** Обычный взрыв игры. Блоки ломает только при включённой настройке. */
    public static void small(Level level, Entity source, double x, double y, double z, float radius) {
        level.explode(source, x, y, z, radius,
                Config.BREAK_BLOCKS.get() ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE);
    }

    /** Большой взрыв с честным укрытием: за стеной проходит лишь малая часть урона. */
    public static void big(ServerLevel level, Entity direct, Entity owner, Vec3 at, double radius, float damage) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, radius * 2, radius * 2, radius * 2))) {
            if (isBossSide(e)) continue;
            double dist = e.position().distanceTo(at);
            if (dist > radius) continue;
            float near = (float) (1.0D - dist / radius);
            float seen = Explosion.getSeenPercent(at, e);
            float cover = 0.12F + 0.88F * seen;
            e.hurt(level.damageSources().explosion(direct, owner), damage * (0.2F + 0.8F * near) * cover);
            push(e, at, 1.8D * near * cover, 0.7D * near * cover);
        }
        int puffs = (int) Math.min(60, radius * 2.5D);
        for (int i = 0; i < puffs; i++) {
            double a = level.random.nextDouble() * Mth.TWO_PI, r = Math.sqrt(level.random.nextDouble()) * radius * 0.8D;
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x + Math.cos(a) * r,
                    at.y + level.random.nextDouble() * radius * 0.3D, at.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.LAVA, at.x, at.y + 1, at.z, 80, radius * 0.25D, 1, radius * 0.25D, 0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 6.0F, 0.6F);
        if (Config.BREAK_BLOCKS.get()) {
            level.explode(direct, at.x, at.y, at.z, (float) Math.min(14.0D, radius * 0.6D), true, Level.ExplosionInteraction.MOB);
        }
    }

    public static void push(LivingEntity e, Vec3 from, double horizontal, double up) {
        Vec3 d = e.position().subtract(from);
        d = new Vec3(d.x, 0, d.z);
        d = d.lengthSqr() < 1.0E-4D ? new Vec3(1, 0, 0) : d.normalize();
        e.push(d.x * horizontal, up, d.z * horizontal);
        e.hurtMarked = true;
    }

    /** Кольцо частиц по земле, показывает границу удара. */
    public static void ring(ServerLevel level, ParticleOptions particle, Vec3 at, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = i * Mth.TWO_PI / points;
            double x = at.x + Math.cos(a) * radius, z = at.z + Math.sin(a) * radius;
            level.sendParticles(particle, x, groundY(level, x, at.y, z) + 0.1D, z, 1, 0, 0, 0, 0);
        }
    }

    /** Ближайшая поверхность рядом с заданной высотой. */
    public static double groundY(Level level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy = 3; dy >= -6; dy--) {
            pos.set(Mth.floor(x), Mth.floor(y) + dy, Mth.floor(z));
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
                return pos.getY() + 1.0D;
            }
        }
        return y;
    }
}
