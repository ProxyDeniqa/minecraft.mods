package com.proxydeniqa.mechforge;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Блок в руках магнитов. Пока висит, его ведёт приём (Skills.hurl), брошенный летит сам и бьёт первого, в кого попал.
 * Приём оборвался - блок просто падает. Настоящий блок после удара рассыпается добычей, копия исчезает.
 */
public class HurledBlock extends Entity {
    private static final EntityDataAccessor<BlockState> STATE = SynchedEntityData.defineId(HurledBlock.class, EntityDataSerializers.BLOCK_STATE);
    /** Чей он: клиент тянет к нему разряды из магнита. */
    private static final EntityDataAccessor<Integer> MECH = SynchedEntityData.defineId(HurledBlock.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> THROWN = SynchedEntityData.defineId(HurledBlock.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private Skills by;
    private boolean real;
    /** Сколько тиков его ещё держит магнит: приём продлевает каждый тик. */
    private int held;
    private int flown;

    public HurledBlock(EntityType<? extends HurledBlock> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** real - блок и правда вынут из земли: после удара из него выпадет добыча. */
    void lift(Skills by, Mech mech, BlockState state, boolean real, Vec3 at) {
        this.by = by;
        this.real = real;
        held = 3;
        entityData.set(STATE, state);
        entityData.set(MECH, mech.getId());
        moveTo(at.x, at.y, at.z, 0, 0);
    }

    /** Подтягивает к точке: чем дальше, тем быстрее. */
    void hover(Vec3 goal) {
        held = 3;
        setDeltaMovement(goal.subtract(position()).scale(0.3));
    }

    void hurl(Vec3 way) {
        held = 0;
        flown = 0;
        entityData.set(THROWN, true);
        setDeltaMovement(way);
    }

    public BlockState state() {
        return entityData.get(STATE);
    }

    @Nullable
    public Mech mech() {
        return level().getEntity(entityData.get(MECH)) instanceof Mech mech ? mech : null;
    }

    public boolean thrown() {
        return entityData.get(THROWN);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) {
            return;
        }
        if (by == null) {
            discard();
            return;
        }
        Vec3 from = position();
        Vec3 speed = getDeltaMovement();
        if (held > 0) {
            held--;
            setPos(from.add(speed));
            return;
        }
        if (!thrown()) { // приём оборвался: просто падает
            entityData.set(THROWN, true);
        }
        Vec3 to = from.add(speed);
        Vec3 up = new Vec3(0, 0.49, 0);
        BlockHitResult wall = level().clip(new ClipContext(from.add(up), to.add(up), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        Vec3 end = wall.getType() == HitResult.Type.BLOCK ? wall.getLocation() : to.add(up);
        LivingEntity first = by.struck(from.add(up), end);
        if (first != null || by.crystals(from.add(up), end, 0.6) || wall.getType() == HitResult.Type.BLOCK || ++flown * speed.length() > MechTuning.HURL_REACH || flown > 80) {
            by.crash(this, first == null ? end : first.getBoundingBox().getCenter().lerp(from.add(up), 0.4), speed, first);
            crumble(end);
            return;
        }
        setPos(to);
        setDeltaMovement(speed.x, speed.y - 0.035, speed.z);
    }

    /** Рассыпается: добыча падает там, где разбился. */
    private void crumble(Vec3 at) {
        if (real && level() instanceof ServerLevel world) {
            Block.getDrops(state(), world, BlockPos.containing(at), null, null, new ItemStack(Items.IRON_PICKAXE)).forEach(stack -> {
                if (!stack.isEmpty()) {
                    spawnAtLocation(stack);
                }
            });
        }
        discard();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(STATE, Blocks.STONE.defaultBlockState());
        builder.define(MECH, -1);
        builder.define(THROWN, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1);
    }
}
