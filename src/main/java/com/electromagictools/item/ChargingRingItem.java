package com.electromagictools.item;

import com.electromagictools.EMTDataMaps;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * Inventory and Armor Charging Rings (Curios ring slot). Like the original they hold nothing: once a second they
 * make {@code production} × 20 FE (charging_ring data map) and pour it into the FE items in the wearer's armour or
 * main inventory, ours or any other mod's (FTB Industrial Contraptions' batteries and tools included).
 */
public class ChargingRingItem extends Item implements ICurioItem {
    public ChargingRingItem(Properties properties) {
        super(properties);
    }

    @Override
    public void curioTick(SlotContext context, ItemStack ring) {
        EMTDataMaps.ChargingRing spec = EMTDataMaps.ring(ring.typeHolder());
        if (spec == null || !(context.entity() instanceof Player player) || player.level().isClientSide() || player.tickCount % 20 != 0) {
            return;
        }
        int budget = spec.production() * 20;
        int from = spec.armor() ? Inventory.INVENTORY_SIZE : 0;
        int to = spec.armor() ? Inventory.INVENTORY_SIZE + 4 : Inventory.INVENTORY_SIZE;
        for (int slot = from; slot < to && budget > 0; slot++) {
            if (player.getInventory().getItem(slot).isEmpty()) {
                continue;
            }
            EnergyHandler handler = ItemAccess.forPlayerSlot(player, slot).getCapability(Capabilities.Energy.ITEM);
            if (handler == null) {
                continue;
            }
            try (Transaction tx = Transaction.openRoot()) {
                budget -= handler.insert(budget, tx);
                tx.commit();
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        EMTDataMaps.ChargingRing spec = EMTDataMaps.ring(stack.typeHolder());
        if (spec != null) {
            builder.accept(Component.translatable(spec.armor() ? "tooltip.electromagictools.ring.armor" : "tooltip.electromagictools.ring.inventory",
                    spec.production()).withStyle(ChatFormatting.GRAY));
        }
    }
}
