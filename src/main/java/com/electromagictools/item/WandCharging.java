package com.electromagictools.item;

import com.electromagictools.ElectroMagicTools;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import net.minecraft.core.HolderSet;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class WandCharging {
    private static final TagKey<IAspect> ASPECTS = TagKey.create(IAspect.REGISTRY_KEY, ElectroMagicTools.id("wand_charging_aspects"));
    private static final HolderSet<IAspect> EMPTY = HolderSet.direct();

    private WandCharging() {}

    public static HolderSet<IAspect> aspects(Level level) {
        var tag = level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY).get(ASPECTS);
        return tag.isPresent() ? tag.get() : EMPTY;
    }

    public static boolean hasRoom(ItemStack wand, HolderSet<IAspect> aspects) {
        int capacity = WandVisHelper.capacityOf(wand);
        return aspects.stream().anyMatch(aspect -> WandVisHelper.storedIn(wand, aspect.unwrapKey().orElseThrow()) < capacity);
    }

    /** Fills each selected aspect up to the wand's capacity and returns the fraction of the requested charge delivered. */
    public static double fill(ItemStack wand, HolderSet<IAspect> aspects, int amount) {
        if (aspects.size() == 0 || amount <= 0) return 0;
        int capacity = WandVisHelper.capacityOf(wand);
        long added = 0;
        for (var aspect : aspects) {
            var key = aspect.unwrapKey().orElseThrow();
            int stored = WandVisHelper.storedIn(wand, key);
            int give = Math.min(amount, capacity - stored);
            if (give > 0) {
                WandVisHelper.setStored(wand, key, stored + give);
                added += give;
            }
        }
        return added / ((double) amount * aspects.size());
    }
}
