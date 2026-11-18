package com.electromagictools.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellStats;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Shield: the target creature (the caster, cast on itself) loses every effect on it, good or bad, and pushable
 * entities within {@code radius} (plus the radius stat) are pushed away from it by {@code push} of their offset.
 */
public final class ShieldEffect extends AbstractEffectBehavior {
    public static final MapCodec<ShieldEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.doubleRange(0, 32).optionalFieldOf("radius", 2.5).forGetter(e -> e.radius),
            Codec.doubleRange(0, 4).optionalFieldOf("push", 0.2).forGetter(e -> e.push),
            Codec.BOOL.optionalFieldOf("clear_effects", true).forGetter(e -> e.clearEffects)).apply(i, ShieldEffect::new));

    private final double radius;
    private final double push;
    private final boolean clearEffects;

    public ShieldEffect(double radius, double push, boolean clearEffects) {
        this.radius = radius;
        this.push = push;
        this.clearEffects = clearEffects;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return EMTSpellBehaviors.SHIELD.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        if (!(target.entity().orElse(null) instanceof LivingEntity guarded)) {
            return;
        }
        if (clearEffects) {
            guarded.removeAllEffects();
        }
        double r = radius + ctx.state().get(SpellStats.RADIUS);
        for (Entity e : ctx.level().getEntities(guarded, guarded.getBoundingBox().inflate(r), Entity::isPushable)) {
            e.push((e.getX() - guarded.getX()) * push, 0, (e.getZ() - guarded.getZ()) * push);
            e.hurtMarked = true;
        }
        ctx.level().sendParticles(ParticleTypes.END_ROD, guarded.getX(), guarded.getY(0.5), guarded.getZ(), 6, 1.2, 0.8, 1.2, 0);
    }
}
