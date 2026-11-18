package com.electromagictools.spell;

import com.electromagictools.ElectroMagicTools;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPartKind;
import com.mojang.serialization.MapCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Electro-Magic Tools' wand foci as Thaumaturge spell effects. Each TC4 focus was one fixed spell; here each is an
 * effect part, gated on the focus's research, that also combines with other parts in the focal manipulator. The old
 * recipes craft a Thaumaturge focus with the classic spell already inscribed ({@code origin -> effect}). Every
 * number is a field of the behaviour JSON in {@code data/electromagictools/thaumaturge/spell_part/}; the FE costs
 * come from worn electric armour as before.
 *
 * <p>Straight under the origin an effect's target is the caster, looking along the cast direction, and it does what
 * the TC4 focus did; behind a delivery it acts where the delivery landed.
 */
public final class EMTSpellBehaviors {
    public static final DeferredRegister<SpellBehaviorType<?>> BEHAVIORS = DeferredRegister.create(SpellBehaviorType.REGISTRY_KEY,
            ElectroMagicTools.MODID);

    /** A blast where the spell lands; on the caster, a 64-block laser that blows up where it stops (Explosion). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<ExplosionEffect>> EXPLOSION = effect("explosion",
            ExplosionEffect.CODEC);
    /** Throws a sticky ball of lightning, paid in chestplate FE (Energy Ball). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<EnergyBallEffect>> ENERGY_BALL = effect("energy_ball",
            EnergyBallEffect.CODEC);
    /** Strips every effect from the target and pushes creatures away from it (Shield). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<ShieldEffect>> SHIELD = effect("shield", ShieldEffect.CODEC);
    /** Builds a snow golem on the block (Kris-tmas). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<SnowGolemEffect>> SNOW_GOLEM = effect("snow_golem",
            SnowGolemEffect.CODEC);
    /** Pours FE into a player's armour, then inventory (Charging). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<ChargeEffect>> CHARGE = effect("charge", ChargeEffect.CODEC);
    /** Turns armour FE back into wand vis (Wand Charging). */
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<WandChargeEffect>> WAND_CHARGE = effect("wand_charge",
            WandChargeEffect.CODEC);

    private EMTSpellBehaviors() {
    }

    private static <B extends SpellBehavior> DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<B>> effect(String name, MapCodec<B> codec) {
        return BEHAVIORS.register(name, () -> new SpellBehaviorType<>(SpellPartKind.EFFECT, codec));
    }

    public static void register(IEventBus bus) {
        BEHAVIORS.register(bus);
    }
}
