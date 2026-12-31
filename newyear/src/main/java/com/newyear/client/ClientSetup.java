package com.newyear.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.newyear.ModEntities;
import com.newyear.Net;
import com.newyear.NewYear;
import com.newyear.Outfit;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

public final class ClientSetup {
    public static final ModelLayerLocation OUTFIT = new ModelLayerLocation(NewYear.id("outfit"), "main");
    public static final ModelLayerLocation MOROZ = new ModelLayerLocation(NewYear.id("ded_moroz"), "main");
    public static final ModelLayerLocation SLED = new ModelLayerLocation(NewYear.id("sled"), "main");
    private static final KeyMapping KEY_OUTFIT = new KeyMapping("key.newyear.outfit", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.categories.newyear");
    private static final KeyMapping KEY_SACK = new KeyMapping("key.newyear.sack", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.newyear");
    private static final ResourceLocation ICON = NewYear.id("textures/gui/button.png");

    private ClientSetup() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions e) -> {
            e.registerLayerDefinition(OUTFIT, Geometry::outfit);
            e.registerLayerDefinition(MOROZ, Geometry::moroz);
            e.registerLayerDefinition(SLED, Geometry::sled);
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> {
            e.registerEntityRenderer(ModEntities.MOROZ.get(), MorozRenderer::new);
            e.registerEntityRenderer(ModEntities.SLED.get(), SledRenderer::new);
            e.registerEntityRenderer(ModEntities.ICE_BALL.get(), ThrownItemRenderer::new);
        });
        modBus.addListener((EntityRenderersEvent.AddLayers e) -> {
            for (PlayerSkin.Model skin : e.getSkins())
                if (e.getSkin(skin) instanceof PlayerRenderer r) r.addLayer(new OutfitLayer(r, e.getEntityModels()));
        });
        modBus.addListener((RegisterMenuScreensEvent e) -> e.register(Outfit.MENU.get(), OutfitScreen::new));
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            e.register(KEY_OUTFIT);
            e.register(KEY_SACK);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> {
            if (Minecraft.getInstance().player == null) return;
            while (KEY_OUTFIT.consumeClick()) PacketDistributor.sendToServer(new Net.KeyPayload(false));
            while (KEY_SACK.consumeClick()) PacketDistributor.sendToServer(new Net.KeyPayload(true));
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post e) -> {
            if (e.getScreen() instanceof InventoryScreen s) e.addListener(new HatButton(s));
        });
        BlizzardFx.init();
    }

    /** Кнопка-шапка в обычном инвентаре. Сдвигается вместе с ним, когда открыта книга рецептов. */
    private static class HatButton extends Button {
        private final InventoryScreen screen;

        HatButton(InventoryScreen screen) {
            super(screen.getGuiLeft() + 128, screen.getGuiTop() + 61, 20, 18, Component.translatable("screen.newyear.outfit"),
                    b -> PacketDistributor.sendToServer(new Net.KeyPayload(false)), DEFAULT_NARRATION);
            this.screen = screen;
            this.setTooltip(Tooltip.create(Component.translatable("screen.newyear.outfit")));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            this.setPosition(this.screen.getGuiLeft() + 128, this.screen.getGuiTop() + 61);
            super.renderWidget(g, mouseX, mouseY, partial);
            g.blit(ICON, this.getX() + 2, this.getY() + 1, 0.0F, 0.0F, 16, 16, 16, 16);
        }

        @Override
        public void renderString(GuiGraphics g, net.minecraft.client.gui.Font font, int color) {}
    }
}
