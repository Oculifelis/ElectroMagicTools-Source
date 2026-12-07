package com.electromagictools.spell;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/** FE moved in and out of a player's worn armour and inventory by the energy spell effects. */
public final class ArmorEnergy {
    public static final int ARMOR_START = Inventory.INVENTORY_SIZE;
    public static final int CHEST_SLOT = ARMOR_START + 2;

    private ArmorEnergy() {
    }

    /** Takes {@code amount} FE from the item in an inventory slot, all or nothing. */
    public static boolean drain(Player player, int slot, int amount, boolean simulate) {
        if (player.hasInfiniteMaterials()) {
            return true;
        }
        EnergyHandler handler = ItemAccess.forPlayerSlot(player, slot).getCapability(Capabilities.Energy.ITEM);
        if (handler == null) {
            return false;
        }
        try (Transaction tx = Transaction.openRoot()) {
            if (handler.extract(amount, tx) < amount) {
                return false;
            }
            if (!simulate) {
                tx.commit();
            }
            return true;
        }
    }

    /** Puts {@code amount} FE into worn armour first, then the main inventory. */
    public static void charge(Player player, int amount) {
        for (int pass = 0; pass < 2 && amount > 0; pass++) {
            int from = pass == 0 ? ARMOR_START : 0;
            int to = pass == 0 ? ARMOR_START + 4 : Inventory.INVENTORY_SIZE;
            for (int slot = from; slot < to && amount > 0; slot++) {
                if (player.getInventory().getItem(slot).isEmpty()) {
                    continue;
                }
                EnergyHandler handler = ItemAccess.forPlayerSlot(player, slot).getCapability(Capabilities.Energy.ITEM);
                if (handler != null) {
                    try (Transaction tx = Transaction.openRoot()) {
                        amount -= handler.insert(amount, tx);
                        tx.commit();
                    }
                }
            }
        }
    }
}
