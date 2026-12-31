package com.newyear.entity;

import com.newyear.Midnight;
import com.newyear.ModEntities;
import com.newyear.ModItems;
import com.newyear.NewYear;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Приходит на три минуты, дарит каждому по подарку, драчунам уголь. */
public class DedMoroz extends PathfinderMob {
    private static final int VISIT = 3600;
    private final Set<UUID> greeted = new HashSet<>();
    private int age, angry;

    public DedMoroz(EntityType<? extends DedMoroz> type, Level level) {
        super(type, level);
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.STAFF.get()));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 100.0D).add(Attributes.MOVEMENT_SPEED, 0.23D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D).add(Attributes.STEP_HEIGHT, 1.0D);
    }

    public static boolean arrive(ServerLevel level, ServerPlayer to, double x, double z) {
        BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0.0D, z));
        // под потолком или в пещере ставим рядом с игроком
        double y = Math.abs(at.getY() - to.getY()) > 12.0D ? to.getY() : at.getY();
        DedMoroz m = ModEntities.MOROZ.get().create(level);
        if (m == null || !level.getFluidState(at.below()).isEmpty()) return false;
        m.moveTo(x, y + 1.0D, z, to.getYRot() + 180.0F, 0.0F);
        // место занято: искать свободное вокруг игрока, но не вплотную к нему
        for (int i = 0; i < 24 && !level.noCollision(m); i++) {
            double a = i * Math.PI / 4.0D, r = 3.0D + i / 8;
            m.moveTo(to.getX() + Math.cos(a) * r, to.getY() + 1.0D, to.getZ() + Math.sin(a) * r, to.getYRot() + 180.0F, 0.0F);
        }
        if (!level.noCollision(m)) return false;
        m.restrictTo(m.blockPosition(), 12);
        level.addFreshEntity(m);
        m.puff();
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("msg.newyear.moroz_came", to.getName()).withStyle(ChatFormatting.AQUA), false);
        return true;
    }

    private void puff() {
        if (!(this.level() instanceof ServerLevel level)) return;
        level.sendParticles(ParticleTypes.SNOWFLAKE, this.getX(), this.getY() + 1.0D, this.getZ(), 90, 0.5D, 0.9D, 0.5D, 0.1D);
        level.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.0D, this.getZ(), 20, 0.4D, 0.8D, 0.4D, 0.02D);
        this.playSound(NewYear.BELLS.get(), 1.5F, 0.9F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MoveTowardsRestrictionGoal(this, 1.0D));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 7.0F, 0.08F));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (this.random.nextInt(3) == 0) this.level().addParticle(ParticleTypes.SNOWFLAKE, this.getRandomX(0.9D), this.getRandomY(), this.getRandomZ(0.9D), 0.0D, 0.0D, 0.0D);
            return;
        }
        if (this.angry > 0) this.angry--;
        if (++this.age >= VISIT) {
            this.puff();
            this.discard();
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (player instanceof ServerPlayer sp) {
            if (!this.greeted.add(player.getUUID())) {
                sp.sendSystemMessage(Component.translatable("msg.newyear.moroz_again"));
                return InteractionResult.CONSUME;
            }
            sp.sendSystemMessage(Component.translatable("msg.newyear.moroz_say" + this.random.nextInt(5)).withStyle(ChatFormatting.AQUA));
            Item[] gifts = {ModItems.GIFT_RED.get(), ModItems.GIFT_GREEN.get(), ModItems.GIFT_BLUE.get()};
            Midnight.give(sp, new ItemStack(gifts[this.random.nextInt(3)]));
            this.swing(InteractionHand.MAIN_HAND);
            this.playSound(NewYear.BELLS.get(), 1.0F, 1.1F);
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (source.getEntity() instanceof ServerPlayer sp && this.angry == 0) {
            this.angry = 100;
            this.greeted.add(sp.getUUID());
            sp.sendSystemMessage(Component.translatable("msg.newyear.moroz_bad").withStyle(ChatFormatting.RED));
            Midnight.give(sp, new ItemStack(Items.COAL));
            sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 3));
            sp.setTicksFrozen(sp.getTicksRequiredToFreeze() + 60);
        }
        return false;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("VisitAge", this.age);
        CompoundTag names = new CompoundTag();
        for (UUID id : this.greeted) names.putBoolean(id.toString(), true);
        tag.put("Greeted", names);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.age = tag.getInt("VisitAge");
        for (String id : tag.getCompound("Greeted").getAllKeys()) this.greeted.add(UUID.fromString(id));
    }
}
