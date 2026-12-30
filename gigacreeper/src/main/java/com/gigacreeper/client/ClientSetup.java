package com.gigacreeper.client;

import com.gigacreeper.ModEntities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class ClientSetup {
    private ClientSetup() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ClientSetup::layers);
        modBus.addListener(ClientSetup::renderers);
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GigaModel.LAYER, GigaGeometry::boss);
        event.registerLayerDefinition(GigaModel.SWORD_LAYER, GigaGeometry::swordOnly);
        event.registerLayerDefinition(DynamiteRenderer.LAYER, DynamiteRenderer::geometry);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.BOSS.get(), GigaRenderer::new);
        event.registerEntityRenderer(ModEntities.GUARD.get(), MinionRenderer::new);
        event.registerEntityRenderer(ModEntities.MINI.get(), MinionRenderer::new);
        event.registerEntityRenderer(ModEntities.DYNAMITE.get(), DynamiteRenderer::new);
        event.registerEntityRenderer(ModEntities.SWORD.get(), ThrownSwordRenderer::new);
    }
}
