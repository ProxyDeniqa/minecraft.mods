package com.proxydeniqa.kairos;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(KairosMod.MODID)
public class KairosMod {
    public static final String MODID = "kairossuit";

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredItem<NanoCoreItem> NANO_CORE =
            ITEMS.register("nano_core", () -> new NanoCoreItem(new Item.Properties()));

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);
    /** Страж не сохраняется в мире: он часть костюма. */
    public static final DeferredHolder<EntityType<?>, EntityType<SuitGuard>> GUARD = ENTITIES.register("guard",
            () -> EntityType.Builder.<SuitGuard>of(SuitGuard::new, MobCategory.MISC).sized(0.7F, 1.95F).eyeHeight(1.62F)
                    .clientTrackingRange(8).updateInterval(1).fireImmune().noSave().build("guard"));

    public KairosMod(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener(KairosMod::attributes);
        ITEMS.register(modBus);
        Suit.register(modBus);
        SuitSounds.register(modBus);
        modBus.addListener(SuitNetwork::register);
        modBus.addListener(KairosMod::fillTabs);
        NeoForge.EVENT_BUS.addListener(Suit::onTick);
        NeoForge.EVENT_BUS.addListener(Suit::onDamage);
        NeoForge.EVENT_BUS.addListener(Suit::onFall);
        NeoForge.EVENT_BUS.addListener(Suit::onStartTracking);
        NeoForge.EVENT_BUS.addListener(Suit::onChangeDimension);
        NeoForge.EVENT_BUS.addListener(Suit::onLogin);
        NeoForge.EVENT_BUS.addListener(Suit::onLogout);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(GUARD.get(), SuitGuard.attributes().build());
    }

    private static void fillTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(NANO_CORE.get());
        }
    }
}
