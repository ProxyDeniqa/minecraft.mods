package com.gigacreeper;

import com.gigacreeper.client.ClientSetup;
import com.gigacreeper.entity.GigaBoss;
import com.gigacreeper.entity.GuardCreeper;
import com.gigacreeper.entity.MiniCreeper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@Mod(GigaCreeper.ID)
public class GigaCreeper {
    public static final String ID = "gigacreeper";

    public GigaCreeper(IEventBus modBus, ModContainer container) {
        ModEntities.TYPES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModItems.TABS.register(modBus);
        modBus.addListener(GigaCreeper::attributes);
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT) ClientSetup.init(modBus);
        if (Boolean.getBoolean("gigacreeper.selftest")) SelfTest.register();
        if (Boolean.getBoolean("gigacreeper.clienttest")) SelfTestClient.register();
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.BOSS.get(), GigaBoss.createAttributes().build());
        event.put(ModEntities.GUARD.get(), GuardCreeper.createAttributes().build());
        event.put(ModEntities.MINI.get(), MiniCreeper.createAttributes().build());
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
