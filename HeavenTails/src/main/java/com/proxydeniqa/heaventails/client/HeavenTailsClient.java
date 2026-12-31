package com.proxydeniqa.heaventails.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.proxydeniqa.heaventails.HeavenTailsMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = HeavenTailsMod.MODID, dist = Dist.CLIENT)
public class HeavenTailsClient {
    static final KeyMapping HOVER_KEY = new KeyMapping("key.heaventails.hover", InputConstants.KEY_G,
            "key.categories.heaventails");

    static final KeyMapping SHIELD_KEY = new KeyMapping("key.heaventails.shield", InputConstants.KEY_R,
            "key.categories.heaventails");
    static final KeyMapping WAVE_KEY = new KeyMapping("key.heaventails.wave", InputConstants.KEY_V,
            "key.categories.heaventails");
    static final KeyMapping LEAP_KEY = new KeyMapping("key.heaventails.leap", InputConstants.KEY_Z,
            "key.categories.heaventails");

    static final KeyMapping RACE_FIRST_KEY = new KeyMapping("key.heaventails.race_first", InputConstants.KEY_J,
            "key.categories.heaventails");
    static final KeyMapping RACE_SECOND_KEY = new KeyMapping("key.heaventails.race_second", InputConstants.KEY_K,
            "key.categories.heaventails");

    static final KeyMapping ULTIMATE_KEY = new KeyMapping("key.heaventails.ultimate", InputConstants.KEY_U,
            "key.categories.heaventails");
    static final KeyMapping WINGS_KEY = new KeyMapping("key.heaventails.wings", InputConstants.KEY_Y,
            "key.categories.heaventails");

    public HeavenTailsClient(IEventBus modBus) {
        modBus.addListener(HeavenTailsClient::addLayers);
        modBus.addListener(HeavenTailsClient::registerKeys);
        NeoForge.EVENT_BUS.addListener(ClientFlight::beforeTick);
        NeoForge.EVENT_BUS.addListener(ClientFlight::afterTick);
        NeoForge.EVENT_BUS.addListener(ClientFlight::tiltCamera);
        NeoForge.EVENT_BUS.addListener(ClientAbilities::readKeys);
        NeoForge.EVENT_BUS.addListener(ClientAbilities::slowDown);
        NeoForge.EVENT_BUS.addListener(ClientAbilities::renderFirstPerson);
        NeoForge.EVENT_BUS.addListener(ClientRaces::tick);
        NeoForge.EVENT_BUS.addListener(ClientRaces::tickPlayer);
        NeoForge.EVENT_BUS.addListener(ClientRaces::render);
        NeoForge.EVENT_BUS.addListener(ClientRaces::drawHud);
        NeoForge.EVENT_BUS.addListener(RaceLayer::renderFirstPersonArm);
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(HOVER_KEY);
        event.register(SHIELD_KEY);
        event.register(WAVE_KEY);
        event.register(LEAP_KEY);
        event.register(RACE_FIRST_KEY);
        event.register(RACE_SECOND_KEY);
        event.register(ULTIMATE_KEY);
        event.register(WINGS_KEY);
    }

    private static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new WingsLayer(renderer));
                renderer.addLayer(new RaceLayer(renderer));
            }
        }
    }
}
