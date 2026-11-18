package com.electromagictools;

import com.electromagictools.item.ElectricArmorTicker;
import com.mojang.logging.LogUtils;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

/** Electro-Magic Tools (GTNH 1.7.25), ported from the Thaumcraft 4 + IC2 addon to Thaumaturge (NeoForge 26.1.2). */
@Mod(ElectroMagicTools.MODID)
public final class ElectroMagicTools {
    public static final String MODID = "electromagictools";
    public static final Logger LOG = LogUtils.getLogger();

    public ElectroMagicTools(IEventBus modBus) {
        EMTRegistry.register(modBus);
        com.electromagictools.spell.EMTSpellBehaviors.register(modBus);
        modBus.addListener(EMTDataMaps::register);
        NeoForge.EVENT_BUS.addListener(ElectricArmorTicker::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(ElectricArmorTicker::onFall);
        NeoForge.EVENT_BUS.addListener(com.electromagictools.item.EnergyBalls::tick);
        NeoForge.EVENT_BUS.addListener(com.electromagictools.item.LightningSummonerItem::onDrops);
        NeoForge.EVENT_BUS.addListener(com.electromagictools.block.ElectricCloudBlock::onRightClick);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
