package com.electromagictools.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Explosion: a blast of {@code strength * power} where the spell lands. Cast on the caster it is the original's
 * mining laser: a beam up to {@code range} blocks that stops at the first block or creature and explodes there
 * (nothing happens if it reaches its end). {@code break_blocks} false keeps the terrain.
 */
public final class ExplosionEffect extends AbstractEffectBehavior {
    public static final MapCodec<ExplosionEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.floatRange(0, 16).optionalFieldOf("strength", 1.0F).forGetter(e -> e.strength),
            Codec.doubleRange(1, 128).optionalFieldOf("range", 64.0).forGetter(e -> e.range),
            Codec.BOOL.optionalFieldOf("break_blocks", true).forGetter(e -> e.breakBlocks),
            SpellUtil.SOUND.optionalFieldOf("sound").forGetter(e -> e.sound)).apply(i, ExplosionEffect::new));

    private final float strength;
    private final double range;
    private final boolean breakBlocks;
    private final Optional<Holder<SoundEvent>> sound;

    public ExplosionEffect(float strength, double range, boolean breakBlocks, Optional<Holder<SoundEvent>> sound) {
        this.strength = strength;
        this.range = range;
        this.breakBlocks = breakBlocks;
        this.sound = sound;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return EMTSpellBehaviors.EXPLOSION.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        Vec3 at = SpellUtil.onCaster(ctx, target) ? laser(ctx, target) : target.position();
        if (at != null) {
            ctx.level().explode(ctx.caster(), at.x, at.y, at.z, strength * power,
                    breakBlocks ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
        }
    }

    /** The original's laser: runs until it hits a block or a creature; null when it hits nothing. */
    private Vec3 laser(CastContext ctx, SpellTarget target) {
        ServerLevel level = ctx.level();
        LivingEntity caster = ctx.caster();
        Vec3 from = target.position();
        Vec3 to = from.add(target.direction().normalize().scale(range));
        HitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        for (Entity e : level.getEntities(caster, new AABB(from, end).inflate(1), e -> e.isPickable() && e.isAlive())) {
            var hit = e.getBoundingBox().inflate(0.3).clip(from, end);
            if (hit.isPresent() && hit.get().distanceToSqr(from) < end.distanceToSqr(from)) {
                end = hit.get();
            }
        }
        Vec3 step = end.subtract(from).normalize().scale(0.5);
        Vec3 at = from.add(step.scale(2));
        for (int i = 0; i < 128 && at.distanceToSqr(from) < end.distanceToSqr(from); i++, at = at.add(step)) {
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        SpellUtil.play(ctx, sound, from, 1.0F, 1.4F);
        return end == to ? null : end;
    }
}
