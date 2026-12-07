package com.electromagictools.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

public record CorruptionRules(Map<Moment, Stage> stages, int unequipOneIn) {
    public static final Codec<CorruptionRules> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(StringRepresentable.fromEnum(Moment::values), Stage.CODEC).fieldOf("stages")
                    .forGetter(CorruptionRules::stages),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("unequip_one_in", 5).forGetter(CorruptionRules::unequipOneIn)
    ).apply(i, CorruptionRules::new));

    public enum Moment implements StringRepresentable {
        GIFTS, WORN, HEAVY, FALTERS, ARMS, FLUNG, WITHER, RING_WARP, WEARER_WARP, CORRUPTS, REMOVED;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public record Grant(Holder<MobEffect> effect, Optional<Holder<MobEffect>> alternative,
                        int ticks, int amplifier, int minimumCorruption) {
        private static final Codec<Holder<MobEffect>> EFFECT = BuiltInRegistries.MOB_EFFECT.holderByNameCodec();
        private static final Codec<Grant> CODEC = RecordCodecBuilder.create(i -> i.group(
                EFFECT.fieldOf("effect").forGetter(Grant::effect),
                EFFECT.optionalFieldOf("alternative").forGetter(Grant::alternative),
                ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(Grant::ticks),
                Codec.intRange(0, 255).optionalFieldOf("amplifier", 0).forGetter(Grant::amplifier),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("minimum_corruption", 0).forGetter(Grant::minimumCorruption)
        ).apply(i, Grant::new));

        void give(ServerPlayer player, int corruption) {
            if (corruption < minimumCorruption) return;
            Holder<MobEffect> chosen = alternative.isPresent() && !player.getRandom().nextBoolean()
                    ? alternative.get() : effect;
            player.addEffect(new MobEffectInstance(chosen, ticks, amplifier));
        }
    }

    public record Stage(int minimum, int maximum, int oneIn, int roll,
                        Optional<HolderSet<MobEffect>> remove, List<Grant> give) {
        private static final Codec<Stage> CODEC = RecordCodecBuilder.<Stage>create(i -> i.group(
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("minimum_corruption", 0).forGetter(Stage::minimum),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("maximum_corruption", Integer.MAX_VALUE).forGetter(Stage::maximum),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("one_in", 1).forGetter(Stage::oneIn),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("roll", 0).forGetter(Stage::roll),
                RegistryCodecs.homogeneousList(Registries.MOB_EFFECT).optionalFieldOf("remove").forGetter(Stage::remove),
                Grant.CODEC.listOf().optionalFieldOf("give", List.of()).forGetter(Stage::give)
        ).apply(i, Stage::new)).validate(s -> s.minimum <= s.maximum && s.roll < s.oneIn
                ? DataResult.success(s) : DataResult.error(() -> "Invalid corruption range or roll"));
    }

    public boolean apply(Moment moment, ServerPlayer player, int corruption) {
        Stage stage = stages.get(moment);
        if (stage == null || corruption < stage.minimum() || corruption > stage.maximum()
                || (stage.oneIn() > 1 && player.getRandom().nextInt(stage.oneIn()) != stage.roll())) return false;
        stage.remove().ifPresent(effects -> effects.forEach(player::removeEffect));
        stage.give().forEach(grant -> grant.give(player, corruption));
        return true;
    }
}
