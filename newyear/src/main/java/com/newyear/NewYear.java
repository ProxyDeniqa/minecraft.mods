package com.newyear;

import com.newyear.client.ClientSetup;
import com.newyear.entity.DedMoroz;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(NewYear.ID)
public class NewYear {
    public static final String ID = "newyear";
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> WIND = sound("wind"), BELLS = sound("bells"), JINGLE = sound("jingle");

    public NewYear(IEventBus modBus, ModContainer container) {
        ModBlocks.BLOCKS.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        ModEntities.TYPES.register(modBus);
        Outfit.ATTACHMENTS.register(modBus);
        Outfit.MENUS.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener(NewYear::attributes);
        modBus.addListener(Net::register);
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        Outfit.init();
        Winter.init();
        Midnight.init();
        if (FMLEnvironment.dist == Dist.CLIENT) ClientSetup.init(modBus);
        if (Boolean.getBoolean("newyear.selftest")) SelfTest.register();
        if (Boolean.getBoolean("newyear.clienttest")) SelfTestClient.register();
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.MOROZ.get(), DedMoroz.createAttributes().build());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
