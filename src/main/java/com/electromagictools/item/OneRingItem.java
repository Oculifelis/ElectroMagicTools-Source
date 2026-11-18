package com.electromagictools.item;

import com.electromagictools.EMTRegistry;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
    /** The buffs the ring hands out, stripped when it falters or comes off (the original's potion ids 14, 11, 5, 1, 8, 3). */
    private static final List<Holder<MobEffect>> GIFTS = List.of(MobEffects.INVISIBILITY, MobEffects.RESISTANCE, MobEffects.STRENGTH,
            MobEffects.SPEED, MobEffects.JUMP_BOOST, MobEffects.HASTE);

    public OneRingItem(Properties properties) {
        super(properties);
    }

    @Override
    public void curioTick(SlotContext context, ItemStack ring) {
        if (!(context.entity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        RandomSource random = player.getRandom();
        int corruption = player.getData(EMTRegistry.RING_CORRUPTION.get());
        if (random.nextInt(55) == 0) {
            effect(player, MobEffects.INVISIBILITY, 2000, 4);
            effect(player, MobEffects.RESISTANCE, 2000, 4);
            effect(player, MobEffects.HUNGER, 2000, 0);
            if (corruption > 3000) {
                effect(player, MobEffects.SPEED, 2000, 1);
            }
            if (corruption > 1000) {
                effect(player, MobEffects.STRENGTH, 2000, 1);
            }
            if (corruption > 6000) {
                effect(player, MobEffects.HASTE, 2000, 1);
            }
        }
        if (corruption == 0) {
            effect(player, MobEffects.INVISIBILITY, 2000, 4);
            effect(player, MobEffects.RESISTANCE, 2000, 4);
            say(player, "worn", ChatFormatting.DARK_PURPLE);
            say(player, "beware", ChatFormatting.RED);
        }
        if (corruption > 60 && corruption < 400 && random.nextInt(100) == 0) {
            say(player, "heavy", ChatFormatting.DARK_PURPLE);
            effect(player, MobEffects.MINING_FATIGUE, 200, 3);
            effect(player, random.nextBoolean() ? MobEffects.BLINDNESS : MobEffects.NAUSEA, 500, 4);
        }
        if (corruption > 30 && random.nextInt(80) == 0) {
            say(player, "falters", ChatFormatting.DARK_PURPLE);
            GIFTS.forEach(player::removeEffect);
            effect(player, MobEffects.MINING_FATIGUE, 400, 3);
            effect(player, MobEffects.NAUSEA, 200, 1);
        }
        if (corruption >= 150 && corruption < 8000 && random.nextInt(150) == 0) {
            say(player, "arms", ChatFormatting.DARK_PURPLE);
            effect(player, MobEffects.MINING_FATIGUE, 600, 4);
            effect(player, MobEffects.WEAKNESS, 600, 4);
        }
        if (corruption >= 700 && corruption < 8000 && random.nextInt(150) == 0) {
            player.removeEffect(MobEffects.RESISTANCE);
            player.setDeltaMovement(player.getDeltaMovement().add(0, 2, 0));
            player.hurtMarked = true;
        } else if (corruption >= 1000 && random.nextInt(500) == 0) {
            player.removeEffect(MobEffects.RESISTANCE);
            effect(player, MobEffects.WITHER, 100, 4);
        }
        if (corruption >= 60) {
            if (random.nextInt(100) == 0) {
                ring.set(TTDataComponents.STACK_WARP.get(), ring.getOrDefault(TTDataComponents.STACK_WARP.get(), 0) + 1);
                say(player, "ring_glows", ChatFormatting.DARK_PURPLE);
            }
            if (random.nextInt(300) == 2) {
                WarpHelper.addWarp(player, 15, WarpType.TEMPORARY);
                say(player, "body_glows", ChatFormatting.DARK_PURPLE);
            }
            if (corruption >= 180 && random.nextInt(290) == 1) {
                say(player, "corrupts", ChatFormatting.DARK_PURPLE);
                WarpHelper.addWarp(player, 10 + random.nextInt(20), WarpType.TEMPORARY);
                say(player, "resonates", ChatFormatting.DARK_PURPLE);
            }
        }
        player.setData(EMTRegistry.RING_CORRUPTION.get(), corruption + 1);
    }

    @Override
    public boolean canUnequip(SlotContext context, ItemStack stack) {
        if (!(context.entity() instanceof ServerPlayer player)) {
            return true;
        }
        boolean free = player.isCreative() || player.getRandom().nextInt(5) == 0;
        say(player, free ? "removed" : "nooo", free ? ChatFormatting.GREEN : ChatFormatting.DARK_PURPLE);
        return free;
    }

    @Override
    public void onUnequip(SlotContext context, ItemStack newStack, ItemStack stack) {
        if (context.entity() instanceof ServerPlayer player && !newStack.is(this)) {
            GIFTS.forEach(player::removeEffect);
            effect(player, MobEffects.NAUSEA, 200, 1);
        }
    }

    private static void effect(ServerPlayer player, Holder<MobEffect> effect, int ticks, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, ticks, amplifier));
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
