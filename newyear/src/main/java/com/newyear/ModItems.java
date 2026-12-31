package com.newyear;

import com.newyear.item.AccessoryItem;
import com.newyear.item.BlizzardStaffItem;
import com.newyear.item.CandySwordItem;
import com.newyear.item.GiftBlockItem;
import com.newyear.item.GiftSackItem;
import com.newyear.item.GiftWrapItem;
import com.newyear.item.IceBallItem;
import com.newyear.item.SledItem;
import com.newyear.item.SparklerItem;
import com.newyear.item.TreatItem;
import com.newyear.item.WrappedGiftItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NewYear.ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NewYear.ID);

    public static final DeferredItem<Item> SANTA_HAT = wear("santa_hat", Outfit.HEAD), SNOW_MAIDEN = wear("snow_maiden_hat", Outfit.HEAD),
            ELF_HAT = wear("elf_hat", Outfit.HEAD), ANTLERS = wear("deer_antlers", Outfit.HEAD),
            RED_SCARF = wear("red_scarf", Outfit.NECK), BLUE_SCARF = wear("blue_scarf", Outfit.NECK), TINSEL = wear("tinsel", Outfit.NECK),
            MITTENS = wear("mittens", Outfit.HANDS), SKATES = wear("skates", Outfit.FEET);
    public static final DeferredItem<Item> SACK = ITEMS.register("gift_sack", () -> new GiftSackItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final DeferredItem<Item> CANDY_SWORD = ITEMS.register("candy_sword", () -> new CandySwordItem(Tiers.DIAMOND,
            new Item.Properties().rarity(Rarity.RARE).attributes(SwordItem.createAttributes(Tiers.DIAMOND, 3, -2.0F))));
    public static final DeferredItem<Item> STAFF = ITEMS.register("blizzard_staff", () -> new BlizzardStaffItem(new Item.Properties().durability(400).rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> ICE_BALL = ITEMS.register("ice_ball", () -> new IceBallItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> SLED = ITEMS.register("sled", () -> new SledItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> GINGERBREAD = food("gingerbread", 5, 0.6F, false), CANDY_CANE = food("candy_cane", 2, 0.4F, false),
            MANDARIN = food("mandarin", 4, 0.5F, false);
    public static final DeferredItem<Item> COCOA = ITEMS.register("cocoa", () -> new TreatItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.8F).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 160, 1), 1.0F).build()), true));
    public static final DeferredItem<Item> OLIVIER = ITEMS.register("olivier", () -> new TreatItem(new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(12).saturationModifier(0.9F).usingConvertsTo(Items.BOWL)
                    .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 1200, 0), 1.0F).build()), false));

    public static final DeferredItem<Item> GIFT_WRAP = ITEMS.register("gift_wrap", () -> new GiftWrapItem(new Item.Properties()));
    public static final DeferredItem<Item> WRAPPED = ITEMS.register("wrapped_gift", () -> new WrappedGiftItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> SPARKLER = ITEMS.register("sparkler", () -> new SparklerItem(new Item.Properties()));

    public static final DeferredItem<Item> TREE = block(ModBlocks.TREE), GARLAND = block(ModBlocks.GARLAND), WREATH = block(ModBlocks.WREATH),
            GIFT_RED = gift(ModBlocks.GIFT_RED), GIFT_GREEN = gift(ModBlocks.GIFT_GREEN), GIFT_BLUE = gift(ModBlocks.GIFT_BLUE),
            SALUTE = block(ModBlocks.SALUTE), CANDY = block(ModBlocks.CANDY);
    public static final DeferredItem<Item> EGG = ITEMS.register("ded_moroz_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.MOROZ, 0xD42A33, 0xF7FBFF, new Item.Properties()));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.newyear")).icon(() -> new ItemStack(TREE.get()))
                    .displayItems((params, out) -> ITEMS.getEntries().forEach(e -> {
                        if (e.get() != WRAPPED.get()) out.accept(e.get());
                    })).build());

    private static DeferredItem<Item> wear(String name, int slot) {
        return ITEMS.register(name, () -> new AccessoryItem(new Item.Properties().stacksTo(1), slot));
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation, boolean warm) {
        return ITEMS.register(name, () -> new TreatItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).fast().build()), warm));
    }

    private static DeferredItem<Item> block(DeferredBlock<Block> block) {
        return ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static DeferredItem<Item> gift(DeferredBlock<Block> block) {
        return ITEMS.register(block.getId().getPath(), () -> new GiftBlockItem(block.get(), new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    }

    private ModItems() {}
}
