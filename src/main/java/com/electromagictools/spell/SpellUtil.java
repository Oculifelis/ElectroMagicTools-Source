package com.electromagictools.spell;

import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class SpellUtil {
    private SpellUtil() {
    }

    /** Optional {@code "sound"} field shared by our behaviours: a sound event id. */
    static final Codec<Holder<SoundEvent>> SOUND = BuiltInRegistries.SOUND_EVENT.holderByNameCodec();

    static void play(CastContext ctx, Optional<Holder<SoundEvent>> sound, Vec3 at, float volume, float pitch) {
        sound.ifPresent(s -> ctx.level().playSound(null, at.x, at.y, at.z, s, SoundSource.PLAYERS, volume, pitch));
    }

    /** Whether the target is the caster itself: the effect sits right under the origin (or behind Self). */
    static boolean onCaster(CastContext ctx, SpellTarget target) {
        return target.entity().filter(e -> e == ctx.caster()).isPresent();
    }

    /** The block the target names, or (cast on the caster) the block the caster looks at within {@code reach}. */
    static Optional<BlockHitResult> block(CastContext ctx, SpellTarget target, double reach) {
        if (target.block().isPresent()) {
            return target.block();
        }
        if (!onCaster(ctx, target)) {
            return Optional.empty();
        }
        Vec3 from = target.position();
        BlockHitResult hit = ctx.level().clip(new ClipContext(from, from.add(target.direction().normalize().scale(reach)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, ctx.caster()));
        return hit.getType() == HitResult.Type.BLOCK ? Optional.of(hit) : Optional.empty();
    }
}
