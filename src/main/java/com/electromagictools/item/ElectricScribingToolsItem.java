package com.electromagictools.item;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;

/**
 * Electric Scribing Tools: Thaumaturge spends ink as item damage, so while they carry charge these refill one
 * point of ink a second for {@code cost} FE. The bar shows the ink, the tooltip the charge.
 */
public class ElectricScribingToolsItem extends Item {
    public ElectricScribingToolsItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        if (entity.tickCount % 20 == 0 && stack.isDamaged() && ElectricItems.use(stack)) {
            stack.setDamageValue(stack.getDamageValue() - 1);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        ElectricItems.tooltip(stack, builder);
    }
}
