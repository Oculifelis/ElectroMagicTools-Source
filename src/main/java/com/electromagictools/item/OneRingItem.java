package com.electromagictools.item;

import com.electromagictools.EMTDataMaps;
import com.electromagictools.EMTRegistry;
import com.electromagictools.item.CorruptionRules.Moment;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * The One Ring: invisibility and resistance with a price. Every second worn adds one point of corruption (a player
 * attachment, lost on death like the original's entity data) and rolls the original's table: power that grows with
 * corruption, fits of weakness and blindness, being flung upwards or withered, warp on the ring and on the wearer.
 * Taking it off only works one time in five.
 */
public class OneRingItem extends Item implements ICurioItem {
    public OneRingItem(Properties properties) {
        super(properties);
    }

    @Override
    public void curioTick(SlotContext context, ItemStack ring) {
        if (!(context.entity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        var rules = ring.typeHolder().getData(EMTDataMaps.CORRUPTION_RULES);
        if (rules == null) return;
        int corruption = player.getData(EMTRegistry.RING_CORRUPTION.get());
        rules.apply(Moment.GIFTS, player, corruption);
        if (rules.apply(Moment.WORN, player, corruption)) {
            say(player, "worn", ChatFormatting.DARK_PURPLE);
            say(player, "beware", ChatFormatting.RED);
        }
        if (rules.apply(Moment.HEAVY, player, corruption)) say(player, "heavy", ChatFormatting.DARK_PURPLE);
        if (rules.apply(Moment.FALTERS, player, corruption)) say(player, "falters", ChatFormatting.DARK_PURPLE);
        if (rules.apply(Moment.ARMS, player, corruption)) say(player, "arms", ChatFormatting.DARK_PURPLE);
        if (rules.apply(Moment.FLUNG, player, corruption)) {
            player.setDeltaMovement(player.getDeltaMovement().add(0, 2, 0));
            player.hurtMarked = true;
        } else {
            rules.apply(Moment.WITHER, player, corruption);
        }
        if (rules.apply(Moment.RING_WARP, player, corruption)) {
            ring.set(TTDataComponents.STACK_WARP.get(), ring.getOrDefault(TTDataComponents.STACK_WARP.get(), 0) + 1);
            say(player, "ring_glows", ChatFormatting.DARK_PURPLE);
        }
        if (rules.apply(Moment.WEARER_WARP, player, corruption)) {
            WarpHelper.addWarp(player, 15, WarpType.TEMPORARY);
            say(player, "body_glows", ChatFormatting.DARK_PURPLE);
        }
        if (rules.apply(Moment.CORRUPTS, player, corruption)) {
            say(player, "corrupts", ChatFormatting.DARK_PURPLE);
            WarpHelper.addWarp(player, 10 + player.getRandom().nextInt(20), WarpType.TEMPORARY);
            say(player, "resonates", ChatFormatting.DARK_PURPLE);
        }
        player.setData(EMTRegistry.RING_CORRUPTION.get(), corruption + 1);
    }

    @Override
    public boolean canUnequip(SlotContext context, ItemStack stack) {
        if (!(context.entity() instanceof ServerPlayer player)) {
            return true;
        }
        var rules = stack.typeHolder().getData(EMTDataMaps.CORRUPTION_RULES);
        boolean free = player.isCreative() || rules == null || player.getRandom().nextInt(rules.unequipOneIn()) == 0;
        say(player, free ? "removed" : "nooo", free ? ChatFormatting.GREEN : ChatFormatting.DARK_PURPLE);
        return free;
    }

    @Override
    public void onUnequip(SlotContext context, ItemStack newStack, ItemStack stack) {
        if (context.entity() instanceof ServerPlayer player && !newStack.is(this)) {
            var rules = stack.typeHolder().getData(EMTDataMaps.CORRUPTION_RULES);
            if (rules != null) rules.apply(Moment.REMOVED, player, player.getData(EMTRegistry.RING_CORRUPTION.get()));
        }
    }

    private static void say(ServerPlayer player, String key, ChatFormatting colour) {
        player.sendSystemMessage(Component.translatable("message.electromagictools.one_ring." + key).withStyle(colour));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        builder.accept(Component.translatable("tooltip.electromagictools.one_ring.1").withStyle(ChatFormatting.DARK_RED));
        builder.accept(Component.translatable("tooltip.electromagictools.one_ring.2").withStyle(ChatFormatting.DARK_RED));
    }
}
