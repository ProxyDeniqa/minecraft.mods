package com.proxydeniqa.dragonphone;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(DragonPhoneMod.MODID)
public class DragonPhoneMod {
    public static final String MODID = "dragonphone";

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);

    public static final DeferredItem<DragonPhoneItem> PHONE = ITEMS.register("cyber_phone", () -> new DragonPhoneItem(new Item.Properties()));
    /** Дракон не сохраняется в мире: он прилетает по звонку и улетает к себе. */
    public static final DeferredHolder<EntityType<?>, EntityType<Nox>> NOX = ENTITIES.register("nox",
            () -> EntityType.Builder.<Nox>of(Nox::new, MobCategory.MISC).sized(5.0F, 4.6F).eyeHeight(4.2F)
                    .clientTrackingRange(12).updateInterval(2).fireImmune().noSave().build("nox"));

    public DragonPhoneMod(IEventBus modBus) {
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        NoxSounds.register(modBus);
        modBus.addListener(DragonNetwork::register);
        modBus.addListener(DragonPhoneMod::fillTabs);
        modBus.addListener(DragonPhoneMod::attributes);
        NeoForge.EVENT_BUS.addListener(Calls::onTick);
        NeoForge.EVENT_BUS.addListener(Calls::onLogout);
        NeoForge.EVENT_BUS.addListener(DragonPhoneMod::leaveSeat);
        NeoForge.EVENT_BUS.addListener(DragonPhoneMod::shield);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    /** Shift на земле не выкидывает сразу, а спускает в кресле через люк. */
    private static void leaveSeat(EntityMountEvent event) {
        if (event.isDismounting() && !event.getLevel().isClientSide && event.getEntityBeingMounted() instanceof Nox dragon
                && event.getEntityMounting() instanceof Player player && player.isAlive() && player.isShiftKeyDown() && dragon.startExit(player)) {
            event.setCanceled(true);
        }
    }

    /** Внутри дракона не достают ни удары, ни стрелы, ни взрывы: весь урон принимает он. */
    private static void shield(LivingIncomingDamageEvent event) {
        if (event.getEntity().getVehicle() instanceof Nox dragon && dragon.isInside(event.getEntity()) && event.getSource().getDirectEntity() != null) {
            event.setCanceled(true);
        }
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(NOX.get(), Nox.attributes().build());
    }

    private static void fillTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(PHONE.get());
        }
    }
}
