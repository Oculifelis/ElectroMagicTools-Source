package com.electromagictools;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import org.jspecify.annotations.Nullable;

/**
 * Every tunable lives in a data map so packs can rebalance it. Energy is FE; the original's EU values were
 * multiplied by 8, FTB Industrial Contraptions' default zap-to-FE rate.
 */
public final class EMTDataMaps {
    /**
     * {@code data/<ns>/data_maps/item/electric_item.json}: FE capacity, charge rate, cost per use, how much it
     * can give to other items ({@code discharge}, batteries and rings only), mining area radius (Rockbreaker: 1 = 3x3)
     * and how many logs it fells at once (Stream chainsaw). A hit costs {@code hit_cost} FE and adds
     * {@code hit_damage} while charged, setting the target alight for {@code ignite} seconds. {@code special_cost}
     * pays for the item's own right-click power (bonemeal, lightning, a focus blast).
     */
    public record ElectricItem(int capacity, int transfer, int cost, int discharge, int area, int fell,
                               int hitCost, float hitDamage, int ignite, int specialCost) {
        public static final ElectricItem DEFAULT = new ElectricItem(800_000, 800, 2_000, 0, 0, 0, 0, 0, 0, 0);
        public static final Codec<ElectricItem> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("capacity").forGetter(ElectricItem::capacity),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("transfer").forGetter(ElectricItem::transfer),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("cost", 0).forGetter(ElectricItem::cost),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("discharge", 0).forGetter(ElectricItem::discharge),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("area", 0).forGetter(ElectricItem::area),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("fell", 0).forGetter(ElectricItem::fell),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("hit_cost", 0).forGetter(ElectricItem::hitCost),
                Codec.FLOAT.optionalFieldOf("hit_damage", 0f).forGetter(ElectricItem::hitDamage),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("ignite", 0).forGetter(ElectricItem::ignite),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("special_cost", 0).forGetter(ElectricItem::specialCost)
        ).apply(i, ElectricItem::new));
    }

    /**
     * {@code data/<ns>/data_maps/block/essentia_generator.json}: which aspect a generator burns, the FE one unit
     * gives, how many ticks it burns, the internal buffer and the most it pushes out per tick.
     */
    public record EssentiaGenerator(ResourceKey<IAspect> aspect, int fePerEssentia, int burnTicks, int buffer, int output) {
        public static final Codec<EssentiaGenerator> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceKey.codec(IAspect.REGISTRY_KEY).fieldOf("aspect").forGetter(EssentiaGenerator::aspect),
                ExtraCodecs.POSITIVE_INT.fieldOf("fe_per_essentia").forGetter(EssentiaGenerator::fePerEssentia),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("burn_ticks", 400).forGetter(EssentiaGenerator::burnTicks),
                ExtraCodecs.POSITIVE_INT.fieldOf("buffer").forGetter(EssentiaGenerator::buffer),
                ExtraCodecs.POSITIVE_INT.fieldOf("output").forGetter(EssentiaGenerator::output)
        ).apply(i, EssentiaGenerator::new));
    }

    /** One attribute bonus an electric armour piece gives while it has charge. */
    public record Bonus(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
        public static final Codec<Bonus> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ATTRIBUTE.holderByNameCodec().fieldOf("attribute").forGetter(Bonus::attribute),
                Codec.DOUBLE.fieldOf("amount").forGetter(Bonus::amount),
                AttributeModifier.Operation.CODEC.optionalFieldOf("operation", AttributeModifier.Operation.ADD_VALUE).forGetter(Bonus::operation)
        ).apply(i, Bonus::new));
    }

    /**
     * {@code data/<ns>/data_maps/item/electric_armor.json}: what a worn armour piece does. Pieces that are electric
     * (they also have an {@code electric_item} entry) do it only while charged; the feather and thaumium wings always.
     * <ul>
     * <li>{@code drain}: FE a second while worn (boots only while moving, flight pieces only while flying);
     * {@code glide_drain}: FE a second while gliding, and gliding stops once it cannot be paid.</li>
     * <li>{@code solar} / {@code solar_night}: FE a second gained under open sky by day / by night; what the piece
     * cannot hold goes into the other worn electric armour.</li>
     * <li>{@code bonuses}: attribute modifiers while active (speed, jump, step height, vis discount...).</li>
     * <li>{@code night_vision}, {@code cure_effects} (strips harmful effects), {@code feed}, {@code air}
     * (refills breath underwater), {@code flight} (creative-style flight).</li>
     * <li>{@code fall_multiplier} scales fall damage; with {@code fall_cost} &gt; 0 the piece instead cancels the fall
     * outright for that much FE per block fallen, if it has it.</li>
     * </ul>
     */
    public record ElectricArmor(int drain, int glideDrain, int solar, int solarNight, List<Bonus> bonuses,
                                boolean nightVision, boolean cureEffects, boolean feed, boolean air, boolean flight,
                                float fallMultiplier, int fallCost) {
        public static final Codec<ElectricArmor> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("drain", 0).forGetter(ElectricArmor::drain),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("glide_drain", 0).forGetter(ElectricArmor::glideDrain),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("solar", 0).forGetter(ElectricArmor::solar),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("solar_night", 0).forGetter(ElectricArmor::solarNight),
                Bonus.CODEC.listOf().optionalFieldOf("bonuses", List.of()).forGetter(ElectricArmor::bonuses),
                Codec.BOOL.optionalFieldOf("night_vision", false).forGetter(ElectricArmor::nightVision),
                Codec.BOOL.optionalFieldOf("cure_effects", false).forGetter(ElectricArmor::cureEffects),
                Codec.BOOL.optionalFieldOf("feed", false).forGetter(ElectricArmor::feed),
                Codec.BOOL.optionalFieldOf("air", false).forGetter(ElectricArmor::air),
                Codec.BOOL.optionalFieldOf("flight", false).forGetter(ElectricArmor::flight),
                Codec.floatRange(0, 1).optionalFieldOf("fall_multiplier", 1f).forGetter(ElectricArmor::fallMultiplier),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("fall_cost", 0).forGetter(ElectricArmor::fallCost)
        ).apply(i, ElectricArmor::new));
    }

    /**
     * {@code data/<ns>/data_maps/block/solar_panel.json}: {@code output} FE per tick under a clear sky,
     * {@code buffer} FE stored, and the infusion {@code mode} that bends the output (the original's multipliers:
     * ordo ×2 by day and ×0.75 by night, perditio the reverse, aer up to ×3 with height, terra the inverse, aqua
     * ×6 in a thunderstorm, ×3 in rain, ×2 under water, ignis ×3 on aura vis and ×2 in the Nether).
     */
    public record SolarPanel(int output, SolarMode mode, int buffer) {
        public static final Codec<SolarPanel> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("output").forGetter(SolarPanel::output),
                SolarMode.CODEC.optionalFieldOf("mode", SolarMode.NONE).forGetter(SolarPanel::mode),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("buffer", 100_000).forGetter(SolarPanel::buffer)
        ).apply(i, SolarPanel::new));
    }

    public enum SolarMode implements StringRepresentable {
        NONE, ORDO, PERDITIO, AER, TERRA, AQUA, IGNIS;

        public static final Codec<SolarMode> CODEC = StringRepresentable.fromEnum(SolarMode::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /**
     * {@code data/<ns>/data_maps/item/charging_ring.json}: a ring that makes {@code production} FE per tick out of
     * nothing, like the original's 32 EU/t, and pours it into the wearer's {@code armor} or {@code inventory}.
     */
    public record ChargingRing(int production, boolean armor) {
        public static final Codec<ChargingRing> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("production").forGetter(ChargingRing::production),
                Codec.STRING.xmap("armor"::equals, a -> a ? "armor" : "inventory").fieldOf("target").forGetter(ChargingRing::armor)
        ).apply(i, ChargingRing::new));
    }

    /**
     * {@code data/<ns>/data_maps/item/focus.json}: what a wand focus costs and does. {@code vis} is taken from a
     * wand in the hotbar (per use, or per tick for the channelled shield); {@code energy} is FE taken from worn
     * armour (energy ball: from the chestplate; wand charging: from every piece, per tick); {@code power} is the
     * focus's own number (explosion strength, FE given by the charging focus, vis per primal put back by wand charging).
     */
    public record Focus(Map<ResourceKey<IAspect>, Float> vis, int energy, float power) {
        public static final Codec<Focus> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.unboundedMap(ResourceKey.codec(IAspect.REGISTRY_KEY), Codec.FLOAT).optionalFieldOf("vis", Map.of()).forGetter(Focus::vis),
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("energy", 0).forGetter(Focus::energy),
                Codec.FLOAT.optionalFieldOf("power", 0f).forGetter(Focus::power)
        ).apply(i, Focus::new));
        public static final Focus NONE = new Focus(Map.of(), 0, 0);
    }

    public static final DataMapType<Item, Focus> FOCUS = DataMapType
            .builder(ElectroMagicTools.id("focus"), Registries.ITEM, Focus.CODEC)
            .synced(Focus.CODEC, false).build();

    public static Focus focus(Holder<Item> item) {
        Focus f = item.getData(FOCUS);
        return f != null ? f : Focus.NONE;
    }

    public static final DataMapType<Item, ChargingRing> CHARGING_RING = DataMapType
            .builder(ElectroMagicTools.id("charging_ring"), Registries.ITEM, ChargingRing.CODEC)
            .synced(ChargingRing.CODEC, false).build();

    public static @Nullable ChargingRing ring(Holder<Item> item) {
        return item.getData(CHARGING_RING);
    }

    /**
     * {@code data/<ns>/data_maps/block/machine.json}: FE-powered machines. {@code buffer} and {@code input} (FE/t
     * accepted), and per operation {@code cost} FE, every {@code ticks} ticks, doing {@code amount} work (vis
     * charge for the wand charger, processed items for the processor).
     */
    public record Machine(int buffer, int input, int cost, int ticks, int amount) {
        public static final Codec<Machine> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("buffer").forGetter(Machine::buffer),
                ExtraCodecs.POSITIVE_INT.fieldOf("input").forGetter(Machine::input),
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("cost").forGetter(Machine::cost),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("ticks", 20).forGetter(Machine::ticks),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("amount", 1).forGetter(Machine::amount)
        ).apply(i, Machine::new));
        public static final Machine DEFAULT = new Machine(80_000, 1_024, 2_000, 20, 1);
    }

    /**
     * {@code data/<ns>/data_maps/block/ethereal_processor.json}: the Ethereal Processor needs no power. Every
     * {@code ticks} ticks it smelts one input and gives the result {@code multiplier} times, with
     * {@code bonus_chance} of one {@code bonus} item on top.
     */
    public record Processor(int ticks, int multiplier, double bonusChance, Holder<Item> bonus) {
        public static final Codec<Processor> CODEC = RecordCodecBuilder.create(i -> i.group(
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("ticks", 400).forGetter(Processor::ticks),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("multiplier", 2).forGetter(Processor::multiplier),
                Codec.doubleRange(0, 1).optionalFieldOf("bonus_chance", 0.0).forGetter(Processor::bonusChance),
                BuiltInRegistries.ITEM.holderByNameCodec().fieldOf("bonus").forGetter(Processor::bonus)
        ).apply(i, Processor::new));
    }

    public static final DataMapType<Block, Processor> PROCESSOR = DataMapType
            .builder(ElectroMagicTools.id("ethereal_processor"), Registries.BLOCK, Processor.CODEC)
            .synced(Processor.CODEC, false).build();

    public static @Nullable Processor processor(Holder<Block> block) {
        return block.getData(PROCESSOR);
    }

    public static final DataMapType<Block, Machine> MACHINE = DataMapType
            .builder(ElectroMagicTools.id("machine"), Registries.BLOCK, Machine.CODEC)
            .synced(Machine.CODEC, false).build();

    public static Machine machine(Holder<Block> block) {
        Machine m = block.getData(MACHINE);
        return m != null ? m : Machine.DEFAULT;
    }

    public static final DataMapType<Item, ElectricArmor> ELECTRIC_ARMOR = DataMapType
            .builder(ElectroMagicTools.id("electric_armor"), Registries.ITEM, ElectricArmor.CODEC)
            .synced(ElectricArmor.CODEC, false).build();
    public static final DataMapType<Block, SolarPanel> SOLAR_PANEL = DataMapType
            .builder(ElectroMagicTools.id("solar_panel"), Registries.BLOCK, SolarPanel.CODEC)
            .synced(SolarPanel.CODEC, false).build();

    public static final DataMapType<Item, ElectricItem> ELECTRIC_ITEM = DataMapType
            .builder(ElectroMagicTools.id("electric_item"), Registries.ITEM, ElectricItem.CODEC)
            .synced(ElectricItem.CODEC, false).build();
    public static final DataMapType<Block, EssentiaGenerator> ESSENTIA_GENERATOR = DataMapType
            .builder(ElectroMagicTools.id("essentia_generator"), Registries.BLOCK, EssentiaGenerator.CODEC)
            .synced(EssentiaGenerator.CODEC, false).build();

    private EMTDataMaps() {
    }

    static void register(RegisterDataMapTypesEvent event) {
        event.register(ELECTRIC_ITEM);
        event.register(ESSENTIA_GENERATOR);
        event.register(ELECTRIC_ARMOR);
        event.register(SOLAR_PANEL);
        event.register(MACHINE);
        event.register(PROCESSOR);
        event.register(CHARGING_RING);
        event.register(FOCUS);
    }

    public static @Nullable ElectricArmor armor(Holder<Item> item) {
        return item.getData(ELECTRIC_ARMOR);
    }

    public static @Nullable SolarPanel solar(Holder<Block> block) {
        return block.getData(SOLAR_PANEL);
    }

    public static ElectricItem electric(Holder<Item> item) {
        ElectricItem spec = item.getData(ELECTRIC_ITEM);
        return spec != null ? spec : ElectricItem.DEFAULT;
    }

    public static @Nullable EssentiaGenerator generator(Holder<Block> block) {
        return block.getData(ESSENTIA_GENERATOR);
    }
}
