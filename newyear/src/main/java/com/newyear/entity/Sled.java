package com.newyear.entity;

import com.newyear.ModItems;
import com.newyear.NewYear;
import com.newyear.Outfit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Управляются как лодка, только наоборот: быстры на снегу. */
public class Sled extends Boat {
    public Sled(EntityType<? extends Boat> type, Level level) {
        super(type, level);
    }

    @Override
    public float getGroundFriction() {
        if (!this.onGround() && super.getGroundFriction() <= 0.0F) return 0.0F;
        BlockState below = this.level().getBlockState(BlockPos.containing(this.getX(), this.getY() - 0.2D, this.getZ()));
        if (below.is(BlockTags.ICE)) return 0.972F;
        return Outfit.onSnowOrIce(this) ? 0.957F : 0.8F;
    }

    /** Заезжают на сугробы и на блок вверх. */
    @Override
    public float maxUpStep() {
        return 1.0F;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        this.resetFallDistance();
    }

    @Override
    protected SoundEvent getPaddleSound() {
        return null;
    }

    @Override
    public Item getDropItem() {
        return ModItems.SLED.get();
    }

    @Override
    public void tick() {
        super.tick();
        double speed = this.getDeltaMovement().horizontalDistance();
        if (!this.isVehicle() || speed < 0.15D) return;
        if (this.level().isClientSide) {
            if (Outfit.onSnowOrIce(this)) for (int i = 0; i < 3; i++)
                this.level().addParticle(ParticleTypes.SNOWFLAKE, this.getRandomX(0.7D), this.getY() + 0.15D, this.getRandomZ(0.7D),
                        -this.getDeltaMovement().x * 0.2D, 0.08D, -this.getDeltaMovement().z * 0.2D);
        } else if (this.tickCount % 26 == 0) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), NewYear.BELLS.get(), SoundSource.NEUTRAL, 0.35F, 0.95F + this.random.nextFloat() * 0.1F);
        }
    }
}
