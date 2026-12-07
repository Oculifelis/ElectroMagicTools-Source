package com.electromagictools.spell;

import com.electromagictools.item.WandCharging;
import com.leclowndu93150.thaumaturge.api.casters.ICaster;
import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Wand Charging: {@code energy_per_piece} FE from each of the casting player's four armour pieces (all four must
 * have it) puts {@code centivis_per_primal} vis of every primal into the first hotbar caster with room. The TC4
 * focus did this every tick; the ready-made spell is channelled with a four-tick pulse, so the JSON numbers are four
 * ticks' worth.
 */
public final class WandChargeEffect extends AbstractEffectBehavior {
    public static final MapCodec<WandChargeEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("energy_per_piece", 320000).forGetter(e -> e.energyPerPiece),
            Codec.intRange(0, 100000).optionalFieldOf("centivis_per_primal", 400).forGetter(e -> e.centivisPerPrimal))
            .apply(i, WandChargeEffect::new));

    private final int energyPerPiece;
    private final int centivisPerPrimal;

    public WandChargeEffect(int energyPerPiece, int centivisPerPrimal) {
        this.energyPerPiece = energyPerPiece;
        this.centivisPerPrimal = centivisPerPrimal;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return EMTSpellBehaviors.WAND_CHARGE.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        if (index > 0 || !(ctx.caster() instanceof Player player)) {
            return;
        }
        charge(player);
    }

    void charge(Player player) {
        var aspects = WandCharging.aspects(player.level());
        ItemStack wand = ItemStack.EMPTY;
        for (int slot = 0; slot < 9 && wand.isEmpty(); slot++) {
            ItemStack s = player.getInventory().getItem(slot);
            if (s.getItem() instanceof ICaster && WandCharging.hasRoom(s, aspects)) {
                wand = s;
            }
        }
        if (wand.isEmpty()) {
            return;
        }
        for (int slot = ArmorEnergy.ARMOR_START; slot < ArmorEnergy.ARMOR_START + 4; slot++) {
            if (!ArmorEnergy.drain(player, slot, energyPerPiece, true)) {
                return;
            }
        }
        for (int slot = ArmorEnergy.ARMOR_START; slot < ArmorEnergy.ARMOR_START + 4; slot++) {
            ArmorEnergy.drain(player, slot, energyPerPiece, false);
        }
        WandCharging.fill(wand, aspects, centivisPerPrimal);
    }
}
