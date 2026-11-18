package com.electromagictools.item;

import com.electromagictools.EMTDataMaps;
import com.electromagictools.EMTRegistry;
import com.electromagictools.ElectroMagicTools;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * Runs the {@code electric_armor} data map once a second for every player: charge, drain, attribute bonuses,
 * night vision, cures, food, air, flight and gliding. Falls are handled in {@link #onFall}.
 */
public final class ElectricArmorTicker {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** FE one point of food costs a feeding helmet. */
    private static final int FOOD_COST = 4_000;

    private ElectricArmorTicker() {
    }

    private static Identifier modifierId(EquipmentSlot slot, int index) {
        return ElectroMagicTools.id("armor/" + slot.getName() + "/" + index);
    }

    private static Identifier flightId(EquipmentSlot slot) {
        return ElectroMagicTools.id("armor/" + slot.getName() + "/flight");
    }

    static EMTDataMaps.@Nullable ElectricArmor spec(ItemStack stack) {
        return stack.getItem() instanceof ElectricArmorItem ? EMTDataMaps.armor(stack.typeHolder()) : null;
    }

    /** Pieces without an electric_item entry (the feather and thaumium wings) never need charge. */
    private static boolean powered(ItemStack stack) {
        return stack.typeHolder().getData(EMTDataMaps.ELECTRIC_ITEM) != null;
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            EMTDataMaps.ElectricArmor spec = spec(stack);
            boolean active = spec != null && run(player, slot, stack, spec);
            List<EMTDataMaps.Bonus> bonuses = active ? spec.bonuses() : List.of();
            clear(player, slot, bonuses.size());
            for (int i = 0; i < bonuses.size(); i++) {
                EMTDataMaps.Bonus b = bonuses.get(i);
                AttributeInstance inst = player.getAttribute(b.attribute());
                if (inst != null) {
                    inst.addOrUpdateTransientModifier(new AttributeModifier(modifierId(slot, i), b.amount(), b.operation()));
                }
            }
            AttributeInstance flight = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
            if (flight != null) {
                if (active && spec.flight()) {
                    flight.addOrUpdateTransientModifier(new AttributeModifier(flightId(slot), 1, AttributeModifier.Operation.ADD_VALUE));
                } else {
                    flight.removeModifier(flightId(slot));
                }
            }
        }
    }

    /** Spends the second's charge and applies the non-attribute effects; returns whether the piece is active. */
    private static boolean run(ServerPlayer player, EquipmentSlot slot, ItemStack stack, EMTDataMaps.ElectricArmor spec) {
        boolean powered = powered(stack);
        if (powered && (spec.solar() > 0 || spec.solarNight() > 0) && player.level().canSeeSky(player.blockPosition().above())
                && !player.level().dimensionType().hasFixedTime()) {
            int gain = player.level().isBrightOutside() ? spec.solar() : spec.solarNight();
            int left = gain - ElectricItems.charge(stack, gain);
            for (EquipmentSlot other : SLOTS) {
                ItemStack piece = player.getItemBySlot(other);
                if (left > 0 && other != slot && ElectricItems.isElectric(piece)) {
                    left -= ElectricItems.charge(piece, left);
                }
            }
        }
        if (player.isFallFlying() && spec.glideDrain() > 0 && !(powered && ElectricItems.use(stack, spec.glideDrain()))) {
            player.stopFallFlying();
        }
        int drain = spec.drain();
        if (slot == EquipmentSlot.FEET && player.getDeltaMovement().horizontalDistanceSqr() < 1.0E-4) {
            drain = 0;
        }
        if (spec.flight() && !player.getAbilities().flying) {
            drain = 0;
        }
        if (powered) {
            int stored = ElectricItems.energy(stack);
            if (stored <= 0 || stored < drain) {
                return false;
            }
            if (drain > 0) {
                stack.set(EMTRegistry.ENERGY.get(), stored - drain);
            }
        }
        if (spec.nightVision()) {
            MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
            if (current == null || current.getDuration() < 260) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false));
            }
        }
        if (spec.cureEffects()) {
            player.getActiveEffects().stream().filter(e -> !e.getEffect().value().isBeneficial()).map(MobEffectInstance::getEffect).toList()
                    .forEach(player::removeEffect);
        }
        if (spec.feed() && player.getFoodData().needsFood() && (!powered || ElectricItems.use(stack, FOOD_COST))) {
            player.getFoodData().eat(1, 0.5f);
        }
        if (spec.air() && player.getAirSupply() < player.getMaxAirSupply()) {
            player.setAirSupply(player.getMaxAirSupply());
        }
        return true;
    }

    private static void clear(Player player, EquipmentSlot slot, int keep) {
        // At most 8 bonuses per piece; drop indices this pass does not refresh.
        for (int i = keep; i < 8; i++) {
            Identifier id = modifierId(slot, i);
            for (Holder<Attribute> attribute : bonusAttributes()) {
                AttributeInstance inst = player.getAttribute(attribute);
                if (inst != null) {
                    inst.removeModifier(id);
                }
            }
        }
    }

    private static @Nullable List<Holder<Attribute>> bonusAttributes;

    /** Every attribute a bonus list may touch; cleared per slot when a piece stops giving them. */
    private static List<Holder<Attribute>> bonusAttributes() {
        if (bonusAttributes == null) {
            bonusAttributes = BuiltInRegistries.ATTRIBUTE.listElements().map(h -> (Holder<Attribute>) h).toList();
        }
        return bonusAttributes;
    }

    /** Fall protection: boots cancel a fall for {@code fall_cost} FE a block, wings scale the damage down. */
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) {
            return;
        }
        float multiplier = 1;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            EMTDataMaps.ElectricArmor spec = spec(stack);
            if (spec == null) {
                continue;
            }
            boolean powered = powered(stack);
            if (spec.fallCost() > 0) {
                if (event.getDistance() < 4) {
                    event.setCanceled(true);
                    return;
                }
                int cost = (int) Math.min(Integer.MAX_VALUE, (long) spec.fallCost() * (long) Math.ceil(event.getDistance() - 3));
                if (powered && ElectricItems.use(stack, cost)) {
                    event.setCanceled(true);
                    return;
                }
            } else if (spec.fallMultiplier() < 1 && (!powered || ElectricItems.energy(stack) > 0)) {
                multiplier = Math.min(multiplier, spec.fallMultiplier());
            }
        }
        if (multiplier < 1) {
            event.setDamageMultiplier(event.getDamageMultiplier() * multiplier);
        }
    }
}
