package com.newyear.block;

import com.newyear.Midnight;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Батарея салютов: ПКМ или сигнал редстоуна, затем пятнадцать залпов. */
public class SaluteBlock extends Block {
    /** 0: не горит, иначе номер залпа */
    public static final IntegerProperty SHOT = BlockStateProperties.AGE_15;
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 11, 14);

    public SaluteBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(SHOT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SHOT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private void light(BlockState state, Level level, BlockPos pos) {
        if (level.isClientSide || state.getValue(SHOT) != 0) return;
        level.setBlock(pos, state.setValue(SHOT, 1), 3);
        level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.scheduleTick(pos, this, 60);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(SHOT) != 0 || !player.mayBuild()) return InteractionResult.PASS;
        this.light(state, level, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (level.hasNeighborSignal(pos)) this.light(state, level, pos);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int shot = state.getValue(SHOT);
        if (shot == 0) return;
        Midnight.launch(level, pos.getX() + 0.3D + random.nextDouble() * 0.4D, pos.getY() + 0.9D, pos.getZ() + 0.3D + random.nextDouble() * 0.4D, 1 + random.nextInt(2));
        if (shot >= 15) {
            level.removeBlock(pos, false);
        } else {
            level.setBlock(pos, state.setValue(SHOT, shot + 1), 2);
            level.scheduleTick(pos, this, shot > 10 ? 5 : 12);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(SHOT) > 0) for (int i = 0; i < 3; i++)
            level.addParticle(i == 0 ? ParticleTypes.SMOKE : ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5D, pos.getY() + 0.8D, pos.getZ() + 0.5D, random.nextGaussian() * 0.3D, 0.05D, random.nextGaussian() * 0.3D);
    }
}
