package com.electromagictools.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Dropped by charged creepers. Hold it for two seconds and lightning strikes where you look; the summoner is used up.
 * It is also what Mjolnir is mended with.
 */
public class LightningSummonerItem extends Item {
    private static final int CHARGE_TICKS = 40;
    private static final int USE_TICKS = 72000;

    public LightningSummonerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_TICKS;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.TRIDENT;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (USE_TICKS - remaining < CHARGE_TICKS || !(level instanceof ServerLevel server) || !(entity instanceof Player player)) {
            return;
        }
        Vec3 from = player.getEyePosition();
        HitResult hit = server.clip(new ClipContext(from, from.add(player.getLookAngle().scale(256)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, player));
        if (hit.getType() != HitResult.Type.MISS) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(server, EntitySpawnReason.TRIGGERED);
            if (bolt != null) {
                bolt.setPos(hit.getLocation());
                if (player instanceof ServerPlayer sp) {
                    bolt.setCause(sp);
                }
                server.addFreshEntity(bolt);
            }
            stack.consume(1, player);
        }
        player.stopUsingItem();
    }

    /** Charged creepers drop one. */
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Creeper creeper && creeper.isPowered() && creeper.level() instanceof ServerLevel level) {
            event.getDrops().add(new ItemEntity(level, creeper.getX(), creeper.getY(), creeper.getZ(),
                    new ItemStack(com.electromagictools.EMTRegistry.LIGHTNING_SUMMONER.get())));
        }
    }
}
