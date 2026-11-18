package com.electromagictools.spell;

import com.electromagictools.item.EnergyBalls;
import com.electromagictools.item.FocusItem;
import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Energy Ball: throws the ball of lightning ({@link EnergyBalls}) from the target along the cast direction. A
 * casting player pays {@code energy} FE from their electric chestplate (nothing is thrown without it), as before.
 */
public final class EnergyBallEffect extends AbstractEffectBehavior {
    public static final MapCodec<EnergyBallEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("energy", 40960).forGetter(e -> e.energy)).apply(i, EnergyBallEffect::new));

    private final int energy;

    public EnergyBallEffect(int energy) {
        this.energy = energy;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return EMTSpellBehaviors.ENERGY_BALL.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        if (ctx.caster() instanceof Player player && !FocusItem.drain(player, FocusItem.CHEST_SLOT, energy, false)) {
            player.sendOverlayMessage(Component.translatable("message.electromagictools.focus_no_energy", energy));
            return;
        }
        EnergyBalls.launch(ctx.level(), ctx.caster().getUUID(), target.position(), target.direction());
    }
}
