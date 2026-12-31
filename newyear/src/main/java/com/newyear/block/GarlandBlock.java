package com.newyear.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.MultifaceSpreader;

/** Вешается на любую сторону блока, как светящийся лишайник. */
public class GarlandBlock extends MultifaceBlock {
    public static final MapCodec<GarlandBlock> CODEC = simpleCodec(GarlandBlock::new);
    private final MultifaceSpreader spreader = new MultifaceSpreader(this);

    public GarlandBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends MultifaceBlock> codec() {
        return CODEC;
    }

    @Override
    public MultifaceSpreader getSpreader() {
        return this.spreader;
    }
}
