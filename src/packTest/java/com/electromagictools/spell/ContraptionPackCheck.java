package com.electromagictools.spell;

import com.electromagictools.EMTRegistry;
import com.electromagictools.block.WandChargerBlockEntity;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import top.theillusivec4.curios.api.SlotContext;

@EventBusSubscriber(modid = "electromagictools")
public final class ContraptionPackCheck {
    @SubscribeEvent
    public static void started(ServerStartedEvent event) throws Exception {
        var server = event.getServer();
        try {
            boolean override = Boolean.getBoolean("electromagictools.packOverride");
            ServerLevel level = server.overworld();
            var player = FakePlayerFactory.getMinecraft(level);
            checkRing(player, override);
            checkWands(level, player, override);
            Files.writeString(Path.of("contraption-rules.passed"), override ? "override" : "defaults");
        } finally {
            server.halt(false);
        }
    }

    private static void checkRing(ServerPlayer player, boolean override) {
        var ring = EMTRegistry.ONE_RING.get();
        var stack = new ItemStack(ring);
        var slot = new SlotContext("ring", player, 0, false, true);
        player.removeAllEffects();
        player.tickCount = 20;
        player.setData(EMTRegistry.RING_CORRUPTION.get(), 0);
        ring.curioTick(slot, stack);
        check(player.hasEffect(MobEffects.INVISIBILITY) == !override, "first-wear invisibility");
        check(player.hasEffect(MobEffects.RESISTANCE) == !override, "first-wear resistance");
        var luck = player.getEffect(MobEffects.LUCK);
        check(override ? luck != null && luck.getDuration() == 321 && luck.getAmplifier() == 2 : luck == null, "first-wear gift");

        player.setData(EMTRegistry.RING_CORRUPTION.get(), 19);
        ring.curioTick(slot, stack);
        check(!player.hasEffect(MobEffects.GLOWING), "gift below its threshold");
        ring.curioTick(slot, stack);
        check(player.hasEffect(MobEffects.GLOWING) == override, "gift at its threshold");
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 100));
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 100));
        ring.onUnequip(slot, ItemStack.EMPTY, stack);
        check(!player.hasEffect(MobEffects.SPEED) && player.hasEffect(MobEffects.STRENGTH) == override, "removable gifts");
        check(player.hasEffect(MobEffects.NAUSEA) == !override && player.hasEffect(MobEffects.WATER_BREATHING) == override,
                "removal effects");
    }

    private static void checkWands(ServerLevel level, ServerPlayer player, boolean override) {
        BlockPos pos = new BlockPos(3, 220, 3);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        var state = EMTRegistry.WAND_CHARGER.get().defaultBlockState();
        level.setBlock(pos, state, 3);
        var charger = (WandChargerBlockEntity) level.getBlockEntity(pos);
        var wand = new ItemStack(TTItems.WAND.get());
        charger.setStack(wand);
        try (Transaction tx = Transaction.openRoot()) {
            for (int n = 0; n < 8; n++) charger.energy().insert(65_536, tx);
            tx.commit();
        }
        long before = charger.energy().getAmountAsLong();
        WandChargerBlockEntity.serverTick(level, pos, state, charger);
        checkCharges(charger.stack(), override, 100);
        check(charger.energy().getAmountAsLong() == before - 400_000, "station FE debit");

        player.getAbilities().instabuild = true;
        wand = new ItemStack(TTItems.WAND.get());
        player.getInventory().setItem(0, wand);
        new WandChargeEffect(10, 7).charge(player);
        checkCharges(wand, override, 7);
    }

    private static void checkCharges(ItemStack wand, boolean override, int amount) {
        for (var primal : TTAspects.PRIMALS) {
            check(WandVisHelper.storedIn(wand, primal) == (override ? 0 : amount), "primal charge " + primal);
        }
        check(WandVisHelper.storedIn(wand, TTAspects.MOTUS) == (override ? amount : 0), "compound charge");
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
