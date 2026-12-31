package com.newyear;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

public class OutfitMenu extends AbstractContainerMenu {
    /** голова, шея, спина, руки, ноги: те же места нарисованы в tools/art.py */
    public static final int[][] POS = {{44, 17}, {44, 39}, {138, 28}, {116, 17}, {116, 39}};

    public OutfitMenu(int id, Inventory inventory) {
        super(Outfit.MENU.get(), id);
        Outfit.Inv inv = Outfit.of(inventory.player);
        for (int i = 0; i < Outfit.SIZE; i++) this.addSlot(new SlotItemHandler(inv, i, POS[i][0], POS[i][1]));
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) this.addSlot(new Slot(inventory, 9 + r * 9 + c, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) this.addSlot(new Slot(inventory, c, 8 + c * 18, 142));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (index < Outfit.SIZE ? !this.moveItemStackTo(stack, Outfit.SIZE, this.slots.size(), true)
                : !this.moveItemStackTo(stack, 0, Outfit.SIZE, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive();
    }
}
