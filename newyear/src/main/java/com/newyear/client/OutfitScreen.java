package com.newyear.client;

import com.newyear.ModItems;
import com.newyear.Net;
import com.newyear.NewYear;
import com.newyear.Outfit;
import com.newyear.OutfitMenu;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class OutfitScreen extends AbstractContainerScreen<OutfitMenu> {
    private static final ResourceLocation TEXTURE = NewYear.id("textures/gui/outfit.png");
    private Button sack;

    public OutfitScreen(OutfitMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        this.sack = this.addRenderableWidget(Button.builder(Component.literal("27"), b -> PacketDistributor.sendToServer(new Net.KeyPayload(true)))
                .bounds(this.leftPos + 137, this.topPos + 47, 18, 14).build());
    }

    @Override
    protected void containerTick() {
        this.sack.visible = this.menu.slots.get(Outfit.BACK).hasItem();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        if (this.hoveredSlot != null && this.hoveredSlot.index < Outfit.SIZE && !this.hoveredSlot.hasItem() && this.menu.getCarried().isEmpty())
            g.renderTooltip(this.font, Component.translatable("slot.newyear." + Outfit.SLOT_NAMES[this.hoveredSlot.index]), mouseX, mouseY);
        this.renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = this.leftPos, y = this.topPos;
        g.blit(TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);
        // падающий снег на верхней половине
        long t = Util.getMillis();
        for (int i = 0; i < 38; i++) {
            int fall = (int) ((t / (24 + i % 5 * 7) + i * 37L) % 64L);
            int sx = x + 8 + (int) ((i * 53L + Math.round(Math.sin(t / 900.0D + i) * 3.0D)) % 158L + 158L) % 158;
            g.fill(sx, y + 7 + fall, sx + 1 + i % 2, y + 8 + fall + i % 2, 0xAAFFFFFF);
        }
        // бледные подсказки, что куда надевать
        ItemStack[] ghosts = {new ItemStack(ModItems.SANTA_HAT.get()), new ItemStack(ModItems.RED_SCARF.get()), new ItemStack(ModItems.SACK.get()),
                new ItemStack(ModItems.MITTENS.get()), new ItemStack(ModItems.SKATES.get())};
        for (int i = 0; i < Outfit.SIZE; i++) {
            if (this.menu.slots.get(i).hasItem()) continue;
            int sx = x + OutfitMenu.POS[i][0], sy = y + OutfitMenu.POS[i][1];
            g.renderFakeItem(ghosts[i], sx, sy);
            g.fill(net.minecraft.client.renderer.RenderType.guiGhostRecipeOverlay(), sx, sy, sx + 16, sy + 16, 0xB09DB4CC);
        }
        if (this.minecraft != null && this.minecraft.player != null)
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 67, y + 9, x + 109, y + 53, 18, 0.0625F, mouseX, mouseY, this.minecraft.player);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawCenteredString(this.font, this.title, this.imageWidth / 2, 58, 0xFFFFFF);
    }
}
