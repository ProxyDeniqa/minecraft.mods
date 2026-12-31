package com.proxydeniqa.heaventails;

import com.proxydeniqa.heaventails.race.Race;
import com.proxydeniqa.heaventails.race.RaceNetwork;
import com.proxydeniqa.heaventails.race.Races;
import com.proxydeniqa.heaventails.race.SeedItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(HeavenTailsMod.MODID)
public class HeavenTailsMod {
    public static final String MODID = "heaventails";

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredItem<SeedItem> ANGEL_SEED =
            ITEMS.register("angel_seed", () -> new SeedItem(Race.ANGEL, new Item.Properties()));
    public static final DeferredItem<SeedItem> DEVIL_SEED =
            ITEMS.register("devil_seed", () -> new SeedItem(Race.DEVIL, new Item.Properties()));
    public static final DeferredItem<SeedItem> MORTAL_SEED =
            ITEMS.register("mortal_seed", () -> new SeedItem(Race.HUMAN, new Item.Properties()));

    public HeavenTailsMod(IEventBus modBus) {
        ITEMS.register(modBus);
        Races.register(modBus);
        modBus.addListener(RaceNetwork::register);
        Hovering.register(modBus);
        WingAbilities.register(modBus);
        modBus.addListener(FlapNetwork::register);
        modBus.addListener(HeavenTailsMod::fillTabs);
        NeoForge.EVENT_BUS.addListener(HeavenTailsMod::onFall);
        NeoForge.EVENT_BUS.addListener(Hovering::onTick);
        NeoForge.EVENT_BUS.addListener(Hovering::onStartTracking);
        NeoForge.EVENT_BUS.addListener(Hovering::onChangeDimension);
        NeoForge.EVENT_BUS.addListener(Hovering::onBreakSpeed);
        NeoForge.EVENT_BUS.addListener(WingAbilities::onTick);
        NeoForge.EVENT_BUS.addListener(WingAbilities::onDamage);
        NeoForge.EVENT_BUS.addListener(WingAbilities::onStartTracking);
        NeoForge.EVENT_BUS.addListener(WingAbilities::onChangeDimension);
        NeoForge.EVENT_BUS.addListener(Races::onTick);
        NeoForge.EVENT_BUS.addListener(Races::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(Races::onDamageDone);
        NeoForge.EVENT_BUS.addListener(Races::onDeath);
        NeoForge.EVENT_BUS.addListener(Races::onTarget);
        NeoForge.EVENT_BUS.addListener(Races::onStartTracking);
        NeoForge.EVENT_BUS.addListener(Races::onLogin);
        NeoForge.EVENT_BUS.addListener(Races::onRespawn);
        NeoForge.EVENT_BUS.addListener(Races::onChangeDimension);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    /** Есть ли у существа свои крылья и раскрыты ли они. */
    public static boolean hasWingsOut(LivingEntity entity) {
        return entity instanceof Player player && Races.wingsOut(player);
    }

    public static boolean isDevil(LivingEntity entity) {
        return entity instanceof Player player && Races.of(player) == Race.DEVIL;
    }

    private static void fillTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(ANGEL_SEED.get());
            event.accept(DEVIL_SEED.get());
            event.accept(MORTAL_SEED.get());
        }
    }

    /** Крылья смягчают приземление с любой высоты. */
    private static void onFall(LivingFallEvent event) {
        if (hasWingsOut(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
