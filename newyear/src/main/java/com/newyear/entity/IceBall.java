package com.newyear.entity;

import com.newyear.ModEntities;
import com.newyear.ModItems;
import com.newyear.item.BlizzardStaffItem;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class IceBall extends ThrowableItemProjectile {
    public IceBall(EntityType<? extends IceBall> type, Level level) {
        super(type, level);
    }

    public IceBall(Level level, LivingEntity owner) {
        super(ModEntities.ICE_BALL.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.ICE_BALL.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        if (hit.getEntity().hurt(this.damageSources().thrown(this, this.getOwner()), 4.0F)
                && hit.getEntity() instanceof LivingEntity e && this.level() instanceof ServerLevel level) BlizzardStaffItem.chill(level, e, 80, 50, 1);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModItems.ICE_BALL.get())), this.getX(), this.getY(), this.getZ(), 10, 0.1D, 0.1D, 0.1D, 0.08D);
            this.playSound(SoundEvents.GLASS_BREAK, 0.6F, 1.7F);
            this.discard();
        }
    }
}
