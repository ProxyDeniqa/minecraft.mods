package com.proxydeniqa.mechforge;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Материалы в сумке игрока, в том же порядке, что в Price. */
public final class Purse {
    public static Item item(int kind) {
        return switch (kind) {
            case Price.IRON -> Items.IRON_INGOT;
            case Price.COPPER -> Items.COPPER_INGOT;
            case Price.GOLD -> Items.GOLD_INGOT;
            case Price.DIAMOND -> Items.DIAMOND;
            case Price.NETHERITE -> Items.NETHERITE_INGOT;
            case Price.REDSTONE -> Items.REDSTONE_BLOCK;
            case Price.BLAZE -> Items.BLAZE_ROD;
            case Price.ICE -> Items.BLUE_ICE;
            case Price.ROD -> Items.LIGHTNING_ROD;
            case Price.ECHO -> Items.ECHO_SHARD;
            case Price.SCALE -> MechForgeMod.DRAGON_SCALE.get();
            default -> MechForgeMod.CHIPS.get(kind - Price.CHIP).get();
        };
    }

    public static int[] count(Player player) {
        int[] have = new int[Price.KINDS];
        for (int kind = 0; kind < have.length; kind++) {
            have[kind] = player.getInventory().countItem(item(kind));
        }
        return have;
    }

    /** Забирает плату. Вызывать, когда Price.bill уже сказал, что хватает. */
    static void take(ServerPlayer player, int[] bill) {
        for (int kind = 0; kind < bill.length; kind++) {
            Item item = item(kind);
            if (bill[kind] > 0) { // ноль здесь значит «только посчитать»
                player.getInventory().clearOrCountMatchingItems(stack -> stack.is(item), bill[kind], player.inventoryMenu.getCraftSlots());
            }
        }
        player.inventoryMenu.broadcastChanges();
    }

    /** Отдаёт материалы: что не влезло в сумку, падает рядом. */
    static void give(ServerPlayer player, int[] all) {
        for (int kind = 0; kind < all.length; kind++) {
            if (all[kind] > 0) {
                net.neoforged.neoforge.items.ItemHandlerHelper.giveItemToPlayer(player, new net.minecraft.world.item.ItemStack(item(kind), all[kind]));
            }
        }
    }

    private Purse() {}
}
