package com.gigacreeper;

import com.gigacreeper.item.BlastSwordItem;
import com.gigacreeper.item.DynamiteItem;
import com.gigacreeper.item.ProteinItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GigaCreeper.ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GigaCreeper.ID);

    public static final DeferredItem<Item> PROTEIN = ITEMS.register("gunpowder_protein",
            () -> new ProteinItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<Item> DYNAMITE = ITEMS.register("dynamite",
            () -> new DynamiteItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> SWORD = ITEMS.register("blast_sword",
            () -> new BlastSwordItem(Tiers.NETHERITE, new Item.Properties().rarity(Rarity.EPIC).fireResistant()
                    .attributes(SwordItem.createAttributes(Tiers.NETHERITE, 5, -2.6F))));
    public static final DeferredItem<Item> EGG = ITEMS.register("giga_boss_spawn_egg",
            () -> new DeferredSpawnEggItem(ModEntities.BOSS, 0x4FA64A, 0xC2352B, new Item.Properties()));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder().title(Component.translatable("itemGroup.gigacreeper"))
                    .icon(() -> new ItemStack(SWORD.get()))
                    .displayItems((params, out) -> {
                        out.accept(PROTEIN.get());
                        out.accept(SWORD.get());
                        out.accept(DYNAMITE.get());
                        out.accept(EGG.get());
                    }).build());

    private ModItems() {}
}
