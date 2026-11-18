package com.electromagictools.spell;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

/** Kris-tmas: a snow golem builds itself on top of the block reached (or looked at within {@code reach}). */
public final class SnowGolemEffect extends AbstractEffectBehavior {
    public static final MapCodec<SnowGolemEffect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.doubleRange(1, 32).optionalFieldOf("reach", 5.0).forGetter(e -> e.reach),
            SpellUtil.SOUND.optionalFieldOf("sound").forGetter(e -> e.sound)).apply(i, SnowGolemEffect::new));

    private final double reach;
    private final Optional<Holder<SoundEvent>> sound;

    public SnowGolemEffect(double reach, Optional<Holder<SoundEvent>> sound) {
        this.reach = reach;
        this.sound = sound;
    }

    @Override
    public SpellBehaviorType<?> type() {
        return EMTSpellBehaviors.SNOW_GOLEM.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        SpellUtil.block(ctx, target, reach).ifPresent(hit -> {
            BlockPos at = hit.getBlockPos().above();
            EntityType.SNOW_GOLEM.spawn(ctx.level(), at, EntitySpawnReason.MOB_SUMMONED);
            Vec3 c = Vec3.atBottomCenterOf(at);
            ctx.level().sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y + 1, c.z, 30, 0.4, 0.8, 0.4, 0.02);
            SpellUtil.play(ctx, sound, c, 1.0F, 1.0F);
        });
    }
}
