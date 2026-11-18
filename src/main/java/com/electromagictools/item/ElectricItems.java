package com.electromagictools.item;

import com.electromagictools.EMTDataMaps;
import com.electromagictools.EMTRegistry;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** FE bookkeeping shared by every electric item: the stored amount is the {@code energy} component. */
public final class ElectricItems {
    private static final int BAR_COLOR = 0x3FA9F5;

    private ElectricItems() {
    }

    public static EMTDataMaps.ElectricItem spec(ItemStack stack) {
        return EMTDataMaps.electric(stack.typeHolder());
    }

    public static int energy(ItemStack stack) {
        return stack.getOrDefault(EMTRegistry.ENERGY.get(), 0);
    }

    /** True when the item holds at least one use worth of FE. */
    public static boolean canUse(ItemStack stack) {
        return energy(stack) >= spec(stack).cost();
    }

    /** Spends one use; returns false (and spends nothing) when there is not enough charge. */
    public static boolean use(ItemStack stack) {
        int cost = spec(stack).cost();
        int stored = energy(stack);
        if (stored < cost) {
            return false;
        }
        stack.set(EMTRegistry.ENERGY.get(), stored - cost);
        return true;
    }

    /** Adds up to {@code amount} FE without passing capacity; returns how much went in. */
    public static int charge(ItemStack stack, int amount) {
        int stored = energy(stack);
        int moved = Math.max(0, Math.min(amount, spec(stack).capacity() - stored));
        if (moved > 0) {
            stack.set(EMTRegistry.ENERGY.get(), stored + moved);
        }
        return moved;
    }

    /** Spends exactly {@code amount} FE if the item has it. */
    public static boolean use(ItemStack stack, int amount) {
        int stored = energy(stack);
        if (stored < amount) {
            return false;
        }
        stack.set(EMTRegistry.ENERGY.get(), stored - amount);
        return true;
    }

    public static boolean isElectric(ItemStack stack) {
        return stack.has(EMTRegistry.ENERGY.get()) || stack.typeHolder().getData(EMTDataMaps.ELECTRIC_ITEM) != null;
    }

    public static ItemStack charged(Item item) {
        ItemStack stack = new ItemStack(item);
        stack.set(EMTRegistry.ENERGY.get(), spec(stack).capacity());
        return stack;
    }

    public static int barWidth(ItemStack stack) {
        return Math.round(13.0f * Mth.clamp(energy(stack) / (float) spec(stack).capacity(), 0.0f, 1.0f));
    }

    public static int barColor() {
        return BAR_COLOR;
    }

    public static void tooltip(ItemStack stack, Consumer<Component> out) {
        EMTDataMaps.ElectricItem spec = spec(stack);
        out.accept(Component.translatable("tooltip.electromagictools.energy", String.format("%,d", energy(stack)), String.format("%,d", spec.capacity()))
                .withStyle(ChatFormatting.GRAY));
    }
}
