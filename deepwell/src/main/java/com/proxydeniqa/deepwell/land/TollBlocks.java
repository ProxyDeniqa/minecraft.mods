package com.proxydeniqa.deepwell.land;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Блоки слоя 2 «Звонница», гамма «Пепел и раковина». Картинки и JSON пишет tools/deep/export.py: новый блок добавлять в оба места. */
public final class TollBlocks {
    static final Set<ResourceLocation> ITEMS = new HashSet<>();
    /** Гулкий камень звенит под ногой. */
    private static final SoundType RING = new SoundType(0.9F, 0.62F, SoundEvents.DEEPSLATE_BREAK, SoundEvents.AMETHYST_BLOCK_STEP, SoundEvents.DEEPSLATE_PLACE, SoundEvents.DEEPSLATE_HIT, SoundEvents.AMETHYST_BLOCK_FALL);
    private static final SoundType CHINA = new SoundType(0.8F, 1.25F, SoundEvents.DECORATED_POT_BREAK, SoundEvents.DECORATED_POT_STEP, SoundEvents.DECORATED_POT_PLACE, SoundEvents.DECORATED_POT_HIT, SoundEvents.DECORATED_POT_FALL);

    public static final DeferredBlock<Block> HUMSTONE = stone("humstone"), CHIPPED = stone("humstone_chipped"), SMOOTH = stone("humstone_smooth"), BRICKS = stone("humstone_bricks");
    /** Камень свода пропускает небесный свет, как и на слое 1. */
    public static final DeferredBlock<Block> VAULT = add("toll_vault_stone", p -> new Block(p) {
        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }

        @Override
        protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
            return 0;
        }
    }, rock());
    public static final DeferredBlock<Moss> MOSS = add("soot_moss", Moss::new, Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.6F).sound(SoundType.MOSS).lightLevel(s -> s.getValue(Moss.LIT) ? 3 : 0));
    public static final DeferredBlock<Block> SILT = add("coal_silt", Block::new, Properties.of().mapColor(MapColor.TERRACOTTA_BLACK).strength(0.5F).sound(SoundType.PACKED_MUD));
    public static final DeferredBlock<Block> CRUMB = add("porcelain_crumb", Block::new, Properties.of().mapColor(MapColor.TERRACOTTA_PINK).strength(0.5F).sound(CHINA));
    public static final DeferredBlock<RotatedPillarBlock> BELL_LOG = add("bell_log", RotatedPillarBlock::new, EdgeBlocks.wood(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Tube> TUBE_LOG = add("tube_log", p -> new Tube(p, 3), EdgeBlocks.wood(MapColor.TERRACOTTA_PINK).noOcclusion());
    public static final DeferredBlock<Block> TWIG = add("bell_twig", p -> new EdgeBlocks.Shaped(p, Block.box(6, 0, 6, 10, 16, 10)), EdgeBlocks.wood(MapColor.COLOR_BLACK).noOcclusion());
    public static final DeferredBlock<Block> CUP = add("bell_cup", Block::new, cup()), RIM = add("bell_cup_rim", p -> new EdgeBlocks.Shaped(p, Shapes.block()), cup().noOcclusion().lightLevel(s -> 4).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false));
    public static final DeferredBlock<Block> HEART = add("cup_heart", Block::new, cup().lightLevel(s -> 15).emissiveRendering((s, l, p) -> true));
    public static final DeferredBlock<Block> SHROOM = add("lantern_shroom", EdgeBlocks.Sprout::new, EdgeBlocks.sprout().lightLevel(s -> 11)), GRASS = add("string_grass", EdgeBlocks.Sprout::new, EdgeBlocks.sprout()),
            SPORER = add("sporer", EdgeBlocks.Sprout::new, EdgeBlocks.sprout().lightLevel(s -> 7));
    public static final DeferredBlock<Block> COPPER_ORE = stone("ringing_copper_ore"), PORCELAIN_ORE = stone("grey_porcelain_ore");
    public static final DeferredBlock<Block> TILE = add("ancient_tile", Block::new, Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(1.6F, 6).requiresCorrectToolForDrops().sound(CHINA));
    public static final DeferredBlock<Tube> PIPE = add("ancient_pipe", p -> new Tube(p, 2), rock().sound(SoundType.COPPER).noOcclusion());
    public static final DeferredBlock<Chime> SMALL_BELL = add("bell_small", p -> new Chime(p, 0), chime()), BELL = add("bell_medium", p -> new Chime(p, 1), chime()), LARGE_BELL = add("bell_large", p -> new Chime(p, 2), chime());

    static {
        for (DeferredBlock<Block> one : java.util.List.of(HUMSTONE, CHIPPED, SMOOTH, BRICKS)) {
            String name = one.getId().getPath();
            add(name + "_stairs", p -> new StairBlock(one.get().defaultBlockState(), p), rock());
            add(name + "_slab", SlabBlock::new, rock());
            add(name + "_wall", WallBlock::new, rock());
        }
        EdgeBlocks.carpentry("bell", MapColor.COLOR_BLACK);
        EdgeBlocks.carpentry("tube", MapColor.TERRACOTTA_PINK);
        for (String name : new String[] {"bell", "tube"}) {
            for (String kind : new String[] {"planks", "stairs", "slab", "fence", "fence_gate", "door", "trapdoor"}) {
                ITEMS.add(com.proxydeniqa.deepwell.DeepwellMod.id(name + "_" + kind));
            }
        }
    }

    /** Поднимает класс: блоки записываются в реестр при загрузке. */
    static void load() {}

    private static <T extends Block> DeferredBlock<T> add(String name, Function<Properties, T> maker, Properties properties) {
        DeferredBlock<T> block = EdgeBlocks.add(name, maker, properties);
        ITEMS.add(block.getId());
        return block;
    }

    private static DeferredBlock<Block> stone(String name) {
        return add(name, Block::new, rock());
    }

    private static Properties rock() {
        return Properties.of().mapColor(MapColor.DEEPSLATE).strength(1.8F, 6).requiresCorrectToolForDrops().sound(RING);
    }

    private static Properties cup() {
        return Properties.of().mapColor(MapColor.TERRACOTTA_PINK).strength(0.4F).sound(SoundType.SHROOMLIGHT);
    }

    private static Properties chime() {
        return Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2).sound(SoundType.COPPER).noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    /** Сажа-мох: от шага светлеет и гаснет. Крадущегося не выдаёт. */
    public static final class Moss extends Block {
        public static final BooleanProperty LIT = BlockStateProperties.LIT;

        Moss(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (!level.isClientSide && !state.getValue(LIT) && !entity.isSteppingCarefully()) {
                level.setBlock(pos, state.setValue(LIT, true), 2);
                level.scheduleTick(pos, this, 26);
            }
            super.stepOn(level, pos, state, entity);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(LIT)) {
                level.setBlock(pos, state.setValue(LIT, false), 2);
            }
        }
    }

    /** Полая труба вдоль любой оси. */
    public static final class Tube extends RotatedPillarBlock {
        private final VoxelShape x, y, z;

        Tube(Properties properties, int a) {
            super(properties);
            x = Block.box(0, a, a, 16, 16 - a, 16 - a);
            y = Block.box(a, 0, a, 16 - a, 16, 16 - a);
            z = Block.box(a, a, 0, 16 - a, 16 - a, 16);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch (state.getValue(AXIS)) {
                case X -> x;
                case Y -> y;
                case Z -> z;
            };
        }
    }

    /** Колокол древних, висит. Тронешь - звонит, звери это слышат. */
    public static final class Chime extends Block {
        private final int size;
        private final VoxelShape shape;

        Chime(Properties properties, int size) {
            super(properties);
            this.size = size;
            double r = size == 0 ? 3 : size == 1 ? 4.5 : 6.7;
            shape = Block.box(8 - r, size == 0 ? 10 : size == 1 ? 7 : 2.5, 8 - r, 8 + r, 16, 8 + r);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shape;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            level.playSound(player, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1 + size, size == 0 ? 1.7F : size == 1 ? 1 : 0.55F);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    private TollBlocks() {}
}
