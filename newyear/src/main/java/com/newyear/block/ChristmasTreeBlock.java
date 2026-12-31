package com.newyear.block;

import com.newyear.Midnight;
import com.newyear.ModItems;
import com.newyear.Gifts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.time.LocalDate;

/** Занимает два блока, на вид высотой в три. Раз в настоящий день дарит каждому игроку подарок. */
public class ChristmasTreeBlock extends Block {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final VoxelShape LOWER = box(1, 0, 1, 15, 16, 15), UPPER = box(2, 0, 2, 14, 16, 14);

    public ChristmasTreeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HALF);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? LOWER : UPPER;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos up = context.getClickedPos().above();
        return up.getY() < context.getLevel().getMaxBuildHeight() && context.getLevel().getBlockState(up).canBeReplaced(context) ? this.defaultBlockState() : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        boolean lower = state.getValue(HALF) == DoubleBlockHalf.LOWER;
        if (side == (lower ? Direction.UP : Direction.DOWN) && !(other.is(this) && other.getValue(HALF) != state.getValue(HALF))) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, side, other, level, pos, otherPos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.UPPER && level.getBlockState(pos.below()).is(this))
            level.setBlock(pos.below(), Blocks.AIR.defaultBlockState(), 35);
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) {
            CompoundTag all = player.getPersistentData(), kept = all.getCompound(Player.PERSISTED_NBT_TAG);
            long today = LocalDate.now().toEpochDay();
            if (kept.getLong("newyearTreeDay") == today) {
                player.displayClientMessage(Component.translatable("msg.newyear.tree_empty"), true);
            } else {
                kept.putLong("newyearTreeDay", today);
                all.put(Player.PERSISTED_NBT_TAG, kept);
                Item[] gifts = {ModItems.GIFT_RED.get(), ModItems.GIFT_GREEN.get(), ModItems.GIFT_BLUE.get()};
                Midnight.give(sp, new ItemStack(gifts[level.random.nextInt(3)]));
                Gifts.fanfare(sp.serverLevel(), Vec3.atCenterOf(pos).add(0.0D, 0.6D, 0.0D));
                player.displayClientMessage(Component.translatable("msg.newyear.tree_gift"), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        boolean upper = state.getValue(HALF) == DoubleBlockHalf.UPPER;
        double r = upper ? 0.7D : 0.95D, a = random.nextDouble() * Math.PI * 2.0D;
        level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5D + Math.cos(a) * r, pos.getY() + random.nextDouble() * (upper ? 1.4D : 1.0D), pos.getZ() + 0.5D + Math.sin(a) * r, 0.0D, 0.0D, 0.0D);
        if (upper && random.nextInt(3) == 0) level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5D, pos.getY() + 1.85D, pos.getZ() + 0.5D, random.nextGaussian() * 0.015D, 0.01D, random.nextGaussian() * 0.015D);
    }
}
