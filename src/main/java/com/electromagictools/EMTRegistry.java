package com.electromagictools;

import com.electromagictools.block.ElectricCloudBlock;
import com.electromagictools.block.EssentiaGeneratorBlock;
import com.electromagictools.block.EssentiaGeneratorBlockEntity;
import com.electromagictools.block.EtherealProcessorBlock;
import com.electromagictools.block.EtherealProcessorBlockEntity;
import com.electromagictools.block.SolarPanelBlock;
import com.electromagictools.block.SolarPanelBlockEntity;
import com.electromagictools.block.WandChargerBlock;
import com.electromagictools.block.WandChargerBlockEntity;
import com.electromagictools.item.ChargingRingItem;
import com.electromagictools.item.ElectricArmorItem;
import com.electromagictools.item.OneRingItem;
import net.minecraft.resources.Identifier;
import com.electromagictools.item.ElectricItems;
import com.electromagictools.item.ElectricScribingToolsItem;
import com.electromagictools.item.ElectricToolItem;
import com.electromagictools.item.FocusItem;
import com.electromagictools.item.HammerItem;
import com.electromagictools.item.LightningSummonerItem;
import com.electromagictools.item.GrowthHoeItem;
import java.util.Set;
import net.minecraft.tags.BlockTags;
import net.neoforged.neoforge.common.ItemAbility;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.registry.TTAttributes;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;

public final class EMTRegistry {
    private static final String MODID = ElectroMagicTools.MODID;

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    private static final List<Supplier<? extends Item>> TAB_ITEMS = new ArrayList<>();
    /** Items whose FE lives in {@link #ENERGY}; each gets the NeoForge energy item capability. */
    private static final List<Supplier<? extends Item>> ELECTRIC_ITEMS = new ArrayList<>();

    /** Stored FE on an electric item; capacity and rates come from the {@code electric_item} data map. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> ENERGY = COMPONENTS.registerComponentType("energy",
            b -> b.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Seconds the One Ring has been worn; saved with the player, gone on death. */
    public static final Supplier<AttachmentType<Integer>> RING_CORRUPTION = ATTACHMENTS.register("ring_corruption",
            () -> AttachmentType.builder(() -> 0).serialize(Codec.INT.fieldOf("corruption")).build());

    /** Blocks the drill mines at full speed: pickaxe and shovel blocks unless a pack changes the tag. */
    public static final TagKey<net.minecraft.world.level.block.Block> MINEABLE_DRILL = TagKey.create(Registries.BLOCK, ElectroMagicTools.id("mineable/drill"));

    public static final TagKey<Block> MINEABLE_CHAINSAW = TagKey.create(Registries.BLOCK, ElectroMagicTools.id("mineable/chainsaw"));
    public static final TagKey<Block> MINEABLE_OMNITOOL = TagKey.create(Registries.BLOCK, ElectroMagicTools.id("mineable/omnitool"));

    public static final DeferredItem<ElectricToolItem> DIAMOND_CHAINSAW = tool("diamond_chainsaw", ElectricToolItem.CHAINSAW, MINEABLE_CHAINSAW, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 16, -2.0, Rarity.COMMON);
    public static final DeferredItem<ElectricToolItem> THAUMIUM_CHAINSAW = tool("thaumium_chainsaw", ElectricToolItem.CHAINSAW, MINEABLE_CHAINSAW, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 21, -2.0, Rarity.UNCOMMON);
    public static final DeferredItem<ElectricToolItem> STREAM_CHAINSAW = tool("stream_chainsaw", ElectricToolItem.CHAINSAW, MINEABLE_CHAINSAW, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 25, -2.0, Rarity.RARE);
    public static final DeferredItem<ElectricToolItem> ROCKBREAKER_DRILL = tool("rockbreaker_drill", ElectricToolItem.DRILL, MINEABLE_DRILL, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 25, -2.8, Rarity.RARE);
    public static final DeferredItem<ElectricToolItem> IRON_OMNITOOL = tool("iron_omnitool", ElectricToolItem.OMNITOOL, MINEABLE_OMNITOOL, BlockTags.INCORRECT_FOR_IRON_TOOL, 13, -2.4, Rarity.COMMON);
    public static final DeferredItem<ElectricToolItem> DIAMOND_OMNITOOL = tool("diamond_omnitool", ElectricToolItem.OMNITOOL, MINEABLE_OMNITOOL, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 16, -2.4, Rarity.UNCOMMON);
    public static final DeferredItem<ElectricToolItem> THAUMIUM_OMNITOOL = tool("thaumium_omnitool", ElectricToolItem.OMNITOOL, MINEABLE_OMNITOOL, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 21, -2.4, Rarity.RARE);
    public static final DeferredItem<GrowthHoeItem> HOE_OF_GROWTH = electric("hoe_of_growth", GrowthHoeItem::new,
            p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<ElectricScribingToolsItem> ELECTRIC_SCRIBING_TOOLS = electric("electric_scribing_tools", ElectricScribingToolsItem::new,
            p -> p.durability(400).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<ElectricToolItem> THAUMIUM_DRILL = electric("thaumium_drill", p -> new ElectricToolItem(p, ElectricToolItem.DRILL),
            p -> p.stacksTo(1).enchantable(10).rarity(Rarity.UNCOMMON)
                    .component(DataComponents.TOOL, new Tool(List.of(
                            Tool.Rule.deniesDrops(BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK)
                                    .getOrThrow(net.minecraft.tags.BlockTags.INCORRECT_FOR_DIAMOND_TOOL)),
                            Tool.Rule.minesAndDrops(BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK)
                                    .getOrThrow(MINEABLE_DRILL), 20.0f)), 1.0f, 0, true))
                    .attributes(ItemAttributeModifiers.builder()
                            .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 3, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.8, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                            .build()));

    // Armour: armour points, toughness and the original's vis discount are static; everything that needs charge
    // (speed, night vision, flight...) comes from the electric_armor data map through ElectricArmorTicker.
    // The goggles keep a diamond helmet's protection, as in phase 1.
    public static final DeferredItem<ElectricArmorItem> ELECTRIC_GOGGLES = armor("electric_goggles", EquipmentSlot.HEAD, true, 3, 2, 0.05, Rarity.UNCOMMON, true);
    public static final DeferredItem<ElectricArmorItem> NANO_GOGGLES = armor("nano_goggles", EquipmentSlot.HEAD, true, 3, 2, 0.06, Rarity.UNCOMMON, true);
    public static final DeferredItem<ElectricArmorItem> QUANTUM_GOGGLES = armor("quantum_goggles", EquipmentSlot.HEAD, true, 3, 3, 0.07, Rarity.RARE, true);
    public static final DeferredItem<ElectricArmorItem> SOLAR_HELMET = armor("solar_helmet", EquipmentSlot.HEAD, true, 3, 3, 0.08, Rarity.EPIC, true);
    public static final DeferredItem<ElectricArmorItem> ELECTRIC_BOOTS = armor("electric_boots", EquipmentSlot.FEET, true, 2, 0, 0.02, Rarity.UNCOMMON, false);
    public static final DeferredItem<ElectricArmorItem> NANO_BOOTS = armor("nano_boots", EquipmentSlot.FEET, true, 3, 2, 0.04, Rarity.UNCOMMON, false);
    public static final DeferredItem<ElectricArmorItem> QUANTUM_BOOTS = armor("quantum_boots", EquipmentSlot.FEET, true, 3, 3, 0.05, Rarity.RARE, false);
    public static final DeferredItem<ElectricArmorItem> FEATHER_WINGS = wings("feather_wings", false, 1, 0, 0, Rarity.COMMON, 120);
    public static final DeferredItem<ElectricArmorItem> THAUMIUM_WINGS = wings("thaumium_wings", false, 3, 0, 0.04, Rarity.UNCOMMON, 250);
    public static final DeferredItem<ElectricArmorItem> NANO_WINGS = wings("nano_wings", true, 6, 2, 0.05, Rarity.UNCOMMON, 0);
    public static final DeferredItem<ElectricArmorItem> QUANTUM_WINGS = wings("quantum_wings", true, 8, 3, 0.06, Rarity.RARE, 0);
    public static final DeferredItem<ElectricArmorItem> QUANTUM_CHESTPLATE = armor("quantum_chestplate", EquipmentSlot.CHEST, true, 8, 3, 0, Rarity.EPIC, false);

    // Crafting materials for the wings and armour.
    public static final DeferredItem<Item> FEATHER_MESH = item("feather_mesh", Item::new, p -> p);
    public static final DeferredItem<Item> GLUE = item("glue", Item::new, p -> p);
    public static final DeferredItem<Item> DUCT_TAPE = item("duct_tape", Item::new, p -> p);
    public static final DeferredItem<Item> CARDBOARD = item("cardboard", Item::new, p -> p);
    public static final DeferredItem<Item> FEATHER_WING = item("feather_wing", Item::new, p -> p);
    public static final DeferredItem<Item> TAINTED_FEATHER = item("tainted_feather", Item::new, p -> p);
    public static final DeferredItem<Item> THAUMIUM_WING = item("thaumium_wing", Item::new, p -> p);

    // Curios rings; production and target come from the charging_ring data map.
    public static final DeferredItem<ChargingRingItem> ARMOR_CHARGING_RING = item("armor_charging_ring", ChargingRingItem::new,
            p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<ChargingRingItem> INVENTORY_CHARGING_RING = item("inventory_charging_ring", ChargingRingItem::new,
            p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<OneRingItem> ONE_RING = item("one_ring", OneRingItem::new,
            p -> p.stacksTo(1).rarity(Rarity.EPIC).component(TTDataComponents.STACK_WARP.get(), 0));

    // Wand foci, held in hand; costs in the focus data map.
    public static final DeferredItem<FocusItem> FOCUS_EXPLOSION = focus("focus_explosion", FocusItem.Kind.EXPLOSION);
    public static final DeferredItem<FocusItem> FOCUS_ENERGY_BALL = focus("focus_energy_ball", FocusItem.Kind.ENERGY_BALL);
    public static final DeferredItem<FocusItem> FOCUS_SHIELD = focus("focus_shield", FocusItem.Kind.SHIELD);
    public static final DeferredItem<FocusItem> FOCUS_CHRISTMAS = focus("focus_christmas", FocusItem.Kind.CHRISTMAS);
    public static final DeferredItem<FocusItem> FOCUS_CHARGING = focus("focus_charging", FocusItem.Kind.CHARGING);
    public static final DeferredItem<FocusItem> FOCUS_WAND_CHARGING = focus("focus_wand_charging", FocusItem.Kind.WAND_CHARGING);

    // Thor's hammers. Mjolnir hits like a diamond sword +12, The Legend +2 (the original's extra damage on top of a
    // diamond sword); the Supercharged one's extra +19 needs charge (electric_item hit_cost / hit_damage).
    public static final DeferredItem<HammerItem> THE_LEGEND = item("the_legend", p -> new HammerItem(p, HammerItem.Kind.LEGEND),
            p -> hammer(p, 8, 1000).rarity(Rarity.UNCOMMON));
    public static final DeferredItem<HammerItem> MJOLNIR = item("mjolnir", p -> new HammerItem(p, HammerItem.Kind.MJOLNIR),
            p -> hammer(p, 18, 2000).rarity(Rarity.RARE));
    public static final DeferredItem<HammerItem> SUPERCHARGED_MJOLNIR = electric("supercharged_mjolnir",
            p -> new HammerItem(p, HammerItem.Kind.SUPERCHARGED), p -> hammer(p, 6, 0).rarity(Rarity.EPIC));
    public static final DeferredItem<LightningSummonerItem> LIGHTNING_SUMMONER = item("lightning_summoner", LightningSummonerItem::new,
            p -> p.rarity(Rarity.UNCOMMON));
    /** Electrified nitor: full light, no collision. */
    public static final DeferredBlock<ElectricCloudBlock> ELECTRIC_CLOUD = block("electric_cloud", ElectricCloudBlock::new,
            p -> p.strength(0.1f).sound(SoundType.WOOL).noOcclusion().noCollision().lightLevel(s -> 15)
                    .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));

    /** Compressed, double and triple solar panels, plain and with each of the six infusions; output in the solar_panel data map. */
    public static final List<String> SOLAR_MODES = List.of("", "ordo", "perditio", "aer", "terra", "aqua", "ignis");
    private static final List<DeferredBlock<SolarPanelBlock>> SOLARS = new ArrayList<>();
    static {
        for (String tier : List.of("compressed", "double_compressed", "triple_compressed")) {
            for (String mode : SOLAR_MODES) {
                SOLARS.add(block(tier + (mode.isEmpty() ? "" : "_" + mode) + "_solar", SolarPanelBlock::new,
                        p -> p.mapColor(MapColor.COLOR_BLUE).strength(3.0f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops()));
            }
        }
    }
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SolarPanelBlockEntity>> SOLAR_PANEL_BE = BLOCK_ENTITIES.register("solar_panel",
            () -> new BlockEntityType<>(SolarPanelBlockEntity::new, SOLARS.stream().map(DeferredBlock::get).toArray(Block[]::new)));

    /** Glass-clear and blast-proof, breaks by hand and drops nothing, like the original. */
    public static final DeferredBlock<TransparentBlock> SHIELD_BLOCK = block("shield_block", TransparentBlock::new,
            p -> p.strength(1.0f, 3_600_000.0f).sound(SoundType.GLASS).noOcclusion().noLootTable()
                    .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));

    /** The six essentia generators: one class, the aspect and output come from the essentia_generator data map. */
    private static final List<DeferredBlock<EssentiaGeneratorBlock>> GENERATORS = new ArrayList<>();
    public static final DeferredBlock<EssentiaGeneratorBlock> POTENTIA_GENERATOR = generator("potentia_generator");
    public static final DeferredBlock<EssentiaGeneratorBlock> IGNIS_GENERATOR = generator("ignis_generator");
    public static final DeferredBlock<EssentiaGeneratorBlock> AURAM_GENERATOR = generator("auram_generator");
    public static final DeferredBlock<EssentiaGeneratorBlock> ARBOR_GENERATOR = generator("arbor_generator");
    public static final DeferredBlock<EssentiaGeneratorBlock> AER_GENERATOR = generator("aer_generator");
    public static final DeferredBlock<EssentiaGeneratorBlock> LUCRUM_GENERATOR = generator("lucrum_generator");
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EssentiaGeneratorBlockEntity>> ESSENTIA_GENERATOR_BE = BLOCK_ENTITIES.register("essentia_generator",
            () -> new BlockEntityType<>(EssentiaGeneratorBlockEntity::new, GENERATORS.stream().map(DeferredBlock::get).toArray(Block[]::new)));

    public static final DeferredBlock<WandChargerBlock> WAND_CHARGER = block("wand_charger", WandChargerBlock::new,
            p -> p.mapColor(MapColor.METAL).strength(4.0f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WandChargerBlockEntity>> WAND_CHARGER_BE = BLOCK_ENTITIES.register("wand_charger",
            () -> new BlockEntityType<>(WandChargerBlockEntity::new, WAND_CHARGER.get()));

    public static final DeferredBlock<EtherealProcessorBlock> ETHEREAL_PROCESSOR = block("ethereal_processor", EtherealProcessorBlock::new,
            p -> p.mapColor(MapColor.METAL).strength(4.0f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EtherealProcessorBlockEntity>> ETHEREAL_PROCESSOR_BE = BLOCK_ENTITIES.register("ethereal_processor",
            () -> new BlockEntityType<>(EtherealProcessorBlockEntity::new, ETHEREAL_PROCESSOR.get()));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.electromagictools"))
            .icon(() -> new ItemStack(THAUMIUM_DRILL.get()))
            .displayItems((params, out) -> TAB_ITEMS.forEach(i -> {
                out.accept(i.get());
                if (ELECTRIC_ITEMS.contains(i)) {
                    out.accept(ElectricItems.charged(i.get()));
                }
            }))
            .build());

    private EMTRegistry() {
    }

    private static <I extends Item> DeferredItem<I> electric(String name, Function<Item.Properties, I> factory, UnaryOperator<Item.Properties> props) {
        DeferredItem<I> item = ITEMS.registerItem(name, factory, props);
        TAB_ITEMS.add(item);
        ELECTRIC_ITEMS.add(item);
        return item;
    }

    private static ItemAttributeModifiers armorAttributes(String name, EquipmentSlot slot, double armor, double toughness, double visDiscount) {
        Identifier id = ElectroMagicTools.id("armor/" + name);
        EquipmentSlotGroup group = EquipmentSlotGroup.bySlot(slot);
        ItemAttributeModifiers.Builder b = ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, new AttributeModifier(id, armor, AttributeModifier.Operation.ADD_VALUE), group);
        if (toughness > 0) {
            b.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, toughness, AttributeModifier.Operation.ADD_VALUE), group);
        }
        if (visDiscount > 0) {
            b.add(TTAttributes.VIS_DISCOUNT, new AttributeModifier(id, visDiscount, AttributeModifier.Operation.ADD_VALUE), group);
        }
        return b.build();
    }

    /** A worn piece drawn from {@code textures/entity/equipment/humanoid/<name>.png}; goggles also reveal. */
    private static DeferredItem<ElectricArmorItem> armor(String name, EquipmentSlot slot, boolean electric, double armor, double toughness,
                                                         double visDiscount, Rarity rarity, boolean revealing) {
        ResourceKey<EquipmentAsset> asset = ResourceKey.create(EquipmentAssets.ROOT_ID, ElectroMagicTools.id(name));
        UnaryOperator<Item.Properties> props = p -> {
            p.stacksTo(1).enchantable(4).rarity(rarity)
                    .component(DataComponents.EQUIPPABLE, Equippable.builder(slot).setEquipSound(SoundEvents.ARMOR_EQUIP_DIAMOND).setAsset(asset).build())
                    .attributes(armorAttributes(name, slot, armor, toughness, visDiscount));
            return revealing ? p.component(TTDataComponents.GOGGLES_UPGRADE.get(), Unit.INSTANCE) : p;
        };
        return electric ? electric(name, ElectricArmorItem::new, props) : item(name, ElectricArmorItem::new, props);
    }

    /** Chest-slot wings that glide like an elytra; the unpowered ones wear out like one ({@code durability}). */
    private static DeferredItem<ElectricArmorItem> wings(String name, boolean electric, double armor, double toughness,
                                                         double visDiscount, Rarity rarity, int durability) {
        ResourceKey<EquipmentAsset> asset = ResourceKey.create(EquipmentAssets.ROOT_ID, ElectroMagicTools.id(name));
        UnaryOperator<Item.Properties> props = p -> {
            p.stacksTo(1).rarity(rarity).component(DataComponents.GLIDER, Unit.INSTANCE)
                    .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST).setEquipSound(SoundEvents.ARMOR_EQUIP_ELYTRA)
                            .setAsset(asset).setDamageOnHurt(false).build())
                    .attributes(armorAttributes(name, EquipmentSlot.CHEST, armor, toughness, visDiscount));
            return durability > 0 ? p.durability(durability) : p;
        };
        return electric ? electric(name, ElectricArmorItem::new, props) : item(name, ElectricArmorItem::new, props);
    }

    private static <I extends Item> DeferredItem<I> item(String name, Function<Item.Properties, I> factory, UnaryOperator<Item.Properties> props) {
        DeferredItem<I> item = ITEMS.registerItem(name, factory, props);
        TAB_ITEMS.add(item);
        return item;
    }

    /** An FE tool: mines {@code mines} at {@code speed} while charged; hit damage comes from the electric_item data map. */
    private static DeferredItem<ElectricToolItem> tool(String name, Set<ItemAbility> abilities, TagKey<Block> mines, TagKey<Block> incorrect,
                                                       float speed, double attackSpeed, Rarity rarity) {
        return electric(name, p -> new ElectricToolItem(p, abilities), p -> p.stacksTo(1).enchantable(10).rarity(rarity)
                .component(DataComponents.TOOL, new Tool(List.of(
                        Tool.Rule.deniesDrops(BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK).getOrThrow(incorrect)),
                        Tool.Rule.minesAndDrops(BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK).getOrThrow(mines), speed)),
                        1.0f, 0, true))
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, attackSpeed, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .build()));
    }

    /** A sword-handled hammer: {@code damage} on top of the fist, sword speed, {@code durability} 0 for none. */
    private static Item.Properties hammer(Item.Properties p, double damage, int durability) {
        p.stacksTo(1).enchantable(10).component(DataComponents.WEAPON, new Weapon(1))
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .build());
        return durability > 0 ? p.durability(durability) : p;
    }

    private static DeferredItem<FocusItem> focus(String name, FocusItem.Kind kind) {
        return item(name, p -> new FocusItem(p, kind), p -> p.stacksTo(1).rarity(Rarity.UNCOMMON));
    }

    private static DeferredBlock<EssentiaGeneratorBlock> generator(String name) {
        DeferredBlock<EssentiaGeneratorBlock> block = block(name, EssentiaGeneratorBlock::new,
                p -> p.mapColor(MapColor.METAL).strength(4.0f, 6.0f).sound(SoundType.METAL).requiresCorrectToolForDrops()
                        .lightLevel(s -> s.getValue(EssentiaGeneratorBlock.LIT) ? 10 : 0));
        GENERATORS.add(block);
        return block;
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Function<Block.Properties, B> factory,
                                                           UnaryOperator<Block.Properties> props) {
        DeferredBlock<B> block = BLOCKS.registerBlock(name, factory, props);
        TAB_ITEMS.add(ITEMS.registerSimpleBlockItem(block));
        return block;
    }

    static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        ATTACHMENTS.register(bus);
        TABS.register(bus);
        bus.addListener(EMTRegistry::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // FE in (and out for rings and batteries): FTB Industrial Contraptions' charge pad and battery boxes, or any FE charger, fill these.
        for (Supplier<? extends Item> item : ELECTRIC_ITEMS) {
            event.registerItem(Capabilities.Energy.ITEM, (stack, access) -> {
                EMTDataMaps.ElectricItem spec = EMTDataMaps.electric(stack.typeHolder());
                return new ItemAccessEnergyHandler(access, ENERGY.get(), spec.capacity(), spec.transfer(), spec.discharge());
            }, item.get());
        }
        event.registerBlockEntity(Capabilities.Energy.BLOCK, ESSENTIA_GENERATOR_BE.get(), (be, side) -> be.energy());
        event.registerBlockEntity(EssentiaCapabilities.TRANSPORT, ESSENTIA_GENERATOR_BE.get(), (be, side) -> be.sink());
        event.registerBlockEntity(Capabilities.Energy.BLOCK, WAND_CHARGER_BE.get(), (be, side) -> be.energy());
        event.registerBlockEntity(Capabilities.Item.BLOCK, WAND_CHARGER_BE.get(), (be, side) -> be.items());
        event.registerBlockEntity(Capabilities.Item.BLOCK, ETHEREAL_PROCESSOR_BE.get(), (be, side) -> be.items(side));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, SOLAR_PANEL_BE.get(), (be, side) -> be.energy());
    }
}
