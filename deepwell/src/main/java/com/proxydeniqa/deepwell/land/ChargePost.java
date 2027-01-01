package com.proxydeniqa.deepwell.land;

import com.mojang.serialization.MapCodec;
import com.proxydeniqa.deepwell.DeepwellMod;
import com.proxydeniqa.mechforge.Mech;
import com.proxydeniqa.mechforge.MechApi;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Сердце зарядного столба: копит силу и отдаёт её роботам, которые встали рядом. Сломать и унести нельзя. */
public final class ChargePost extends BaseEntityBlock {
    /** Сколько столб хранит, сколько отдаёт и копит за тик, на каком расстоянии заряжает. Полного хватает на самый большой бак. */
    static final float MOST = 12000, GIVE = 12, GROW = 0.8F, REACH = 8.5F;
    /** Как часто проверяет, кто рядом. */
    private static final int STEP = 5;
    /** 0 пустой, 3 полный: видно по свету. */
    public static final IntegerProperty POWER = IntegerProperty.create("power", 0, 3);
    private static final MapCodec<ChargePost> CODEC = simpleCodec(ChargePost::new);
    private static final DeferredRegister<BlockEntityType<?>> KINDS = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DeepwellMod.MODID);

    public static final DeferredBlock<ChargePost> BLOCK = EdgeBlocks.add("charge_post", ChargePost::new, Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(-1, 3600000).noLootTable().sound(SoundType.COPPER).lightLevel(s -> 3 + 4 * s.getValue(POWER)));
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Store>> KIND = KINDS.register("charge_post", () -> BlockEntityType.Builder.of(Store::new, BLOCK.get()).build(null));

    private ChargePost(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWER, 3));
    }

    static void register(IEventBus modBus) {
        KINDS.register(modBus);
    }

    @Override
    protected MapCodec<ChargePost> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWER);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Store(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, KIND.get(), Store::tick);
    }

    /** ПКМ: сколько в столбе силы. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof Store store && !level.isClientSide) {
            player.displayClientMessage(Component.translatable("message.deepwell.post", Math.round(100 * store.power(level) / MOST)), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static final class Store extends BlockEntity {
        /** Сила и время, когда её посчитали: пока чанк спит, столб всё равно копит. */
        private float power = MOST;
        private long since = -1;
        private boolean busy;

        Store(BlockPos pos, BlockState state) {
            super(KIND.get(), pos, state);
        }

        float power(Level level) {
            long now = level.getGameTime();
            return since < 0 ? power : Math.min(MOST, power + Math.max(0, now - since) * GROW);
        }

        private static void tick(Level level, BlockPos pos, BlockState state, Store store) {
            if ((level.getGameTime() + pos.getX()) % STEP != 0) {
                return;
            }
            float power = store.power(level), had = power;
            boolean beat = level.getGameTime() / STEP % 4 == 0;
            Vec3 foot = Vec3.atBottomCenterOf(pos).subtract(0, Posts.HEART - 1, 0);
            for (Mech robot : level.getEntitiesOfClass(Mech.class, new AABB(foot, foot).inflate(REACH, 5, REACH))) {
                if (power > 0 && Math.hypot(robot.getX() - foot.x, robot.getZ() - foot.z) < REACH) {
                    power -= MechApi.charge(robot, Math.min(power, GIVE * STEP), beat);
                }
            }
            boolean gives = power < had;
            if (gives) {
                store.power = power;
                store.since = level.getGameTime();
                store.setChanged();
                if (beat) {
                    level.playSound(null, pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.7F, 1.3F);
                }
            }
            if (gives != store.busy) {
                level.playSound(null, pos, gives ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.8F, 1.2F);
                store.busy = gives;
            }
            int light = Mth.clamp((int) Math.ceil(power / MOST * 3 - 0.02), 0, 3);
            if (light != state.getValue(POWER)) {
                level.setBlock(pos, state.setValue(POWER, light), 3);
            }
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            tag.putFloat("Power", power);
            tag.putLong("Since", since);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            power = tag.contains("Power") ? tag.getFloat("Power") : MOST;
            since = tag.contains("Since") ? tag.getLong("Since") : -1;
        }
    }
}
