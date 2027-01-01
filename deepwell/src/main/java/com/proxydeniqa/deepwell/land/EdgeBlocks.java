package com.proxydeniqa.deepwell.land;

import com.proxydeniqa.deepwell.DeepwellMod;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Блоки слоя 1. Картинки и JSON к ним пишет tools/deep/export.py: новый блок добавлять в оба места. */
public final class EdgeBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DeepwellMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DeepwellMod.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DeepwellMod.MODID);

    public static final DeferredBlock<Block> WINDSTONE = stone("windstone"), CHIPPED = stone("windstone_chipped"), SMOOTH = stone("windstone_smooth"), BRICKS = stone("windstone_bricks");
    /** Камень свода пропускает небесный свет: иначе под сводом была бы вечная ночь. */
    public static final DeferredBlock<Block> VAULT = add("vault_stone", p -> new Block(p) {
        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }

        @Override
        protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
            return 0;
        }
    }, rock());
    public static final DeferredBlock<Block> FELT = add("felt", Block::new, Properties.of().mapColor(MapColor.GLOW_LICHEN).strength(0.6F).sound(SoundType.MOSS_CARPET));
    public static final DeferredBlock<Block> CLAY = add("bone_clay", Block::new, Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.5F).sound(SoundType.PACKED_MUD));
    public static final DeferredBlock<Block> SAND = add("mica_sand", Block::new, Properties.of().mapColor(MapColor.SAND).strength(0.5F).sound(SoundType.SAND));
    public static final DeferredBlock<RotatedPillarBlock> SAIL_LOG = add("sail_log", RotatedPillarBlock::new, wood(MapColor.SAND)), KNOT_LOG = add("knot_log", RotatedPillarBlock::new, wood(MapColor.PODZOL));
    public static final DeferredBlock<Block> YARD = add("yard", p -> new Shaped(p, Block.box(3, 0, 0, 9, 6, 16)), wood(MapColor.SAND).noOcclusion());
    public static final DeferredBlock<Cloth> CLOTH = add("sail_cloth", Cloth::new, Properties.of().mapColor(MapColor.SAND).strength(0.3F).sound(SoundType.WOOL).noOcclusion().ignitedByLava().isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false));
    public static final DeferredBlock<LeavesBlock> KNOT_LEAVES = add("knot_leaves", LeavesBlock::new, Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.PLANT));
    public static final DeferredBlock<Block> PLUME = add("plume", Sprout::new, sprout());
    public static final DeferredBlock<Buds> BUDS = add("amber_buds", Buds::new, sprout().randomTicks().lightLevel(s -> s.getValue(Buds.PICKED) ? 2 : 9));
    /** Топливо бездны. Сколько даёт роботу - в data/deepwell/robots/fuel. */
    public static final DeferredItem<Item> AMBER = fuel("amber"), COPPER = fuel("ringing_copper");
    public static final DeferredBlock<LadderBlock> VINE = add("anchor_vine", p -> new LadderBlock(p) {}, Properties.of().mapColor(MapColor.PLANT).strength(0.3F).sound(SoundType.VINE).noOcclusion().noCollission().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<Block> MICA_ORE = stone("wind_mica_ore"), CABLE_ORE = stone("cable_ore"), PLATE = stone("ancient_plate");
    public static final DeferredBlock<RotatedPillarBlock> COLUMN = add("ancient_column", RotatedPillarBlock::new, rock()), DRUM = add("drum", RotatedPillarBlock::new, wood(MapColor.COLOR_BROWN));
    public static final DeferredBlock<IronBarsBlock> GRATE = add("ancient_grate", p -> new IronBarsBlock(p) {}, Properties.ofFullCopy(Blocks.IRON_BARS));

    static {
        for (DeferredBlock<Block> one : java.util.List.of(WINDSTONE, CHIPPED, SMOOTH, BRICKS)) {
            String name = one.getId().getPath();
            add(name + "_stairs", p -> new StairBlock(one.get().defaultBlockState(), p), rock());
            add(name + "_slab", SlabBlock::new, rock());
            add(name + "_wall", WallBlock::new, rock());
        }
        for (String name : new String[] {"sail", "knot"}) {
            MapColor color = name.equals("sail") ? MapColor.SAND : MapColor.PODZOL;
            carpentry(name, color);
        }
        TABS.register("main", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.deepwell")).icon(() -> new ItemStack(BUDS.get()))
                .displayItems((parameters, output) -> ITEMS.getEntries().stream().filter(item -> !TollBlocks.ITEMS.contains(item.getId())).forEach(item -> output.accept(item.get()))).build());
        TABS.register("toll", () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.deepwell.toll")).withTabsBefore(DeepwellMod.id("main")).icon(() -> new ItemStack(TollBlocks.SHROOM.get()))
                .displayItems((parameters, output) -> ITEMS.getEntries().stream().filter(item -> TollBlocks.ITEMS.contains(item.getId())).forEach(item -> output.accept(item.get()))).build());
    }

    static <T extends Block> DeferredBlock<T> add(String name, Function<Properties, T> maker, Properties properties) {
        DeferredBlock<T> block = BLOCKS.registerBlock(name, maker, properties);
        ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    /** Чёрная гладь на дне входа: сквозь неё падают. */
    public static final DeferredBlock<Block> DARK = add("dark", Block::new, Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1, 3600000).noLootTable().noCollission().sound(SoundType.WOOL));

    private static DeferredItem<Item> fuel(String name) {
        return ITEMS.registerItem(name, p -> new Item(p) {
            @Override
            public void appendHoverText(ItemStack stack, TooltipContext context, java.util.List<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
                lines.add(Component.translatable("tip.deepwell." + name).withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        });
    }

    private static DeferredBlock<Block> stone(String name) {
        return add(name, Block::new, rock());
    }

    private static Properties rock() {
        return Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(1.6F, 6).requiresCorrectToolForDrops().sound(SoundType.CALCITE);
    }

    static Properties wood(MapColor color) {
        return Properties.of().mapColor(color).strength(2, 3).sound(SoundType.WOOD).ignitedByLava();
    }

    static Properties sprout() {
        return Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY);
    }

    /** Простой блок не в полный куб. */
    static final class Shaped extends Block {
        private final VoxelShape shape;

        Shaped(Properties properties, VoxelShape shape) {
            super(properties);
            this.shape = shape;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return shape;
        }
    }

    /** Кусок паруса: ткань занимает место от from до to по ходу ветра (в сторону +X), шаг - четверть блока. */
    public static final class Cloth extends Block {
        public static final IntegerProperty FROM = IntegerProperty.create("from", 0, 3), TO = IntegerProperty.create("to", 1, 4);
        public static final BooleanProperty HEM = BooleanProperty.create("hem");

        Cloth(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FROM, 1).setValue(TO, 3).setValue(HEM, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FROM, TO, HEM);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            int from = state.getValue(FROM), to = Math.max(from + 1, state.getValue(TO));
            return Block.box(from * 4, 0, 0, to * 4, 16, 16);
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }
    }

    /** Трава и почки: растут на почве и песке бездны и на обычной земле. */
    static class Sprout extends BushBlock {
        private static final com.mojang.serialization.MapCodec<? extends Sprout> CODEC = simpleCodec(Sprout::new);
        private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);

        Sprout(Properties properties) {
            super(properties);
        }

        @Override
        protected com.mojang.serialization.MapCodec<? extends Sprout> codec() {
            return CODEC;
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.isFaceSturdy(level, pos, net.minecraft.core.Direction.UP);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE.move(state.getOffset(level, pos).x, 0, state.getOffset(level, pos).z);
        }
    }

    /** Доски и всё, что из них: общий набор для любого дерева. */
    static void carpentry(String name, MapColor color) {
        DeferredBlock<Block> planks = add(name + "_planks", Block::new, wood(color));
        add(name + "_stairs", p -> new StairBlock(planks.get().defaultBlockState(), p), wood(color));
        add(name + "_slab", SlabBlock::new, wood(color));
        add(name + "_fence", FenceBlock::new, wood(color));
        add(name + "_fence_gate", p -> new FenceGateBlock(WoodType.OAK, p), wood(color));
        add(name + "_door", p -> new DoorBlock(BlockSetType.OAK, p), wood(color).noOcclusion().pushReaction(PushReaction.DESTROY));
        add(name + "_trapdoor", p -> new TrapDoorBlock(BlockSetType.OAK, p), wood(color).noOcclusion());
    }

    /** Янтарные почки: ПКМ - сорвать янтарь, куст остаётся. Отрастает только под открытым небом слоя, в полосе света быстрее. */
    public static final class Buds extends Sprout {
        public static final BooleanProperty PICKED = BooleanProperty.create("picked");
        private static final com.mojang.serialization.MapCodec<Buds> CODEC = simpleCodec(Buds::new);

        Buds(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(PICKED, false));
        }

        @Override
        protected com.mojang.serialization.MapCodec<Buds> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(PICKED);
        }

        @Override
        protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
            if (state.getValue(PICKED)) {
                return net.minecraft.world.InteractionResult.PASS;
            }
            if (!level.isClientSide) {
                popResource(level, pos, new ItemStack(AMBER.get(), 1 + level.random.nextInt(2)));
                level.setBlock(pos, state.setValue(PICKED, true), 2);
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.CAVE_VINES_PICK_BERRIES, net.minecraft.sounds.SoundSource.BLOCKS, 1, 0.8F + level.random.nextFloat() * 0.3F);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected boolean isRandomlyTicking(BlockState state) {
            return state.getValue(PICKED);
        }

        @Override
        protected void randomTick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
            boolean beam = level.dimension() == DeepwellMod.LAYER_1 && Edge.lit(pos.getX(), pos.getZ()) > 0.3;
            if (level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos) > 9 && random.nextInt(beam ? 6 : 18) == 0) {
                level.setBlock(pos, state.setValue(PICKED, false), 2);
            }
        }
    }

    public static void register(IEventBus modBus) {
        ChargePost.register(modBus);
        TollBlocks.load();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
    }

    private EdgeBlocks() {}
}
