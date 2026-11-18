package com.electromagictools.item;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Electric armour: goggles, boots, wings and the infused quantum chestplate (the feather and thaumium wings run on durability). Static armour and revealing come from
 * item components; everything that needs charge (night vision, speed, flight...) is driven by
 * {@link ElectricArmorTicker} from the {@code electric_armor} data map.
 */
public class ElectricArmorItem extends Item {
    public ElectricArmorItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return ElectricItems.isElectric(stack) || super.isBarVisible(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return ElectricItems.isElectric(stack) ? ElectricItems.barWidth(stack) : super.getBarWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return ElectricItems.isElectric(stack) ? ElectricItems.barColor() : super.getBarColor(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        if (ElectricItems.isElectric(stack)) {
            ElectricItems.tooltip(stack, builder);
        }
    }
}
