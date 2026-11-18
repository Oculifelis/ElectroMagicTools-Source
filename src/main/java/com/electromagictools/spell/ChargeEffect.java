package com.electromagictools.spell;

import com.electromagictools.item.FocusItem;
import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;

/** Charging: the player reached (the caster, cast on itself) gets {@code energy * power} FE, worn armour first. */
public final class ChargeEffect extends AbstractEffectBehavior {
    public static final MapCodec<ChargeEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("energy", 512).forGetter(e -> e.energy)).apply(i, ChargeEffect::new));

    private final int energy;

    public ChargeEffect(int energy) {
        this.energy = energy;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return EMTSpellBehaviors.CHARGE.get();
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        if (target.entity().orElse(null) instanceof Player player) {
            FocusItem.charge(player, Math.round(energy * power));
            ctx.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY(0.5), player.getZ(), 8, 0.4, 0.6, 0.4, 0.05);
        }
    }
}
