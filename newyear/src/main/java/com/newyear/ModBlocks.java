package com.newyear;

import com.newyear.block.ChristmasTreeBlock;
import com.newyear.block.GarlandBlock;
import com.newyear.block.GiftBlock;
import com.newyear.block.SaluteBlock;
import com.newyear.block.WreathBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NewYear.ID);

    public static final DeferredBlock<Block> TREE = BLOCKS.register("christmas_tree",
            () -> new ChristmasTreeBlock(Properties.of().strength(0.6F).sound(SoundType.GRASS).noOcclusion().lightLevel(s -> 13).pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<Block> GARLAND = BLOCKS.register("garland",
            () -> new GarlandBlock(Properties.of().strength(0.1F).sound(SoundType.VINE).noCollission().noOcclusion().replaceable().lightLevel(s -> 10).pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<Block> WREATH = BLOCKS.register("wreath",
            () -> new WreathBlock(Properties.of().strength(0.2F).sound(SoundType.GRASS).noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<Block> GIFT_RED = gift("gift_red"), GIFT_GREEN = gift("gift_green"), GIFT_BLUE = gift("gift_blue");
    public static final DeferredBlock<Block> SALUTE = BLOCKS.register("salute",
            () -> new SaluteBlock(Properties.of().strength(0.3F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredBlock<Block> CANDY = BLOCKS.register("candy_block",
            () -> new RotatedPillarBlock(Properties.of().strength(0.8F).sound(SoundType.BONE_BLOCK)));

    private static DeferredBlock<Block> gift(String name) {
        return BLOCKS.register(name, () -> new GiftBlock(Properties.of().strength(0.2F).sound(SoundType.WOOL).noOcclusion().pushReaction(PushReaction.DESTROY)));
    }

    private ModBlocks() {}
}
