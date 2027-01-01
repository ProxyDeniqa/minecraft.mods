package com.proxydeniqa.mechforge;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(MechForgeMod.MODID)
public class MechForgeMod {
    public static final String MODID = "mechforge";

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);

    public static final DeferredBlock<HangarBlock> HANGAR = BLOCKS.register("hangar",
            () -> new HangarBlock(BlockBehaviour.Properties.of().strength(3.5F, 12).sound(SoundType.NETHERITE_BLOCK).lightLevel(state -> 9).noOcclusion()));
    public static final DeferredItem<BlockItem> HANGAR_ITEM = ITEMS.register("hangar", () -> new BlockItem(HANGAR.get(), new Item.Properties()));

    /** Чипы прошлых версий: больше не выпадают, но ими можно платить в ангаре. Обычный, редкий, ядро. */
    public static final List<DeferredItem<ChipItem>> CHIPS = IntStream.range(0, Upgrade.GRADES).mapToObj(grade -> ITEMS.register(Upgrade.NAMES[grade],
            () -> new ChipItem(new Item.Properties().rarity(grade == 0 ? Rarity.COMMON : grade == 1 ? Rarity.RARE : Rarity.EPIC), grade))).toList();

    /** Сердца титанов: ядра Пламя, Лёд, Гроза и Бездна по порядку Build.Core, без Импульса. */
    public static final List<DeferredItem<HeartItem>> HEARTS = IntStream.range(1, Build.Core.values().length).mapToObj(core -> ITEMS.register(
            Build.part(7, core) + "_heart", () -> new HeartItem(new Item.Properties().rarity(Rarity.EPIC).fireResistant(), core))).toList();

    /** Находки: чертёж открывает случайную деталь, обломок чинит робота. */
    public static final DeferredItem<BlueprintItem> BLUEPRINT = ITEMS.register("blueprint", () -> new BlueprintItem(new Item.Properties().rarity(Rarity.UNCOMMON)));
    /** Подводный набор: ПКМ по своему роботу - винты, гарпун и сонар. */
    public static final DeferredItem<MarineKitItem> MARINE_KIT = ITEMS.register("marine_kit", () -> new MarineKitItem(new Item.Properties().stacksTo(1)));
    /** Чешуя дракона Края: достаётся тому, чей робот его ранил. */
    public static final DeferredItem<Item> DRAGON_SCALE = ITEMS.register("dragon_scale", () -> new Item(new Item.Properties().rarity(Rarity.EPIC).fireResistant()));
    public static final DeferredItem<Item> SCRAP = ITEMS.register("scrap", () -> new Item(new Item.Properties()));

    /** Здесь размер сборки по умолчанию, у остальных свой: см. Mech.getDefaultDimensions. */
    public static final DeferredHolder<EntityType<?>, EntityType<Mech>> MECH = ENTITIES.register("mech",
            () -> EntityType.Builder.<Mech>of(Mech::new, MobCategory.MISC).sized(2.375F, 6.375F).eyeHeight(4.8F)
                    .clientTrackingRange(12).updateInterval(2).fireImmune().build("mech"));

    /** Дикий титан: тот же робот, но сам по себе. Появляется только из Wilds, поэтому MISC. */
    public static final DeferredHolder<EntityType<?>, EntityType<Titan>> TITAN = ENTITIES.register("titan",
            () -> EntityType.Builder.<Titan>of(Titan::new, MobCategory.MISC).sized(2.375F, 6.375F).eyeHeight(4.8F)
                    .clientTrackingRange(12).updateInterval(2).fireImmune().build("titan"));

    /** Оторванная деталь робота: лежит, пока хозяин не приварит. */
    public static final DeferredHolder<EntityType<?>, EntityType<LooseLimb>> LOOSE_LIMB = ENTITIES.register("loose_limb",
            () -> EntityType.Builder.<LooseLimb>of(LooseLimb::new, MobCategory.MISC).sized(1.7F, 1.2F)
                    .clientTrackingRange(8).updateInterval(2).fireImmune().build("loose_limb"));

    /** Блок, вырванный магнитами: живёт пару секунд, в файл мира не пишется. */
    public static final DeferredHolder<EntityType<?>, EntityType<HurledBlock>> HURLED_BLOCK = ENTITIES.register("hurled_block",
            () -> EntityType.Builder.<HurledBlock>of(HurledBlock::new, MobCategory.MISC).sized(0.98F, 0.98F)
                    .clientTrackingRange(8).updateInterval(1).fireImmune().noSave().build("hurled_block"));

    public MechForgeMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Rules.SPEC);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        MechSounds.register(modBus);
        modBus.addListener(MechNetwork::register);
        modBus.addListener(MechForgeMod::fillTabs);
        modBus.addListener(MechForgeMod::attributes);
        NeoForge.EVENT_BUS.addListener(MechForgeMod::leaveSeat);
        NeoForge.EVENT_BUS.addListener(MechForgeMod::shield);
        NeoForge.EVENT_BUS.addListener(Skills::guard);
        NeoForge.EVENT_BUS.addListener(Skills::unseen);
        NeoForge.EVENT_BUS.addListener(Wilds::tick);
        NeoForge.EVENT_BUS.addListener(Wilds::commands);
        NeoForge.EVENT_BUS.addListener(RobotFiles::listen);
        NeoForge.EVENT_BUS.addListener(RobotFiles::sync);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    /** Shift не выкидывает пилота сразу, а спускает на лифте. */
    private static void leaveSeat(EntityMountEvent event) {
        if (event.isDismounting() && !event.getLevel().isClientSide && event.getEntityBeingMounted() instanceof Mech mech
                && event.getEntityMounting() instanceof Player player && player.isAlive() && player.isShiftKeyDown() && mech.startExit(player)) {
            event.setCanceled(true);
        }
    }

    /** В кабине не достают ни удары, ни стрелы, ни взрывы: весь урон принимает робот. */
    private static void shield(LivingIncomingDamageEvent event) {
        if (event.getEntity().getVehicle() instanceof Mech mech && mech.isInside(event.getEntity()) && event.getSource().getDirectEntity() != null) {
            event.setCanceled(true);
        }
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(MECH.get(), Mech.attributes().build());
        event.put(TITAN.get(), Mech.attributes().build());
    }

    private static void fillTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES || event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(HANGAR_ITEM.get());
            event.accept(MARINE_KIT.get());
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            HEARTS.forEach(heart -> event.accept(heart.get()));
            event.accept(BLUEPRINT.get());
            event.accept(SCRAP.get());
            event.accept(DRAGON_SCALE.get());
        }
    }
}
