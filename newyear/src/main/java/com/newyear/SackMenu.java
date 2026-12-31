package com.newyear;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.function.BooleanSupplier;

/**
 * Мешок. На клиенте это обычный сундук 9x3, поэтому своего экрана не нужно.
 * Пока мешок открыт, его самого нельзя взять, выбросить или переложить, иначе вещи удвоятся.
 */
public class SackMenu extends AbstractContainerMenu {
    public static final int SLOTS = 27;
    private final ItemStack sack;
    private final BooleanSupplier inPlace;
    private final SimpleContainer items = new SimpleContainer(SLOTS);

    public SackMenu(int id, Inventory inventory, ItemStack sack, BooleanSupplier inPlace) {
        super(MenuType.GENERIC_9x3, id);
        this.sack = sack;
        this.inPlace = inPlace;
        NonNullList<ItemStack> list = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        sack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(list);
        for (int i = 0; i < SLOTS; i++) this.items.setItem(i, list.get(i));
        this.items.addListener(c -> this.save());
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) this.addSlot(new Slot(this.items, r * 9 + c, 8 + c * 18, 18 + r * 18) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem().canFitInsideContainerItems();
            }
        });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) this.addSlot(new Slot(inventory, 9 + r * 9 + c, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) this.addSlot(new Slot(inventory, c, 8 + c * 18, 142));
    }

    private void save() {
        if (this.inPlace.getAsBoolean()) this.sack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(this.items.getItems()));
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (!this.inPlace.getAsBoolean()) return;
        if (slot >= 0 && slot < this.slots.size() && this.slots.get(slot).getItem() == this.sack) return;
        if (type == ClickType.SWAP && button >= 0 && button < player.getInventory().getContainerSize() && player.getInventory().getItem(button) == this.sack) return;
        super.clicked(slot, button, type, player);
        this.save();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem() || slot.getItem() == this.sack) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), before = stack.copy();
        if (index < SLOTS ? !this.moveItemStackTo(stack, SLOTS, this.slots.size(), true) : !this.moveItemStackTo(stack, 0, SLOTS, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && this.inPlace.getAsBoolean();
    }
}
